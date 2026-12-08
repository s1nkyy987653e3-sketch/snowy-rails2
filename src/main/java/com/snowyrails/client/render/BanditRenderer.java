package com.snowyrails.client.render;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.BanditEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders masked post-Soviet winter bandits with 2 gritty parka/balaclava skins and held weapons.
 */
public class BanditRenderer extends HumanoidMobRenderer<BanditEntity, PlayerModel<BanditEntity>> {
    private static final ResourceLocation[] TEXTURES = {
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/bandit_0.png"),
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/bandit_1.png")
    };

    public BanditRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(BanditEntity entity) {
        return TEXTURES[entity.getVariant() & 1];
    }
}
