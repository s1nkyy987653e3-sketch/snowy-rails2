package com.snowyrails.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.YetiBossEntity;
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
 * The scoliotic yeti: a hunched, asymmetric creature with one shoulder higher than the other,
 * a twisted spine, a forward-craned head and long knuckle-dragging arms.
 *
 * <p>The model is authored in the same units as vanilla mobs (16 pixels = 1 block), keeping the
 * visible height at about four blocks. Animation states come from the entity's synchronized
 * animation id, so every client sees the same scream, charge, throw, leap and slam.</p>
 */
public class YetiModel extends EntityModel<YetiBossEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SnowyRailsMod.MOD_ID, "yeti"), "main");

    private final ModelPart root;
    private final ModelPart hips;
    private final ModelPart spineLower;
    private final ModelPart spineUpper;
    private final ModelPart chest;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart browLeft;
    private final ModelPart browRight;
    private final ModelPart armLeft;
    private final ModelPart forearmLeft;
    private final ModelPart pawLeft;
    private final ModelPart armRight;
    private final ModelPart forearmRight;
    private final ModelPart pawRight;
    private final ModelPart legLeft;
    private final ModelPart shinLeft;
    private final ModelPart footLeft;
    private final ModelPart legRight;
    private final ModelPart shinRight;
    private final ModelPart footRight;
    private final ModelPart furMantle;
    private final ModelPart furMantleBack;
    private final java.util.List<ModelPart> looseFur=new java.util.ArrayList<>();
    private final java.util.Map<YetiBossEntity,FurSpring> furMotion=new java.util.WeakHashMap<>();
    private static final class FurSpring {
        float time=-1,angle,velocity;double previousSpeed;
    }

    public YetiModel(ModelPart root) {
        this.root = root;
        this.hips = root.getChild("hips");
        this.spineLower = hips.getChild("spine_lower");
        this.spineUpper = spineLower.getChild("spine_upper");
        this.chest = spineUpper.getChild("chest_upper");
        this.furMantle = chest.getChild("fur_mantle");
        this.furMantleBack = chest.getChild("fur_mantle_back");
        for(int i=0;i<18;i++)looseFur.add(chest.getChild("loose_fur_"+i));
        this.head = chest.getChild("neck").getChild("head");
        this.jaw = head.getChild("jaw");
        this.browLeft = head.getChild("brow_left");
        this.browRight = head.getChild("brow_right");
        this.armLeft = chest.getChild("arm_left");
        this.forearmLeft = armLeft.getChild("forearm_left");
        this.pawLeft = forearmLeft.getChild("paw_left");
        this.armRight = chest.getChild("arm_right");
        this.forearmRight = armRight.getChild("forearm_right");
        this.pawRight = forearmRight.getChild("paw_right");
        this.legLeft = hips.getChild("leg_left");
        this.shinLeft = legLeft.getChild("shin_left");
        this.footLeft = shinLeft.getChild("foot_left");
        this.legRight = hips.getChild("leg_right");
        this.shinRight = legRight.getChild("shin_right");
        this.footRight = shinRight.getChild("foot_right");
    }

    /**
     * Atlas rectangle of every box of the rig, keyed by its explicit size (width, height, depth).
     *
     * <p>Mirrored limbs share one rectangle: the two sides of a pair differ by a hair of bone
     * offset, never by size, so the same fur patch serves both and the skin needs no duplicated
     * fur. The table is the single source of truth for the artwork: they are regenerated from it
     * by {@code tools/generate_yeti_assets.py} and cross-checked by {@code tests/test-yeti-assets.py},
     * which fails if any two differently shaped boxes ever end up sharing pixels.</p>
     */
    private static final int[][] ATLAS = {
            {22, 7, 18, 0, 0},      // shaggy shoulder mantle
            {18, 12, 13, 80, 0},    // barrel chest
            {14, 9, 11, 0, 25},     // pelvis and upper spine
            {13, 10, 10, 0, 45},    // lower spine
            {12, 8, 12, 90, 25},    // skull
            {10, 14, 10, 50, 25},   // forearms
            {10, 7, 10, 0, 82},     // shoulders
            {11, 5, 11, 44, 68},    // ice cuffs
            {10, 5, 12, 0, 65},     // paws
            {8, 17, 8, 90, 63},     // upper arms
            {9, 8, 9, 122, 63},     // thighs
            {8, 8, 9, 126, 80},     // shins
            {10, 4, 14, 90, 45},    // feet
            {16, 9, 6, 82, 88},     // back mantle
            {9, 4, 12, 40, 84},     // mantle tuft
            {8, 5, 14, 46, 49},     // right chest shelf
            {11, 5, 2, 0, 114},     // belly plate
            {9, 6, 9, 0, 99},       // neck
            {9, 3, 8, 126, 97},     // jaw
            {7, 2, 6, 122, 108},    // lower jaw
            {13, 3, 5, 36, 100},    // brow ridge
            {8, 5, 4, 36, 108},     // snout
            {5, 3, 1, 142, 11},     // nostrils
            {5, 3, 8, 72, 103},     // left hip crest
            {5, 3, 7, 98, 103},     // right hip crest
            {3, 6, 8, 138, 40},     // left cheek tuft
            {3, 7, 8, 138, 25},     // right cheek tuft
            {5, 2, 3, 142, 0},      // brows
            {2, 2, 4, 142, 5},      // claws
    };

    private static int[] atlas(int width, int height, int depth) {
        for (int[] entry : ATLAS) {
            if (entry[0] == width && entry[1] == height && entry[2] == depth) {
                return new int[]{entry[3], entry[4]};
            }
        }
        throw new IllegalStateException("no atlas rectangle for " + width + "x" + height + "x" + depth);
    }

    /**
     * Appends one box whose texture patch is looked up by its size, so the artwork and the rig can
     * never disagree about where a face lives on the skin.
     */
    private static void box(CubeListBuilder builder, int width, int height, int depth,
                            float x, float y, float z) {
        int[] uv = atlas(width, height, depth);
        builder.texOffs(uv[0], uv[1]).addBox(x, y, z, width, height, depth, CubeDeformation.NONE);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        CubeListBuilder b;

        // ---------------------------------------------------------------- pelvis (y = 24 is ground)
        b = CubeListBuilder.create();
        box(b, 14, 9, 11, -7.0F, -2.0F, -5.5F);
        // Uneven hip crests: the scoliosis starts in the pelvis.
        box(b, 5, 3, 8, -8.5F, -3.0F, -6.0F);
        box(b, 5, 3, 7, 3.0F, -1.5F, -6.0F);
        PartDefinition hips = part.addOrReplaceChild("hips", b,
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.10F, 0.0F, 0.04F));

        // ---------------------------------------------------------------- twisted spine
        b = CubeListBuilder.create();
        box(b, 13, 10, 10, -6.5F, -10.0F, -5.0F);
        PartDefinition spineLower = hips.addOrReplaceChild("spine_lower", b,
                PartPose.offsetAndRotation(0.4F, -1.0F, 1.0F, 0.16F, 0.0F, 0.06F));

        b = CubeListBuilder.create();
        box(b, 14, 9, 11, -7.0F, -9.0F, -5.5F);
        PartDefinition spineUpper = spineLower.addOrReplaceChild("spine_upper", b,
                PartPose.offsetAndRotation(-0.8F, -9.0F, 0.8F, 0.14F, 0.0F, -0.10F));

        b = CubeListBuilder.create();
        // Barrel chest, wider on the right (the higher shoulder side).
        box(b, 18, 12, 13, -9.0F, -12.0F, -6.5F);
        box(b, 8, 5, 14, -9.5F, -12.0F, -7.0F);
        // Exposed ribs / ice-crusted belly plates.
        box(b, 11, 5, 2, -5.5F, -5.0F, -7.2F);
        PartDefinition chest = spineUpper.addOrReplaceChild("chest_upper", b,
                PartPose.offsetAndRotation(0.6F, -8.5F, -0.6F, 0.06F, 0.0F, 0.16F));

        // Shaggy mantle of matted fur over the shoulders, deliberately lopsided.
        b = CubeListBuilder.create();
        box(b, 22, 7, 18, -11.0F, -4.0F, -9.0F);
        box(b, 9, 4, 12, -9.0F, -6.0F, -5.0F);
        chest.addOrReplaceChild("fur_mantle", b,
                PartPose.offsetAndRotation(1.0F, -10.5F, 0.0F, -0.12F, 0.0F, 0.14F));

        b = CubeListBuilder.create();
        box(b, 16, 9, 6, -8.0F, -3.0F, 0.0F);
        chest.addOrReplaceChild("fur_mantle_back", b,
                PartPose.offsetAndRotation(0.0F, -9.0F, 5.0F, 0.20F, 0.0F, 0.0F));

        // ---------------------------------------------------------------- neck + head
        b = CubeListBuilder.create();
        box(b, 9, 6, 9, -4.5F, -5.0F, -4.5F);
        PartDefinition neck = chest.addOrReplaceChild("neck", b,
                PartPose.offsetAndRotation(0.5F, -11.0F, -3.4F, 0.42F, 0.0F, -0.12F));

        b = CubeListBuilder.create();
        // Long, narrow, forward-craned skull.
        box(b, 12, 8, 12, -6.0F, -7.0F, -8.0F);
        // Heavy brow ridge, lower on the left.
        box(b, 13, 3, 5, -6.5F, -8.0F, -9.0F);
        // Frostbitten snout and nostrils.
        box(b, 8, 5, 4, -4.0F, -4.0F, -12.0F);
        box(b, 5, 3, 1, -2.5F, -3.4F, -12.6F);
        // Cheek fur tufts.
        box(b, 3, 6, 8, -8.5F, -4.0F, -7.0F);
        box(b, 3, 7, 8, 5.5F, -5.5F, -7.0F);
        PartDefinition head = neck.addOrReplaceChild("head", b,
                PartPose.offsetAndRotation(0.0F, -13.0F, -2.0F, 0.30F, 0.0F, 0.08F));

        b = CubeListBuilder.create();
        box(b, 9, 3, 8, -4.5F, 0.0F, -4.5F);
        box(b, 7, 2, 6, -3.5F, 2.6F, -4.0F);
        head.addOrReplaceChild("jaw", b,
                PartPose.offsetAndRotation(0.0F, 0.6F, -3.6F, 0.12F, 0.0F, 0.0F));

        b = CubeListBuilder.create();
        box(b, 5, 2, 3, -3.0F, -1.0F, -1.0F);
        head.addOrReplaceChild("brow_left", b,
                PartPose.offsetAndRotation(-3.5F, -6.4F, -9.4F, 0.0F, 0.0F, 0.42F));

        b = CubeListBuilder.create();
        box(b, 5, 2, 3, -2.0F, -1.0F, -1.0F);
        head.addOrReplaceChild("brow_right", b,
                PartPose.offsetAndRotation(3.5F, -6.8F, -9.4F, 0.0F, 0.0F, -0.30F));

        // ---------------------------------------------------------------- long arms
        b = CubeListBuilder.create();
        box(b, 8, 17, 8, -4.0F, -2.0F, -4.0F);
        box(b, 10, 7, 10, -5.0F, 0.0F, -5.0F);
        PartDefinition armLeft = chest.addOrReplaceChild("arm_left", b,
                PartPose.offsetAndRotation(-9.0F, -9.0F, 0.0F, 0.22F, 0.0F, 0.30F));

        b = CubeListBuilder.create();
        box(b, 10, 14, 10, -5.0F, 0.0F, -5.0F);
        box(b, 11, 5, 11, -5.5F, 9.0F, -5.5F);
        PartDefinition forearmLeft = armLeft.addOrReplaceChild("forearm_left", b,
                PartPose.offsetAndRotation(0.5F, 15.0F, 0.0F, -0.40F, 0.0F, -0.10F));

        b = CubeListBuilder.create();
        box(b, 10, 5, 12, -5.0F, 0.0F, -6.0F);
        box(b, 2, 2, 4, -4.0F, 4.5F, -7.0F);
        box(b, 2, 2, 4, 1.5F, 4.5F, -7.0F);
        forearmLeft.addOrReplaceChild("paw_left", b,
                PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.30F, 0.0F, 0.0F));

        b = CubeListBuilder.create();
        box(b, 8, 17, 8, -4.0F, -2.0F, -4.0F);
        box(b, 10, 7, 10, -5.0F, 0.0F, -5.0F);
        PartDefinition armRight = chest.addOrReplaceChild("arm_right", b,
                PartPose.offsetAndRotation(9.0F, -10.5F, 0.0F, 0.30F, 0.0F, -0.26F));

        b = CubeListBuilder.create();
        box(b, 10, 14, 10, -5.0F, 0.0F, -5.0F);
        box(b, 11, 5, 11, -5.5F, 9.0F, -5.5F);
        PartDefinition forearmRight = armRight.addOrReplaceChild("forearm_right", b,
                PartPose.offsetAndRotation(-0.5F, 14.0F, 0.0F, -0.30F, 0.0F, 0.06F));

        b = CubeListBuilder.create();
        box(b, 10, 5, 12, -5.0F, 0.0F, -6.0F);
        box(b, 2, 2, 4, -3.5F, 4.5F, -7.0F);
        box(b, 2, 2, 4, 1.0F, 4.5F, -7.0F);
        forearmRight.addOrReplaceChild("paw_right", b,
                PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.36F, 0.0F, 0.0F));

        // ---------------------------------------------------------------- bowed short legs
        b = CubeListBuilder.create();
        box(b, 9, 8, 9, -4.5F, -1.0F, -4.5F);
        PartDefinition legLeft = hips.addOrReplaceChild("leg_left", b,
                PartPose.offsetAndRotation(-5.0F, 6.0F, 0.0F, -0.26F, 0.0F, 0.10F));

        b = CubeListBuilder.create();
        box(b, 8, 8, 9, -4.0F, 0.0F, -4.5F);
        PartDefinition shinLeft = legLeft.addOrReplaceChild("shin_left", b,
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, 0.40F, 0.0F, -0.06F));

        b = CubeListBuilder.create();
        box(b, 10, 4, 14, -5.0F, 0.0F, -9.0F);
        shinLeft.addOrReplaceChild("foot_left", b,
                PartPose.offsetAndRotation(0.0F, 7.5F, 1.0F, 0.0F, 0.0F, 0.0F));

        b = CubeListBuilder.create();
        box(b, 9, 8, 9, -4.5F, -1.0F, -4.5F);
        PartDefinition legRight = hips.addOrReplaceChild("leg_right", b,
                PartPose.offsetAndRotation(5.0F, 6.0F, 0.5F, -0.20F, 0.0F, -0.14F));

        b = CubeListBuilder.create();
        box(b, 8, 8, 9, -4.0F, 0.0F, -4.5F);
        PartDefinition shinRight = legRight.addOrReplaceChild("shin_right", b,
                PartPose.offsetAndRotation(0.0F, 5.5F, 0.0F, 0.34F, 0.0F, 0.08F));

        b = CubeListBuilder.create();
        box(b, 10, 4, 14, -5.0F, 0.0F, -9.0F);
        shinRight.addOrReplaceChild("foot_right", b,
                PartPose.offsetAndRotation(0.0F, 8.5F, 1.0F, 0.0F, 0.0F, 0.0F));

        // Reuse the mantle-tuft atlas patch for slender hanging volumetric locks.
        for(int i=0;i<18;i++) {
            CubeListBuilder tuft=CubeListBuilder.create();
            box(tuft,9,4,12,-4.5F,0,-6);
            float angle=i*(float)(Math.PI*2/18);
            chest.addOrReplaceChild("loose_fur_"+i,tuft,
                    PartPose.offsetAndRotation(Mth.cos(angle)*9,-8+(i%3)*3,Mth.sin(angle)*6,0,-angle,0));
        }
        return LayerDefinition.create(mesh, 160, 208);
    }

    @Override
    public void setupAnim(YetiBossEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        FurSpring spring=furMotion.computeIfAbsent(entity,e->new FurSpring());
        float dt=spring.time<0?0:Mth.clamp(ageInTicks-spring.time,0,2);
        double speed=entity.getDeltaMovement().horizontalDistance();
        float impulse=(float)((speed-spring.previousSpeed)*2.5);
        if(dt>0) {
            float desired=Mth.clamp((float)speed*0.7F+impulse,-0.3F,0.6F);
            // Damped spring integrated in small steps; independent state per rendered entity.
            for(float left=dt;left>0;left-=0.25F) {
                float h=Math.min(left,0.25F);
                spring.velocity+=(desired-spring.angle)*0.12F*h;
                spring.velocity*=Math.pow(0.74,h);
                spring.angle=Mth.clamp(spring.angle+spring.velocity*h,-0.55F,0.75F);
            }
            spring.previousSpeed=speed;
        }
        spring.time=ageInTicks;
        for(int i=0;i<looseFur.size();i++) {
            ModelPart lock=looseFur.get(i);
            lock.xScale=0.28F+(i%3)*0.035F;lock.yScale=1.8F+(i%4)*0.28F;lock.zScale=0.18F;
            lock.xRot+=spring.angle+Mth.sin(ageInTicks*0.11F+i*0.8F)*0.045F;
            lock.zRot+=Mth.sin(ageInTicks*0.075F+i)*0.05F;
        }
        float t = ageInTicks;
        int anim = entity.getAnimation();
        float animTicks = entity.getAnimationTicks();
        boolean enraged = entity.isEnraged();

        // Constant scoliotic lean and a jittery, angry breathing rhythm.
        float breath = Mth.sin(t * (enraged ? 0.16F : 0.10F));
        spineUpper.xRot += breath * 0.02F;
        chest.xRot += breath * 0.015F;
        furMantle.zRot += Mth.sin(t * 0.06F) * 0.015F;
        furMantleBack.xRot += breath * 0.02F;

        // Idle: slow smoulder with an occasional huff and a twitch of the bad shoulder.
        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        float step = Mth.sin(limbSwing * 0.55F);
        float step2 = Mth.sin(limbSwing * 0.55F + (float) Math.PI);

        armLeft.xRot += step * 0.30F * walk + 0.04F;
        armRight.xRot += step2 * 0.26F * walk + 0.02F;
        forearmLeft.xRot += Math.abs(step) * 0.22F * walk;
        forearmRight.xRot += Math.abs(step2) * 0.18F * walk;
        legLeft.xRot += step2 * 0.42F * walk;
        legRight.xRot += step * 0.38F * walk;
        shinLeft.xRot += Math.max(0.0F, -step2) * 0.35F * walk;
        shinRight.xRot += Math.max(0.0F, -step) * 0.30F * walk;
        hips.y += Math.abs(step) * 0.55F * walk;
        spineLower.yRot += (step * 0.05F + step2 * 0.03F) * walk;

        // Head tracks the nearest player, always looking down at them from the hunched posture.
        head.yRot += netHeadYaw * ((float) Math.PI / 180.0F) * 0.7F;
        head.xRot += headPitch * ((float) Math.PI / 180.0F) * 0.45F;

        switch (anim) {
            case YetiBossEntity.ANIM_ROAR -> {
                // Scream: rears up, mouth wide, arms flung back, head thrown up then shakes.
                float phase = 1.0F - Mth.clamp(animTicks / 60.0F, 0.0F, 1.0F);
                float wail = Mth.sin(phase * (float) Math.PI);
                spineLower.xRot -= wail * 0.30F;
                spineUpper.xRot -= wail * 0.22F;
                chest.xRot -= wail * 0.18F;
                head.xRot -= wail * 0.55F + Mth.sin(t * 1.4F) * 0.06F * wail;
                jaw.xRot += wail * 0.75F;
                browLeft.zRot += wail * 0.20F;
                browRight.zRot -= wail * 0.20F;
                armLeft.xRot -= wail * 0.55F;
                armRight.xRot -= wail * 0.55F;
                armLeft.zRot += wail * 0.35F;
                armRight.zRot -= wail * 0.35F;
                head.yRot += Mth.sin(t * 1.9F) * 0.12F * wail;
            }
            case YetiBossEntity.ANIM_SLAM_WINDUP -> {
                // Both paws raised high above the head, body coiled.
                float wind = 1.0F - Mth.clamp(animTicks / (float) YetiBossEntity.SLAM_WINDUP_TICKS, 0.0F, 1.0F);
                armLeft.xRot -= 2.35F * wind;
                armRight.xRot -= 2.35F * wind;
                forearmLeft.xRot -= 0.45F * wind;
                forearmRight.xRot -= 0.45F * wind;
                spineUpper.xRot -= 0.22F * wind;
                head.xRot -= 0.20F * wind;
                hips.y += wind * 0.8F;
            }
            case YetiBossEntity.ANIM_SLAM -> {
                // Paws crash into the snow, shoulders drop, whole body sinks.
                float hit = 1.0F - Mth.clamp(animTicks / 14.0F, 0.0F, 1.0F);
                armLeft.xRot += 0.95F * hit;
                armRight.xRot += 0.95F * hit;
                forearmLeft.xRot += 0.55F * hit;
                forearmRight.xRot += 0.55F * hit;
                spineUpper.xRot += 0.35F * hit;
                chest.xRot += 0.18F * hit;
                hips.y += 1.4F * hit;
                head.xRot += 0.20F * hit;
            }
            case YetiBossEntity.ANIM_CHARGE_WINDUP -> {
                // Crouching like a sprinter, snorting, scraping the snow.
                float wind = 1.0F - Mth.clamp(animTicks / (float) YetiBossEntity.CHARGE_WINDUP_TICKS, 0.0F, 1.0F);
                spineLower.xRot += 0.30F * wind;
                spineUpper.xRot += 0.18F * wind;
                chest.xRot += 0.12F * wind;
                head.xRot -= 0.18F * wind;
                legLeft.xRot -= 0.35F * wind;
                legRight.xRot -= 0.30F * wind;
                shinLeft.xRot += 0.55F * wind;
                shinRight.xRot += 0.50F * wind;
                hips.y += 1.6F * wind;
                armLeft.xRot += 0.40F * wind;
                armRight.xRot += 0.40F * wind;
                jaw.xRot += Mth.abs(Mth.sin(t * 0.9F)) * 0.18F * wind;
                head.yRot += Mth.sin(t * 2.1F) * 0.05F * wind;
            }
            case YetiBossEntity.ANIM_CHARGING -> {
                // Full sprint: leaning far forward, arms sweeping, feet reaching out.
                float run = t * 1.05F;
                spineLower.xRot += 0.42F;
                spineUpper.xRot += 0.22F;
                chest.xRot += 0.15F;
                head.xRot -= 0.32F;
                hipSwing(run);
            }
            case YetiBossEntity.ANIM_STUNNED -> {
                // Crashed into something: slumped, dazed, head lolling.
                float daze = Mth.sin(t * 0.12F);
                spineUpper.xRot += 0.32F;
                chest.xRot += 0.22F;
                head.xRot += 0.35F;
                head.zRot += daze * 0.18F;
                armLeft.xRot += 0.35F;
                armRight.xRot += 0.55F;
                hips.y += 1.2F;
                jaw.xRot += 0.25F;
            }
            case YetiBossEntity.ANIM_THROW -> {
                // Right arm winds behind the head and whips a boulder forward.
                float phase = 1.0F - Mth.clamp(animTicks / (float) YetiBossEntity.THROW_TICKS, 0.0F, 1.0F);
                float whip = Mth.sin(phase * (float) Math.PI);
                armRight.xRot -= 2.1F * whip;
                armRight.zRot -= 0.45F * whip;
                forearmRight.xRot -= 0.7F * whip;
                chest.yRot -= 0.35F * whip;
                spineUpper.yRot += 0.18F * whip;
                head.yRot += 0.13F * whip;
                armLeft.xRot += 0.25F * whip;
            }
            case YetiBossEntity.ANIM_LEAP -> {
                // Crouch, spring, then tuck the legs and raise both paws for the landing.
                int total = YetiBossEntity.LEAP_WINDUP_TICKS + YetiBossEntity.LEAP_AIR_TICKS + 4;
                if (entity.getAnimationTicks() > YetiBossEntity.LEAP_AIR_TICKS + 4) {
                    float crouch = Mth.sin(Mth.clamp(
                            (total - entity.getAnimationTicks()) / 10.0F, 0.0F, 1.0F) * (float) Math.PI);
                    hips.y += crouch * 2.2F;
                    legLeft.xRot -= crouch * 0.5F;
                    legRight.xRot -= crouch * 0.5F;
                    shinLeft.xRot += crouch * 0.8F;
                    shinRight.xRot += crouch * 0.8F;
                    armLeft.xRot -= crouch * 0.4F;
                    armRight.xRot -= crouch * 0.4F;
                } else {
                    armLeft.xRot -= 1.9F;
                    armRight.xRot -= 1.9F;
                    armLeft.zRot += 0.30F;
                    armRight.zRot -= 0.30F;
                    legLeft.xRot -= 0.55F;
                    legRight.xRot -= 0.55F;
                    shinLeft.xRot += 0.95F;
                    shinRight.xRot += 0.95F;
                    spineLower.xRot += 0.20F;
                    head.xRot -= 0.15F;
                }
            }
            default -> {
                // Idle: shoulders heave, the crooked head sways, paws flex.
                armLeft.xRot += Mth.sin(t * 0.07F) * 0.03F;
                armRight.xRot += Mth.sin(t * 0.08F + 1.0F) * 0.03F;
                head.zRot += Mth.sin(t * 0.045F) * 0.04F;
                jaw.xRot += Math.max(0.0F, Mth.sin(t * 0.035F)) * 0.06F;
            }
        }

        if (enraged) {
            // Enraged: red-hot breathing shudders through the whole frame.
            float rage = Mth.sin(t * 0.45F);
            chest.xRot += rage * 0.025F;
            head.zRot += rage * 0.03F;
            armLeft.zRot += rage * 0.02F;
            armRight.zRot -= rage * 0.02F;
        }
    }

    private void hipSwing(float run) {
        float swing = Mth.sin(run);
        float swing2 = Mth.sin(run + (float) Math.PI);
        legLeft.xRot += swing * 0.95F;
        legRight.xRot += swing2 * 0.95F;
        shinLeft.xRot += Math.max(0.0F, -swing) * 0.85F;
        shinRight.xRot += Math.max(0.0F, -swing2) * 0.85F;
        armLeft.xRot += swing2 * 0.75F;
        armRight.xRot += swing * 0.75F;
        hips.y += Mth.abs(Mth.sin(run * 2.0F)) * 0.9F;
        hips.zRot += swing * 0.05F;
        spineUpper.yRot += swing * 0.10F;
        head.yRot -= swing * 0.10F;
    }

    private void resetPose() {
        root.getAllParts().forEach(ModelPart::resetPose);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
