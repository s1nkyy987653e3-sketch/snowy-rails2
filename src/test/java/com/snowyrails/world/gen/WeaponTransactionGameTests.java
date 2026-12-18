package com.snowyrails.world.gen;

import com.snowyrails.item.*;
import com.snowyrails.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class WeaponTransactionGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    public static class Shooter extends net.minecraftforge.common.util.FakePlayer {
        Vec3 direction;
        Shooter(net.minecraft.server.level.ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_shot"));}
        @Override public Vec3 getLookAngle(){return direction==null?super.getLookAngle():direction;}
    }
    public static class Target extends net.minecraft.world.entity.monster.Zombie {
        int hits;boolean accept;int replacement=-1;
        Target(net.minecraft.server.level.ServerLevel level){super(net.minecraft.world.entity.EntityType.ZOMBIE,level);}
        @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float damage){hits++;if(replacement>=0)invulnerableTime=replacement;return accept;}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final Shooter player;final GunItem gun=(GunItem)ModItems.SCRAP_PISTOL.get();
        final ItemStack weapon=new ItemStack(gun),ammo=new ItemStack(ModItems.AMMO_BULLET.get(),8);Target target;
        Fixture(GameTestHelper h){
            level=h.getLevel();player=new Shooter(level);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var pos=h.absolutePos(new net.minecraft.core.BlockPos(1,15,1));player.moveTo(pos.getX()+.5,level.getMaxBuildHeight()-30,pos.getZ()+.5,0,0);
            player.setItemInHand(InteractionHand.MAIN_HAND,weapon);player.getInventory().setItem(1,ammo);
        }
        void target(){target=new Target(level);target.moveTo(player.getX(),player.getY(),player.getZ()+3,0,0);check(level.addFreshEntity(target),"target spawn vetoed");}
        void fire(){gun.fire(level,player,InteractionHand.MAIN_HAND);}
        void untouched(){check(ammo.getCount()==8&&weapon.getDamageValue()==0&&!player.getCooldowns().isOnCooldown(gun),"rejected action spent resources");}
        public void close(){if(target!=null)target.discard();player.discard();}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void weaponRayRejectsNonfiniteAndDegenerateInput(GameTestHelper h){
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
            for(Vec3 point:new Vec3[]{new Vec3(bad,0,0),new Vec3(0,bad,0),new Vec3(0,0,bad)}){
                check(WeaponRay.create(point,new Vec3(0,0,1),48)==null&&WeaponRay.create(Vec3.ZERO,point,48)==null,"nonfinite ray accepted");
            }
            check(WeaponRay.create(Vec3.ZERO,new Vec3(0,0,1),bad)==null,"nonfinite range accepted");
        }
        check(WeaponRay.create(null,Vec3.ZERO,48)==null&&WeaponRay.create(Vec3.ZERO,null,48)==null&&WeaponRay.create(Vec3.ZERO,Vec3.ZERO,48)==null,"null/zero ray accepted");
        check(WeaponRay.create(Vec3.ZERO,new Vec3(0,0,1),0)==null&&WeaponRay.create(Vec3.ZERO,new Vec3(0,0,1),-1)==null,"nonpositive range accepted");
        check(WeaponRay.create(new Vec3(Double.MAX_VALUE,0,0),new Vec3(1,0,0),Double.MAX_VALUE)==null,"overflowing endpoint accepted");
        var ray=WeaponRay.create(new Vec3(1,2,3),new Vec3(0,0,5),48);
        check(ray!=null&&ray.look().equals(new Vec3(0,0,1))&&ray.end().equals(new Vec3(1,2,51)),"finite normalization changed range");
        pass(h,"weaponRayRejectsNonfiniteAndDegenerateInput");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void invalidAimCannotSpendAmmoDurabilityOrCooldown(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(Vec3 direction:new Vec3[]{Vec3.ZERO,new Vec3(Double.NaN,0,1),new Vec3(0,Double.POSITIVE_INFINITY,1),new Vec3(Double.MAX_VALUE,1,1)}){
                f.player.direction=direction;f.fire();f.untouched();
            }
        }pass(h,"invalidAimCannotSpendAmmoDurabilityOrCooldown");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void offhandItemUseBlocksGunWithoutSpendingResources(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(net.minecraft.world.item.Items.BOW));f.player.startUsingItem(InteractionHand.OFF_HAND);
            check(f.player.isUsingItem(),"offhand use fixture failed");f.fire();f.untouched();
            f.player.stopUsingItem();f.fire();check(f.ammo.getCount()==7&&f.weapon.getDamageValue()==1,"stopped use did not restore shooting");
        }pass(h,"offhandItemUseBlocksGunWithoutSpendingResources");
    }
    private static void hit(GameTestHelper h,boolean accept,int replacement,int expected){
        try(var f=new Fixture(h)){
            f.target();f.target.invulnerableTime=17;f.target.accept=accept;f.target.replacement=replacement;f.fire();
            check(f.target.hits==1,"ray did not reach intended test target");
            check(f.target.invulnerableTime==expected,"hit acknowledgement overwrote immunity ownership");
            check(f.ammo.getCount()==7&&f.weapon.getDamageValue()==1,"valid attempted shot must cost exactly once");
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void declinedGunHitRestoresOnlySubmittedImmunityChange(GameTestHelper h){hit(h,false,-1,17);pass(h,"declinedGunHitRestoresOnlySubmittedImmunityChange");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void declinedGunHitPreservesProtectionHookReplacementTimer(GameTestHelper h){hit(h,false,80,80);pass(h,"declinedGunHitPreservesProtectionHookReplacementTimer");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void acceptedGunHitRetainsExistingCadencePolicy(GameTestHelper h){hit(h,true,-1,3);pass(h,"acceptedGunHitRetainsExistingCadencePolicy");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void serverGunCooldownPreventsDuplicateRequestCost(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fire();for(int i=0;i<50;i++)f.fire();
            check(f.ammo.getCount()==7&&f.weapon.getDamageValue()==1&&f.player.getCooldowns().isOnCooldown(f.gun),"duplicate fire requests bypassed cooldown");
        }pass(h,"serverGunCooldownPreventsDuplicateRequestCost");
    }
    private static void staleConsumption(GameTestHelper h,boolean drink,InteractionHand hand){
        try(var f=new Fixture(h)){
            var item=drink?ModItems.ENERGY_DRINK.get():ModItems.BANDAGE.get();var original=new ItemStack(item,3);var replacement=original.copy();
            f.player.setHealth(5);var cold=f.player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("cold missing"));cold.setColdTimerTicks(1);
            f.player.setItemInHand(hand,original);f.player.startUsingItem(hand);check(f.player.getUseItem()==original,"use fixture lost stack identity");
            f.player.setItemInHand(hand,replacement);
            check(f.player.isUsingItem()&&f.player.getUseItem()==original,"replacement fixture did not expose pending old completion");
            item.finishUsingItem(original,f.level,f.player);
            check(original.getCount()==3&&replacement.getCount()==3&&f.player.getHealth()==5&&cold.getColdTimerTicks()==1&&!cold.hasWarmthSource(),"detached consumption granted benefit/cost");
            check(!f.player.getCooldowns().isOnCooldown(item)&&f.player.getActiveEffects().isEmpty(),"detached completion added effects/cooldown");
            f.player.stopUsingItem();f.player.startUsingItem(hand);item.finishUsingItem(replacement,f.level,f.player);
            check(replacement.getCount()==2&&original.getCount()==3&&f.player.getCooldowns().isOnCooldown(item),"current held consumption failed or spent detached stack");
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void replacedMainHandMedicineCannotFinishDetachedStack(GameTestHelper h){staleConsumption(h,false,InteractionHand.MAIN_HAND);pass(h,"replacedMainHandMedicineCannotFinishDetachedStack");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void replacedOffhandDrinkCannotFinishDetachedStack(GameTestHelper h){staleConsumption(h,true,InteractionHand.OFF_HAND);pass(h,"replacedOffhandDrinkCannotFinishDetachedStack");}
}
