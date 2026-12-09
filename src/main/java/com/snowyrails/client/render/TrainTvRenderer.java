package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.TrainTvBlock;
import com.snowyrails.blockentity.TrainTvBlockEntity;
import com.snowyrails.client.audio.ClientTvManager;
import com.snowyrails.client.tv.TvEffectMath;
import com.snowyrails.client.tv.TvScreenState;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the live picture of the dining-car TV in front of the cabinet model:
 * a slightly convex ("barrel") tube with the channel frame, scanlines, a soft
 * vignette and the two power animations.
 *
 * <p>The model faces north at zero rotation. Model coordinates are in [0, 1];
 * rotate around the block centre, then restore that coordinate space.</p>
 */
public class TrainTvRenderer implements BlockEntityRenderer<TrainTvBlockEntity> {
    private static final ResourceLocation TUBE_TEX =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/block/tv_tube.png");

    /** Glass area in block pixels (inside the recessed niche of the front texture). */
    private static final float GLASS_X0 = 2.56F / 16.0F;
    private static final float GLASS_X1 = 13.25F / 16.0F;
    private static final float GLASS_Y0 = 5.0F / 16.0F;
    private static final float GLASS_Y1 = 12.44F / 16.0F;
    /** Glass plane, just in front of the niche (the cabinet front face is at 4/16). */
    private static final float GLASS_Z = 3.94F / 16.0F;
    /** How far the centre of the tube bulges towards the viewer. */
    private static final float BULGE = 0.014F;

    public TrainTvRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TrainTvBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof TrainTvBlock)) {
            return;
        }
        Direction facing = state.getValue(TrainTvBlock.FACING);
        float yRot = switch (facing) {
            case NORTH -> 0.0F;
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        poseStack.translate(-0.5, -0.5, -0.5);

        boolean lit = state.getValue(TrainTvBlock.LIT);
        long now = System.currentTimeMillis();
        TvScreenState screen = ClientTvManager.getScreen(blockEntity.getBlockPos());

        // The tube is always visible (dark glass when off); only a lit TV gets the picture.
        int light = lit ? Math.max(packedLight, LightTexture.pack(13, 13)) : packedLight;
        VertexConsumer glass = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TUBE_TEX));
        drawConvexTube(poseStack, glass, light, 1.0F, 0.0F);

        if (!lit || screen == null) {
            poseStack.popPose();
            return;
        }

        long ticksOn = screen.ticksSincePowerOn(now);
        float scale = TvEffectMath.powerScale((int) Math.max(0, ticksOn), true);
        float height = TvEffectMath.powerHeightFactor((int) Math.max(0, ticksOn), true);
        float flash = TvEffectMath.powerFlash((int) Math.max(0, ticksOn), true);

        int[] frame = screen.renderFrame(now, (int) (now / 50L));
        screen.texture().update(frame, TvEffectMath.SCREEN_W, TvEffectMath.SCREEN_H);
        if (screen.texture().isBroken()) {
            poseStack.popPose();
            return;
        }

        // The picture: a quad on the glass, squeezed by the power animation.
        poseStack.pushPose();
        poseStack.translate((GLASS_X0 + GLASS_X1) * 0.5F, (GLASS_Y0 + GLASS_Y1) * 0.5F, GLASS_Z - BULGE - 0.004F);
        float halfW = (GLASS_X1 - GLASS_X0) * 0.5F * scale;
        float halfH = (GLASS_Y1 - GLASS_Y0) * 0.5F * Math.max(0.004F, height) * scale;
        VertexConsumer screenBuf = bufferSource.getBuffer(RenderType.entityCutoutNoCull(screen.texture().id()));
        Matrix4f pose = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();
        drawScreenQuad(screenBuf, pose, norm, -halfW, -halfH, halfW, halfH, 0.0F, light, flash);
        poseStack.popPose();

        poseStack.popPose();
    }

    /**
     * The convex glass: a 3x3 grid whose centre is pushed towards the viewer,
     * drawn with the baked tube texture so the switched-off TV still looks like a
     * CRT rather than a black rectangle.
     */
    private static void drawConvexTube(PoseStack poseStack, VertexConsumer vc, int light,
                                       float fadeY, float flash) {
        Matrix4f pose = poseStack.last().pose();
        Matrix3f norm = poseStack.last().normal();
        int cells = 4;
        for (int iy = 0; iy < cells; iy++) {
            for (int ix = 0; ix < cells; ix++) {
                float u0 = ix / (float) cells, u1 = (ix + 1) / (float) cells;
                float v0 = iy / (float) cells, v1 = (iy + 1) / (float) cells;
                float x0 = lerp(GLASS_X0, GLASS_X1, u0);
                float x1 = lerp(GLASS_X0, GLASS_X1, u1);
                // v grows downwards in texture space, Y grows upwards in the world
                float y0 = lerp(GLASS_Y1, GLASS_Y0, v0);
                float y1 = lerp(GLASS_Y1, GLASS_Y0, v1);
                float z00 = GLASS_Z - bulge(u0, v0) * fadeY;
                float z10 = GLASS_Z - bulge(u1, v0) * fadeY;
                float z11 = GLASS_Z - bulge(u1, v1) * fadeY;
                float z01 = GLASS_Z - bulge(u0, v1) * fadeY;
                int a = 255;
                int r = 255, g = 255, b = 255;
                if (flash > 0.0F) {
                    // A warm white flash while the tube opens or collapses.
                    int add = (int) (flash * 120);
                    r = Math.min(255, 235 + add / 3);
                    g = Math.min(255, 235 + add / 3);
                    b = Math.min(255, 225 + add / 3);
                }
                vc.vertex(pose, x0, y0, z00).color(r, g, b, a).uv(u0, v0)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
                vc.vertex(pose, x1, y0, z10).color(r, g, b, a).uv(u1, v0)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
                vc.vertex(pose, x1, y1, z11).color(r, g, b, a).uv(u1, v1)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
                vc.vertex(pose, x0, y1, z01).color(r, g, b, a).uv(u0, v1)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
            }
        }
    }

    /** The picture quad; {@code flash} brightens it during the power animations. */
    private static void drawScreenQuad(VertexConsumer vc, Matrix4f pose, Matrix3f norm,
                                       float x0, float y0, float x1, float y1, float z,
                                       int light, float flash) {
        int add = (int) (flash * 200);
        int r = Math.min(255, 235 + add);
        int g = Math.min(255, 235 + add);
        int b = Math.min(255, 225 + add);
        // Looking at the north face, increasing model X goes LEFT on screen.
        // Therefore normal readable media needs U=1 at x0, U=0 at x1.
        boolean mirror = com.snowyrails.client.tv.TvDisplaySettings.mirrored();
        float uLeft = mirror ? 0.0F : 1.0F;
        float uRight = 1.0F - uLeft;
        vc.vertex(pose, x0, y0, z).color(r, g, b, 255).uv(uLeft, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x1, y0, z).color(r, g, b, 255).uv(uRight, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x1, y1, z).color(r, g, b, 255).uv(uRight, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
        vc.vertex(pose, x0, y1, z).color(r, g, b, 255).uv(uLeft, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, -1.0F).endVertex();
    }

    /** Barrel bulge: cos-shaped, zero on all four edges of the glass. */
    private static float bulge(float u, float v) {
        float du = (float) Math.sin(Math.PI * u);
        float dv = (float) Math.sin(Math.PI * v);
        return BULGE * du * dv;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** Called by the block state changes: expose the glass texture for resource tests. */
    public static ResourceLocation glassTexture() {
        return TUBE_TEX;
    }
}
