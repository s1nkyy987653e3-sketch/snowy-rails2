package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.ColdConstants;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.ReviveInputC2SPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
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
    private static boolean hadActiveActionBar = false;

    private ClientColdEvents() {
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientColdState.clear();
        lastReviveTargetId = -1;
        wasHoldingRevive = false;
        reviveHeartbeatCounter = 0;
        hadActiveActionBar = false;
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
        boolean selfDowned = self != null && self.knockedDown();

        if (selfDowned) {
            float progressToDeath = 1.0F - self.knockdownFractionRemaining();
            float targetDarkness = 0.68F + 0.24F * progressToDeath;
            ClientColdState.stepKnockdownDarkenAlpha(true, targetDarkness);
        } else {
            ClientColdState.stepKnockdownDarkenAlpha(false, 0.0F);
        }

        // Co-op RMB hold rescue detection
        Player target = (!selfDowned && player.isAlive() && !player.isSpectator())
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

        // Temporary Stage 2 action-bar readout (to be replaced by the custom HUD in Stage 3)
        updateTemporaryActionBar(player, self, selfDowned, target, holdingUse);
    }

    private static void updateTemporaryActionBar(
            LocalPlayer player,
            @Nullable ClientColdState.Snapshot self,
            boolean selfDowned,
            @Nullable Player hoveredDowned,
            boolean holdingRevive
    ) {
        if (selfDowned) {
            if (hadActiveActionBar) {
                player.displayClientMessage(Component.empty(), true);
                hadActiveActionBar = false;
            }
            return;
        }

        if (hoveredDowned != null) {
            ClientColdState.Snapshot targetSnap = ClientColdState.get(hoveredDowned.getId());
            if (targetSnap != null && targetSnap.knockedDown()) {
                if (player.tickCount % 2 == 0) {
                    String secsLeft = String.format("%.1f", targetSnap.knockdownTicksLeft() / (double) ColdConstants.TICKS_PER_SECOND);
                    if (holdingRevive || targetSnap.reviveProgressTicks() > 0) {
                        int pct = Math.round(targetSnap.reviveFraction() * 100.0F);
                        player.displayClientMessage(
                                Component.translatable("status.snowyrails.reviving_player", hoveredDowned.getDisplayName(), pct, secsLeft)
                                        .withStyle(ChatFormatting.GREEN),
                                true
                        );
                    } else {
                        player.displayClientMessage(
                                Component.translatable("status.snowyrails.revive_prompt", hoveredDowned.getDisplayName(), secsLeft)
                                        .withStyle(ChatFormatting.GOLD),
                                true
                        );
                    }
                    hadActiveActionBar = true;
                }
                return;
            }
        }

        if (self == null || !self.activeInCold()) {
            if (hadActiveActionBar) {
                player.displayClientMessage(Component.empty(), true);
                hadActiveActionBar = false;
            }
            return;
        }

        if (player.tickCount % 5 != 0) {
            return;
        }

        String current = ColdConstants.formatTicksAsTimer(self.coldTimerTicks());
        String max = ColdConstants.formatDuration(self.maxColdTicks() / ColdConstants.TICKS_PER_SECOND);

        if (self.isCozy()) {
            Component reason = Component.translatable(self.cozyReason().getTranslationKey());
            player.displayClientMessage(
                    Component.translatable("status.snowyrails.cozy", reason, current, max)
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
        } else {
            int remainingSecs = (int) Math.ceil(self.coldTimerTicks() / (double) ColdConstants.TICKS_PER_SECOND);
            ChatFormatting color = remainingSecs <= 5
                    ? ChatFormatting.RED
                    : (remainingSecs <= 10 ? ChatFormatting.YELLOW : ChatFormatting.AQUA);
            player.displayClientMessage(
                    Component.translatable("status.snowyrails.freezing", current, max)
                            .withStyle(color),
                    true
            );
        }
        hadActiveActionBar = true;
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
