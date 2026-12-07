package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.model.TrainCatModel;
import com.snowyrails.client.render.TrainCatRenderer;
import com.snowyrails.client.render.TrainGaugeRenderer;
import com.snowyrails.registry.ModBlockEntities;
import com.snowyrails.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModRenderers {
    private ClientModRenderers() {
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(TrainCatModel.LAYER_LOCATION, TrainCatModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.TRAIN_GAUGE.get(), TrainGaugeRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAIN_CAT.get(), TrainCatRenderer::new);
    }
}
