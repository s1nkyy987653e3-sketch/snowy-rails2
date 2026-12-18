package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.ReviveInputC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientColdEvents {
    private static final double CLIENT_REVIVE_REACH = 3.8;
    private static int lastReviveTargetId = -1;
    private static boolean wasHoldingRevive = false;
    private static int reviveHeartbeatCounter = 0;

    private ClientColdEvents() {
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientColdState.clear();
        ClientTrainState.clear();
        ClientProgressionState.clear();
        ClientJourneyState.clear();
        StartupObjective.setWorkbenchVisited(false);
        lastReviveTargetId = -1;
        wasHoldingRevive = false;
        reviveHeartbeatCounter = 0;
    }

    @SubscribeEvent
    public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel)) return;
        ClientColdState.clear();
        resetReviveInput();
    }

    @SubscribeEvent
    public static void onEntityLeave(net.minecraftforge.event.entity.EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof Player) {
            ClientColdState.forget(event.getEntity().getId());
            if (lastReviveTargetId == event.getEntity().getId()) resetReviveInput();
        }
    }

    private static void resetReviveInput() {
        lastReviveTargetId = -1;
        wasHoldingRevive = false;
        reviveHeartbeatCounter = 0;
    }

    @SubscribeEvent
    public static void onRenderGuiOverlayPre(RenderGuiOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.options.hideGui) {
            return;
        }

        ResourceLocation id = event.getOverlay().id();
        if (id.equals(VanillaGuiOverlay.BOSS_EVENT_PROGRESS.id())) {
            ClientColdState.resetBossBarCount();
            return;
        }

        if (id.equals(VanillaGuiOverlay.HOTBAR.id())
                || id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())
                || id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id())
                || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id())
                || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id())
                || id.equals(VanillaGuiOverlay.AIR_LEVEL.id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBossBarRender(CustomizeGuiOverlayEvent.BossEventProgress event) {
        ClientColdState.incrementBossBarCount();
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!ClientColdState.isKnockedDown(player.getId())) {
            return;
        }
        Input input = event.getInput();
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
        player.setSprinting(false);
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        // Completely lock attack/use/pick-block while knocked down
        if (ClientColdState.isKnockedDown(player.getId())) {
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }

        // Suppress normal RMB use (eating/placing) when reviving a downed teammate
        if (event.isUseItem() && ClientColdState.getHoveredDownedPlayerId() != -1) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        ClientColdState.Snapshot self = ClientColdState.get(player.getId());
        ClientColdState.tickLocalAnimations(self);
        ClientTrainState.tickLocalAnimations();

        boolean selfDowned = self != null && self.knockedDown();

        // Co-op RMB hold rescue detection
        Player target = (!selfDowned && player.isAlive() && !player.isSpectator()
                && !com.snowyrails.cold.PlayerActionState.isIncapacitated(player))
                ? findTargetedDownedTeammate(mc, player)
                : null;
        int targetId = target != null ? target.getId() : -1;
        ClientColdState.setHoveredDownedPlayerId(targetId);

        boolean holdingUse = target != null && mc.screen == null && mc.options.keyUse.isDown();
        ClientColdState.setHoldingRevive(holdingUse);

        if (holdingUse) {
            reviveHeartbeatCounter++;
            if (!wasHoldingRevive || lastReviveTargetId != targetId || reviveHeartbeatCounter >= 3) {
                if (wasHoldingRevive && lastReviveTargetId != -1 && lastReviveTargetId != targetId) {
                    ModNetwork.sendToServer(new ReviveInputC2SPacket(lastReviveTargetId, false));
                }
                ModNetwork.sendToServer(new ReviveInputC2SPacket(targetId, true));
                reviveHeartbeatCounter = 0;
            }
            wasHoldingRevive = true;
            lastReviveTargetId = targetId;
        } else if (wasHoldingRevive) {
            if (lastReviveTargetId != -1) {
                ModNetwork.sendToServer(new ReviveInputC2SPacket(lastReviveTargetId, false));
            }
            wasHoldingRevive = false;
            lastReviveTargetId = -1;
            reviveHeartbeatCounter = 0;
        }
    }

    @Nullable
    private static Player findTargetedDownedTeammate(Minecraft mc, LocalPlayer localPlayer) {
        if (mc.level == null) {
            return null;
        }
        Vec3 eyePos = localPlayer.getEyePosition();
        Vec3 lookVec = localPlayer.getLookAngle().normalize();
        Vec3 reachEnd = eyePos.add(lookVec.scale(CLIENT_REVIVE_REACH));
        double maxDistSqr = CLIENT_REVIVE_REACH * CLIENT_REVIVE_REACH;

        Player best = null;
        double bestDistSqr = Double.MAX_VALUE;

        for (Player other : mc.level.players()) {
            if (other == localPlayer || !other.isAlive() || other.isSpectator()) {
                continue;
            }
            if (!ClientColdState.isKnockedDown(other.getId())) {
                continue;
            }
            double distSqr = localPlayer.distanceToSqr(other);
            if (distSqr > maxDistSqr) {
                continue;
            }

            // Generous hitbox ray check or close facing cone for prone teammates
            AABB expanded = other.getBoundingBox().inflate(0.55, 0.65, 0.55);
            boolean hitRay = expanded.clip(eyePos, reachEnd).isPresent() || expanded.contains(eyePos);
            Vec3 toCenter = expanded.getCenter().subtract(eyePos).normalize();
            boolean inCone = distSqr <= 9.0 && lookVec.dot(toCenter) >= 0.78;

            if ((hitRay || inCone) && distSqr < bestDistSqr) {
                bestDistSqr = distSqr;
                best = other;
            }
        }
        return best;
    }
}
