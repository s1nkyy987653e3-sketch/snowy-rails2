package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.entity.YetiSnowball;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/** Render the full world-block model, not the reduced GUI item model. */
public final class YetiSnowballRenderer extends EntityRenderer<YetiSnowball> {
    private final BlockRenderDispatcher blocks;
    public YetiSnowballRenderer(EntityRendererProvider.Context context) {
        super(context);blocks=context.getBlockRenderDispatcher();shadowRadius=0.5F;
    }
    @Override public void render(YetiSnowball entity,float yaw,float partialTick,PoseStack pose,
                                 MultiBufferSource buffers,int light) {
        pose.pushPose();
        pose.translate(-0.5,0,-0.5);
        blocks.renderSingleBlock(Blocks.SNOW_BLOCK.defaultBlockState(),pose,buffers,light,OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(entity,yaw,partialTick,pose,buffers,light);
    }
    @Override public ResourceLocation getTextureLocation(YetiSnowball entity){return TextureAtlas.LOCATION_BLOCKS;}
}
