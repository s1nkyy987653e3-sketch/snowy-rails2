package com.snowyrails.world.gen;

import com.snowyrails.cold.*;
import com.snowyrails.world.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class PlaytestLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static net.minecraftforge.common.util.FakePlayer player(GameTestHelper h){
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_playtest"));
        p.setGameMode(GameType.SURVIVAL);return p;
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void exercisePausesColdAndCancelCannotBypassCooldown(GameTestHelper h){
        var p=player(h);
        try{
            var cold=p.getCapability(PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("cold absent"));
            cold.setInitialized(true);cold.setMaxColdTicks(600);cold.setColdTimerTicks(200);
            cold.setCozyReason(CozyReason.NONE);
            WarmingExercise.action(p,0);check(WarmingExercise.pending(p),"cold survivor could not start exercise");
            for(int i=0;i<30;i++)ColdEventHandler.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p));
            check(cold.getColdTimerTicks()==200,"exercise did not pause authoritative cold");
            WarmingExercise.action(p,3);check(!WarmingExercise.pending(p),"cancel retained protection");
            check(cold.getColdTimerTicks()==200,"cancel awarded warmth");
            WarmingExercise.action(p,0);check(!WarmingExercise.pending(p),"cancel bypassed cooldown");
        }finally{WarmingExercise.logout(new PlayerEvent.PlayerLoggedOutEvent(p));p.discard();}
        pass(h,"exercisePausesColdAndCancelCannotBypassCooldown");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void exerciseRhythmIsBoundedAndGlassWhitelistIsNarrow(GameTestHelper h){
        var session=new WarmingExercise.Session(100);
        check(session.tap(1,100),"first left rejected");
        check(!session.tap(2,101),"packet flood accepted");
        check(!session.tap(1,104),"same direction accepted");
        check(session.tap(2,104),"alternate right rejected");
        check(!session.tap(1,220),"expired exercise accepted");
        check(session.score==2,"invalid input awarded warmth");
        check(CampaignBlockRules.bulletGlass(Blocks.GLASS.defaultBlockState()),"glass ignored");
        check(CampaignBlockRules.bulletGlass(Blocks.RED_STAINED_GLASS_PANE.defaultBlockState()),"stained pane ignored");
        check(!CampaignBlockRules.bulletGlass(Blocks.IRON_BARS.defaultBlockState()),"iron bars treated as glass");
        check(!CampaignBlockRules.bulletGlass(com.snowyrails.registry.ModBlocks.TRAIN_RADIATOR.get().defaultBlockState()),"radiator treated as glass");
        pass(h,"exerciseRhythmIsBoundedAndGlassWhitelistIsNarrow");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchMirrorsInventoryWithoutAllowingSlotTransfers(GameTestHelper h){
        var p=player(h);
        try{
            var menu=new com.snowyrails.menu.TrainWorkbenchMenu(37,p.getInventory(),0);
            check(menu.slots.size()==p.getInventory().getContainerSize(),"inventory mirror missing");
            var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT,4);
            p.getInventory().setItem(0,stack);
            check(menu.getSlot(0).getItem()==stack,"mirror not attached to real inventory");
            check(!menu.getSlot(0).mayPickup(p)&&!menu.getSlot(0).mayPlace(stack)&&!menu.getSlot(0).isActive(),"hidden slot interactive");
            check(menu.quickMoveStack(p,0).isEmpty(),"shift-click transfer allowed");
            menu.broadcastChanges();
            p.getInventory().setItem(0,net.minecraft.world.item.ItemStack.EMPTY);
            check(menu.getSlot(0).getItem().isEmpty(),"spent resource stayed in mirror");
        }finally{p.discard();}
        pass(h,"workbenchMirrorsInventoryWithoutAllowingSlotTransfers");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void startupTokenCannotStartExtendOrReleaseAnotherLoadingSession(GameTestHelper h)throws Exception{
        var p=player(h);var other=player(h);
        try{
            StartupPreparation.ready(p,123);check(!StartupPreparation.pending(p),"unsolicited ready started cold protection");
            StartupPreparation.login(new PlayerEvent.PlayerLoggedInEvent(p));
            var tokenField=StartupPreparation.class.getDeclaredField("nextToken");tokenField.setAccessible(true);
            int token=tokenField.getInt(null);
            check(StartupPreparation.pending(p),"survival login has no loading protection");
            var cold=p.getCapability(PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("cold capability absent"));
            cold.setInitialized(true);cold.setMaxColdTicks(600);cold.setColdTimerTicks(321);
            var tick=new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p);
            for(int i=0;i<100;i++)ColdEventHandler.onPlayerTick(tick);
            check(cold.getColdTimerTicks()==321,"cold consumed or reset during client loading");
            StartupPreparation.ready(p,token+1);check(StartupPreparation.pending(p),"foreign token ended protection");
            StartupPreparation.ready(other,token);check(StartupPreparation.pending(p)&&!StartupPreparation.pending(other),"token affected a different connection");
            StartupPreparation.ready(p,token);check(!StartupPreparation.pending(p),"matching ready did not release loading");
            StartupPreparation.ready(p,token);check(!StartupPreparation.pending(p),"replay recreated a session");
            StartupPreparation.login(new PlayerEvent.PlayerLoggedInEvent(p));
            StartupPreparation.logout(new PlayerEvent.PlayerLoggedOutEvent(p));
            check(!StartupPreparation.pending(p),"disconnect retained protection");
        }finally{StartupPreparation.logout(new PlayerEvent.PlayerLoggedOutEvent(p));p.discard();other.discard();}
        pass(h,"startupTokenCannotStartExtendOrReleaseAnotherLoadingSession");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void checkpointRequiresWorkingHeatAndDoesNotOverwriteLaterBed(GameTestHelper h){
        var level=h.getLevel();var old=RouteSavedData.get(level);var oldTrain=com.snowyrails.train.TrainSavedData.get(level);
        var feet=h.absolutePos(new BlockPos(3,2,3));var route=new RouteSavedData();
        route.reset(feet.getX(),feet.getY()-1,feet.getZ()-RouteConstants.getStation(1).zOffset(),level.getSeed(),true);
        route.markStationBuilt(1);level.getDataStorage().set("snowyrails_route",route);
        level.getDataStorage().set("snowyrails_train",new com.snowyrails.train.TrainSavedData());
        var p=player(h);p.setPos(feet.getX()+.5,feet.getY(),feet.getZ()+.5);p.setOnGround(true);p.tickCount=20;
        level.setBlock(feet.below(),Blocks.STONE.defaultBlockState(),3);level.setBlock(feet,Blocks.AIR.defaultBlockState(),3);
        level.setBlock(feet.above(),Blocks.AIR.defaultBlockState(),3);
        var heat=feet.east(2);level.setBlock(heat,com.snowyrails.registry.ModBlocks.BROKEN_RADIATOR.get().defaultBlockState(),3);
        var tick=new TickEvent.PlayerTickEvent(TickEvent.Phase.END,p);
        try{
            StationCheckpoint.tick(tick);check(p.getRespawnPosition()==null,"cold radiator activated checkpoint");
            level.setBlock(heat,com.snowyrails.registry.ModBlocks.TRAIN_RADIATOR.get().defaultBlockState(),3);
            StationCheckpoint.tick(tick);check(feet.equals(p.getRespawnPosition())&&p.isRespawnForced(),"warm safe station did not save checkpoint");
            var bed=feet.west(3);p.setRespawnPosition(level.dimension(),bed,0,false,false);
            StationCheckpoint.tick(tick);check(bed.equals(p.getRespawnPosition()),"same station overwrote a later bed");
            var saved=p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
            check(saved.getInt("SnowyStationCheckpoint")==1,"checkpoint missing Forge persistent data");
        }finally{p.discard();level.getDataStorage().set("snowyrails_route",old);level.getDataStorage().set("snowyrails_train",oldTrain);}
        pass(h,"checkpointRequiresWorkingHeatAndDoesNotOverwriteLaterBed");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void difficultyChoiceControlsSurvivalSettingsAndNestedCampfireDensity(GameTestHelper h){
        int easy=0,normal=0,hard=0;
        for(int x=-32;x<32;x++){
            boolean e=CampaignCampfires.includes(net.minecraft.world.Difficulty.EASY,x,19);
            boolean n=CampaignCampfires.includes(net.minecraft.world.Difficulty.NORMAL,x,19);
            boolean d=CampaignCampfires.includes(net.minecraft.world.Difficulty.HARD,x,19);
            check(e&&(!d||n),"hard warming stop absent from easier mode");
            if(e)easy++;if(n)normal++;if(d)hard++;
        }
        check(easy==64&&normal==48&&hard==16,"optional campfire density not 4:3:1");
        for(var difficulty:new net.minecraft.world.Difficulty[]{net.minecraft.world.Difficulty.EASY,net.minecraft.world.Difficulty.NORMAL,net.minecraft.world.Difficulty.HARD}){
            var settings=SurvivalWorldSetup.settings("difficulty test",difficulty);
            check(settings.difficulty()==difficulty&&settings.gameType()==GameType.SURVIVAL&&!settings.allowCommands(),"selected difficulty lost or creative/commands enabled");
        }
        pass(h,"difficultyChoiceControlsSurvivalSettingsAndNestedCampfireDensity");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void engineerHintCompletionIsPerPlayerPersistentAndNotGrantedByLogin(GameTestHelper h){
        var first=player(h);var second=player(h);
        try{
            WorkbenchOnboarding.login(new PlayerEvent.PlayerLoggedInEvent(first));
            check(!WorkbenchOnboarding.visited(first),"login completed engineer tutorial");
            WorkbenchOnboarding.opened(first);
            check(WorkbenchOnboarding.visited(first)&&!WorkbenchOnboarding.visited(second),"engineer completion leaked to another player");
            var saved=first.getPersistentData().copy();second.getPersistentData().merge(saved);
            check(WorkbenchOnboarding.visited(second),"engineer completion missing persistent NBT");
        }finally{first.discard();second.discard();}
        pass(h,"engineerHintCompletionIsPerPlayerPersistentAndNotGrantedByLogin");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void particleAdvectionKeepsSteamRelativeDuringAccelerationReverseAndStop(GameTestHelper h){
        var anchor=new org.joml.Vector3d(10,64,20);var particle=new org.joml.Vector3d(10,65,20);
        for(double dz:new double[]{.1,.3,.7,.7,0,0,-.2,-.7,0}){
            var next=new org.joml.Vector3d(anchor).add(0,0,dz);
            particle=com.snowyrails.train.ParticleAdvection.carry(particle,anchor,next);
            check(Math.abs(particle.x-next.x)<1e-9&&Math.abs(particle.z-next.z)<1e-9&&Math.abs(particle.y-next.y-1)<1e-9,"steam left its source or accumulated velocity");
            anchor=next;
        }
        check(CampaignCampfires.towerPatrolFloors(net.minecraft.world.Difficulty.NORMAL).length==6
                &&CampaignCampfires.villagePatrolCount(net.minecraft.world.Difficulty.NORMAL)==8,"normal patrol pressure not reduced");
        pass(h,"particleAdvectionKeepsSteamRelativeDuringAccelerationReverseAndStop");
    }

}
