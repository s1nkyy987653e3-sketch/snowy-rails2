package com.snowyrails.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.TrainCatEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Custom curled-up sleeping black cat model with breathing torso,
 * occasional ear twitches, gentle tail tip sway, and golden collar bell.
 */
public class TrainCatModel extends EntityModel<TrainCatEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SnowyRailsMod.MOD_ID, "train_cat"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart haunch;
    private final ModelPart head;
    private final ModelPart earLeft;
    private final ModelPart earRight;
    private final ModelPart tailBase;
    private final ModelPart tailTip;

    public TrainCatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.haunch = root.getChild("haunch");
        this.head = root.getChild("head");
        this.earLeft = head.getChild("ear_left");
        this.earRight = head.getChild("ear_right");
        this.tailBase = root.getChild("tail_base");
        this.tailTip = tailBase.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        // Curled plush sleeping body resting flat on sofa (y = 24 is floor)
        part.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.5F, -4.5F, -3.5F, 9.0F, 4.5F, 7.0F, CubeDeformation.NONE),
                PartPose.offset(0.5F, 24.0F, 0.8F));

        // Soft rounded back haunch giving a curled crescent silhouette
        part.addOrReplaceChild("haunch",
                CubeListBuilder.create()
                        .texOffs(32, 0)
                        .addBox(-2.5F, -3.5F, -2.5F, 5.0F, 3.5F, 5.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(3.0F, 24.0F, -1.4F, 0.0F, -0.35F, 0.0F));

        // Tucked sleeping head resting near paws
        PartDefinition head = part.addOrReplaceChild("head",
                CubeListBuilder.create()
                        // Main head (5x4x5) -> face is on -Z side
                        .texOffs(0, 12)
                        .addBox(-2.5F, -4.0F, -2.5F, 5.0F, 4.0F, 5.0F, CubeDeformation.NONE)
                        // Small soft muzzle with pink nose
                        .texOffs(20, 12)
                        .addBox(-1.0F, -1.8F, -3.2F, 2.0F, 1.5F, 1.0F, CubeDeformation.NONE)
                        // Cozy crimson collar with gold bell!
                        .texOffs(20, 16)
                        .addBox(-2.2F, -1.0F, 1.8F, 4.4F, 1.0F, 1.0F, CubeDeformation.NONE)
                        .texOffs(20, 19)
                        .addBox(-0.6F, -0.7F, -2.8F, 1.2F, 1.2F, 0.8F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-2.7F, 23.7F, -2.2F, 0.08F, 0.36F, -0.10F));

        head.addOrReplaceChild("ear_left",
                CubeListBuilder.create()
                        .texOffs(0, 22)
                        .addBox(-0.8F, -1.8F, -0.5F, 1.6F, 2.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-1.5F, -3.9F, -0.4F, 0.12F, 0.0F, -0.18F));

        head.addOrReplaceChild("ear_right",
                CubeListBuilder.create()
                        .texOffs(6, 22)
                        .addBox(-0.8F, -1.8F, -0.5F, 1.6F, 2.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(1.5F, -3.9F, -0.4F, 0.12F, 0.0F, 0.18F));

        // Folded cozy front paws tucked below chin
        part.addOrReplaceChild("paw_left",
                CubeListBuilder.create()
                        .texOffs(32, 12)
                        .addBox(-1.0F, -1.2F, -1.5F, 2.0F, 1.2F, 3.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-4.0F, 24.0F, -3.3F, 0.0F, 0.25F, 0.0F));

        part.addOrReplaceChild("paw_right",
                CubeListBuilder.create()
                        .texOffs(42, 12)
                        .addBox(-1.0F, -1.2F, -1.5F, 2.0F, 1.2F, 3.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-1.6F, 24.0F, -3.9F, 0.0F, 0.45F, 0.0F));

        // Sleek black tail wrapping cozily in front of torso
        PartDefinition tailBase = part.addOrReplaceChild("tail_base",
                CubeListBuilder.create()
                        .texOffs(32, 18)
                        .addBox(0.0F, -1.6F, -0.8F, 5.0F, 1.6F, 1.6F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(3.6F, 24.0F, -3.2F, 0.0F, 2.95F, 0.0F));

        tailBase.addOrReplaceChild("tail_tip",
                CubeListBuilder.create()
                        .texOffs(32, 22)
                        .addBox(0.0F, -1.4F, -0.7F, 3.8F, 1.4F, 1.4F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(4.6F, -0.05F, 0.0F, 0.0F, -0.35F, 0.0F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(TrainCatEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        boolean happy = entity.getHappyTicks() > 0;

        // Rhythmic peaceful sleeping breathing (slightly faster happy purr when petted!)
        float breathFreq = happy ? 0.22F : 0.095F;
        float breathAmp = happy ? 0.085F : 0.058F;
        float breath = Mth.sin(ageInTicks * breathFreq);

        this.body.yScale = 1.0F + breath * breathAmp;
        this.body.xScale = 1.0F - breath * (breathAmp * 0.25F);
        this.haunch.yScale = 1.0F + breath * (breathAmp * 0.75F);

        // Gentle head bob synced with breathing; perks up cozily when petted
        this.head.xRot = (happy ? -0.12F : 0.08F) + breath * 0.03F;
        this.head.zRot = (happy ? 0.04F * Mth.sin(ageInTicks * 0.35F) : -0.10F);
        this.head.yRot = 0.36F + (happy ? 0.14F * Mth.sin(ageInTicks * 0.25F) : 0.0F);

        // Subtle periodic ear twitch every ~6 seconds (or joyful flutter when petted)
        float twitchCycle = ageInTicks % 120.0F;
        float leftTwitch = (twitchCycle > 10.0F && twitchCycle < 18.0F)
                ? Mth.sin((twitchCycle - 10.0F) * 0.8F) * 0.32F : 0.0F;
        float rightTwitch = (twitchCycle > 72.0F && twitchCycle < 78.0F)
                ? Mth.sin((twitchCycle - 72.0F) * 1.05F) * 0.28F : 0.0F;
        if (happy) {
            leftTwitch += Mth.sin(ageInTicks * 0.5F) * 0.16F;
            rightTwitch -= Mth.sin(ageInTicks * 0.5F) * 0.16F;
        }
        this.earLeft.zRot = -0.18F - leftTwitch;
        this.earRight.zRot = 0.18F + rightTwitch;

        // Gentle sleepy tail tip sway
        this.tailBase.yRot = 2.95F + Mth.sin(ageInTicks * (happy ? 0.20F : 0.045F)) * (happy ? 0.10F : 0.035F);
        this.tailTip.yRot = -0.35F + Mth.sin(ageInTicks * (happy ? 0.30F : 0.075F) + 1.1F) * (happy ? 0.26F : 0.11F);
        this.tailTip.zRot = happy ? 0.12F * Mth.sin(ageInTicks * 0.28F) : 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
