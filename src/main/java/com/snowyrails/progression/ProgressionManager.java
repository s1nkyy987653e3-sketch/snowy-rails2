package com.snowyrails.progression;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.WinterArmorItem;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.SyncProgressionS2CPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Manages shared team progression unlocks, sync packets, and celebration broadcasts.
 * Also provides clean static hooks for Stage 6 (station unlocking) and Stage 7 (finale/Yeti gate).
 */
@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ProgressionManager {
    private ProgressionManager() {
    }

    public static ProgressionStage getStage(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        return overworld != null ? ProgressionSavedData.get(overworld).getStage() : ProgressionStage.STATION_1;
    }

    public static boolean isStationUnlocked(ServerLevel level, int stationNumber) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return stationNumber == 1;
        }
        return ProgressionSavedData.get(overworld).getStage().isStationUnlocked(stationNumber);
    }

    public static boolean isFinaleUnlocked(ServerLevel level) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        return overworld != null && ProgressionSavedData.get(overworld).getStage().isFinaleUnlocked();
    }

    public static void syncPlayer(ServerPlayer player) {
        ServerLevel overworld=player.server.getLevel(Level.OVERWORLD);
        if(overworld!=null)ModNetwork.sendToPlayer(player,SyncProgressionS2CPacket.from(ProgressionSavedData.get(overworld)));
    }
    @SubscribeEvent public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)syncPlayer(player);
    }
    @SubscribeEvent public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)syncPlayer(player);
    }
    @SubscribeEvent public static void onPlayerDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player)syncPlayer(player);
    }

    /** Creative acquisition remains supported; dead/removed/spectator equipment cannot credit the team. */
    public static boolean collectEquipped(ProgressionSavedData data, net.minecraft.world.entity.player.Player player) {
        if(!player.isAlive()||player.isRemoved()||player.isSpectator())return false;
        boolean changed=false;
        for(EquipmentSlot slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET})
            changed|=recordItemIfArmor(data,player.getItemBySlot(slot).getItem());
        return changed;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        // Check equipped armor every 1 second so equipping crafted/shared/creative winter suits updates team progress
        if ((player.tickCount + player.getId()) % 20 != 0) {
            return;
        }
        ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        ProgressionSavedData data = ProgressionSavedData.get(overworld);
        boolean changed = collectEquipped(data,player);
        if (changed) {
            checkUnlockAndBroadcast(overworld, data);
        }
    }

    public static void onItemCrafted(ServerPlayer player, Item item) {
        if(!player.isAlive()||player.isRemoved()||player.isSpectator())return;
        ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        ProgressionSavedData data = ProgressionSavedData.get(overworld);
        if (recordItemIfArmor(data, item)) {
            checkUnlockAndBroadcast(overworld, data);
        }
    }

    private static boolean recordItemIfArmor(ProgressionSavedData data, Item item) {
        if (!(item instanceof WinterArmorItem armor)) {
            return false;
        }
        int tier = armor.getTier();
        if (tier < 2 || tier > 4) {
            return false;
        }
        int bit = slotToBit(armor.getEquipmentSlot());
        return bit >= 0 && data.markArmorPiece(tier, bit);
    }

    public static int slotToBit(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            case FEET -> 3;
            default -> -1;
        };
    }

    private static void checkUnlockAndBroadcast(ServerLevel overworld, ProgressionSavedData data) {
        int prevStage = data.getStageLevel();
        boolean unlocked = data.recomputeStageUnlock();
        broadcastAll(overworld.getServer(), data);
        if (unlocked) {
            int cur = data.getStageLevel();
            String msgKey = switch (cur) {
                case 1 -> "message.snowyrails.progression.unlock_station2";
                case 2 -> "message.snowyrails.progression.unlock_station3";
                default -> "message.snowyrails.progression.unlock_finale";
            };
            ChatFormatting color = cur >= 3 ? ChatFormatting.LIGHT_PURPLE : (cur == 2 ? ChatFormatting.AQUA : ChatFormatting.GREEN);
            Component banner = Component.literal("★ ").append(Component.translatable(msgKey)).withStyle(color, ChatFormatting.BOLD);
            for (ServerPlayer sp : overworld.getServer().getPlayerList().getPlayers()) {
                sp.sendSystemMessage(banner);
                sp.displayClientMessage(banner, true);
                sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        cur >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 0.9F, cur >= 3 ? 1.0F : 1.15F);
            }
            SnowyRailsMod.LOGGER.info("Team progression advanced: stage {} -> {}", prevStage, cur);
            com.snowyrails.world.RouteManager.syncAllBuiltGates(overworld, cur, true);
        }
    }

    public static void broadcastAll(MinecraftServer server, ProgressionSavedData data) {
        SyncProgressionS2CPacket pkt = SyncProgressionS2CPacket.from(data);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            ModNetwork.sendToPlayer(sp, pkt);
        }
    }
}
