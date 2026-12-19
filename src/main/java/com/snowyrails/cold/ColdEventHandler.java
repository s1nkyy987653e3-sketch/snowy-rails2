package com.snowyrails.cold;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.WinterArmorItem;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.SyncColdDataS2CPacket;
import com.snowyrails.registry.ModDamageTypes;
import com.snowyrails.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ColdEventHandler {
    private static final ResourceLocation CAPABILITY_ID =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "cold_data");

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private ColdEventHandler() {
    }

    @Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {
        }

        @SubscribeEvent
        public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
            event.register(PlayerColdData.class);
        }
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            PlayerColdProvider provider = new PlayerColdProvider();
            event.addCapability(CAPABILITY_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        RescueSessions.releaseOwnedBy(player);
        player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
            if (!data.hasReceivedStarterGear()) {
                giveStarterClothing(player);
                var torch=new ItemStack(net.minecraft.world.item.Items.TORCH);
                if(!player.getInventory().add(torch))player.drop(torch,false);
                data.setReceivedStarterGear(true);
            }

            int maxTicks = calculateMaxColdTicks(player);
            if (!data.isInitialized()) {
                data.setMaxColdTicks(maxTicks);
                data.setColdTimerTicks(maxTicks);
                data.setInitialized(true);
            } else {
                data.setMaxColdTicks(maxTicks);
            }

            data.setNeedsWarmthRecheck(true);
            reanchorAfterTravel(player,data);
            syncPlayerToAll(player, data);
        });
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player current = event.getEntity();
        original.reviveCaps();
        try {
            original.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(oldData ->
                    current.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(newData ->
                            newData.copyFrom(oldData, event.isWasDeath())
                    )
            );
        } finally {
            original.invalidateCaps();
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        RescueSessions.releaseOwnedBy(player);
        player.setForcedPose(null);
        if (!event.isEndConquered() && hasEmptyArmorSlots(player)) {
            giveStarterClothing(player);
        }
        player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
            int maxTicks = calculateMaxColdTicks(player);
            data.setMaxColdTicks(maxTicks);
            if (!event.isEndConquered() || !data.isInitialized()) {
                data.setColdTimerTicks(maxTicks);
                data.resetKnockdown();
                data.setInitialized(true);
            }
            data.setNeedsWarmthRecheck(true);
            reanchorAfterTravel(player,data);
            syncPlayerToAll(player, data);
        });
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        RescueSessions.releaseOwnedBy(player);
        player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
            data.setNeedsWarmthRecheck(true);
            reanchorAfterTravel(player,data);
            syncPlayerToAll(player, data);
        });
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer player){
            RescueSessions.releaseOwnedBy(player);
            player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(PlayerColdData::resetRevive);
        }
    }

    /** A saved/old-dimension anchor is not a teleport destination after server-managed travel. */
    private static void reanchorAfterTravel(ServerPlayer player,PlayerColdData data){
        data.resetRevive();
        data.setCozyReason(CozyReason.NONE);
        if(data.isKnockedDown())data.setDownPosition(player.getX(),player.getZ());
        player.setForcedPose(data.isKnockedDown()?Pose.SWIMMING:null);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer tracked && event.getEntity() instanceof ServerPlayer tracker) {
            tracked.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data ->
                    ModNetwork.sendToPlayer(tracker, SyncColdDataS2CPacket.from(tracked, data))
            );
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        player.setForcedPose(null);
        player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
            if (data.isKnockedDown()) {
                data.resetKnockdown();
                syncPlayerToAll(player, data);
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        if(com.snowyrails.world.StartupPreparation.pending(player)||WarmingExercise.pending(player))return;
        player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> tickServerPlayer(player, data));
    }

    private static void tickServerPlayer(ServerPlayer player, PlayerColdData data) {
        boolean forceSync = false;
        boolean activeInCold = isColdActiveFor(player);
        // Timed drinks expire in game ticks, even indoors/in other modes; never bank the effect.
        int sourceGain=data.tickWarmthSource();
        if (activeInCold != data.isActiveInCold()) {
            data.setActiveInCold(activeInCold);
            data.setNeedsWarmthRecheck(true);
            forceSync = true;
        }

        int newMax = calculateMaxColdTicks(player);
        if (!data.isInitialized()) {
            data.setMaxColdTicks(newMax);
            data.setColdTimerTicks(newMax);
            data.setInitialized(true);
            forceSync = true;
        } else if (newMax != data.getMaxColdTicks()) {
            int oldMax = data.getMaxColdTicks();
            int oldTimer = data.getColdTimerTicks();
            data.setMaxColdTicks(newMax);
            if (!activeInCold) {
                data.setColdTimerTicks(newMax);
            } else if (data.isKnockedDown() || oldTimer <= 0) {
                data.setColdTimerTicks(0);
            } else if (data.isCozy()) {
                // Keep current warmth instead of instant jump so swapping armor indoors warms up gradually
                data.setColdTimerTicks(Math.min(newMax, oldTimer));
            } else {
                int scaled = Math.max(1, Math.min(newMax, Math.round((float) oldTimer * newMax / oldMax)));
                data.setColdTimerTicks(scaled);
            }
            forceSync = true;
        }

        if (!activeInCold) {
            if (data.isKnockedDown()) {
                clearKnockdown(player, data);
                forceSync = true;
            } else if (player.getForcedPose() == Pose.SWIMMING) {
                player.setForcedPose(null);
            }
            if (data.getColdTimerTicks() != newMax) {
                data.setColdTimerTicks(newMax);
                forceSync = true;
            }
            if (data.getCozyReason() != CozyReason.NONE) {
                data.setCozyReason(CozyReason.NONE);
                forceSync = true;
            }
            if (forceSync) {
                syncPlayerToAll(player, data);
            }
            return;
        }

        if (data.isKnockedDown()) {
            tickKnockedDown(player, data, forceSync);
            return;
        }

        if (player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        }

        boolean shouldCheckWarmth = data.getCozyReason()==CozyReason.MANSION_COOLING || data.getCozyReason()==CozyReason.TRAIN_COOLING || data.needsWarmthRecheck()
                || ((player.tickCount + player.getId()) % ColdConstants.WARMTH_CHECK_INTERVAL_TICKS == 0);
        if (shouldCheckWarmth) {
            CozyReason newReason = WarmthDetector.detectCozyReason(player);
            if (newReason != data.getCozyReason()) {
                data.setCozyReason(newReason);
                forceSync = true;
            }
            data.setNeedsWarmthRecheck(false);
        }

        boolean warmingUp = false;
        if (data.isCozy()) {
            int cur = data.getColdTimerTicks();
            if (cur < newMax) {
                int next = Math.min(newMax, cur + ColdConstants.COZY_WARMUP_TICKS_PER_TICK);
                data.setColdTimerTicks(next);
                warmingUp = true;
                if (next == newMax) {
                    forceSync = true;
                }
            }
            if (player.getTicksFrozen() > 0) {
                player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 3));
            }
        } else {
            // A hot energy drink keeps the gauge rising for a few seconds even outdoors.
            int gain = sourceGain;
            if (gain > 0) {
                data.addWarmth(gain);
                warmingUp = data.getColdTimerTicks() > 0;
                if (player.tickCount % 8 == 0 && player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                    serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                            player.getX(), player.getY() + 0.9, player.getZ(),
                            1, 0.25, 0.3, 0.25, 0.01);
                }
            } else {
                int remaining = data.getColdTimerTicks() - 1;
                data.setColdTimerTicks(remaining);
                if (remaining <= 0) {
                    startKnockdown(player, data);
                    syncPlayerToAll(player, data);
                    return;
                }
            }
        }

        if (forceSync || ((!data.isCozy() || warmingUp || data.getCozyReason()==CozyReason.MANSION_COOLING || data.getCozyReason()==CozyReason.TRAIN_COOLING) && player.tickCount % 5 == 0)) {
            syncPlayerToAll(player, data);
        }
    }

    private static void tickKnockedDown(ServerPlayer player, PlayerColdData data, boolean forceSync) {
        ServerLevel level = player.serverLevel();

        if (player.getForcedPose() != Pose.SWIMMING) {
            player.setForcedPose(Pose.SWIMMING);
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        if (player.isSprinting()) {
            player.setSprinting(false);
        }

        Vec3 motion = player.getDeltaMovement();
        if (motion.x != 0.0 || motion.z != 0.0 || motion.y > 0.0) {
            player.setDeltaMovement(0.0, Math.min(0.0, motion.y), 0.0);
        }

        if(!data.hasValidDownPosition())data.setDownPosition(player.getX(),player.getZ());
        double dx = player.getX() - data.getDownX();
        double dz = player.getZ() - data.getDownZ();
        if (dx * dx + dz * dz > 0.0625) {
            player.connection.teleport(data.getDownX(), player.getY(), data.getDownZ(), player.getYRot(), player.getXRot());
        }

        // Visual snowflake cue so teammates can spot the downed player quickly
        if (player.tickCount % 5 == 0) {
            level.sendParticles(
                    ParticleTypes.SNOWFLAKE,
                    player.getX(),
                    player.getY() + 0.35,
                    player.getZ(),
                    3,
                    0.35,
                    0.15,
                    0.35,
                    0.01
            );
        }

        // Update co-op revive progress
        int prevRevive = data.getReviveProgressTicks();
        ServerPlayer rescuer = getValidRescuer(player, data);
        if (rescuer != null) {
            int progress = prevRevive + 1;
            data.setReviveProgressTicks(progress);

            if (progress % 10 == 1) {
                float pitch = 0.85F + 0.45F * ((float) progress / ColdConstants.REVIVE_HOLD_TICKS);
                level.playSound(null, player.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.5F, pitch);
            }

            if (progress >= ColdConstants.REVIVE_HOLD_TICKS) {
                completeRevive(player, rescuer, data);
                return;
            }
        } else if (prevRevive > 0 || data.getActiveRescuer() != null) {
            data.resetRevive();
            forceSync = true;
        }

        // Tick down the strict 5-second knockdown timer
        int left = data.getKnockdownTicksLeft() - 1;
        data.setKnockdownTicksLeft(left);

        if (left > 0 && left % ColdConstants.TICKS_PER_SECOND == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.65F, 1.15F);
        }

        if (left <= 0) {
            killFromFreezing(player, data);
            return;
        }

        if (forceSync || player.tickCount % 2 == 0) {
            syncPlayerToAll(player, data);
        }
    }

    public static void startKnockdown(ServerPlayer player, PlayerColdData data) {
        RescueSessions.releaseOwnedBy(player);
        data.setColdTimerTicks(0);
        data.setKnockedDown(true);
        data.setKnockdownTicksLeft(ColdConstants.KNOCKDOWN_DURATION_TICKS);
        data.setDownPosition(player.getX(), player.getZ());
        data.resetRevive();

        player.stopRiding();
        player.stopUsingItem();
        player.setSprinting(false);
        player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
        player.setForcedPose(Pose.SWIMMING);

        player.serverLevel().playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_HURT_FREEZE,
                SoundSource.PLAYERS,
                0.9F,
                0.85F
        );
    }

    public static void clearKnockdown(ServerPlayer player, PlayerColdData data) {
        data.resetKnockdown();
        player.setForcedPose(null);
    }

    private static void completeRevive(ServerPlayer downed, ServerPlayer rescuer, PlayerColdData data) {
        ServerLevel level = downed.serverLevel();
        clearKnockdown(downed, data);

        CozyReason reason = WarmthDetector.detectCozyReason(downed);
        data.setCozyReason(reason);
        data.setNeedsWarmthRecheck(false);

        int maxTicks = data.getMaxColdTicks();
        if (reason != CozyReason.NONE) {
            data.setColdTimerTicks(maxTicks);
        } else {
            int emergencyTicks = Math.max(
                    ColdConstants.REVIVE_MIN_WARMTH_TICKS,
                    Math.round(maxTicks * ColdConstants.REVIVE_WARMTH_RATIO)
            );
            data.setColdTimerTicks(Math.min(maxTicks, emergencyTicks));
        }

        if (downed.getHealth() < 6.0F) {
            downed.setHealth(Math.min(downed.getMaxHealth(), 6.0F));
        }
        downed.setTicksFrozen(0);

        level.playSound(null, downed.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.85F, 1.1F);
        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                downed.getX(),
                downed.getY() + 1.0,
                downed.getZ(),
                12,
                0.45,
                0.45,
                0.45,
                0.05
        );

        downed.sendSystemMessage(Component.translatable("message.snowyrails.revived_by", rescuer.getDisplayName())
                .withStyle(ChatFormatting.GREEN));
        rescuer.sendSystemMessage(Component.translatable("message.snowyrails.you_revived", downed.getDisplayName())
                .withStyle(ChatFormatting.GREEN));

        syncPlayerToAll(downed, data);
    }

    private static void killFromFreezing(ServerPlayer player, PlayerColdData data) {
        clearKnockdown(player, data);
        syncPlayerToAll(player, data);

        DamageSource freezingSource = new DamageSource(
                player.serverLevel().registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(ModDamageTypes.FREEZING)
        );
        player.invulnerableTime = 0;
        // One damage attempt. Totems, invulnerability and Forge cancellation may legitimately
        // leave the player alive; never bypass that result with setHealth(0) / a second die().
        player.hurt(freezingSource, Float.MAX_VALUE);
    }

    public static void handleReviveInput(ServerPlayer rescuer, int targetEntityId, boolean holding) {
        if (rescuer==null || !rescuer.isAlive() || rescuer.isRemoved() || rescuer.isSpectator()) {
            return;
        }
        if (PlayerActionState.isIncapacitated(rescuer)) {
            return;
        }

        Entity targetEntity = rescuer.serverLevel().getEntity(targetEntityId);
        if (!(targetEntity instanceof ServerPlayer target) || target == rescuer || !target.isAlive() || target.isRemoved() || target.isSpectator()) {
            return;
        }

        target.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(targetData -> {
            if (!targetData.isKnockedDown()) {
                return;
            }
            if (!holding) {
                if (rescuer.getUUID().equals(targetData.getActiveRescuer())) {
                    targetData.resetRevive();
                    syncPlayerToAll(target, targetData);
                }
                return;
            }

            if (!RescueRules.withinReach(rescuer.position(), target.position())) {
                return;
            }

            UUID current = targetData.getActiveRescuer();
            if (current == null || current.equals(rescuer.getUUID()) || getValidRescuer(target, targetData) == null) {
                if (!rescuer.getUUID().equals(current)) {
                    // One rescuer cannot advance several downed teammates with alternating packets.
                    for (ServerPlayer other : rescuer.serverLevel().players()) {
                        if (other == target) continue;
                        other.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(otherData -> {
                            if (rescuer.getUUID().equals(otherData.getActiveRescuer())) {
                                otherData.resetRevive();
                                syncPlayerToAll(other, otherData);
                            }
                        });
                    }
                    targetData.setActiveRescuer(rescuer.getUUID());
                }
                targetData.setLastReviveInputTick(target.serverLevel().getGameTime());
            }
        });
    }

    private static ServerPlayer getValidRescuer(ServerPlayer downed, PlayerColdData data) {
        UUID rescuerId = data.getActiveRescuer();
        if (rescuerId == null) {
            return null;
        }
        ServerLevel level = downed.serverLevel();
        if (!RescueRules.recentInput(level.getGameTime(), data.getLastReviveInputTick())) {
            return null;
        }
        ServerPlayer rescuer = level.getServer().getPlayerList().getPlayer(rescuerId);
        if (rescuer == null || !rescuer.isAlive() || rescuer.isRemoved() || rescuer.isSpectator() || rescuer.level() != level) {
            return null;
        }
        if (PlayerActionState.isIncapacitated(rescuer)) {
            return null;
        }
        if (!RescueRules.withinReach(rescuer.position(), downed.position())) {
            return null;
        }
        return rescuer;
    }

    // Block actions while incapacitated, and prevent accidental item use while clicking a downed teammate.

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (PlayerActionState.isIncapacitated(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (PlayerActionState.isIncapacitated(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (PlayerActionState.isIncapacitated(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (PlayerActionState.isIncapacitated(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (PlayerActionState.isIncapacitated(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (event.getTarget() instanceof Player target && isPlayerKnockedDown(target)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (PlayerActionState.isIncapacitated(event.getEntity())) {
            event.setCanceled(true);
            return;
        }
        if (event.getTarget() instanceof Player target && isPlayerKnockedDown(target)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player && PlayerActionState.isIncapacitated(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (PlayerActionState.isIncapacitated(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    public static boolean isPlayerKnockedDown(Player player) {
        return player.getCapability(PlayerColdProvider.PLAYER_COLD)
                .map(PlayerColdData::isKnockedDown)
                .orElse(false);
    }

    public static boolean isColdActiveFor(ServerPlayer player) {
        return player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && player.level().dimension() == Level.OVERWORLD;
    }

    public static int calculateMaxColdTicks(Player player) {
        int seconds = ColdConstants.BASE_COLD_SECONDS;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof WinterArmorItem winterArmor) {
                seconds += winterArmor.getColdBonusSeconds();
            }
        }
        return seconds * ColdConstants.TICKS_PER_SECOND;
    }

    public static void syncPlayerToAll(ServerPlayer player, PlayerColdData data) {
        ModNetwork.sendToTrackingAndSelf(player, SyncColdDataS2CPacket.from(player, data));
    }

    private static boolean hasEmptyArmorSlots(Player player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!player.getItemBySlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static void giveStarterClothing(ServerPlayer player) {
        equipOrGive(player, EquipmentSlot.HEAD, new ItemStack(ModItems.STARTER_HAT.get()));
        equipOrGive(player, EquipmentSlot.CHEST, new ItemStack(ModItems.STARTER_COAT.get()));
        equipOrGive(player, EquipmentSlot.LEGS, new ItemStack(ModItems.STARTER_PANTS.get()));
        equipOrGive(player, EquipmentSlot.FEET, new ItemStack(ModItems.STARTER_BOOTS.get()));
    }

    private static void equipOrGive(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        if (player.getItemBySlot(slot).isEmpty()) {
            player.setItemSlot(slot, stack);
        } else {
            player.getInventory().add(stack);
        }
    }
}
