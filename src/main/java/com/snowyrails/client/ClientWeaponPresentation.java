package com.snowyrails.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.GunItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Confirmed-shot upward aim recoil and tiny visual shake; no shot-driven hand transforms. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientWeaponPresentation {
    private static final KeyMapping AIM=new KeyMapping("key.snowyrails.aim",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_V,"key.categories.snowyrails");
    private static float aim,oldAim,kick,oldKick;
    private static net.minecraft.world.item.Item lastItem;
    private static int lastSlot=-1;
    private static Object lastPlayer;
    private static final com.snowyrails.weapon.WeaponRecoil RECOIL=new com.snowyrails.weapon.WeaponRecoil();
    private static void resetRecoil(){kick=oldKick=0;RECOIL.reset();}
    private static void heldWeapon(Minecraft mc){
        var item=mc.player.getMainHandItem().getItem();int slot=mc.player.getInventory().selected;
        if(lastItem!=item||lastSlot!=slot||lastPlayer!=mc.player){
            resetRecoil();lastItem=item;lastSlot=slot;lastPlayer=mc.player;
        }
    }
    private ClientWeaponPresentation() {}
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){e.register(AIM);}
    }
    private static boolean active(Minecraft mc){return mc.player!=null&&mc.level!=null&&mc.screen==null&&!mc.isPaused()&&mc.player.isAlive()&&mc.options.getCameraType().isFirstPerson()&&!mc.player.isSpectator()&&!ClientColdState.isKnockedDown(mc.player.getId())&&!com.snowyrails.cold.PlayerActionState.isIncapacitated(mc.player)&&mc.getCameraEntity()==mc.player&&mc.player.getMainHandItem().getItem() instanceof GunItem;}
    @SubscribeEvent public static void unload(net.minecraftforge.event.level.LevelEvent.Unload e){
        if(!(e.getLevel() instanceof net.minecraft.client.multiplayer.ClientLevel))return;
        aim=oldAim=0;resetRecoil();lastItem=null;lastSlot=-1;lastPlayer=null;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(!active(mc)){aim=oldAim=0;resetRecoil();lastItem=null;lastSlot=-1;lastPlayer=null;return;}
        heldWeapon(mc);
        oldAim=aim;oldKick=kick;aim+=(((AIM.isDown()||mc.options.keyUse.isDown())?1:0)-aim)*.32F;kick*=.62F;
        // Change real look pitch so subsequent shots follow the raised aim. No auto-recentering:
        // the player can compensate with mouse input, independent of render frame rate.
        float impulse=RECOIL.tick();
        if(impulse>0)mc.player.setXRot(com.snowyrails.weapon.WeaponRecoil.raisedPitch(mc.player.getXRot(),impulse));

    }
    public static void onShot(){
        var mc=Minecraft.getInstance();if(!active(mc))return;
        heldWeapon(mc);
        var gun=(GunItem)mc.player.getMainHandItem().getItem();
        RECOIL.shot(gun.recoilPitch(),AIM.isDown()||mc.options.keyUse.isDown());
        kick=Math.min(1,kick+.55F);
    }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e){
        var mc=Minecraft.getInstance();if(!active(mc))return;
        e.setFOV(e.getFOV()*(1-.16*Mth.lerp((float)e.getPartialTick(),oldAim,aim)));
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e){
        var mc=Minecraft.getInstance();if(!active(mc))return;
        float k=Mth.lerp((float)e.getPartialTick(),oldKick,kick);
        // Tiny additive, recoverable shake only. Actual upward aim drift is applied in tick().
        float t=mc.player.tickCount+(float)e.getPartialTick();
        e.setPitch(e.getPitch()+Mth.sin(t*2.7F)*k*.08F);
        e.setYaw(e.getYaw()+Mth.sin(t*3.1F+.7F)*k*.10F);
        e.setRoll(e.getRoll()+Mth.sin(t*2.3F)*k*.07F);
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){
        var mc=Minecraft.getInstance();
        if(active(mc)&&e.getHand()==InteractionHand.OFF_HAND&&handheldLight(mc.player.getOffhandItem())){
            // Keep the carried light (including dynamic-light integration), but clear the sights.
            float side=mc.player.getMainArm()==HumanoidArm.RIGHT?1:-1;
            e.getPoseStack().translate(-side*.28,-.22,.12);
            return;
        }
        if(!active(mc)||e.getHand()!=InteractionHand.MAIN_HAND||e.getItemStack().getItem()!=mc.player.getMainHandItem().getItem())return;
        float a=Mth.lerp(e.getPartialTick(),oldAim,aim);
        float t=mc.player.tickCount+e.getPartialTick(),side=mc.player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        double movement=Math.min(1,mc.player.getDeltaMovement().horizontalDistance()*5);
        var pose=e.getPoseStack();
        pose.translate(side*(-.20*a+Math.sin(t*.12)*.006*(1-a)),Math.cos(t*.18)*.004*(1-a)+Math.sin(t*.65)*movement*.008*(1-a)+.065*a,0);
        pose.mulPose(Axis.ZP.rotationDegrees(side*(float)Math.sin(t*.10)*.35F*(1-a)));
        // Render the player's own skin/sleeves; no fixed skin tone or borrowed meshes.
        if(e.getEquipProgress()<.98F&&!mc.player.isInvisible()&&mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer) {
            arm(e,renderer,side,side*.59,-.58,-.70);
            if(mc.player.getOffhandItem().isEmpty()||handheldLight(mc.player.getOffhandItem()))arm(e,renderer,-side,side*.12,-.52,-.78);
        }
    }
    private static boolean handheldLight(net.minecraft.world.item.ItemStack stack){
        return stack.is(net.minecraft.world.item.Items.TORCH)||stack.is(net.minecraft.world.item.Items.SOUL_TORCH)
                ||stack.is(net.minecraft.world.item.Items.LANTERN)||stack.is(net.minecraft.world.item.Items.SOUL_LANTERN);
    }
    private static void arm(RenderHandEvent e,PlayerRenderer renderer,float side,double x,double y,double z) {
        var mc=Minecraft.getInstance();var pose=e.getPoseStack();pose.pushPose();
        pose.translate(x,y-.6*e.getEquipProgress(),z);
        pose.mulPose(Axis.YP.rotationDegrees(side*45));
        pose.mulPose(Axis.YP.rotationDegrees(side*70));
        pose.mulPose(Axis.ZP.rotationDegrees(side*-20));
        pose.translate(side*-1,3.6,3.5);
        pose.mulPose(Axis.ZP.rotationDegrees(side*120));
        pose.mulPose(Axis.XP.rotationDegrees(200));
        pose.mulPose(Axis.YP.rotationDegrees(side*-135));
        pose.translate(side*5.6,0,0);
        if(side>0)renderer.renderRightHand(pose,e.getMultiBufferSource(),e.getPackedLight(),mc.player);
        else renderer.renderLeftHand(pose,e.getMultiBufferSource(),e.getPackedLight(),mc.player);
        pose.popPose();
    }
}
