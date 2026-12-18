package com.snowyrails.entity;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short, boss-only freezing effect ("ледяная хватка").
 *
 * <p>A hit player cannot walk, jump, sprint or use items for three seconds and is visibly encased in
 * ice. Unlike the cold-system knockdown this is NOT a downed state: the player keeps full health,
 * cannot be revived, and cannot be pushed into a freeze death. The state is deliberately volatile:
 * it always expires within ten seconds and is forgotten on death or logout so nobody stays stuck.</p>
 */
public final class YetiFreeze {

    private static final Map<UUID, Integer> FROZEN = new ConcurrentHashMap<>();

    private YetiFreeze() {
    }

    /** Applies or refreshes the freeze. Safe to call from both the projectile and the boss. */
    public static void freeze(ServerPlayer player, int ticks) {
        if(!player.isAlive()||player.isRemoved())return;
        int clamped = Math.max(getRemainingTicks(player),Math.max(1, Math.min(ticks, 10 * 20)));
        FROZEN.put(player.getUUID(), clamped);
        com.snowyrails.cold.RescueSessions.releaseOwnedBy(player);
        player.stopUsingItem();
        player.setTicksFrozen(Math.max(player.getTicksFrozen(), clamped));
        // A real effect (icon + timer) so the client can show what is happening.
        // Replace only our mirror: vanilla effect merging can retain an orphaned longer/infinite duration.
        player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(clamped));
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    player.getX(), player.getY() + 0.9, player.getZ(), 24, 0.45, 0.8, 0.45, 0.12);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 1.2F, 0.62F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        player.displayClientMessage(
                Component.translatable("message.snowyrails.yeti.frozen", clamped / 20).withStyle(ChatFormatting.AQUA),
                true);
    }

    public static boolean isFrozen(ServerPlayer player) {
        Integer left = FROZEN.get(player.getUUID());
        return left != null && left > 0;
    }

    public static int getRemainingTicks(ServerPlayer player) {
        return FROZEN.getOrDefault(player.getUUID(), 0);
    }

    public static void clear(ServerPlayer player) {
        boolean tracked = FROZEN.remove(player.getUUID()) != null;
        boolean effect = player.hasEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        if (effect) player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        if (tracked || effect) player.setTicksFrozen(0);
    }

    /** Counts the freeze down every server tick and holds the player still. */
    @Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Handler {

        private Handler() {
        }

        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
                return;
            }
            Integer left = FROZEN.get(player.getUUID());
            if (left == null) {
                return;
            }
            if (left <= 0 || !player.isAlive()) {
                clear(player);
                return;
            }
            // Hold position without teleporting: cancel horizontal drift, allow a short fall only.
            Vec3 motion = player.getDeltaMovement();
            if (motion.x != 0.0 || motion.z != 0.0 || motion.y > 0.0) {
                player.setDeltaMovement(0.0, Math.min(motion.y, 0.0), 0.0);
                player.hurtMarked = true;
            }
            if (player.isSprinting()) {
                player.setSprinting(false);
            }
            player.setTicksFrozen(Math.max(player.getTicksFrozen(), left));
            if (player.tickCount % 4 == 0) {
                // The dedicated freeze effect owns the movement modifier. Do not overwrite
                // another source's Slowness or leave a second penalty after the grip expires.
                if (player.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SNOWFLAKE,
                            player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.35, 0.6, 0.35, 0.005);
                }
            }
            int next = left - 1;
            if (next <= 0) {
                clear(player);
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.yeti.thawed").withStyle(ChatFormatting.GRAY), true);
                if (player.level() instanceof ServerLevel level) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9F, 1.25F);
                }
            } else {
                FROZEN.put(player.getUUID(), next);
            }
        }

        @SubscribeEvent
        public static void onDeath(LivingDeathEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                clear(player);
            }
        }

        @SubscribeEvent
        public static void onClone(PlayerEvent.Clone event) {
            int left=event.getOriginal() instanceof ServerPlayer original?getRemainingTicks(original):0;
            if(event.getOriginal() instanceof ServerPlayer original)clear(original);
            if(event.getEntity() instanceof ServerPlayer player){
                clear(player);
                if(left>0&&!event.isWasDeath()){
                    FROZEN.put(player.getUUID(),left);
                    player.setTicksFrozen(Math.max(player.getTicksFrozen(),left));
                    player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(left));
                }
            }
        }

        @SubscribeEvent
        public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
            FROZEN.clear();
        }

        /** The grip is volatile; a saved potion mirror must not lock a reconnecting player. */
        @SubscribeEvent
        public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if(event.getEntity() instanceof ServerPlayer player)clear(player);
        }

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) clear(player);
        }
    }
}
