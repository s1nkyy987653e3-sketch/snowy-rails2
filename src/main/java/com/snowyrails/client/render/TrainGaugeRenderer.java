package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.TrainGaugeBlock;
import com.snowyrails.blockentity.TrainGaugeBlockEntity;
import com.snowyrails.client.ClientTrainState;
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
 * Renders the live smoothly rotating vintage brass/crimson needle directly in front
 * of the Cab Speedometer and Coal Gauge dial faces.
 */
public class TrainGaugeRenderer implements BlockEntityRenderer<TrainGaugeBlockEntity> {
    private static final ResourceLocation NEEDLE_TEX =
            new ResourceLocation(SnowyRailsMod.MOD_ID, "textures/block/gauge_needle.png");

    public TrainGaugeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TrainGaugeBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof TrainGaugeBlock gauge)) {
            return;
        }

        Direction facing = state.getValue(TrainGaugeBlock.FACING);
        float yRot = switch (facing) {
            case SOUTH -> 0.0F;
            case EAST -> 90.0F;
            case NORTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 180.0F;
        };

        boolean isSpeed = gauge.getKind() == TrainGaugeBlock.GaugeKind.SPEED;
        float fraction = isSpeed
                ? ClientTrainState.getInterpolatedSpeedFraction(partialTick)
                : ClientTrainState.getInterpolatedCoalFraction(partialTick);

        // Sweep clockwise from bottom-left (+125 deg) through top (0 deg) to bottom-right (-125 deg)
        float needleDeg = 125.0F - fraction * 250.0F;

        // Keep dial needle softly readable inside dim winter cabs
        int light = Math.max(packedLight, LightTexture.pack(10, 10));

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        // Casing front face is at local z = -0.28125; offset slightly outward along +Z to avoid z-fighting
        poseStack.translate(0.0, 0.0, -0.268);

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(NEEDLE_TEX));

        // Rotating tapered needle
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(needleDeg));
        Matrix4f poseMat = poseStack.last().pose();
        Matrix3f normMat = poseStack.last().normal();

        int nr = isSpeed ? 226 : (fraction <= 0.20F ? 235 : 244);
        int ng = isSpeed ? 56 : (fraction <= 0.20F ? 62 : 182);
        int nb = isSpeed ? 48 : (fraction <= 0.20F ? 52 : 66);

        // Tapered pointer triangle/quad from counterweight (-0.055) up to tip (+0.255)
        drawQuad(consumer, poseMat, normMat,
                -0.022F, -0.055F,
                0.022F, -0.055F,
                0.008F, 0.255F,
                -0.008F, 0.255F,
                0.0F, nr, ng, nb, 255, light);
        poseStack.popPose();

        // Central antique brass rivet cap
        Matrix4f capPose = poseStack.last().pose();
        Matrix3f capNorm = poseStack.last().normal();
        drawQuad(consumer, capPose, capNorm,
                -0.042F, -0.042F,
                0.042F, -0.042F,
                0.042F, 0.042F,
                -0.042F, 0.042F,
                0.005F, 214, 168, 78, 255, light);

        poseStack.popPose();
    }

    private static void drawQuad(VertexConsumer vc, Matrix4f pose, Matrix3f norm,
                                 float x0, float y0, float x1, float y1,
                                 float x2, float y2, float x3, float y3,
                                 float z, int r, int g, int b, int a, int light) {
        vc.vertex(pose, x0, y0, z).color(r, g, b, a).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, 1.0F).endVertex();
        vc.vertex(pose, x1, y1, z).color(r, g, b, a).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, 1.0F).endVertex();
        vc.vertex(pose, x2, y2, z).color(r, g, b, a).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, 1.0F).endVertex();
        vc.vertex(pose, x3, y3, z).color(r, g, b, a).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(norm, 0.0F, 0.0F, 1.0F).endVertex();
    }
}
