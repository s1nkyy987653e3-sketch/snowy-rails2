package com.snowyrails.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.math.Axis;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.GunItem;
import com.snowyrails.registry.ModItems;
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

/** Cosmetic only: no attack packets, player rotation writes or ballistic changes. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,value=Dist.CLIENT)
public final class ClientWeaponPresentation {
    private static final KeyMapping AIM=new KeyMapping("key.snowyrails.aim",KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_V,"key.categories.snowyrails");
    private static float aim,oldAim,kick,oldKick,lastCooldown;
    private static net.minecraft.world.item.Item lastItem;
    private ClientWeaponPresentation() {}
    @Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){e.register(AIM);}
    }
    private static boolean active(Minecraft mc){return mc.player!=null&&mc.level!=null&&mc.screen==null&&mc.options.getCameraType().isFirstPerson()&&!mc.player.isSpectator()&&mc.getCameraEntity()==mc.player&&mc.player.getMainHandItem().getItem() instanceof GunItem;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(!active(mc)){aim=oldAim=kick=oldKick=lastCooldown=0;lastItem=null;return;}
        var item=mc.player.getMainHandItem().getItem();
        if(lastItem!=item){kick=oldKick=lastCooldown=0;lastItem=item;}
        oldAim=aim;oldKick=kick;aim+=((AIM.isDown()?1:0)-aim)*.32F;kick*=.62F;
        float cooldown=mc.player.getCooldowns().getCooldownPercent(item,0);
        boolean ammo=mc.player.getAbilities().instabuild||mc.player.getInventory().items.stream().anyMatch(s->s.is(ModItems.AMMO_BULLET.get()));
        if(cooldown>lastCooldown+.1F&&ammo)kick=Math.min(1,kick+.55F);
        lastCooldown=cooldown;
    }
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov e){
        var mc=Minecraft.getInstance();if(!active(mc))return;
        e.setFOV(e.getFOV()*(1-.16*Mth.lerp((float)e.getPartialTick(),oldAim,aim)));
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e){
        var mc=Minecraft.getInstance();if(!active(mc))return;
        float k=Mth.lerp((float)e.getPartialTick(),oldKick,kick);
        // Small recoverable visual impulse; don't change actual look direction/aim.
        e.setPitch(e.getPitch()-k*.32F);e.setRoll(e.getRoll()+k*.12F);
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){
        var mc=Minecraft.getInstance();if(!active(mc)||e.getHand()!=InteractionHand.MAIN_HAND)return;
        float a=Mth.lerp(e.getPartialTick(),oldAim,aim),k=Mth.lerp(e.getPartialTick(),oldKick,kick);
        float t=mc.player.tickCount+e.getPartialTick(),side=mc.player.getMainArm()==HumanoidArm.RIGHT?1:-1;
        double movement=Math.min(1,mc.player.getDeltaMovement().horizontalDistance()*5);
        var pose=e.getPoseStack();
        pose.translate(side*(-.20*a+Math.sin(t*.12)*.006*(1-a)),Math.cos(t*.18)*.004*(1-a)+Math.sin(t*.65)*movement*.008*(1-a)+.065*a,-k*.055);
        pose.mulPose(Axis.XP.rotationDegrees(-k*2.2F));
        pose.mulPose(Axis.ZP.rotationDegrees(side*(float)Math.sin(t*.10)*.35F*(1-a)));
        // Render the player's own skin/sleeves; no fixed skin tone or borrowed meshes.
        if(!mc.player.isInvisible()&&mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer) {
            arm(e,renderer,side,side*.59,-.58,-.70);
            if(mc.player.getOffhandItem().isEmpty())arm(e,renderer,-side,side*.12,-.52,-.78);
        }
    }
    private static void arm(RenderHandEvent e,PlayerRenderer renderer,float side,double x,double y,double z) {
        var mc=Minecraft.getInstance();var pose=e.getPoseStack();pose.pushPose();
        pose.translate(x,y,z);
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
