package com.snowyrails.world.gen;

import com.snowyrails.train.TrainTravelLimits;
import com.snowyrails.world.*;
import com.snowyrails.progression.ProgressionSavedData;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainTravelLimitsGameTests {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper helper,String name){helper.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}

    @GameTest(template="empty",timeoutTicks=100)
    public static void sweptTravelLimitsStopBeforeForwardAndReverseEnds(GameTestHelper helper){
        check(TrainTravelLimits.intersects(92.9,93.6,93,105),"approach boundary crossed undetected");
        check(TrainTravelLimits.intersects(90,110,93,105),"entire approach window skipped");
        check(TrainTravelLimits.intersects(110,90,93,105),"reverse segment not normalized");
        check(!TrainTravelLimits.intersects(90,92.9,93,105)&&!TrainTravelLimits.intersects(105.1,110,93,105),"non-intersecting interval blocked");
        check(!TrainTravelLimits.intersects(Double.NaN,100,93,105)&&!TrainTravelLimits.intersects(90,100,105,93),"invalid interval accepted");
        check(TrainTravelLimits.reachesForwardEnd(95.5,14,100),"next-tick forward end crossing missed");
        check(!TrainTravelLimits.reachesForwardEnd(95,14,100)&&!TrainTravelLimits.reachesForwardEnd(99,-4,100),"forward limit prevents retreat");
        check(TrainTravelLimits.reachesRearEnd(4.1,-4,0),"next-tick rear end crossing missed");
        check(!TrainTravelLimits.reachesRearEnd(4.3,-4,0)&&!TrainTravelLimits.reachesRearEnd(1,14,0),"rear limit prevents forward escape");
        pass(helper,"sweptTravelLimitsStopBeforeForwardAndReverseEnds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void actualGateLookupHonorsSweptApproachStageAndReload(GameTestHelper helper){
        var level=helper.getLevel();var oldRoute=RouteSavedData.get(level);var oldProgress=ProgressionSavedData.get(level);
        var route=new RouteSavedData();route.reset(0,180,1000,level.getSeed(),false);
        level.getDataStorage().set("snowyrails_route",route);
        try{
            for(int stage=0;stage<=3;stage++){
                var tag=new CompoundTag();tag.putInt("StageLevel",stage);
                var progress=ProgressionSavedData.load(tag);level.getDataStorage().set("snowyrails_progression",progress);
                for(var gate:RouteConstants.GATES){
                    double z=gate.worldZ(route.getOriginZ());boolean locked=stage<gate.requiredStage();
                    check((RouteManager.findBlockingGate(level,z-7.1,z-6.4)!=null)==locked,"swept approach stage mismatch "+stage+"/"+gate.number());
                    check(RouteManager.findBlockingGate(level,z-8,z-7.1)==null,"premature gate stop");
                    check(RouteManager.findBlockingGate(level,z+6,z+7)==null,"past gate stop");
                    check((RouteManager.findBlockingGate(level,z)!=null)==locked,"legacy point lookup changed");
                }
                level.getDataStorage().set("snowyrails_progression",ProgressionSavedData.load(progress.save(new CompoundTag())));
                level.getDataStorage().set("snowyrails_route",RouteSavedData.load(route.save(new CompoundTag())));
                var first=RouteConstants.GATES.get(0);double z=first.worldZ(route.getOriginZ());
                check((RouteManager.findBlockingGate(level,z-8,z+6)!=null)==(stage==0),"persisted stage/swept gate result changed");
            }
        }finally{level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);}
        pass(helper,"actualGateLookupHonorsSweptApproachStageAndReload");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void sweptAvalancheLookupRetainsVictoryAndOutsideWindowGuards(GameTestHelper helper){
        var level=helper.getLevel();var route=new RouteSavedData();route.reset(23_000_000,180,23_000_000,level.getSeed(),false);
        double z=YetiEncounter.driftWorldZ(route.getOriginZ());
        check(!YetiEncounter.isTrackBlocked(level,route,z-19,z-18.1),"avalanche blocks before approach");
        check(YetiEncounter.isTrackBlocked(level,route,z-18.1,z-17.4),"swept avalanche approach failed unloaded fail-closed guard");
        check(!YetiEncounter.isTrackBlocked(level,route,z+100,z+101),"avalanche blocks beyond encounter");
        route.markYetiDefeated();
        check(!YetiEncounter.isTrackBlocked(level,route,z-18.1,z-17.4),"victory still blocks swept approach");
        var restored=RouteSavedData.load(route.save(new CompoundTag()));
        check(!YetiEncounter.isTrackBlocked(level,restored,z-19,z+100),"saved victory lost in swept query");
        check(!YetiEncounter.isTrackBlocked(level,new RouteSavedData(),z,z),"uninitialized encounter blocked");
        pass(helper,"sweptAvalancheLookupRetainsVictoryAndOutsideWindowGuards");
    }
}
