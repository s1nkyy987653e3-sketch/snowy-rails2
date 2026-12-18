package com.snowyrails.client.render;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.SurvivorEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders peaceful human winter survivors inside warm distant houses using 3 civilian coat skins.
 */
public class SurvivorRenderer extends HumanoidMobRenderer<SurvivorEntity, PlayerModel<SurvivorEntity>> {
    private static final ResourceLocation[] TEXTURES = {
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/survivor_0.png"),
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/survivor_1.png"),
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/survivor_2.png")
    };

    private static final ResourceLocation[] DEPOT_TEXTURES = {
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/depot_resident_0.png"),
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/depot_resident_1.png"),
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/entity/depot_resident_2.png")
    };

    private final PlayerModel<SurvivorEntity> human;
    private final PlayerModel<SurvivorEntity> vasya=new VasyaModel();
    private static final ResourceLocation VASYA=new ResourceLocation(SnowyRailsMod.MOD_ID,"textures/entity/vasya.png");

    public SurvivorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        human=this.model;
    }

    @Override
    public void render(SurvivorEntity entity,float yaw,float partial,com.mojang.blaze3d.vertex.PoseStack pose,
                       net.minecraft.client.renderer.MultiBufferSource buffer,int light){
        this.model=entity.isVasya()?vasya:human;
        try {super.render(entity,yaw,partial,pose,buffer,light);} finally {this.model=human;}
    }

    @Override
    public ResourceLocation getTextureLocation(SurvivorEntity entity) {
        if(entity.isVasya())return VASYA;
        ResourceLocation[] skins = entity.getRole() == SurvivorEntity.ROLE_DEPOT_RESIDENT ? DEPOT_TEXTURES : TEXTURES;
        return skins[entity.getVariant() % skins.length];
    }
}
