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
            box(head,"nostril_"+side,10,side*.35F-.1F,-2.7F,-4.9F,.2F,.18F,.12F);
            box(head,"hood_piping_"+side,6,side*3.65F-.12F,-8.1F,-4.2F,.24F,7.6F,.24F);
            box(head,"drawstring_"+side,8,side*2.8F-.09F,-.4F,-3.5F,.18F,3.5F,.2F);
            box(head,"cord_tip_"+side,7,side*2.8F-.15F,2.8F,-3.55F,.3F,.65F,.3F);
        }
        box(head,"mouth_line",10,-1.25F,-1.65F,-4.27F,2.5F,.16F,.18F);
        box(head,"lower_lip",0,-.9F,-1.45F,-4.3F,1.8F,.22F,.22F);
        var body=root.addOrReplaceChild("body",CubeListBuilder.create(),PartPose.ZERO);
        box(body,"anorak",3,-4.6F,-.1F,-2.65F,9.2F,12.6F,5.3F);
        box(body,"high_collar",4,-3.4F,-1.4F,-3.15F,6.8F,3.1F,1.1F);
        box(body,"zip_channel",5,-.22F,-1.35F,-3.23F,.44F,5.1F,.25F);
        box(body,"zip_pull",7,-.2F,1.3F,-3.53F,.4F,.85F,.2F);
        box(body,"chest_pocket",4,-3.9F,4,-3.05F,7.8F,3.2F,.65F);
        box(body,"pocket_flap",5,-4,3.8F,-3.25F,8,1,.5F);
        box(body,"expedition_label",13,-3.5F,4.8F,-3.78F,7,1.7F,.15F);
        box(body,"norway_flag",14,-1.55F,7.4F,-2.95F,3.1F,2.2F,.4F);
        box(body,"hem",5,-4.65F,11.8F,-2.72F,9.3F,.7F,5.44F);
        for(int side:new int[]{-1,1}){
            box(body,"side_panel_"+side,4,side*4.35F-.15F,2,-2.78F,.3F,9,.25F);
            box(body,"hand_pocket_"+side,5,side*2.8F-.15F,8.9F,-2.8F,.3F,2,.25F);
            for(int j=0;j<5;j++)box(body,"fold_"+side+"_"+j,4,side*2.7F-1,8.8F+j*.5F,-2.72F,2,.12F,.14F);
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
            String legName=side<0?"right_leg":"left_leg";
            var leg=root.addOrReplaceChild(legName,CubeListBuilder.create(),PartPose.offset(side*1.9F,12,0));
            box(leg,"trousers",3,-2,-.1F,-2.1F,4,10.5F,4.2F);
            box(leg,"cargo_pocket",4,side<0?-2.5F:1.6F,1.2F,-1.65F,.9F,3.1F,3.3F);
            box(leg,"knee_panel",4,-1.8F,5.1F,-2.25F,3.6F,2.1F,.4F);
            box(leg,"boot",9,-2.1F,9,-2.8F,4.2F,2.5F,5.2F);
            box(leg,"sole",5,-2.15F,11.3F,-2.85F,4.3F,.7F,5.3F);
            for(int j=0;j<3;j++)box(leg,"lace_"+j,8,-1,9.3F+j*.5F,-2.85F,2,.12F,.15F);
            for(int j=0;j<4;j++)box(leg,"fabric_fold_"+j,4,-2.05F,7.4F+j*.4F,-2.15F,4.1F,.13F,.2F);
        }
        // The custom outfit replaces vanilla second skin layers completely.
        for(String name:new String[]{"hat","jacket","left_sleeve","right_sleeve","left_pants","right_pants"})root.addOrReplaceChild(name,CubeListBuilder.create(),PartPose.ZERO);
        return LayerDefinition.create(mesh,256,256);
    }
}
