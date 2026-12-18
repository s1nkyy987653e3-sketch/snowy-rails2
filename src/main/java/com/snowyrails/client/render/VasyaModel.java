package com.snowyrails.client.render;

import com.snowyrails.entity.SurvivorEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Bespoke alien in layered expedition clothing. All details follow humanoid bones. */
public final class VasyaModel extends PlayerModel<SurvivorEntity> {
    public VasyaModel(){super(layer().bakeRoot(),false);}
    private static CubeListBuilder material(int id){return CubeListBuilder.create().texOffs((id%4)*64,(id/4)*64);}
    private static void box(PartDefinition parent,String name,int mat,float x,float y,float z,float w,float h,float d){
        parent.addOrReplaceChild(name,material(mat).addBox(x,y,z,w,h,d),PartPose.ZERO);
    }
    /** Small angled strips conform to the garment/face instead of hovering as flat decals. */
    private static void tilted(PartDefinition parent,String name,int mat,float x,float y,float z,float w,float h,float d,float roll){
        parent.addOrReplaceChild(name,material(mat).addBox(-w/2,-h/2,-d/2,w,h,d),PartPose.offsetAndRotation(x,y,z,0,0,roll));
    }
    @Override public void setupAnim(SurvivorEntity entity,float walk,float speed,float age,float yaw,float pitch){
        super.setupAnim(entity,walk,speed,age,yaw,pitch);
        leftArm.xRot-=.18F; // Relaxed grip keeps the can clear of the coat.
    }
    public static LayerDefinition layer(){
        var mesh=PlayerModel.createMesh(CubeDeformation.NONE,false);var root=mesh.getRoot();
        var head=root.addOrReplaceChild("head",CubeListBuilder.create(),PartPose.ZERO);
        // Hood is an actual shell around the face, not a black painted cube.
        box(head,"hood_back",3,-4.5F,-9.5F,1.8F,9,10,3);
        box(head,"hood_crown",3,-4.5F,-10,-4.1F,9,2,8.4F);
        box(head,"hood_left",3,-4.6F,-8.5F,-4.1F,1.3F,8.5F,6);
        box(head,"hood_right",3,3.3F,-8.5F,-4.1F,1.3F,8.5F,6);
        box(head,"forehead",0,-3.4F,-8.2F,-4.15F,6.8F,3.2F,5.8F);
        box(head,"cheekbones",0,-3.7F,-5.8F,-4.3F,7.4F,2.8F,5.6F);
        box(head,"jaw",0,-2.8F,-3.3F,-4.15F,5.6F,2,5.3F);
        box(head,"chin",0,-1.65F,-1.6F,-3.9F,3.3F,1.8F,4.8F);
        box(head,"nose_bridge",10,-.38F,-4.3F,-4.65F,.76F,1.7F,.65F);
        box(head,"nose_tip",0,-.62F,-2.95F,-4.85F,1.24F,.55F,.7F);
        for(int side:new int[]{-1,1}){
            var eye=head.addOrReplaceChild("eye_"+side,CubeListBuilder.create(),PartPose.offsetAndRotation(side*1.95F,-5.5F,-4.35F,0,side*.08F,side*.16F));
            box(eye,"socket",10,-1.65F,-1.9F,-.06F,3.3F,3.8F,.18F);
            box(eye,"gloss",1,-1.35F,-1.65F,-.32F,2.7F,3.3F,.4F);
            box(eye,"round_top",1,-.95F,-1.9F,-.25F,1.9F,.5F,.3F);
            box(eye,"round_base",1,-.95F,1.4F,-.25F,1.9F,.5F,.3F);
            box(eye,"reflection",2,-.8F,-1.25F,-.39F,.65F,.7F,.12F);
            box(eye,"small_reflection",11,.6F,.8F,-.4F,.25F,.3F,.13F);
            // Contoured lids surround, rather than cover, the dark eyes.
            for(int j=0;j<5;j++){
                float t=(j-2)*.52F;
                tilted(eye,"upper_lid_"+j,0,t,-1.79F+.18F*t*t,-.33F,.6F,.2F,.22F,t*.27F);
                tilted(eye,"lower_lid_"+j,0,t,1.71F-.16F*t*t,-.32F,.6F,.16F,.19F,-t*.25F);
            }
            tilted(head,"brow_ridge_"+side,0,side*1.95F,-7.8F,-4.34F,2.7F,.3F,.32F,side*.14F);
            tilted(head,"cheek_ridge_"+side,0,side*2.35F,-2.85F,-4.24F,1.7F,.25F,.27F,-side*.23F);
            for(int j=0;j<3;j++)tilted(head,"eye_crease_"+side+"_"+j,10,side*(2.1F+j*.18F),-3.48F+j*.24F,-4.32F,1.12F,.07F,.08F,-side*.16F);
            for(int j=0;j<8;j++)box(head,"hood_edge_stitch_"+side+"_"+j,8,side*3.67F-.04F,-7.8F+j*.86F,-4.34F,.08F,.26F,.09F);
            box(head,"cord_eyelet_"+side,7,side*2.8F-.24F,-.35F,-3.65F,.48F,.45F,.4F);
            box(head,"cord_eyelet_hole_"+side,5,side*2.8F-.12F,-.23F,-3.78F,.24F,.21F,.13F);
            for(int j=0;j<3;j++)box(head,"aglet_ring_"+side+"_"+j,6,side*2.8F-.16F,2.92F+j*.18F,-3.61F,.32F,.06F,.1F);
            box(head,"nostril_"+side,10,side*.35F-.1F,-2.7F,-4.9F,.2F,.18F,.12F);
            box(head,"hood_piping_"+side,6,side*3.65F-.12F,-8.1F,-4.2F,.24F,7.6F,.24F);
            box(head,"drawstring_"+side,8,side*2.8F-.09F,-.4F,-3.5F,.18F,3.5F,.2F);
            box(head,"cord_tip_"+side,7,side*2.8F-.15F,2.8F,-3.55F,.3F,.65F,.3F);
        }
        box(head,"hood_neck_binding",3,-3.45F,-.65F,-3.6F,6.9F,1.2F,5);
        box(head,"mouth_line",10,-1.25F,-1.65F,-4.27F,2.5F,.16F,.18F);
        box(head,"lower_lip",0,-.9F,-1.45F,-4.3F,1.8F,.22F,.22F);
        for(int j=0;j<3;j++)box(head,"forehead_crease_"+j,10,-1.1F+j*.12F,-8.01F+j*.28F,-4.22F,2.2F-j*.24F,.065F,.1F);
        box(head,"chin_highlight",0,-.8F,-.65F,-4.03F,1.6F,.16F,.2F);
        var body=root.addOrReplaceChild("body",CubeListBuilder.create(),PartPose.ZERO);
        box(body,"anorak",3,-4.6F,-.1F,-2.65F,9.2F,12.6F,5.3F);
        box(body,"high_collar",4,-3.4F,-1.4F,-3.15F,6.8F,3.1F,1.1F);
        box(body,"zip_channel",5,-.22F,-1.35F,-3.23F,.44F,5.1F,.65F);
        box(body,"zip_pull",7,-.2F,1.3F,-3.53F,.4F,.85F,.4F);
        box(body,"chest_pocket",4,-3.9F,4,-3.7F,7.8F,3.2F,1.3F);
        box(body,"pocket_flap",5,-4,3.8F,-3.8F,8,1,.5F);
        box(body,"expedition_label",13,-3.5F,4.8F,-3.78F,7,1.7F,.15F);
        box(body,"norway_flag",14,-1.55F,7.4F,-2.95F,3.1F,2.2F,.4F);
        box(body,"hem",5,-4.65F,11.8F,-2.72F,9.3F,.7F,5.44F);
        for(int j=0;j<15;j++){
            box(body,"zip_tooth_l_"+j,7,-.2F,-1.15F+j*.3F,-3.42F,.16F,.11F,.2F);
            box(body,"zip_tooth_r_"+j,7,.04F,-1.02F+j*.3F,-3.42F,.16F,.11F,.2F);
        }
        box(body,"zip_pull_hole",5,-.1F,1.53F,-3.65F,.2F,.29F,.14F);
        for(int j=0;j<19;j++){
            box(body,"pocket_stitch_top_"+j,8,-3.7F+j*.4F,4.08F,-3.86F,.19F,.055F,.07F);
            box(body,"pocket_stitch_bottom_"+j,8,-3.7F+j*.4F,6.92F,-3.78F,.19F,.055F,.09F);
        }
        for(int j=0;j<5;j++)tilted(body,"back_fold_"+j,4,-2.8F+j*1.4F,4.9F,2.72F,.14F,7.2F,.18F,(j-2)*.025F);
        box(body,"back_yoke_seam",6,-4.3F,2.3F,2.72F,8.6F,.1F,.14F);
        box(body,"back_hem_seam",6,-4.3F,11.55F,2.72F,8.6F,.1F,.14F);
        for(int side:new int[]{-1,1}){
            box(body,"side_panel_"+side,4,side*4.35F-.15F,2,-2.78F,.3F,9,.25F);
            box(body,"hand_pocket_"+side,5,side*2.8F-.15F,8.9F,-2.8F,.3F,2,.25F);
            for(int j=0;j<5;j++)box(body,"fold_"+side+"_"+j,4,side*2.7F-1,8.8F+j*.5F,-2.72F,2,.12F,.14F);
            box(body,"pocket_snap_"+side,7,side*3.45F-.14F,4.2F,-3.89F,.28F,.28F,.15F);
            for(int j=0;j<9;j++)box(body,"pocket_side_stitch_"+side+"_"+j,8,side*3.75F-.035F,4.45F+j*.27F,-3.78F,.07F,.12F,.09F);
            for(int j=0;j<7;j++)box(body,"hem_stitch_"+side+"_"+j,6,side*4.2F-.04F,8.2F+j*.5F,-2.88F,.08F,.2F,.14F);
            String armName=side<0?"right_arm":"left_arm";
            var arm=root.addOrReplaceChild(armName,CubeListBuilder.create(),PartPose.offset(side*5,2,0));
            box(arm,"sleeve",3,-2.2F,-2.1F,-2.45F,4.4F,10.5F,4.9F);
            box(arm,"shoulder_panel",4,-2.25F,-2.15F,-2.5F,4.5F,2.4F,5);
            box(arm,"elbow_patch",4,-2.25F,3.8F,1.7F,4.5F,2.4F,.8F);
            box(arm,"cuff",5,-2.25F,7.8F,-2.5F,4.5F,1,5);
            box(arm,"glove",9,-1.8F,8.7F,-1.85F,3.6F,1.9F,3.7F);
            box(arm,"thumb",9,side<0?1.3F:-2.2F,8.5F,-1.4F,.9F,1.6F,1.6F);
            box(arm,"sleeve_badge",15,-1.45F,.5F,-2.61F,2.9F,2.7F,.25F);
            for(int j=0;j<5;j++)box(arm,"sleeve_fold_"+j,4,-2.3F,2.9F+j*.9F,-2.5F,4.6F,.18F,.2F);
            for(int j=0;j<4;j++){
                box(arm,"finger_panel_"+j,4,-1.64F+j*.86F,9,-1.96F,.66F,1.45F,.22F);
                box(arm,"finger_seam_"+j,6,-1.59F+j*.86F,9.65F,-2.1F,.52F,.09F,.16F);
            }
            box(arm,"wrist_strap",4,-2.31F,7.85F,-2.63F,4.62F,.42F,.3F);
            box(arm,"wrist_buckle",7,1.2F,7.84F,-2.82F,.72F,.5F,.23F);
            for(int j=0;j<5;j++)box(arm,"badge_stitch_"+j,8,-1.2F+j*.5F,.65F,-2.68F,.23F,.065F,.08F);
            if(side==1){
                // Small faceted drinks can; everything follows the left hand, no free item/entity.
                var can=arm.addOrReplaceChild("drink_can",CubeListBuilder.create(),PartPose.offsetAndRotation(0,9.2F,-3.12F,-.12F,0,0));
                box(can,"can_body",12,-.95F,-1.7F,-.95F,1.9F,3.4F,1.9F);
                box(can,"can_facets_x",12,-1.12F,-1.55F,-.7F,2.24F,3.1F,1.4F);
                box(can,"can_facets_z",12,-.7F,-1.55F,-1.12F,1.4F,3.1F,2.24F);
                box(can,"rim_top",7,-1.02F,-1.8F,-1.02F,2.04F,.18F,2.04F);
                box(can,"rim_bottom",7,-1.02F,1.62F,-1.02F,2.04F,.16F,2.04F);
                box(can,"lid_recess",6,-.8F,-1.83F,-.8F,1.6F,.09F,1.6F);
                box(can,"ring_tab",7,-.25F,-1.95F,-.45F,.5F,.13F,.8F);
                box(can,"tab_hole",5,-.12F,-1.98F,-.35F,.24F,.06F,.35F);
                tilted(can,"can_mark_left",2,-.24F,-.2F,-1.16F,.15F,1.2F,.1F,-.28F);
                tilted(can,"can_mark_right",2,.24F,-.2F,-1.16F,.15F,1.2F,.1F,.28F);
                for(int j=0;j<3;j++)box(arm,"gripping_finger_"+j,9,-1.4F+j*.85F,9.2F,-2.94F,.65F,.65F,1.16F);
            }
            String legName=side<0?"right_leg":"left_leg";
            var leg=root.addOrReplaceChild(legName,CubeListBuilder.create(),PartPose.offset(side*1.9F,12,0));
            box(leg,"trousers",3,-2,-.1F,-2.1F,4,10.5F,4.2F);
            box(leg,"cargo_pocket",4,side<0?-2.5F:1.6F,1.2F,-1.65F,.9F,3.1F,3.3F);
            box(leg,"knee_panel",4,-1.8F,5.1F,-2.25F,3.6F,2.1F,.4F);
            box(leg,"boot",9,-2.1F,9,-2.8F,4.2F,2.5F,5.2F);
            box(leg,"sole",5,-2.15F,11.3F,-2.85F,4.3F,.7F,5.3F);
            box(leg,"cargo_flap",5,side<0?-2.58F:1.59F,1.1F,-1.74F,.99F,.65F,3.48F);
            box(leg,"cargo_snap",7,side<0?-2.68F:2.51F,1.38F,-.12F,.17F,.26F,.26F);
            box(leg,"boot_toe_cap",4,-2.05F,10.1F,-2.93F,4.1F,1.05F,.35F);
            box(leg,"heel_panel",4,-1.85F,9.15F,2.15F,3.7F,1.7F,.34F);
            for(int j=0;j<6;j++){
                box(leg,"tread_l_"+j,9,-2.24F,11.55F,-2.55F+j*.85F,.22F,.42F,.44F);
                box(leg,"tread_r_"+j,9,2.02F,11.55F,-2.55F+j*.85F,.22F,.42F,.44F);
            }
            for(int j=0;j<3;j++)for(int k:new int[]{-1,1})box(leg,"lace_eyelet_"+j+"_"+k,7,k*1.2F-.12F,9.25F+j*.5F,-2.96F,.24F,.23F,.18F);
            for(int j=0;j<3;j++)box(leg,"lace_"+j,8,-1,9.3F+j*.5F,-2.85F,2,.12F,.15F);
            for(int j=0;j<4;j++)box(leg,"fabric_fold_"+j,4,-2.05F,7.4F+j*.4F,-2.15F,4.1F,.13F,.2F);
        }
        // The custom outfit replaces vanilla second skin layers completely.
        for(String name:new String[]{"hat","jacket","left_sleeve","right_sleeve","left_pants","right_pants"})root.addOrReplaceChild(name,CubeListBuilder.create(),PartPose.ZERO);
        return LayerDefinition.create(mesh,256,256);
    }
}
