package com.snowyrails.client.render;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.client.model.TrainCatModel;
import com.snowyrails.entity.TrainCatEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class TrainCatRenderer extends MobRenderer<TrainCatEntity, TrainCatModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/train_cat.png");

    public TrainCatRenderer(EntityRendererProvider.Context context) {
        super(context, new TrainCatModel(context.bakeLayer(TrainCatModel.LAYER_LOCATION)), 0.32F);
    }

    @Override
    public ResourceLocation getTextureLocation(TrainCatEntity entity) {
        return TEXTURE;
    }
}
