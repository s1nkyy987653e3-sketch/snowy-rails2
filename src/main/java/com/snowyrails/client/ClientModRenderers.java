package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.BrakeLeverBlock;
import com.snowyrails.block.FlickeringLampBlock;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainRadioBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.blockentity.TimedCampfireBlockEntity;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.client.audio.ClientRadioManager;
import com.snowyrails.client.audio.ClientTvManager;
import com.snowyrails.client.render.BanditRenderer;
import com.snowyrails.client.render.SurvivorRenderer;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.client.hud.HudTheme;
import com.snowyrails.client.model.TrainCatModel;
import com.snowyrails.client.model.YetiModel;
import com.snowyrails.client.render.YetiRenderer;
import com.snowyrails.client.render.TrainCatRenderer;
import com.snowyrails.client.render.TrainGaugeRenderer;
import com.snowyrails.client.render.TrainTvRenderer;
import com.snowyrails.client.screen.TrainWorkbenchScreen;
import com.snowyrails.registry.ModBlockEntities;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModRenderers {
    private ClientModRenderers() {
    }

    @SubscribeEvent
    public static void onSnowParticles(net.minecraftforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE,sprites ->
                (type,level,x,y,z,dx,dy,dz)->new RoofAwareSnowParticle(level,x,y,z,dx,dy,dz,sprites));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.TRAIN_WORKBENCH.get(), TrainWorkbenchScreen::new);
            ClientRadioManager.ensureFolderExists();
            ClientTvManager.ensureFolderExists();
        });
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(TrainCatModel.LAYER_LOCATION, TrainCatModel::createBodyLayer);
        event.registerLayerDefinition(YetiModel.LAYER_LOCATION, YetiModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.TRAIN_GAUGE.get(), TrainGaugeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TRAIN_TV.get(), TrainTvRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAIN_CAT.get(), TrainCatRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAIN_SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.BANDIT.get(), BanditRenderer::new);
        event.registerEntityRenderer(ModEntities.SURVIVOR.get(), SurvivorRenderer::new);
        event.registerEntityRenderer(ModEntities.YETI.get(), YetiRenderer::new);
        event.registerEntityRenderer(ModEntities.YETI_SNOWBALL.get(), com.snowyrails.client.render.YetiSnowballRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.CROSSHAIR.id(), "train_interact_hint", (gui, graphics, partialTick, width, height) ->
                renderCrosshairHint(graphics, width, height));
    }

    private static void renderCrosshairHint(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.level == null || mc.screen != null || mc.player.isSpectator()) {
            return;
        }
        if (ClientColdState.isKnockedDown(mc.player.getId())) {
            return;
        }
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        Block block = mc.level.getBlockState(blockHit.getBlockPos()).getBlock();
        Component text = null;
        int accentColor = 0xFFE8C068;

        var pos = blockHit.getBlockPos();
        if (mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                && ClientJourneyState.mansionAt(pos.getX(), pos.getY(), pos.getZ())
                && com.snowyrails.world.MansionLighting.controlled(mc.level.getBlockState(pos))) {
            text = Component.translatable("hud.snowyrails.hint.mansion_light",
                    Component.keybind("key.sneak"), Component.keybind("key.use"));
            accentColor = 0xFFF6E2A2;
        } else if (block == ModBlocks.TRAIN_WORKBENCH.get()) {
            text = Component.translatable("hud.snowyrails.hint.engineer_workbench",Component.keybind("key.use"));
        } else if (block instanceof ThrottleLeverBlock) {
            Component label = ThrottleLeverBlock.throttleLabel(ClientTrainState.getThrottleLevel());
            text = Component.translatable("hud.snowyrails.hint.throttle_scroll", label);
            accentColor = 0xFFF2C974;
        } else if (block instanceof BrakeLeverBlock) {
            boolean engaged = ClientTrainState.isBrakeEngaged();
            Component state = Component.translatable(engaged ? "train.snowyrails.brake.on" : "train.snowyrails.brake.off");
            text = Component.translatable("hud.snowyrails.hint.brake_scroll", state);
            accentColor = engaged ? 0xFFF08478 : 0xFF8BE28E;
        } else if ((block instanceof TrainChairBlock || block instanceof TrainSofaBlock) && !mc.player.isPassenger()) {
            text = Component.translatable("hud.snowyrails.hint.sit");
            accentColor = 0xFFF5E6C8;
        } else if (block == ModBlocks.TRAIN_SAMOVAR.get()) {
            text = Component.translatable("hud.snowyrails.hint.samovar");
            accentColor = 0xFFF2C974;
        } else if (block instanceof TrainRadioBlock) {
            if (ClientRadioManager.isPlayingAt(blockHit.getBlockPos())) {
                Component station = ClientRadioManager.getStationLabelAt(blockHit.getBlockPos());
                text = Component.translatable(
                        "hud.snowyrails.hint.radio_playing",
                        station != null ? station : Component.empty(),
                        ClientRadioManager.getVolumePercent()
                );
                accentColor = 0xFFF6D47A;
            } else {
                text = Component.translatable("hud.snowyrails.hint.radio");
                accentColor = 0xFFF2C974;
            }
        } else if (block instanceof com.snowyrails.block.TrainTvBlock) {
            if (ClientTvManager.isPlayingAt(blockHit.getBlockPos())) {
                Component channel = ClientTvManager.getChannelLabelAt(blockHit.getBlockPos());
                text = Component.translatable(
                        "hud.snowyrails.hint.tv_playing",
                        channel != null ? channel : Component.translatable("hud.snowyrails.hint.tv_snow"),
                        ClientTvManager.getVolumePercent()
                );
                accentColor = 0xFFB8E8D0;
            } else {
                text = Component.translatable("hud.snowyrails.hint.tv");
                accentColor = 0xFFF2C974;
            }
        } else if (block == ModBlocks.SIGN_STOP_KRAN.get()) {
            text = Component.translatable("hud.snowyrails.hint.stop_kran");
            accentColor = 0xFFF08478;
        } else if (block instanceof FlickeringLampBlock) {
            text = Component.translatable("hud.snowyrails.hint.lamp");
            accentColor = 0xFFF6E2A2;
        } else if (block instanceof TimedCampfireBlock) {
            var campfireState = mc.level.getBlockState(blockHit.getBlockPos());
            int stage = campfireState.getValue(TimedCampfireBlock.BURN_STAGE);
            int secs = 0;
            if (mc.level.getBlockEntity(blockHit.getBlockPos()) instanceof TimedCampfireBlockEntity cbe) {
                secs = cbe.getRemainingSeconds();
            }
            if (campfireState.getValue(TimedCampfireBlock.EXHAUSTED)) {
                text = Component.translatable("hud.snowyrails.hint.campfire_exhausted");
                accentColor = 0xFFAAA59E;
            } else if (stage == 0) {
                text = Component.translatable("hud.snowyrails.hint.campfire_light");
                accentColor = 0xFFFFBA66;
            } else if (stage == 3) {
                text = Component.translatable("hud.snowyrails.hint.campfire_burning", Math.max(1, secs));
                accentColor = 0xFFFFD884;
            } else {
                text = Component.translatable("hud.snowyrails.hint.campfire_fading", Math.max(1, secs));
                accentColor = 0xFFF29A52;
            }
        } else if (block instanceof TrainStorageBlock
                && mc.level.getBlockEntity(blockHit.getBlockPos()) instanceof TrainStorageBlockEntity storage
                && storage.isSurvivorLocked()) {
            text = Component.translatable("hud.snowyrails.hint.storage_locked");
            accentColor = 0xFFE6A85C;
        } else if (mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                && block instanceof TrainStorageBlock
                && mc.level.getBlockEntity(pos) instanceof TrainStorageBlockEntity) {
            int station = ClientJourneyState.stationAt(pos.getX(), pos.getY(), pos.getZ());
            if (station != 0 && ClientProgressionState.getStage().isStationUnlocked(station)) {
                int slots = ClientJourneyState.reserveSlots(station);
                text = slots == 0 ? Component.translatable("hud.snowyrails.hint.reserve_claimed", station)
                        : Component.translatable("hud.snowyrails.hint.reserve", station,
                                Component.keybind("key.sneak"), Component.keybind("key.use"), slots);
            }
        }

        if (text == null) {
            return;
        }

        Font font = mc.font;
        // Wrap long localized or rebound-key hints instead of shrinking text off-screen.
        var lines = font.split(text, Math.max(40, Math.min(360, width - 28)));
        int tw = 0;
        for (var line : lines) tw = Math.max(tw, font.width(line));
        int pw = tw + 12;
        int ph = lines.size() * 10 + 8;
        int px = (width - pw) / 2;
        int py = Math.max(4, Math.min(height / 2 + 14, height - ph - 8));

        HudTheme.drawThemedPanel(g, px, py, pw, ph, 0.0F, false, 0.88F);
        for (int i = 0; i < lines.size(); i++)
            g.drawString(font, lines.get(i), px + 6, py + 4 + i * 10, accentColor, true);
    }
}
