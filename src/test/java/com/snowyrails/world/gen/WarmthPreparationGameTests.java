package com.snowyrails.world.gen;

import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.blockentity.TimedCampfireBlockEntity;
import com.snowyrails.cold.*;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class WarmthPreparationGameTests {
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static net.minecraftforge.common.util.FakePlayer player(GameTestHelper helper,int x,int z,boolean insulated){
        var level=helper.getLevel();
        var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_warmth"));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(x+2.5,181,z+.5);
        equip(player,insulated);
        for(int dx=-1;dx<=4;dx++)for(int dz=-2;dz<=2;dz++)level.setBlock(new BlockPos(x+dx,180,z+dz),Blocks.STONE.defaultBlockState(),2);
        return player;
    }
    private static void equip(net.minecraft.server.level.ServerPlayer player,boolean insulated){
        player.setItemSlot(EquipmentSlot.HEAD,new ItemStack(insulated?ModItems.INSULATED_HAT.get():ModItems.STARTER_HAT.get()));
        player.setItemSlot(EquipmentSlot.CHEST,new ItemStack(insulated?ModItems.INSULATED_COAT.get():ModItems.STARTER_COAT.get()));
        player.setItemSlot(EquipmentSlot.LEGS,new ItemStack(insulated?ModItems.INSULATED_PANTS.get():ModItems.STARTER_PANTS.get()));
        player.setItemSlot(EquipmentSlot.FEET,new ItemStack(insulated?ModItems.INSULATED_BOOTS.get():ModItems.STARTER_BOOTS.get()));
    }
    private static PlayerColdData data(net.minecraft.server.level.ServerPlayer player,int current){
        var data=new PlayerColdData();data.setMaxColdTicks(ColdEventHandler.calculateMaxColdTicks(player));
        data.setColdTimerTicks(current);data.setInitialized(true);data.setActiveInCold(true);return data;
    }
    private static void tick(net.minecraft.server.level.ServerPlayer player,PlayerColdData data){
        data.setNeedsWarmthRecheck(true);ColdTickTestAccess.tick(player,data);
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void warmthPlanDistinguishesColdFullDownAndInactive(GameTestHelper helper){
        var cold=WarmthPreparation.plan(300,600,true,false,CozyReason.NONE,0);
        check(cold.state()==WarmthPreparation.State.COLD&&cold.recoveryTicks()==300,"cold plan duration/state incorrect");
        check(WarmthPreparation.plan(600,600,true,false,CozyReason.HEAT_SOURCE,0).state()==WarmthPreparation.State.FULL,"full warm gauge not recognized");
        check(WarmthPreparation.plan(600,600,true,false,CozyReason.NONE,0).state()==WarmthPreparation.State.COLD,"full gauge outdoors falsely promises warmth");
        check(WarmthPreparation.plan(0,600,true,true,CozyReason.HEAT_SOURCE,0).state()==WarmthPreparation.State.DOWN,"heat falsely clears rescue requirement");
        check(WarmthPreparation.plan(600,600,false,false,CozyReason.NONE,0).state()==WarmthPreparation.State.INACTIVE,"creative falsely certified as survival ready");
        pass(helper,"warmthPlanDistinguishesColdFullDownAndInactive");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void warmthPlanBoundsAndResidualHeatWarnings(GameTestHelper helper){
        var invalid=WarmthPreparation.plan(-1,Integer.MAX_VALUE,true,false,null,Integer.MAX_VALUE);
        check(invalid.currentTicks()==0&&invalid.recoveryTicks()==Integer.MAX_VALUE&&invalid.reason()==CozyReason.NONE&&invalid.coolingTicks()==0,"warmth arithmetic overflow or stale cooling");
        var shortHeat=WarmthPreparation.plan(100,1200,true,false,CozyReason.TRAIN_COOLING,600);
        check(shortHeat.coolingMayEndBeforeFull()&&shortHeat.recoveryTicks()==1100,"short train cooling not warned");
        check(!WarmthPreparation.plan(600,1200,true,false,CozyReason.MANSION_COOLING,600).coolingMayEndBeforeFull(),"equal residual duration falsely short");
        check(WarmthPreparation.plan(900,600,true,false,CozyReason.HEAT_SOURCE,999).recoveryTicks()==0,"overfull gauge not clamped");
        check(WarmthPreparation.plan(0,0,true,false,CozyReason.MANSION_COOLING,-4).coolingMayEndBeforeFull(),"expired cooling not warned");
        pass(helper,"warmthPlanBoundsAndResidualHeatWarnings");
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void permanentFireReallyRefillsAndLeavingConsumesWarmth(GameTestHelper helper){
        int x=74000,z=74000;var player=player(helper,x,z,false);var level=helper.getLevel();
        level.setBlock(new BlockPos(x,181,z),Blocks.CAMPFIRE.defaultBlockState(),3);
        var data=data(player,100);
        check(data.getMaxColdTicks()==600,"starter set no longer has thirty seconds");
        for(int i=0;i<540;i++)tick(player,data);
        check(data.getColdTimerTicks()==600&&data.getCozyReason()==CozyReason.HEAT_SOURCE&&!data.isKnockedDown(),"actual fire recovery failed or overfilled");
        player.setPos(x+12.5,181,z+.5);tick(player,data);
        check(data.getColdTimerTicks()==599&&data.getCozyReason()==CozyReason.NONE,"leaving fire did not resume cold");
        check(WarmthPreparation.plan(data.getColdTimerTicks(),data.getMaxColdTicks(),true,false,data.getCozyReason(),0).state()==WarmthPreparation.State.COLD,"plan disagrees with real departure");
        pass(helper,"permanentFireReallyRefillsAndLeavingConsumesWarmth");
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void timedFireRecoverySurvivesReloadAndEndsAtBurnout(GameTestHelper helper){
        int x=76000,z=76000;var player=player(helper,x,z,true);var level=helper.getLevel();var pos=new BlockPos(x,181,z);
        level.setBlock(pos,ModBlocks.STATION_CAMPFIRE.get().defaultBlockState(),3);
        var fire=(TimedCampfireBlockEntity)level.getBlockEntity(pos);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false);
        level.getBlockState(pos).use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
        check(fire.getBurnTicks()==600,"bare hand did not light generated-type fire");
        var data=data(player,100);
        for(int i=0;i<600;i++){
            tick(player,data);
            TimedCampfireBlockEntity.serverTick(level,pos,level.getBlockState(pos),fire);
            if(i==299){
                var fireTag=fire.saveWithoutMetadata();var state=level.getBlockState(pos);
                var coldTag=new CompoundTag();data.saveNBT(coldTag);
                level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);level.setBlock(pos,state,2);
                fire=(TimedCampfireBlockEntity)level.getBlockEntity(pos);fire.load(fireTag);
                data=new PlayerColdData();data.loadNBT(coldTag);
                check(data.getColdTimerTicks()==400&&fire.getBurnTicks()==300,"mid-burn save lost or refilled warmth/time");
            }
        }
        check(data.getMaxColdTicks()==1200&&data.getColdTimerTicks()==700,"one lighting did not restore exactly thirty gauge seconds");
        check(level.getBlockState(pos).getValue(TimedCampfireBlock.EXHAUSTED),"fire did not burn out");
        tick(player,data);
        check(data.getColdTimerTicks()==699&&!data.isCozy(),"burned-out fire continued ordinary recovery");
        check(!fire.ignite(600),"exhausted fire became a permanent heat source");
        System.out.println("SNOWYRAILS_TEST_FIXTURE realColdTick timedFire=600 recovery=600 midBurnReload=preserved afterBurnout=cold syntheticTicks=true noMovementCombat=true");
        pass(helper,"timedFireRecoverySurvivesReloadAndEndsAtBurnout");
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void naturalWarmthSamplingNoticesBurnoutWithinTenTicks(GameTestHelper helper){
        int x=82000,z=82000;var player=player(helper,x,z,true);var level=helper.getLevel();var pos=new BlockPos(x,181,z);
        level.setBlock(pos,ModBlocks.STATION_CAMPFIRE.get().defaultBlockState(),3);
        var fire=(TimedCampfireBlockEntity)level.getBlockEntity(pos);fire.ignite(600);
        var data=data(player,100);
        for(int i=0;i<600;i++){
            ColdTickTestAccess.tick(player,data); // No forced recheck: actual ten-tick sampling schedule.
            TimedCampfireBlockEntity.serverTick(level,pos,level.getBlockState(pos),fire);
        }
        check(data.getColdTimerTicks()==700,"sampled fire did not provide ordinary recovery");
        int atBurnout=data.getColdTimerTicks();
        for(int i=0;i<10;i++)ColdTickTestAccess.tick(player,data);
        check(data.getCozyReason()==CozyReason.NONE&&data.getColdTimerTicks()<=atBurnout+8,"sampled heat persisted beyond one detector interval");
        int before=data.getColdTimerTicks();ColdTickTestAccess.tick(player,data);
        check(data.getColdTimerTicks()==before-1,"cold did not continue after sampled burnout");
        pass(helper,"naturalWarmthSamplingNoticesBurnoutWithinTenTicks");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void zeroWarmthReallyKnocksDownAndHeatAloneDoesNotRevive(GameTestHelper helper){
        int x=80000,z=80000;var player=player(helper,x,z,false);var level=helper.getLevel();
        var data=data(player,3);
        for(int i=0;i<3;i++)tick(player,data);
        check(data.getColdTimerTicks()==0&&data.isKnockedDown()&&data.getKnockdownTicksLeft()==100,"empty gauge did not enter five-second knockdown");
        level.setBlock(new BlockPos(x,181,z),Blocks.CAMPFIRE.defaultBlockState(),3);
        tick(player,data);
        check(data.isKnockedDown()&&data.getColdTimerTicks()==0&&data.getKnockdownTicksLeft()==99,"nearby heat revived without rescue");
        pass(helper,"zeroWarmthReallyKnocksDownAndHeatAloneDoesNotRevive");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void armorUpgradeDoesNotInstantlyRefillInWarmth(GameTestHelper helper){
        int x=78000,z=78000;var player=player(helper,x,z,false);var level=helper.getLevel();
        level.setBlock(new BlockPos(x,181,z),Blocks.CAMPFIRE.defaultBlockState(),3);
        var data=data(player,300);data.setCozyReason(CozyReason.HEAT_SOURCE);
        equip(player,true);tick(player,data);
        check(data.getMaxColdTicks()==1200&&data.getColdTimerTicks()==301,"warm armor upgrade granted instant warmth");
        var plan=WarmthPreparation.plan(data.getColdTimerTicks(),data.getMaxColdTicks(),true,false,data.getCozyReason(),0);
        check(plan.recoveryTicks()==899&&plan.state()==WarmthPreparation.State.WARMING,"warmth plan not based on equipped max");
        player.setPos(x+12.5,181,z+.5);data.setMaxColdTicks(600);data.setColdTimerTicks(300);data.setCozyReason(CozyReason.NONE);
        tick(player,data);
        check(data.getMaxColdTicks()==1200&&data.getColdTimerTicks()==599,"outdoor armor proportional warmth changed");
        pass(helper,"armorUpgradeDoesNotInstantlyRefillInWarmth");
    }
}
