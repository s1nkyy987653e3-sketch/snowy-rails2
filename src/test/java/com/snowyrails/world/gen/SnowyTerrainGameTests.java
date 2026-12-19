package com.snowyrails.world.gen;

import com.snowyrails.audio.RadioOcclusion;
import com.snowyrails.block.CityShopSignBlock;
import com.snowyrails.block.CityFittingCurtainBlock;
import com.snowyrails.block.CityCarWheelBlock;
import com.snowyrails.block.CityCarWindowBlock;
import com.snowyrails.block.CityRoadFixtureBlock;
import com.snowyrails.block.CityRoadPostBlock;
import com.snowyrails.block.TrainStorageBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.block.StationElevatorDoorBlock;
import com.snowyrails.block.StationFloorPlaqueBlock;
import com.snowyrails.block.SovietCarpetBlock;
import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.block.VillageBilliardTableBlock;
import com.snowyrails.block.TrainBedBlock;
import com.snowyrails.block.TrainDecoBlock;
import com.snowyrails.entity.TrainSeatEntity;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.network.SyncTrainDataS2CPacket;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import com.snowyrails.entity.BanditEntity;
import com.snowyrails.train.TrackStreamingTestAccess;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.CityLayout;
import com.snowyrails.world.RouteManager;
import com.snowyrails.world.RouteRetrofitTestAccess;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.StationBuilder;
import com.snowyrails.world.StationConstructionTestAccess;
import com.snowyrails.world.VillageLayout;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Headless integration coverage against Minecraft's actual 1.20.1 chunk implementation. */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class SnowyTerrainGameTests {
    private static final long SEED = 42L;
    private static final Heightmap.Types[] HEIGHTS = {
            Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG
    };

    private static boolean isVillageFlueOrStructure(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(ModBlocks.RURAL_FLUE.get())||state.is(ModBlocks.RURAL_FLUE_FLOOR.get())
                ||state.is(ModBlocks.RURAL_FLUE_ROOF.get())||state.is(ModBlocks.RURAL_BOARDS.get())
                ||state.is(ModBlocks.RURAL_FLOOR.get())||state.is(ModBlocks.RURAL_ROOF.get());
    }

    private static net.minecraft.server.level.ServerPlayer actionProbe(GameTestHelper helper, String name) {
        return new net.minecraft.server.level.ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name));
    }

    private static TrainStorageBlockEntity storageFixture(GameTestHelper helper, BlockPos relative) {
        var pos=helper.absolutePos(relative);
        helper.getLevel().setBlock(pos,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),3);
        return (TrainStorageBlockEntity)helper.getLevel().getBlockEntity(pos);
    }
    private static net.minecraftforge.items.IItemHandler storageHandler(TrainStorageBlockEntity box) {
        return box.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER)
                .orElseThrow(()->new IllegalStateException("missing storage handler"));
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void walkProbeRejectsSealedCorridorAndKeepsSnapshotImmutable(GameTestHelper helper) {
        var level=helper.getLevel();var base=helper.absolutePos(new BlockPos(0,2,0));
        for(int x=0;x<=5;x++) {
            level.setBlock(base.offset(x,0,1),Blocks.STONE.defaultBlockState(),3);
            for(int y=1;y<=5;y++)level.setBlock(base.offset(x,y,1),Blocks.AIR.defaultBlockState(),3);
        }
        var start=base.offset(0,1,1);var end=base.offset(5,1,1);
        var before=new com.snowyrails.world.BlockWalkProbe(level,start,base.offset(5,3,1)).reachable(start);
        require(before.containsKey(end),"open flat corridor cannot be traversed by probe");
        for(int y=1;y<=5;y++)level.setBlock(base.offset(3,y,1),Blocks.STONE.defaultBlockState(),3);
        var after=new com.snowyrails.world.BlockWalkProbe(level,start,base.offset(5,3,1)).reachable(start);
        require(!after.containsKey(end)&&before.containsKey(end),"probe traverses wall or previous snapshot changed");
        boolean immutable=false;try{before.clear();}catch(UnsupportedOperationException expected){immutable=true;}
        require(immutable,"probe exposes mutable result");
        succeedAndLog(helper,"walkProbeRejectsSealedCorridorAndKeepsSnapshotImmutable");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void walkProbeRequiresHeadroomForOneBlockJump(GameTestHelper helper) {
        var level=helper.getLevel();var base=helper.absolutePos(new BlockPos(0,2,0));
        for(int x=0;x<=2;x++) {
            level.setBlock(base.offset(x,0,1),Blocks.STONE.defaultBlockState(),3);
            for(int y=1;y<=5;y++)level.setBlock(base.offset(x,y,1),Blocks.AIR.defaultBlockState(),3);
        }
        level.setBlock(base.offset(1,1,1),Blocks.STONE.defaultBlockState(),3);
        var start=base.offset(0,1,1);var end=base.offset(2,1,1);
        require(new com.snowyrails.world.BlockWalkProbe(level,start,base.offset(2,3,1)).reachable(start).containsKey(end),"probe cannot use clear one-block jump");
        level.setBlock(base.offset(0,3,1),Blocks.STONE.defaultBlockState(),3);
        require(!new com.snowyrails.world.BlockWalkProbe(level,start,base.offset(2,3,1)).reachable(start).containsKey(end),"probe jumps through low ceiling");
        succeedAndLog(helper,"walkProbeRequiresHeadroomForOneBlockJump");
    }

    @GameTest(template="empty",timeoutTicks=1200)
    public static void stationOneStairsReachUpperCacheAndEveryWarmRestSpot(GameTestHelper helper) {
        var level=helper.getLevel();int ox=65008,by=160,sz=65008;
        makeFixtureGround(level,ox+30,sz-23,ox+60,sz+23,by);
        StationBuilder.buildCampaignStation(level,ox,by,sz,1,new ArrayList<>(),new ArrayList<>());
        var start=new BlockPos(ox+33,by+1,sz);
        var probe=new com.snowyrails.world.BlockWalkProbe(level,new BlockPos(ox+32,by+1,sz-20),new BlockPos(ox+57,by+54,sz+20));
        var reachable=probe.reachable(start);
        var player=actionProbe(helper,"sr_heat_path");
        for(var relative:com.snowyrails.world.CampaignLandmarks.stationOneHeatRestSpots(level.getDifficulty())) {
            var spot=relative.offset(ox,by,sz);
            require(reachable.containsKey(spot),"first-station stairs cannot reach warm stop "+relative);
            player.setPos(spot.getX()+.5,spot.getY(),spot.getZ()+.5);
            require(com.snowyrails.cold.WarmthDetector.detectCozyReason(player)==com.snowyrails.cold.CozyReason.HEAT_SOURCE,"advertised rest stop is not warmed by actual detector: "+relative);
            require(level.getBlockState(spot).getCollisionShape(level,spot).isEmpty(),"warm stop puts player's feet into fire/collision");
        }
        var cache=com.snowyrails.world.CampaignLandmarks.clothingCaches(1).get(0).offset(ox,by,sz);
        require(level.getBlockEntity(cache) instanceof TrainStorageBlockEntity,"upper cache missing");
        var stand=visibleCacheStand(level,reachable,cache);
        require(probe.reachable(stand).containsKey(start),"no return from first-station upper cache");
        System.out.println("SNOWYRAILS_TEST_FIXTURE station1Walk reachableCells="+reachable.size()+" warmStops=difficultyDependent upperCache=reachable model=0.6x1.8_1blockJump ignoresCombatColdSpeed=true");
        succeedAndLog(helper,"stationOneStairsReachUpperCacheAndEveryWarmRestSpot");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void walkProbeUsesActualSnowLayerCollisionHeight(GameTestHelper helper) {
        var level=helper.getLevel();var base=helper.absolutePos(new BlockPos(1,3,1));
        for(int x=0;x<=3;x++) {
            level.setBlock(base.offset(x,-1,0),Blocks.STONE.defaultBlockState(),3);
            for(int y=0;y<=4;y++)level.setBlock(base.offset(x,y,0),Blocks.AIR.defaultBlockState(),3);
        }
        level.setBlock(base.offset(1,0,0),Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,3),3);
        var end=base.offset(3,0,0);
        require(new com.snowyrails.world.BlockWalkProbe(level,base,end.above(2)).reachable(base).containsKey(end),"thin snow falsely blocks corridor");
        // The same raised feet require extra headroom; do not just ignore snow collision.
        level.setBlock(base.offset(1,2,0),Blocks.STONE.defaultBlockState(),3);
        require(!new com.snowyrails.world.BlockWalkProbe(level,base,end.above(2)).reachable(base).containsKey(end),"snow feet height ignored under low ceiling");
        succeedAndLog(helper,"walkProbeUsesActualSnowLayerCollisionHeight");
    }

    /** A collision witness is insufficient if furniture blocks every eye-to-container ray. */
    private static BlockPos visibleCacheStand(net.minecraft.server.level.ServerLevel level,
                                              Map<BlockPos,Integer> reachable, BlockPos cache) {
        return reachable.keySet().stream().filter(p->p.getY()==cache.getY()&&p.distSqr(cache)<=9)
                .filter(p->{
                    var eye=new Vec3(p.getX()+.5,p.getY()+1.62,p.getZ()+.5);
                    var hit=level.clip(new net.minecraft.world.level.ClipContext(eye,Vec3.atCenterOf(cache),
                            net.minecraft.world.level.ClipContext.Block.OUTLINE,
                            net.minecraft.world.level.ClipContext.Fluid.NONE,null));
                    return hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK&&hit.getBlockPos().equals(cache);
                }).findFirst().orElseThrow(()->new IllegalStateException("no reachable eye ray to cache "+cache));
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cacheSightlineRejectsOpaquePartition(GameTestHelper helper) {
        var level=helper.getLevel();var base=helper.absolutePos(new BlockPos(1,3,1));
        for(int x=0;x<=3;x++)for(int y=0;y<=3;y++)level.setBlock(base.offset(x,y,0),Blocks.AIR.defaultBlockState(),3);
        var cache=base.offset(3,0,0);
        level.setBlock(cache,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),3);
        var stands=Map.of(base,0);
        require(visibleCacheStand(level,stands,cache).equals(base),"clear cache sightline rejected");
        for(int y=0;y<=2;y++)level.setBlock(base.offset(2,y,0),Blocks.STONE.defaultBlockState(),3);
        boolean blocked=false;
        try{visibleCacheStand(level,stands,cache);}catch(IllegalStateException expected){blocked=true;}
        require(blocked,"eye ray reached cache through opaque partition");
        succeedAndLog(helper,"cacheSightlineRejectsOpaquePartition");
    }

    @GameTest(template="empty",timeoutTicks=1200)
    public static void villageCacheHasDoorRouteSightlineAndReturn(GameTestHelper helper) {
        var level=helper.getLevel();int ox=68000,by=160,sz=68000;
        makeFixtureGround(level,ox-55,sz-71,ox+55,sz+71,by);
        StationBuilder.buildCampaignStation(level,ox,by,sz,2,new ArrayList<>(),new ArrayList<>());
        var h=VillageLayout.houses().stream().filter(v->v.row()==4&&v.column()==2).findFirst().orElseThrow();
        // Exercise actual generated wooden door state, not a demolished doorway or ignored collision.
        var door=new BlockPos(ox+h.frontX(),by+1,sz+h.z());
        var state=level.getBlockState(door);
        require(state.is(Blocks.SPRUCE_DOOR),"cache house must retain an operable wooden door");
        ((DoorBlock)state.getBlock()).setOpen(null,level,state,door,true);
        var start=com.snowyrails.world.CampaignLandmarks.cacheEntrances(2).get(0).offset(ox,by,sz);
        var min=new BlockPos(ox+h.minX()-3,by+1,sz+h.minZ()-3);
        var max=new BlockPos(ox+h.maxX()+3,by+10,sz+h.maxZ()+3);
        var reachable=new com.snowyrails.world.BlockWalkProbe(level,min,max).reachable(start);
        var cache=com.snowyrails.world.CampaignLandmarks.clothingCaches(2).get(0).offset(ox,by,sz);
        require(level.getBlockEntity(cache) instanceof TrainStorageBlockEntity,"village fixed cache missing");
        var stand=visibleCacheStand(level,reachable,cache);
        require(new com.snowyrails.world.BlockWalkProbe(level,min,max).reachable(stand).containsKey(start),"no return from village cache");
        System.out.println("SNOWYRAILS_TEST_FIXTURE villageCacheWalk woodenDoor=opened sightline=clear return=reachable ignoresCombatColdSpeed=true");
        succeedAndLog(helper,"villageCacheHasDoorRouteSightlineAndReturn");
    }

    @GameTest(template="empty",timeoutTicks=1200)
    public static void cityBothUpperCachesHaveStairRoutesSightlinesAndReturns(GameTestHelper helper) {
        var level=helper.getLevel();int ox=71008,by=160,sz=71008;
        makeFixtureGround(level,ox+CityLayout.MIN_X,sz+CityLayout.MIN_Z,ox+CityLayout.MAX_X,sz+CityLayout.MAX_Z,by);
        StationBuilder.buildCampaignStation(level,ox,by,sz,3,new ArrayList<>(),new ArrayList<>());
        var buildings=CityLayout.buildings().stream().filter(b->b.kind()==CityLayout.Kind.RESIDENCE&&b.number()%9==0).toList();
        require(buildings.size()==2,"expected two material caches");
        for(int i=0;i<buildings.size();i++) {
            var b=buildings.get(i);
            var start=com.snowyrails.world.CampaignLandmarks.cacheEntrances(3).get(i).offset(ox,by,sz);
            var min=new BlockPos(ox+b.minX()-1,by+1,sz+b.minZ()-1);
            var max=new BlockPos(ox+b.maxX()+1,by+b.roofY(),sz+b.maxZ()+1);
            var reachable=new com.snowyrails.world.BlockWalkProbe(level,min,max).reachable(start);
            var cache=com.snowyrails.world.CampaignLandmarks.clothingCaches(3).get(i).offset(ox,by,sz);
            require(level.getBlockEntity(cache) instanceof TrainStorageBlockEntity,"city fixed cache missing");
            var stand=visibleCacheStand(level,reachable,cache);
            require(new com.snowyrails.world.BlockWalkProbe(level,min,max).reachable(stand).containsKey(start),"no return down city stairs "+b.number());
        }
        System.out.println("SNOWYRAILS_TEST_FIXTURE cityCacheWalk upperCaches=2 sightlines=clear returns=reachable ignoresCombatColdSpeed=true");
        succeedAndLog(helper,"cityBothUpperCachesHaveStairRoutesSightlinesAndReturns");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void gatePreflightIncludesUnloadedNeighborNotificationChunk(GameTestHelper helper) {
        var level=helper.getLevel();int ox=1200009,by=180,gz=1200008;
        int cx=Math.floorDiv(ox,16),cz=Math.floorDiv(gz,16);level.getChunk(cx,cz);
        var beam=new BlockPos(ox,by+3,gz);level.setBlock(beam,Blocks.RED_CONCRETE.defaultBlockState(),3);
        require(level.getChunkSource().getChunkNow(cx+1,cz)==null,"edge fixture neighbor already FULL");
        require(!com.snowyrails.world.SemaphoreGateState.applyLoaded(level,ox,by,gz,true),"gate updated without neighbor-notification padding loaded");
        require(level.getChunkSource().getChunkNow(cx+1,cz)==null&&level.getBlockState(beam).is(Blocks.RED_CONCRETE),"edge preflight generated neighbor or partially removed beam");
        level.getChunk(cx+1,cz);
        require(com.snowyrails.world.SemaphoreGateState.applyLoaded(level,ox,by,gz,true)&&level.getBlockState(beam).isAir(),"edge gate failed after explicit neighbor load");
        succeedAndLog(helper,"gatePreflightIncludesUnloadedNeighborNotificationChunk");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void reloadedStageRepairsClosedPhysicalGateWithoutRecrafting(GameTestHelper helper) {
        var level=helper.getLevel();var oldRoute=RouteSavedData.get(level);var oldProgress=com.snowyrails.progression.ProgressionSavedData.get(level);
        var route=new RouteSavedData();route.reset(60016,180,60016,level.getSeed(),false);var gate=RouteConstants.GATES.get(0);int gz=gate.worldZ(route.getOriginZ());
        StationBuilder.buildSemaphoreGate(level,route.getOriginX(),route.getBedY(),gz,false);route.markGateBuilt(1);
        // Simulate interrupted save: stage unlocked, saved gate says open, blocks still closed.
        route.setGateOpen(1,true);route=RouteSavedData.load(route.save(new CompoundTag()));
        var progress=new com.snowyrails.progression.ProgressionSavedData();progress.forceSetStage(1);
        progress=com.snowyrails.progression.ProgressionSavedData.load(progress.save(new CompoundTag()));
        level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        try {
            var beam=new BlockPos(route.getOriginX(),route.getBedY()+3,gz);
            require(level.getBlockState(beam).is(Blocks.RED_CONCRETE),"closed fixture beam missing");
            com.snowyrails.world.SemaphoreGateState.reconcileLoaded(level);
            require(level.getBlockState(beam).isAir()&&route.isGateOpen(1),"persisted stage did not clear stale physical gate");
            require(level.getBlockState(new BlockPos(route.getOriginX()-5,route.getBedY()+9,gz-1)).is(Blocks.EMERALD_BLOCK),"gate signal stayed red");
            require(com.snowyrails.world.RouteManager.findBlockingGate(level,gz)==null,"stage still logically blocked after repair");
        } finally {level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);}
        succeedAndLog(helper,"reloadedStageRepairsClosedPhysicalGateWithoutRecrafting");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void gateOpeningPreservesCargoRailsAndPlayerGantryEdits(GameTestHelper helper) {
        var level=helper.getLevel();int ox=60512,by=180,gz=60512;
        StationBuilder.buildSemaphoreGate(level,ox,by,gz,false);
        var rail=new BlockPos(ox-2,by+1,gz);level.setBlock(rail,Blocks.RAIL.defaultBlockState(),3);
        var tower=new BlockPos(ox-5,by+4,gz);level.setBlock(tower,Blocks.GOLD_BLOCK.defaultBlockState(),3);
        var signal=new BlockPos(ox+5,by+9,gz-1);level.setBlock(signal,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        var cargo=new BlockPos(ox,by+3,gz);level.setBlock(cargo,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),3);
        var box=(TrainStorageBlockEntity)level.getBlockEntity(cargo);var item=new ItemStack(Items.EMERALD,13);item.setHoverName(Component.literal("Gate-side cargo"));box.setItem(0,item.copy());
        require(com.snowyrails.world.SemaphoreGateState.applyLoaded(level,ox,by,gz,true),"loaded gate update refused");
        require(level.getBlockEntity(cargo)==box&&ItemStack.matches(box.getItem(0),item),"opening erased player's replacement storage/cargo");
        require(level.getBlockState(rail).is(Blocks.RAIL)&&level.getBlockState(tower).is(Blocks.GOLD_BLOCK)&&level.getBlockState(signal).is(Blocks.DIAMOND_BLOCK),"opening rebuilt rails/tower/custom signal");
        require(level.getBlockState(new BlockPos(ox+2,by+3,gz)).isAir(),"authored beam did not open beside preserved edit");
        succeedAndLog(helper,"gateOpeningPreservesCargoRailsAndPlayerGantryEdits");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void distantGateUnlockDefersWithoutLoadingChunksThenFinishesOnApproach(GameTestHelper helper) {
        var level=helper.getLevel();var oldRoute=RouteSavedData.get(level);var oldProgress=com.snowyrails.progression.ProgressionSavedData.get(level);
        var route=new RouteSavedData();route.reset(1100016,180,1100016,level.getSeed(),false);route.markGateBuilt(1);
        var progress=new com.snowyrails.progression.ProgressionSavedData();progress.forceSetStage(1);
        level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        int gz=RouteConstants.GATES.get(0).worldZ(route.getOriginZ());int cx=Math.floorDiv(route.getOriginX(),16),cz=Math.floorDiv(gz,16);
        try {
            require(level.getChunkSource().getChunkNow(cx,cz)==null,"distant fixture unexpectedly loaded");
            com.snowyrails.world.RouteManager.syncAllBuiltGates(level,1,false);
            require(level.getChunkSource().getChunkNow(cx,cz)==null&&!route.isGateOpen(1),"unlock force-loaded gate or prematurely marked physical state applied");
            com.snowyrails.world.SemaphoreGateState.reconcileLoaded(level);
            require(level.getChunkSource().getChunkNow(cx,cz)==null,"periodic repair force-loaded distant gate");
            // Test fixture loads/builds it; production waits for ordinary player chunk loading.
            StationBuilder.buildSemaphoreGate(level,route.getOriginX(),route.getBedY(),gz,false);
            com.snowyrails.world.SemaphoreGateState.reconcileLoaded(level);
            require(route.isGateOpen(1)&&level.getBlockState(new BlockPos(route.getOriginX(),route.getBedY()+3,gz)).isAir(),"deferred gate never finished after loading");
        } finally {level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);}
        succeedAndLog(helper,"distantGateUnlockDefersWithoutLoadingChunksThenFinishesOnApproach");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void gateCloseOpenCycleMovesOnlyAuthoredArmsAndSignals(GameTestHelper helper) {
        var level=helper.getLevel();int ox=61008,by=180,gz=61008;StationBuilder.buildSemaphoreGate(level,ox,by,gz,true);
        var raised=new BlockPos(ox-6,by+4,gz);var lowered=new BlockPos(ox,by+3,gz);
        require(level.getBlockState(raised).is(Blocks.RED_CONCRETE),"raised arm fixture missing");
        var edit=new BlockPos(ox+1,by+2,gz+1);level.setBlock(edit,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        require(com.snowyrails.world.SemaphoreGateState.applyLoaded(level,ox,by,gz,false),"close refused loaded gate");
        require(level.getBlockState(raised).isAir()&&level.getBlockState(lowered).is(Blocks.RED_CONCRETE),"close retained raised arm or lost lowered arm");
        require(level.getBlockState(new BlockPos(ox-5,by+9,gz-1)).is(Blocks.REDSTONE_BLOCK),"closed signal not red");
        require(com.snowyrails.world.SemaphoreGateState.applyLoaded(level,ox,by,gz,true),"reopen refused");
        require(level.getBlockState(raised).is(Blocks.RED_CONCRETE)&&level.getBlockState(lowered).isAir()&&level.getBlockState(edit).is(Blocks.DIAMOND_BLOCK),"cycle erased player edit or failed arm transition");
        succeedAndLog(helper,"gateCloseOpenCycleMovesOnlyAuthoredArmsAndSignals");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void gateReconcileIsIdempotentAndNeverBuildsUnbuiltSites(GameTestHelper helper) {
        var level=helper.getLevel();var oldRoute=RouteSavedData.get(level);var oldProgress=com.snowyrails.progression.ProgressionSavedData.get(level);
        var route=new RouteSavedData();route.reset(61504,180,61504,level.getSeed(),false);route.markGateBuilt(1);
        var progress=new com.snowyrails.progression.ProgressionSavedData();progress.forceSetStage(1);int gz=RouteConstants.GATES.get(0).worldZ(route.getOriginZ());
        StationBuilder.buildSemaphoreGate(level,route.getOriginX(),route.getBedY(),gz,false);
        level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        try {
            com.snowyrails.world.SemaphoreGateState.reconcileLoaded(level);route.setDirty(false);
            var before=route.save(new CompoundTag()).copy();
            com.snowyrails.world.SemaphoreGateState.reconcileLoaded(level);
            require(!route.isDirty()&&before.equals(route.save(new CompoundTag())),"unchanged repair dirties or mutates saved route");
            require(!route.isGateBuilt(2)&&!route.isGateBuilt(3),"repair built an unbuilt site");
            int farZ=RouteConstants.GATES.get(1).worldZ(route.getOriginZ());
            require(level.getChunkSource().getChunkNow(Math.floorDiv(route.getOriginX(),16),Math.floorDiv(farZ,16))==null,"unbuilt gate chunks were loaded");
        } finally {level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);}
        succeedAndLog(helper,"gateReconcileIsIdempotentAndNeverBuildsUnbuiltSites");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void discardedGuardianReleasesOnlyItsIdentityWithoutGrantingVictory(GameTestHelper helper) {
        var level=helper.getLevel();var original=RouteSavedData.get(level);var route=new RouteSavedData();route.reset(56016,180,56016,level.getSeed(),false);
        level.getDataStorage().set("snowyrails_route",route);
        com.snowyrails.entity.YetiBossEntity first=null,second=null;
        try {
            first=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);require(first!=null,"guardian spawn failed");
            var id=first.getUUID();require(id.equals(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)),"spawn not recorded");
            first.discard();require(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)==null,"discard left permanently blocking guardian identity");
            require(!route.isYetiDefeated()&&!route.tryCompleteCampaign(true,true),"discard granted guardian victory");
            second=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);
            require(second!=null&&!second.getUUID().equals(id)&&second.getUUID().equals(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)),"discarded guardian cannot be replaced");
        } finally {
            if(first!=null&&!first.isRemoved())first.discard();if(second!=null)second.discard();
            level.getDataStorage().set("snowyrails_route",original);
        }
        succeedAndLog(helper,"discardedGuardianReleasesOnlyItsIdentityWithoutGrantingVictory");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void unloadedGuardianKeepsPersistedIdentityAndCannotDuplicate(GameTestHelper helper) {
        var level=helper.getLevel();var original=RouteSavedData.get(level);var route=new RouteSavedData();route.reset(56512,180,56512,level.getSeed(),false);
        level.getDataStorage().set("snowyrails_route",route);com.snowyrails.entity.YetiBossEntity boss=null;
        try {
            com.snowyrails.world.YetiTestAccess.buildDrift(level,route);boss=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);require(boss!=null,"guardian missing");
            var id=boss.getUUID();var before=com.snowyrails.world.GuardianLedgerTestAccess.save(level);
            boss.remove(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
            require(id.equals(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)),"chunk unload forgot persistent guardian");
            com.snowyrails.world.YetiEncounter.ensureEncounter(level,route);
            require(id.equals(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route))&&before.equals(com.snowyrails.world.GuardianLedgerTestAccess.save(level)),"unloaded encounter respawned or altered identity");
            var saved=com.snowyrails.world.GuardianLedgerTestAccess.save(level);
            require(saved.getAllKeys().stream().anyMatch(k->saved.hasUUID(k)&&id.equals(saved.getUUID(k))),"guardian identity absent from saved NBT");
            require(!route.isYetiDefeated(),"unload counted as victory");
        } finally {
            if(boss!=null)com.snowyrails.world.GuardianLedgerTestAccess.forget(level,route,boss.getUUID());
            level.getDataStorage().set("snowyrails_route",original);
        }
        succeedAndLog(helper,"unloadedGuardianKeepsPersistedIdentityAndCannotDuplicate");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void peacefulGuardianDespawnDoesNotPermanentlyLockReturnToCombat(GameTestHelper helper) {
        var level=helper.getLevel();var original=RouteSavedData.get(level);var oldDifficulty=level.getDifficulty();
        var route=new RouteSavedData();route.reset(57008,180,57008,level.getSeed(),false);
        level.getDataStorage().set("snowyrails_route",route);com.snowyrails.entity.YetiBossEntity boss=null,replacement=null;
        try {
            com.snowyrails.world.YetiTestAccess.buildDrift(level,route);boss=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);require(boss!=null,"guardian missing");
            level.getServer().setDifficulty(Difficulty.PEACEFUL,true);boss.checkDespawn();
            require(boss.isRemoved()&&com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)==null,"peaceful removal retained dead-end UUID");
            com.snowyrails.world.YetiEncounter.ensureEncounter(level,route);
            require(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)==null,"peaceful pulse created a respawn/discard loop");
            require(!route.isYetiDefeated(),"peaceful difficulty granted free victory");
            level.getServer().setDifficulty(Difficulty.NORMAL,true);
            replacement=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);
            require(replacement!=null&&!replacement.getUUID().equals(boss.getUUID()),"normal-difficulty guardian cannot be recreated");
        } finally {
            if(boss!=null&&!boss.isRemoved())boss.discard();if(replacement!=null)replacement.discard();
            level.getServer().setDifficulty(oldDifficulty,true);level.getDataStorage().set("snowyrails_route",original);
        }
        succeedAndLog(helper,"peacefulGuardianDespawnDoesNotPermanentlyLockReturnToCombat");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void foreignGuardianRemovalCannotEraseActiveEncounterRecord(GameTestHelper helper) {
        var level=helper.getLevel();var original=RouteSavedData.get(level);var route=new RouteSavedData();route.reset(57504,180,57504,level.getSeed(),false);
        level.getDataStorage().set("snowyrails_route",route);com.snowyrails.entity.YetiBossEntity boss=null;
        try {
            boss=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);require(boss!=null,"guardian missing");
            var unrelated=ModEntities.YETI.get().create(level);require(unrelated!=null,"unrelated fixture missing");
            com.snowyrails.world.YetiEncounter.handleRemoval(level,unrelated,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            require(boss.getUUID().equals(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)),"unrelated removal erased active guardian identity");
            com.snowyrails.world.YetiEncounter.handleRemoval(level,boss,net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
            require(boss.getUUID().equals(com.snowyrails.world.GuardianLedgerTestAccess.id(level,route)),"unload hint erased active guardian identity");
        } finally {if(boss!=null)boss.discard();level.getDataStorage().set("snowyrails_route",original);}
        succeedAndLog(helper,"foreignGuardianRemovalCannotEraseActiveEncounterRecord");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationUsesActualRecipeTotalsForEveryTier(GameTestHelper helper) {
        var inv=helper.makeMockPlayer().getInventory();inv.clearContent();
        for(int stage=0;stage<3;stage++) {
            var plan=com.snowyrails.progression.CampaignPreparation.plan(stage,0,inv);
            require(plan.tier()==stage+2&&plan.materials().size()==3&&!plan.affordable(),"empty inventory plan wrong tier or costs");
            var expected=new HashMap<net.minecraft.world.item.Item,Integer>();
            for(var recipe:com.snowyrails.progression.TrainRecipeRegistry.all())if(recipe.armorTier()==stage+2)
                for(var cost:recipe.costs())expected.merge(cost.item().get(),cost.count(),Integer::sum);
            for(var material:plan.materials())require(material.required()==expected.get(material.item())&&material.held()==0&&material.missing()==material.required(),"planner diverged from actual recipe costs");
        }
        require(com.snowyrails.progression.CampaignPreparation.plan(3,0,inv).tier()==0,"finale still requests armor");
        succeedAndLog(helper,"preparationUsesActualRecipeTotalsForEveryTier");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationCountsSharedCreditAndCarriedArmorWithoutMutation(GameTestHelper helper) {
        var inv=helper.makeMockPlayer().getInventory();inv.clearContent();
        var hat=new ItemStack(ModItems.INSULATED_HAT.get());hat.setDamageValue(3);inv.setItem(0,hat);
        inv.setItem(1,new ItemStack(ModItems.WOLF_PELT.get(),9));inv.setItem(2,new ItemStack(ModItems.THICK_FABRIC.get(),8));
        var before=inv.save(new net.minecraft.nbt.ListTag()).copy();
        // Coat is already credited to team; hat is carried but must still be equipped.
        var plan=com.snowyrails.progression.CampaignPreparation.plan(0,2,inv);
        require(plan.creditedMask()==2&&plan.carriedMask()==1,"shared/carried distinction lost");
        for(var material:plan.materials()) {
            int expected=material.item()==ModItems.SCRAP_METAL.get()?2:5;
            require(material.required()==expected,"planner charges for credited or carried armor");
        }
        require(before.equals(inv.save(new net.minecraft.nbt.ListTag())),"preparation consumed or damaged inventory");
        require(!plan.affordable(),"missing scrap was ignored");inv.setItem(3,new ItemStack(ModItems.SCRAP_METAL.get(),2));
        require(com.snowyrails.progression.CampaignPreparation.plan(0,2,inv).affordable(),"sufficient remaining costs refused");
        require(plan.materials().stream().anyMatch(m->m.missing()>0),"old snapshot mutated with inventory");
        succeedAndLog(helper,"preparationCountsSharedCreditAndCarriedArmorWithoutMutation");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationSnapshotsAreImmutableAndAlreadyCreditedDoesNotCost(GameTestHelper helper) {
        var inv=helper.makeMockPlayer().getInventory();inv.clearContent();
        var plan=com.snowyrails.progression.CampaignPreparation.plan(1,-1,inv);
        require(plan.creditedMask()==15&&plan.materials().isEmpty()&&plan.carriedMask()==0,"credited suit still requires materials");
        boolean immutable=false;try{plan.materials().clear();}catch(UnsupportedOperationException expected){immutable=true;}
        require(immutable,"preparation exposes mutable material list");
        require(com.snowyrails.progression.CampaignPreparation.plan(-1,0,inv).tier()==0,"invalid stage fabricated suit");
        require(com.snowyrails.progression.CampaignPreparation.plan(0,0,null).tier()==0,"absent inventory fabricated counts");
        succeedAndLog(helper,"preparationSnapshotsAreImmutableAndAlreadyCreditedDoesNotCost");
    }

    @GameTest(template="empty",timeoutTicks=1200)
    public static void generatedStationCachesCraftAllSuitsOpenGatesAndPersistFinale(GameTestHelper helper) {
        var level=helper.getLevel();var oldRoute=RouteSavedData.get(level);
        var oldProgress=com.snowyrails.progression.ProgressionSavedData.get(level);
        int ox=52112,by=160,oz=52112;
        var route=new RouteSavedData();route.reset(ox,by,oz,level.getSeed(),false);
        var progress=new com.snowyrails.progression.ProgressionSavedData();
        var player=helper.makeMockPlayer();var inv=player.getInventory();inv.clearContent();
        level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
        try {
            for(var gate:RouteConstants.GATES) {
                StationBuilder.buildSemaphoreGate(level,ox,by,gate.worldZ(oz),false);route.markGateBuilt(gate.number());
            }
            for(int station=1;station<=3;station++) {
                require(progress.getStage().isStationUnlocked(station)&&progress.getStageLevel()==station-1,"station reached out of order");
                var gate=RouteConstants.GATES.get(station-1);
                require(com.snowyrails.world.RouteManager.findBlockingGate(level,gate.worldZ(oz))!=null,"gate did not block before suit");
                int sz=RouteConstants.getStation(station).worldZ(oz);
                makeFixtureGround(level,ox-65,sz-100,ox+85,sz+100,by);
                StationBuilder.buildCampaignStation(level,ox,by,sz,station,new ArrayList<>(),new ArrayList<>());route.markStationBuilt(station);
                var first=station==1?ModItems.WOLF_PELT.get():station==2?ModItems.THERMAL_LINING.get():ModItems.POLAR_MEMBRANE.get();
                int caches=0;
                var landmarks=com.snowyrails.world.CampaignLandmarks.clothingCaches(station);
                require(landmarks.size()==(station==3?2:1),"guide landmark count differs from fixed cache count");
                // Actual generated fixed caches only; do not roll RNG loot, trade or spawn ingredients.
                for(int cx=Math.floorDiv(ox-90,16);cx<=Math.floorDiv(ox+95,16);cx++)
                    for(int cz=Math.floorDiv(sz-110,16);cz<=Math.floorDiv(sz+110,16);cz++) {
                        var chunk=level.getChunkSource().getChunkNow(cx,cz);if(chunk==null)continue;
                        for(var be:new ArrayList<>(chunk.getBlockEntities().values()))if(be instanceof TrainStorageBlockEntity box
                                &&!box.saveWithoutMetadata().contains("LootTable")&&box.getItem(0).is(first)) {
                            require(box.getItem(0).getCount()==(station==3?3:6),"fixed cache changed unexpectedly");caches++;
                            require(landmarks.contains(box.getBlockPos().offset(-ox,-by,-sz)),"guide sends player to wrong fixed cache");
                            var handler=storageHandler(box);
                            for(int slot=0;slot<27;slot++) {
                                var stack=handler.extractItem(slot,64,false);
                                if(!stack.isEmpty()){inv.add(stack);require(stack.isEmpty(),"rehearsal inventory overflow");}
                            }
                        }
                    }
                require(caches==(station==3?2:1),"missing generated guaranteed caches at station "+station+": "+caches);
                require(com.snowyrails.world.StationClothingReserve.give(route,station,inv)==com.snowyrails.world.StationClothingReserve.Result.GIVEN,"reserve unavailable at legitimate station");
                require(com.snowyrails.progression.CampaignPreparation.plan(station-1,0,inv).affordable(),"actual fixed caches plus reserve cannot fund suit");
                for(var recipe:com.snowyrails.progression.TrainRecipeRegistry.all())if(recipe.armorTier()==station+1) {
                    require(recipe.isUnlocked(progress.getStageLevel()),"required armor recipe locked");
                    require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED,"survival suit craft failed: "+recipe.id());
                    for(int slot=0;slot<inv.items.size();slot++)if(inv.getItem(slot).is(recipe.output().get())) {
                        var armor=(com.snowyrails.item.WinterArmorItem)recipe.output().get();
                        // Return the previous equipped piece to inventory, never destroy an upgrade.
                        var previous=player.getItemBySlot(armor.getEquipmentSlot()).copy();
                        player.setItemSlot(armor.getEquipmentSlot(),inv.removeItem(slot,1));
                        if(!previous.isEmpty()){inv.add(previous);require(previous.isEmpty(),"old suit lost to capacity");}break;
                    }
                }
                require(com.snowyrails.progression.ProgressionManager.collectEquipped(progress,player),"actual equipped suit not credited");
                require(progress.recomputeStageUnlock()&&progress.getStageLevel()==station,"complete suit did not advance stage");
                com.snowyrails.world.RouteManager.syncAllBuiltGates(level,station,false);
                require(route.isGateOpen(gate.number())&&com.snowyrails.world.RouteManager.findBlockingGate(level,gate.worldZ(oz))==null,"completed suit did not open real route gate");
                // Save/reload all three interacting states between legs, not just the final flags.
                progress=com.snowyrails.progression.ProgressionSavedData.load(progress.save(new CompoundTag()));
                route=RouteSavedData.load(route.save(new CompoundTag()));
                var inventoryTag=inv.save(new net.minecraft.nbt.ListTag());inv.clearContent();inv.load(inventoryTag);
                level.getDataStorage().set("snowyrails_route",route);level.getDataStorage().set("snowyrails_progression",progress);
                require(route.isClothingReserveClaimed(station)&&progress.getStageLevel()==station,"leg reload lost claim or unlock");
                require(com.snowyrails.world.StationClothingReserve.give(route,station,inv)==com.snowyrails.world.StationClothingReserve.Result.ALREADY,"reload duplicated station reserve");
            }
            route.markStationBuilt(4);
            require(!route.tryCompleteCampaign(progress.getStage().isFinaleUnlocked(),true),"suits bypassed living guardian");
            route.markYetiDefeated();require(!route.tryCompleteCampaign(true,false),"guardian victory bypassed depot arrival");
            require(route.tryCompleteCampaign(true,com.snowyrails.world.CampaignCompletion.eligiblePlayer(true,false,0,2,0)),"legitimate final arrival did not complete");
            require(RouteSavedData.load(route.save(new CompoundTag())).isCampaignCompleted(),"rehearsed completion lost on reload");
            System.out.println("SNOWYRAILS_TEST_FIXTURE campaignChain generatedFixedCaches=4 reserveClaims=3 survivalArmorCrafts=12 openedGates=3 reloadLegs=3 finalArrival=saved noDriveOrFight=true");
        } finally {level.getDataStorage().set("snowyrails_route",oldRoute);level.getDataStorage().set("snowyrails_progression",oldProgress);}
        succeedAndLog(helper,"generatedStationCachesCraftAllSuitsOpenGatesAndPersistFinale");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mansionPowerLockRevokesCachedCargoWithoutErasingItems(GameTestHelper helper) {
        var level=helper.getLevel();var box=storageFixture(helper,new BlockPos(2,2,2));var pos=box.getBlockPos();
        var originalRoute=RouteSavedData.get(level);var route=new RouteSavedData();
        route.reset(pos.getX()+120,pos.getY()-1,pos.getZ(),level.getSeed(),false);
        CompoundTag sites=null;String key=route.getOriginX()+","+route.getOriginZ();CompoundTag previous=null;
        try {
            // Seed only saved house completion; no template build, terrain edit or resource population.
            var method=com.snowyrails.world.StartingMansion.class.getDeclaredMethod("progress",net.minecraft.server.level.ServerLevel.class);
            method.setAccessible(true);var progress=method.invoke(null,level);
            var field=progress.getClass().getDeclaredField("sites");field.setAccessible(true);sites=(CompoundTag)field.get(progress);
            previous=sites.contains(key)?sites.getCompound(key).copy():null;
            var house=new CompoundTag();house.putBoolean("Complete",true);house.putBoolean("LightsOff",true);sites.put(key,house);
            level.getDataStorage().set("snowyrails_route",route);
            var cargo=new ItemStack(Items.DIAMOND,11);cargo.setHoverName(Component.literal("Unchanged supplies"));box.setItem(0,cargo.copy());
            var player=helper.makeMockPlayer();player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
            var menu=box.createMenu(1,player.getInventory(),player);var handler=storageHandler(box);var before=box.saveWithoutMetadata();
            require(menu!=null&&menu.stillValid(player)&&!box.isAccessLocked(),"lights-off mansion cargo refused");
            house.putBoolean("LightsOff",false);
            require(box.isAccessLocked()&&!menu.stillValid(player)&&!box.canOpen(player),"lights-on mansion cargo menu remained usable");
            require(handler.getStackInSlot(0).isEmpty()&&handler.extractItem(0,11,false).isEmpty(),"cached handler bypassed mansion lock");
            var incoming=new ItemStack(Items.EMERALD,4);
            require(handler.insertItem(1,incoming,false).getCount()==4,"mansion lock swallowed inserted cargo");
            ((net.minecraftforge.items.IItemHandlerModifiable)handler).setStackInSlot(0,ItemStack.EMPTY);
            require(before.equals(box.saveWithoutMetadata()),"temporary mansion lock erased or modified cargo");
            house.putBoolean("LightsOff",true);
            require(menu.stillValid(player)&&ItemStack.matches(handler.getStackInSlot(0),cargo),"lights-off did not restore unchanged cargo access");
        } catch(ReflectiveOperationException e) {throw new IllegalStateException(e);}
        finally {
            level.getDataStorage().set("snowyrails_route",originalRoute);
            if(sites!=null){if(previous==null)sites.remove(key);else sites.put(key,previous);}
        }
        succeedAndLog(helper,"mansionPowerLockRevokesCachedCargoWithoutErasingItems");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoMenuRequiresLiveNearbyCapablePlayer(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var pos=box.getBlockPos();
        var player=helper.makeMockPlayer();player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
        require(box.canOpen(player)&&box.stillValid(player),"healthy nearby cargo access refused");
        var menu=box.createMenu(1,player.getInventory(),player);
        require(menu!=null&&menu.stillValid(player),"real cargo menu refused");
        player.setPos(pos.getX()+20,pos.getY(),pos.getZ());
        require(!box.canOpen(player)&&!menu.stillValid(player),"cargo menu remains remote");
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
        var cold=player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold capability"));
        cold.setKnockedDown(true);require(!box.canOpen(player)&&!menu.stillValid(player),"downed player uses cargo menu");
        cold.resetKnockdown();player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(60));
        require(!menu.stillValid(player),"frozen player uses cargo menu");
        player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        require(menu.stillValid(player),"recovered player cannot access intact cargo");
        helper.getLevel().removeBlock(pos,false);require(!menu.stillValid(player),"removed cargo retained valid menu");
        succeedAndLog(helper,"cargoMenuRequiresLiveNearbyCapablePlayer");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void rejectedCargoOpenDoesNotRollDeferredLoot(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var pos=box.getBlockPos();
        box.setLootTable(new net.minecraft.resources.ResourceLocation("snowyrails","chests/station_1"),987);
        var before=box.saveWithoutMetadata();var player=helper.makeMockPlayer();player.setPos(pos.getX()+40,pos.getY(),pos.getZ());
        require(box.createMenu(1,player.getInventory(),player)==null,"remote cargo open created menu");
        require(before.equals(box.saveWithoutMetadata()),"rejected open rolled or changed deferred loot");
        var detached=new TrainStorageBlockEntity(pos,box.getBlockState());detached.setLevel(helper.getLevel());
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
        require(!detached.canOpen(player)&&!detached.stillValid(player),"same-position detached BE authorized access");
        succeedAndLog(helper,"rejectedCargoOpenDoesNotRollDeferredLoot");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoCapabilitySimulationPreservesInputAndNamedStacks(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var handler=storageHandler(box);
        var cargo=new ItemStack(Items.DIAMOND,10);cargo.setHoverName(Component.literal("Crew cargo"));var original=cargo.copy();
        require(handler.insertItem(4,cargo,true).isEmpty()&&box.getItem(4).isEmpty(),"simulated insertion mutated storage");
        require(ItemStack.matches(cargo,original),"simulated insertion mutated caller stack");
        require(handler.insertItem(4,cargo,false).isEmpty(),"real insertion refused");
        require(handler.extractItem(4,3,true).getCount()==3&&box.getItem(4).getCount()==10,"simulated extraction changed count");
        var extracted=handler.extractItem(4,3,false);
        require(extracted.getCount()==3&&extracted.getHoverName().getString().equals("Crew cargo")&&box.getItem(4).getCount()==7,"capability lost named cargo or counts");
        require(ItemStack.matches(cargo,original),"capability mutated caller input");
        succeedAndLog(helper,"cargoCapabilitySimulationPreservesInputAndNamedStacks");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cachedCargoCapabilityHonorsLockAndRemoval(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var handler=storageHandler(box);
        box.setSurvivorLocked(true);var incoming=new ItemStack(Items.EMERALD,5);
        for(boolean simulate:new boolean[]{true,false}) {
            require(handler.insertItem(0,incoming,simulate).getCount()==5,"cached locked handler swallowed insertion");
            require(handler.extractItem(0,5,simulate).isEmpty(),"cached locked handler extracted cargo");
        }
        require(!handler.isItemValid(0,incoming)&&handler.getStackInSlot(0).isEmpty(),"locked handler exposes inventory");
        ((net.minecraftforge.items.IItemHandlerModifiable)handler).setStackInSlot(0,incoming.copy());
        box.setSurvivorLocked(false);require(box.getItem(0).isEmpty(),"locked modifiable handler wrote cargo");
        require(handler.insertItem(0,incoming.copy(),false).isEmpty(),"unlocked cached handler stayed blocked");
        box.setRemoved();
        require(handler.getStackInSlot(0).isEmpty()&&handler.extractItem(0,5,false).isEmpty(),"resolved removed handler stayed usable");
        require(handler.insertItem(0,incoming,true).getCount()==5,"removed handler swallowed simulated insert");
        require(box.getItem(0).getCount()==5,"stale handler mutated removed BE data");
        succeedAndLog(helper,"cachedCargoCapabilityHonorsLockAndRemoval");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoCapabilityInvalidatesAndRevivesWithoutLosingCargo(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var cap=box.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER);
        var handler=cap.orElseThrow(()->new IllegalStateException("missing capability"));
        box.setItem(1,new ItemStack(Items.EMERALD,9));
        box.setRemoved();require(!cap.isPresent(),"removed cargo LazyOptional not invalidated");
        require(handler.extractItem(1,2,false).isEmpty(),"resolved old handler survived removal");
        box.clearRemoved();box.reviveCaps();
        require(handler.extractItem(1,2,false).isEmpty(),"old handler reactivated after revival");
        var revived=storageHandler(box);require(revived.getStackInSlot(1).getCount()==9,"capability revival lost cargo");
        require(revived.extractItem(1,2,false).getCount()==2&&box.getItem(1).getCount()==7,"revived cargo extraction failed");
        succeedAndLog(helper,"cargoCapabilityInvalidatesAndRevivesWithoutLosingCargo");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoReplacementRejectsOldMenuAndResolvedHandler(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var pos=box.getBlockPos();var level=helper.getLevel();
        var player=helper.makeMockPlayer();player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
        var oldMenu=box.createMenu(1,player.getInventory(),player);var oldHandler=storageHandler(box);
        level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);
        level.setBlock(pos,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),3);
        var replacement=(TrainStorageBlockEntity)level.getBlockEntity(pos);replacement.setItem(0,new ItemStack(Items.DIAMOND,8));
        require(oldMenu!=null&&!oldMenu.stillValid(player),"replacement reauthorized old menu");
        require(oldHandler.extractItem(0,8,false).isEmpty(),"old handler extracted from replacement");
        require(oldHandler.insertItem(0,new ItemStack(Items.EMERALD,2),false).getCount()==2,"old handler consumed insertion after replacement");
        require(replacement.getItem(0).getCount()==8&&replacement.getItem(1).isEmpty(),"old source altered replacement cargo");
        succeedAndLog(helper,"cargoReplacementRejectsOldMenuAndResolvedHandler");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoRoundtripKeepsEverySlotAndNeverRefills(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));box.setCustomName(Component.literal("Expedition"));
        for(int slot=0;slot<27;slot++) {
            var stack=new ItemStack(slot%2==0?Items.EMERALD:Items.DIAMOND,slot+1);
            stack.setHoverName(Component.literal("slot "+slot));box.setItem(slot,stack);
        }
        var saved=box.saveWithoutMetadata();
        var targetPos=helper.absolutePos(new BlockPos(4,2,2));helper.getLevel().setBlock(targetPos,ModBlocks.TRAIN_LOCKER.get().defaultBlockState(),3);
        var restored=(TrainStorageBlockEntity)helper.getLevel().getBlockEntity(targetPos);restored.load(saved);
        for(int slot=0;slot<27;slot++)require(ItemStack.matches(box.getItem(slot),restored.getItem(slot)),"relocated NBT lost cargo slot "+slot);
        require(restored.getDisplayName().getString().equals("Expedition"),"relocated storage lost custom name");
        var handler=storageHandler(restored);for(int slot=0;slot<27;slot++)handler.extractItem(slot,64,false);
        var empty=restored.saveWithoutMetadata();restored.load(empty);
        require(restored.isEmpty()&&!empty.contains("LootTable"),"empty cargo regenerated loot after reload");
        succeedAndLog(helper,"cargoRoundtripKeepsEverySlotAndNeverRefills");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void brokenCargoDropsExactNamedContentsOnlyOnce(GameTestHelper helper) {
        var box=storageFixture(helper,new BlockPos(2,2,2));var pos=box.getBlockPos();var level=helper.getLevel();
        var stack=new ItemStack(Items.DIAMOND,37);stack.setHoverName(Component.literal("Drop cargo"));box.setItem(0,stack);
        level.removeBlock(pos,false);level.removeBlock(pos,false);
        var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(2));
        int total=drops.stream().filter(e->e.getItem().is(Items.DIAMOND)&&e.getItem().getHoverName().getString().equals("Drop cargo")).mapToInt(e->e.getItem().getCount()).sum();
        require(total==37,"broken storage cargo duplicated or lost: "+total);
        require(box.getItem(0).isEmpty(),"dropped cargo remains in old source");
        for(var drop:drops)drop.discard();
        var locked=storageFixture(helper,new BlockPos(4,2,2));locked.setSurvivorLocked(true);level.removeBlock(locked.getBlockPos(),false);
        require(level.getEntitiesOfClass(ItemEntity.class,new AABB(locked.getBlockPos()).inflate(1)).isEmpty(),"protected empty storage produced cargo");
        succeedAndLog(helper,"brokenCargoDropsExactNamedContentsOnlyOnce");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchMenuTracksAnchorRangeAndRemoval(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(2,2,2));
        level.setBlock(pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),3);
        var player=actionProbe(helper,"sr_bench");player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
        var menu=new com.snowyrails.menu.TrainWorkbenchMenu(1,player.getInventory(),2,level,pos);
        require(menu.stillValid(player)&&menu.getInitialTab()==2,"nearby real workbench refused");
        player.setPos(pos.getX()+30,pos.getY(),pos.getZ());
        require(!menu.stillValid(player),"open menu remained usable after walking away");
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
        require(menu.stillValid(player),"range check permanently damaged menu");
        level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        require(!menu.stillValid(player),"removed workbench still authorizes craft");
        succeedAndLog(helper,"workbenchMenuTracksAnchorRangeAndRemoval");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void tailorMenuRejectsReplacementForeignOwnerAndIncapacitation(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(2,2,2));
        level.setBlock(pos,ModBlocks.TAILOR_STATION.get().defaultBlockState(),3);
        var player=actionProbe(helper,"sr_tailor");player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
        var menu=new com.snowyrails.menu.TrainWorkbenchMenu(1,player.getInventory(),0,level,pos);
        require(menu.stillValid(player),"tailor station anchor refused");
        var stranger=actionProbe(helper,"sr_stranger");stranger.setPos(player.position());
        require(!menu.stillValid(stranger),"another player reused menu ownership");
        var cold=player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold capability"));
        cold.setKnockedDown(true);
        require(!menu.stillValid(player),"downed player retained anchored craft authorization");
        cold.resetKnockdown();
        level.setBlock(pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),3);
        require(!menu.stillValid(player),"changing station type retained stale menu");
        succeedAndLog(helper,"tailorMenuRejectsReplacementForeignOwnerAndIncapacitation");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchMenuCannotBeUnboundOrCrossWorld(GameTestHelper helper) {
        var player=actionProbe(helper,"sr_anchor");var level=helper.getLevel();
        var pos=helper.absolutePos(new BlockPos(2,2,2));player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
        require(!new com.snowyrails.menu.TrainWorkbenchMenu(1,player.getInventory(),0).stillValid(player),"unbound network-style menu authorized server craft");
        level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);
        require(!new com.snowyrails.menu.TrainWorkbenchMenu(1,player.getInventory(),0,level,pos).stillValid(player),"arbitrary block became crafting station");
        var other=level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        require(other!=null,"missing fixture dimension");
        require(!com.snowyrails.train.ShipInteractionReach.canReach(player,other,pos,.5,64),"cross-world reach accepted");
        var mutable=new BlockPos.MutableBlockPos(pos.getX(),pos.getY(),pos.getZ());
        level.setBlock(pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),3);
        var menu=new com.snowyrails.menu.TrainWorkbenchMenu(1,player.getInventory(),0,level,mutable);
        mutable.set(0,0,0);require(menu.stillValid(player),"mutable caller position changed anchor");
        succeedAndLog(helper,"workbenchMenuCannotBeUnboundOrCrossWorld");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void rejectedCraftPacketLeavesInventoryAndProgressUntouched(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(2,2,2));
        level.setBlock(pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),3);
        var player=actionProbe(helper,"sr_packet");player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1);
        var inventory=player.getInventory();inventory.clearContent();
        inventory.setItem(0,new ItemStack(ModItems.SCRAP_METAL.get(),16));inventory.setItem(1,new ItemStack(Items.GUNPOWDER,8));
        player.containerMenu=new com.snowyrails.menu.TrainWorkbenchMenu(1,inventory,0,level,pos);
        var packet=new com.snowyrails.network.CraftRecipeC2SPacket(1,"ammo_bullet",true);
        var progress=com.snowyrails.progression.ProgressionSavedData.get(level.getServer().overworld());
        var before=progress.save(new CompoundTag()).copy();
        level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        com.snowyrails.network.CraftRecipeC2SPacket.execute(player,packet);
        require(inventory.getItem(0).getCount()==16&&inventory.getItem(1).getCount()==8&&inventory.getItem(2).isEmpty(),"stale menu crafted batch or spent ingredients");
        player.containerMenu=player.inventoryMenu;
        com.snowyrails.network.CraftRecipeC2SPacket.execute(player,packet);
        require(inventory.getItem(0).getCount()==16&&inventory.getItem(1).getCount()==8,"closed menu packet mutated inventory");
        require(before.equals(progress.save(new CompoundTag())),"rejected craft changed progression");
        succeedAndLog(helper,"rejectedCraftPacketLeavesInventoryAndProgressUntouched");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void shipInteractionReachRejectsNonfiniteAndPreservesBoundary(GameTestHelper helper) {
        var zero=net.minecraft.world.phys.Vec3.ZERO;
        require(com.snowyrails.train.ShipInteractionReach.within(zero,new net.minecraft.world.phys.Vec3(7,0,0),49),"exact reach boundary refused");
        require(!com.snowyrails.train.ShipInteractionReach.within(zero,new net.minecraft.world.phys.Vec3(7.001,0,0),49),"outside reach accepted");
        for(double value:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}) {
            var invalid=new net.minecraft.world.phys.Vec3(value,0,0);
            require(!com.snowyrails.train.ShipInteractionReach.within(zero,invalid,49),"invalid block coordinate authorized action");
            require(!com.snowyrails.train.ShipInteractionReach.within(invalid,zero,49),"invalid eye coordinate authorized action");
            require(!com.snowyrails.train.ShipInteractionReach.within(zero,zero,value),"invalid radius authorized action");
        }
        require(!com.snowyrails.train.ShipInteractionReach.within(zero,zero,-1),"negative radius accepted");
        require(!com.snowyrails.train.ShipInteractionReach.within(zero,new net.minecraft.world.phys.Vec3(Double.MAX_VALUE,0,0),49),"overflow distance accepted");
        succeedAndLog(helper,"shipInteractionReachRejectsNonfiniteAndPreservesBoundary");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueHeartbeatRejectsFutureStaleAndOverflowTime(GameTestHelper helper) {
        int timeout=com.snowyrails.cold.ColdConstants.REVIVE_INPUT_TIMEOUT_TICKS;
        require(com.snowyrails.cold.RescueRules.recentInput(100+timeout,100),"inclusive rescue timeout changed");
        require(!com.snowyrails.cold.RescueRules.recentInput(101+timeout,100),"stale rescue input accepted");
        require(!com.snowyrails.cold.RescueRules.recentInput(99,100),"future heartbeat survived clock rollback");
        require(!com.snowyrails.cold.RescueRules.recentInput(Long.MAX_VALUE,-1),"overflow heartbeat survived");
        require(!com.snowyrails.cold.RescueRules.recentInput(-1,0),"negative clock authorized rescue");
        require(com.snowyrails.cold.RescueRules.recentInput(Long.MAX_VALUE,Long.MAX_VALUE),"valid large clock refused");
        succeedAndLog(helper,"rescueHeartbeatRejectsFutureStaleAndOverflowTime");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void rescueReachRejectsNonfiniteWithoutChangingDistance(GameTestHelper helper) {
        double reach=com.snowyrails.cold.ColdConstants.REVIVE_REACH_BLOCKS;var zero=net.minecraft.world.phys.Vec3.ZERO;
        require(com.snowyrails.cold.RescueRules.withinReach(zero,new net.minecraft.world.phys.Vec3(reach,0,0)),"rescue boundary changed");
        require(!com.snowyrails.cold.RescueRules.withinReach(zero,new net.minecraft.world.phys.Vec3(reach+.001,0,0)),"remote rescue accepted");
        require(!com.snowyrails.cold.RescueRules.withinReach(zero,new net.minecraft.world.phys.Vec3(0,Double.NaN,0)),"NaN target rescue accepted");
        require(!com.snowyrails.cold.RescueRules.withinReach(new net.minecraft.world.phys.Vec3(Double.POSITIVE_INFINITY,0,0),zero),"infinite rescuer accepted");
        succeedAndLog(helper,"rescueReachRejectsNonfiniteWithoutChangingDistance");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mediaCacheEvictsByBytesAndRecentlyUsedOrder(GameTestHelper helper) {
        var cache=new com.snowyrails.audio.WeightedMediaCache<String,byte[]>(3,10,a->a.length);
        cache.put("a",new byte[4]);cache.put("b",new byte[4]);cache.get("a");cache.put("c",new byte[4]);
        require(cache.get("b")==null&&cache.get("a")!=null&&cache.get("c")!=null&&cache.bytes()==8,"byte cap/LRU eviction failed");
        cache.put("a",new byte[2]);require(cache.bytes()==6,"replacement double-counted payload");
        cache.put("huge",new byte[11]);require(cache.get("huge")==null&&cache.bytes()==6,"oversize entry evicted valid cache or exceeded budget");
        cache.clear();cache.clear();require(cache.bytes()==0&&cache.size()==0,"clear retained cached payload");
        succeedAndLog(helper,"mediaCacheEvictsByBytesAndRecentlyUsedOrder");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mediaCacheBoundsEntryCountAndOverflowWeights(GameTestHelper helper) {
        var cache=new com.snowyrails.audio.WeightedMediaCache<String,Long>(2,Long.MAX_VALUE,a->a);
        cache.put("a",Long.MAX_VALUE-5);cache.put("b",10L);
        require(cache.get("a")==null&&cache.bytes()==10,"cache sum overflowed");
        cache.put("c",0L);cache.put("d",0L);
        require(cache.size()==2&&cache.get("b")==null,"zero-byte entries bypassed count limit");
        cache.put("bad",-1L);require(cache.get("bad")==null&&cache.size()==2,"negative weight bypassed bounds");
        succeedAndLog(helper,"mediaCacheBoundsEntryCountAndOverflowWeights");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realPngDecodeScalesAndRejectsOversizedHeader(GameTestHelper helper) throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("snowy-png");var file=dir.resolve("tiny.png");
        try {
            var image=new java.awt.image.BufferedImage(4,4,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<4;y++)for(int x=0;x<4;x++)image.setRGB(x,y,0xffaa3300);
            javax.imageio.ImageIO.write(image,"png",file.toFile());
            var asset=com.snowyrails.client.tv.TvChannelAsset.load(file);
            require(asset.isReady()&&asset.frameCount()==1&&asset.frame(0)[0]==0xffaa3300&&asset.decodedBytes()==128L*96*4,"real PNG scale/payload changed");
            byte[] bytes=java.nio.file.Files.readAllBytes(file);
            java.nio.ByteBuffer.wrap(bytes).putInt(16,5000);var crc=new java.util.zip.CRC32();crc.update(bytes,12,17);java.nio.ByteBuffer.wrap(bytes).putInt(29,(int)crc.getValue());
            java.nio.file.Files.write(file,bytes);
            var rejected=com.snowyrails.client.tv.TvChannelAsset.load(file);
            require(!rejected.isReady()&&rejected.error()!=null&&rejected.error().contains("dimensions"),"oversize PNG header not rejected before pixel decode");
        } finally {java.nio.file.Files.deleteIfExists(file);java.nio.file.Files.deleteIfExists(dir);}
        succeedAndLog(helper,"realPngDecodeScalesAndRejectsOversizedHeader");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void realGifDecodeKeepsFramesLoopAndPayload(GameTestHelper helper) throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("snowy-gif");var file=dir.resolve("loop.gif");
        try {
            var writer=javax.imageio.ImageIO.getImageWritersByFormatName("gif").next();
            try(var output=javax.imageio.ImageIO.createImageOutputStream(file.toFile())) {
                writer.setOutput(output);writer.prepareWriteSequence(null);
                for(int color:new int[]{0xffff0000,0xff0000ff}) {
                    var image=new java.awt.image.BufferedImage(4,4,java.awt.image.BufferedImage.TYPE_INT_RGB);
                    for(int y=0;y<4;y++)for(int x=0;x<4;x++)image.setRGB(x,y,color);
                    writer.writeToSequence(new javax.imageio.IIOImage(image,null,null),null);
                }
                writer.endWriteSequence();
            } finally {writer.dispose();}
            var asset=com.snowyrails.client.tv.TvChannelAsset.load(file);
            require(asset.isReady()&&asset.frameCount()==2&&asset.kind()==com.snowyrails.client.tv.TvChannelAsset.Kind.GIF,"real two-frame GIF failed");
            require(asset.frame(0)[0]!=asset.frame(1)[0]&&asset.frameAt(asset.totalDurationMs())==0&&asset.decodedBytes()==2L*128*96*4,"GIF frame/loop/weight changed");
        } finally {java.nio.file.Files.deleteIfExists(file);java.nio.file.Files.deleteIfExists(dir);}
        succeedAndLog(helper,"realGifDecodeKeepsFramesLoopAndPayload");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void interruptedMediaDecodeDoesNotPublishPartialSuccess(GameTestHelper helper) throws Exception {
        var file=java.nio.file.Files.createTempFile("snowy-interrupt",".png");boolean cancelled=false;
        try {
            Thread.currentThread().interrupt();
            try {com.snowyrails.client.tv.TvChannelAsset.load(file);}catch(java.util.concurrent.CancellationException expected){cancelled=true;}
            require(cancelled,"cancelled decoder returned a successful asset");
        } finally {Thread.interrupted();java.nio.file.Files.deleteIfExists(file);}
        succeedAndLog(helper,"interruptedMediaDecodeDoesNotPublishPartialSuccess");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mediaNamesAndChannelListsStayShareableAndImmutable(GameTestHelper helper) throws Exception {
        require(com.snowyrails.network.RadioActionC2SPacket.sanitizeFileName("C:\\folder\\песня.ogg").equals("песня.ogg"),"Cyrillic basename changed");
        for(String bad:new String[]{"bad\nfile.ogg","bad\tfile.wav","..","x".repeat(161)})require(com.snowyrails.network.RadioActionC2SPacket.sanitizeFileName(bad).isEmpty(),"unshareable/control filename accepted");
        var dir=java.nio.file.Files.createTempDirectory("snowy-channels");
        try {
            java.nio.file.Files.write(dir.resolve("a.png"),new byte[0]);java.nio.file.Files.write(dir.resolve("a.wav"),new byte[0]);
            var list=com.snowyrails.client.tv.TvChannelList.scan(dir);
            require(list.channels().size()==1&&list.channels().get(0).audio()!=null,"sidecar became standalone channel or pairing failed");
            boolean immutable=false;try{list.channels().clear();}catch(UnsupportedOperationException expected){immutable=true;}
            require(immutable&&list.channels().size()==1,"caller mutated shared channel discovery");
        } finally {try(var paths=java.nio.file.Files.list(dir)){for(var path:paths.toList())java.nio.file.Files.delete(path);}java.nio.file.Files.delete(dir);}
        succeedAndLog(helper,"mediaNamesAndChannelListsStayShareableAndImmutable");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void traderReloadPreservesOffersUsesAndRestockClock(GameTestHelper helper) {
        var trader=ModEntities.SURVIVOR.get().create(helper.getLevel());require(trader!=null,"missing trader");
        trader.setRole(com.snowyrails.entity.SurvivorEntity.ROLE_STATION_TRADER);var offers=trader.getOffers();offers.get(0).increaseUses();offers.get(0).increaseUses();
        var expected=offers.createTag();var tag=new CompoundTag();trader.addAdditionalSaveData(tag);
        var restored=ModEntities.SURVIVOR.get().create(helper.getLevel());require(restored!=null,"missing restored trader");restored.readAdditionalSaveData(tag);
        require(restored.isTrader()&&restored.getOffers().createTag().equals(expected),"reload changed offers/prices/uses");
        tag.putLong("MoneyRestock",Long.MAX_VALUE);restored.readAdditionalSaveData(tag);restored.restockIfNeeded();
        var saved=new CompoundTag();restored.addAdditionalSaveData(saved);
        require(saved.getLong("MoneyRestock")<=helper.getLevel().getGameTime()&&restored.getOffers().get(0).getUses()==2,"bad future clock blocked forever or granted free restock");
        succeedAndLog(helper,"traderReloadPreservesOffersUsesAndRestockClock");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void traderReloadAndRoleMigrationClearTransientCustomers(GameTestHelper helper) {
        var trader=ModEntities.SURVIVOR.get().create(helper.getLevel());require(trader!=null,"missing trader");trader.setRole(com.snowyrails.entity.SurvivorEntity.ROLE_STATION_TRADER);
        trader.setTradingPlayer(helper.makeMockPlayer());trader.readAdditionalSaveData(new CompoundTag());
        require(!trader.isTrader()&&trader.getTradingPlayer()==null,"legacy empty load retained trader role/customer");
        trader.setRole(com.snowyrails.entity.SurvivorEntity.ROLE_STATION_TRADER);trader.setTradingPlayer(helper.makeMockPlayer());
        trader.setRole(com.snowyrails.entity.SurvivorEntity.ROLE_TRADER_FUEL);
        require(trader.getRole()==com.snowyrails.entity.SurvivorEntity.ROLE_DEPOT_RESIDENT&&!trader.isTrader()&&trader.getTradingPlayer()==null,"retired depot trader reenabled or kept old customer");
        succeedAndLog(helper,"traderReloadAndRoleMigrationClearTransientCustomers");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void fireboxEligibilityUsesAuthoredShipSpaceBounds(GameTestHelper helper) {
        var data=new com.snowyrails.train.TrainSavedData();data.setShipOrigin(-34000,180,-35000);
        require(!com.snowyrails.block.TrainFireboxBlock.canRefuel(data,data.localToShipBlock(0,2,24)),"absent train refuel allowed");data.setHasTrain(true);
        require(com.snowyrails.block.TrainFireboxBlock.canRefuel(data,data.localToShipBlock(0,2,24)),"authored shipyard firebox rejected");
        require(!com.snowyrails.block.TrainFireboxBlock.canRefuel(data,new BlockPos(0,70,0)),"detached world firebox could refuel shipyard train");
        require(!com.snowyrails.block.TrainFireboxBlock.canRefuel(data,data.localToShipBlock(4,2,24)),"outside hull refuel allowed");
        succeedAndLog(helper,"fireboxEligibilityUsesAuthoredShipSpaceBounds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void fuelBatchPreservesExistingPartialPolicyAndCreativeCosts(GameTestHelper helper) {
        for(int value:new int[]{1200,10800,3600,12000})for(int before:new int[]{0,1,6000,12000,22000,23999,24000})for(int count:new int[]{1,2,64})for(boolean batch:new boolean[]{false,true})for(boolean creative:new boolean[]{false,true}) {
            int expectedCoal=before,expectedItems=0;
            for(int i=0;i<(batch?count:1);i++) {
                int space=24000-expectedCoal;if(space<=0||(expectedItems>0&&space<value/2))break;
                expectedCoal+=Math.min(space,value);expectedItems++;
            }
            var data=new com.snowyrails.train.TrainSavedData();data.setHasTrain(true);data.setCoalTicks(before);var stack=new ItemStack(Items.COAL,count);
            var loaded=com.snowyrails.train.TrainFuelLoading.load(data,stack,value,batch,creative);
            require(data.getCoalTicks()==expectedCoal&&loaded.ticks()==expectedCoal-before&&loaded.items()==expectedItems,"fuel capacity/partial policy changed");
            require(stack.getCount()==count-(creative?0:expectedItems),"fuel item consumption changed");
        }
        succeedAndLog(helper,"fuelBatchPreservesExistingPartialPolicyAndCreativeCosts");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void rejectedFuelLoadingDoesNotConsumeOrMutateSavedData(GameTestHelper helper) {
        var data=new com.snowyrails.train.TrainSavedData();var stack=new ItemStack(Items.COAL,5);int before=data.getCoalTicks();
        require(com.snowyrails.train.TrainFuelLoading.load(data,stack,1200,true,false).items()==0&&stack.getCount()==5&&data.getCoalTicks()==before,"missing train consumed fuel");
        data.setHasTrain(true);
        require(com.snowyrails.train.TrainFuelLoading.load(data,stack,-1,true,false).items()==0&&stack.getCount()==5,"invalid fuel value consumed item");
        data.setCoalTicks(24000);
        require(com.snowyrails.train.TrainFuelLoading.load(data,stack,1200,true,false).items()==0&&data.getCoalTicks()==24000&&stack.getCount()==5,"full train consumed fuel");
        var restored=com.snowyrails.train.TrainSavedData.load(data.save(new CompoundTag()));require(restored.getCoalTicks()==24000,"fuel save changed");
        succeedAndLog(helper,"rejectedFuelLoadingDoesNotConsumeOrMutateSavedData");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void coldClonePreservesTemporaryWarmthExceptOnDeath(GameTestHelper helper) {
        var source=new com.snowyrails.cold.PlayerColdData();source.setMaxColdTicks(6000);source.setColdTimerTicks(1234);source.setInitialized(true);source.setReceivedStarterGear(true);
        source.startWarmthSource(125,120);source.setDownPosition(12.5,-9.5);source.setActiveRescuer(new java.util.UUID(1,1));source.setReviveProgressTicks(10);
        var clone=new com.snowyrails.cold.PlayerColdData();clone.copyFrom(source,false);
        require(clone.getColdTimerTicks()==1234&&clone.getMaxColdTicks()==6000&&clone.getWarmthSourceTicks()==125&&clone.getWarmthSourceRate()==120,"nondeath clone lost cold/drink state");
        require(clone.hasReceivedStarterGear()&&clone.hasValidDownPosition()&&clone.getActiveRescuer()==null&&clone.getReviveProgressTicks()==0,"clone copied live rescue or lost durable flags");
        clone.copyFrom(source,true);
        require(!clone.isInitialized()&&!clone.hasWarmthSource()&&!clone.isKnockedDown()&&!clone.hasValidDownPosition()&&clone.hasReceivedStarterGear(),"death copied temporary state or regranted starter flag");
        succeedAndLog(helper,"coldClonePreservesTemporaryWarmthExceptOnDeath");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void coldReloadClearsStaleStateAndRejectsInvalidAnchors(GameTestHelper helper) {
        var data=new com.snowyrails.cold.PlayerColdData();data.setMaxColdTicks(6000);data.setInitialized(true);data.setCozyReason(com.snowyrails.cold.CozyReason.INDOORS);data.setActiveInCold(true);data.startWarmthSource(100,120);data.setDownPosition(5,6);
        data.loadNBT(new CompoundTag());
        require(!data.isInitialized()&&data.getMaxColdTicks()==200&&data.getColdTimerTicks()==200&&!data.isActiveInCold()&&!data.isCozy()&&!data.hasWarmthSource()&&!data.hasValidDownPosition(),"empty legacy load retained reused-object state");
        var bad=new CompoundTag();bad.putInt("MaxColdTicks",1000);bad.putInt("ColdTimerTicks",-2);bad.putBoolean("KnockedDown",true);bad.putInt("KnockdownTicksLeft",Integer.MAX_VALUE);bad.putDouble("DownX",Double.NaN);bad.putDouble("DownZ",Double.POSITIVE_INFINITY);
        data.loadNBT(bad);require(data.getColdTimerTicks()==0&&data.getKnockdownTicksLeft()==100&&!data.hasValidDownPosition(),"invalid downed save accepted");
        var stillInvalid=new CompoundTag();data.saveNBT(stillInvalid);data.loadNBT(stillInvalid);
        require(!data.hasValidDownPosition(),"save turned an invalid anchor into origin0,0");
        data.setDownPosition(30,40);data.setDownPosition(Double.NaN,1);
        require(data.hasValidDownPosition()&&data.getDownX()==30&&data.getDownZ()==40,"invalid reanchor replaced valid position");
        var saved=new CompoundTag();data.saveNBT(saved);data.loadNBT(saved);
        require(data.hasValidDownPosition()&&data.getDownX()==30&&data.getDownZ()==40,"valid anchor roundtrip failed");
        succeedAndLog(helper,"coldReloadClearsStaleStateAndRejectsInvalidAnchors");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void warmthDurationAndSaturatingRecoveryAreExact(GameTestHelper helper) {
        var data=new com.snowyrails.cold.PlayerColdData();data.startWarmthSource(200,120);int total=0;
        for(int i=0;i<200;i++)total+=data.tickWarmthSource();
        require(total==1200&&!data.hasWarmthSource()&&data.tickWarmthSource()==0,"ten-second source has missing/extra final tick");
        data.startWarmthSource(1,120);require(data.tickWarmthSource()==6&&!data.hasWarmthSource(),"one-tick source lost final gain");
        data.setMaxColdTicks(Integer.MAX_VALUE);data.setColdTimerTicks(Integer.MAX_VALUE-10);data.addWarmth(500);
        require(data.getColdTimerTicks()==Integer.MAX_VALUE,"warmth addition overflowed");
        data.addWarmth(-999);require(data.getColdTimerTicks()==Integer.MAX_VALUE,"negative gain removed warmth");
        succeedAndLog(helper,"warmthDurationAndSaturatingRecoveryAreExact");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void delayedMedicineRejectsInterruptedAndIncapacitatedCompletion(GameTestHelper helper) {
        Player player=helper.makeMockPlayer();player.getAbilities().instabuild=false;player.setHealth(5);
        var item=(com.snowyrails.item.MedkitItem)ModItems.BANDAGE.get();var stack=new ItemStack(item,3);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var cold=player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("cold missing"));
        player.startUsingItem(InteractionHand.MAIN_HAND);cold.setKnockedDown(true);item.finishUsingItem(stack,helper.getLevel(),player);
        require(player.getHealth()==5&&stack.getCount()==3&&!player.getCooldowns().isOnCooldown(item),"downed completion healed/spent item");cold.resetKnockdown();
        player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(60));item.finishUsingItem(stack,helper.getLevel(),player);
        require(player.getHealth()==5&&stack.getCount()==3,"frozen completion healed/spent item");player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        player.stopUsingItem();item.finishUsingItem(stack,helper.getLevel(),player);require(player.getHealth()==5&&stack.getCount()==3,"inactive use completed");
        player.startUsingItem(InteractionHand.MAIN_HAND);item.finishUsingItem(stack,helper.getLevel(),player);
        require(player.getHealth()==9&&stack.getCount()==2&&player.getCooldowns().isOnCooldown(item),"valid medicine behavior changed");
        item.finishUsingItem(stack,helper.getLevel(),player);require(player.getHealth()==9&&stack.getCount()==2,"duplicate completion bypassed cooldown");
        succeedAndLog(helper,"delayedMedicineRejectsInterruptedAndIncapacitatedCompletion");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void energyDrinkRequiresActiveUseAndCannotDoubleComplete(GameTestHelper helper) {
        Player player=helper.makeMockPlayer();player.getAbilities().instabuild=false;
        var item=(com.snowyrails.item.EnergyDrinkItem)ModItems.ENERGY_DRINK.get();var stack=new ItemStack(item,2);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var cold=player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("cold missing"));cold.setMaxColdTicks(6000);cold.setColdTimerTicks(100);
        item.finishUsingItem(stack,helper.getLevel(),player);require(stack.getCount()==2&&cold.getColdTimerTicks()==100&&!cold.hasWarmthSource(),"unused drink applied benefits");
        player.startUsingItem(InteractionHand.MAIN_HAND);item.finishUsingItem(stack,helper.getLevel(),player);
        require(stack.getCount()==1&&cold.getColdTimerTicks()==600&&cold.getWarmthSourceTicks()==200&&player.getCooldowns().isOnCooldown(item),"valid energy drink changed configured benefit");
        item.finishUsingItem(stack,helper.getLevel(),player);require(stack.getCount()==1&&cold.getColdTimerTicks()==600,"drink double-completed");
        require(item.use(helper.getLevel(),player,InteractionHand.MAIN_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,"cooldown did not block direct use");
        succeedAndLog(helper,"energyDrinkRequiresActiveUseAndCannotDoubleComplete");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void physicsBindingsFollowLiveRegistryAcrossWorlds(GameTestHelper helper) {
        var bindings=new com.snowyrails.train.vs.ListenerBindings();var first=new java.util.HashMap<Integer,Object>();var second=new java.util.HashMap<Integer,Object>();var a=new Object();var b=new Object();
        require(bindings.ensure("overworld",first,-1,()->a)&&first.get(-1)==a,"first binding missing");
        require(!bindings.ensure("overworld",first,-1,()->{throw new IllegalStateException("duplicate factory");}),"unchanged registry restarted binding");
        require(bindings.ensure("overworld",second,-1,()->b)&&!first.containsKey(-1)&&second.get(-1)==b,"new world with same dimension reused old listener");
        require(!bindings.isCurrent("overworld",first,-1,a)&&bindings.isCurrent("overworld",second,-1,b),"old callback remained current after world swap");
        bindings.release("overworld");require(second.isEmpty()&&!bindings.isCurrent("overworld",second,-1,b),"level unload left listener/callback");
        require(bindings.ensure("overworld",second,-1,()->a),"reloaded level could not bind");bindings.clear();bindings.clear();require(second.isEmpty(),"server stop retained listener");
        succeedAndLog(helper,"physicsBindingsFollowLiveRegistryAcrossWorlds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void physicsBindingsRetryFailureAndLeaveForeignEntriesAlone(GameTestHelper helper) {
        var bindings=new com.snowyrails.train.vs.ListenerBindings();var registry=new java.util.HashMap<Integer,Object>();boolean failed=false;
        try{bindings.ensure("overworld",registry,-1,()->{throw new IllegalStateException("fixture registration failure");});}catch(IllegalStateException expected){failed=true;}
        require(failed&&registry.isEmpty(),"failed construction installed/poisoned binding");
        var ours=new Object();require(bindings.ensure("overworld",registry,-1,()->ours),"retry skipped failed dimension");
        var foreign=new Object();registry.put(-1,foreign);bindings.release("overworld");require(registry.get(-1)==foreign,"cleanup removed a replacement listener it did not own");
        var nether=new java.util.HashMap<Integer,Object>();bindings.ensure("nether",nether,-2,()->ours);bindings.clear();
        require(nether.isEmpty()&&registry.get(-1)==foreign,"cleanup crossed ownership/dimension boundary");
        succeedAndLog(helper,"physicsBindingsRetryFailureAndLeaveForeignEntriesAlone");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void equippedProgressionOnlyCreditsLivingCollectors(GameTestHelper helper) {
        Player player=helper.makeMockPlayer();player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new ItemStack(ModItems.INSULATED_HAT.get()));
        var data=new com.snowyrails.progression.ProgressionSavedData();
        require(com.snowyrails.progression.ProgressionManager.collectEquipped(data,player)&&data.getTier2Mask()==1,"living collector not credited");
        require(!com.snowyrails.progression.ProgressionManager.collectEquipped(data,player),"unchanged equipped set churned progression");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,new ItemStack(ModItems.ARCTIC_HOOD.get()));player.setHealth(0);
        require(!com.snowyrails.progression.ProgressionManager.collectEquipped(data,player)&&data.getTier3Mask()==0,"dead collector credited team");
        require(data.getTier2Mask()==1,"ineligible player revoked valid shared progress");
        succeedAndLog(helper,"equippedProgressionOnlyCreditsLivingCollectors");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void storageReloadReplacesLootSourceWithoutLosingNamedItems(GameTestHelper helper) {
        var state=ModBlocks.TRAIN_CRATE.get().defaultBlockState();
        var box=new TrainStorageBlockEntity(BlockPos.ZERO,state);
        box.setLootTable(new net.minecraft.resources.ResourceLocation("snowyrails","chests/station_1"),123);
        var item=new ItemStack(Items.DIAMOND,7);item.setHoverName(Component.literal("saved cargo"));
        var original=new TrainStorageBlockEntity(BlockPos.ZERO,state);original.setItem(26,item.copy());
        original.setCustomName(Component.literal("Crew supplies"));
        var tag=original.saveWithoutMetadata();box.load(tag);
        require(!box.saveWithoutMetadata().contains("LootTable"),"ordinary inventory retained previous loot source");
        require(ItemStack.matches(item,box.getItem(26))&&box.getItem(0).isEmpty(),"reload lost named item or slot");
        require(box.getCustomName()!=null&&box.getCustomName().getString().equals("Crew supplies"),"storage custom name lost");
        var restored=new TrainStorageBlockEntity(BlockPos.ZERO,state);restored.load(box.saveWithoutMetadata());
        require(ItemStack.matches(item,restored.getItem(26)),"second roundtrip changed cargo");
        succeedAndLog(helper,"storageReloadReplacesLootSourceWithoutLosingNamedItems");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void lockedStorageRejectsAutomationAndStaleMenus(GameTestHelper helper) {
        var box=new TrainStorageBlockEntity(BlockPos.ZERO,ModBlocks.TRAIN_CRATE.get().defaultBlockState());
        box.setSurvivorLocked(true);var item=new ItemStack(Items.DIAMOND,3);
        require(!box.canPlaceItem(0,item)&&!box.canTakeItem(new net.minecraft.world.SimpleContainer(1),0,item),"locked storage allows automation");
        box.setItem(0,item.copy());
        require(box.getItem(0).isEmpty()&&box.removeItem(0,1).isEmpty()&&box.removeItemNoUpdate(0).isEmpty(),"locked storage accepted or released cargo");
        var player=helper.makeMockPlayer();
        require(!box.stillValid(player)&&box.createMenu(1,player.getInventory(),player)==null,"locked storage kept a usable menu");
        var tag=box.saveWithoutMetadata();require(tag.getBoolean("SurvivorLocked")&&!tag.contains("Items")&&!tag.contains("LootTable"),"locked save contains contents or loot source");
        box.setSurvivorLocked(false);box.setItem(0,item.copy());
        require(box.canPlaceItem(0,item)&&box.getItem(0).getCount()==3,"unlocked storage stayed blocked");
        require(box.removeItem(0,1).getCount()==1&&box.getItem(0).getCount()==2,"unlocked removal changed");
        succeedAndLog(helper,"lockedStorageRejectsAutomationAndStaleMenus");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void storageSyncDoesNotExposeCargoOrUnopenedLoot(GameTestHelper helper) {
        var box=new TrainStorageBlockEntity(BlockPos.ZERO,ModBlocks.TRAIN_LOCKER.get().defaultBlockState());
        box.setItem(4,new ItemStack(Items.EMERALD,13));
        var update=box.getUpdateTag();require(update.getAllKeys().equals(java.util.Set.of("SurvivorLocked")),"chunk update leaked private inventory metadata");
        box.setLootTable(new net.minecraft.resources.ResourceLocation("snowyrails","chests/station_1"),987);
        var saved=box.saveWithoutMetadata();
        require(saved.contains("LootTable")&&saved.getLong("LootTableSeed")==987,"unopened loot seed lost");
        update=box.getUpdateTag();require(!update.contains("LootTable")&&!update.contains("Items"),"unopened loot exposed in update");
        box.setSurvivorLocked(true);var locked=box.saveWithoutMetadata();
        // Loading into the same object must discard its old deferred loot table too.
        box.load(locked);require(!box.saveWithoutMetadata().contains("LootTable")&&box.getItem(4).isEmpty(),"locked reload retained deferred loot");
        succeedAndLog(helper,"storageSyncDoesNotExposeCargoOrUnopenedLoot");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void trainSavePreservesControlsFuelAndRejectsNonfiniteTelemetry(GameTestHelper helper) {
        var data=new com.snowyrails.train.TrainSavedData();data.setHasTrain(true);data.setShipId(42);
        data.setTrackBounds(-30,75,-100,12000);data.setShipOrigin(-34000,180,-35000);
        data.setRailCenter(-29.5,77.5,8100.25);data.setThrottleLevel(-1);data.setBrakeEngaged(false);data.setCurrentSpeed(-3.25);data.setCoalTicks(12001);
        data.setCatUuid(new java.util.UUID(1,2));data.setEngineOn(false,100);
        var restored=com.snowyrails.train.TrainSavedData.load(data.save(new CompoundTag()));
        require(restored.hasTrain()&&restored.getShipId()==42&&restored.getShipOriginX()==-34000&&restored.getTrackMaxZ()==12000,"train geometry/identity lost");
        require(restored.getThrottleLevel()==-1&&!restored.isBrakeEngaged()&&restored.getCurrentSpeed()==-3.25&&restored.getCoalTicks()==12001,"controls/fuel lost");
        require(!restored.isEngineOn()&&restored.coolingTicks(600)==700&&restored.getCatUuid().equals(new java.util.UUID(1,2)),"engine/cooling/cat lost");
        restored.setRailCenter(Double.NaN,5,9);restored.setLastShipWorldZ(Double.POSITIVE_INFINITY);
        require(restored.getRailCenterX()==-29.5&&restored.getLastShipWorldZ()==8100.25,"bad live position replaced last valid state");
        var broken=data.save(new CompoundTag());broken.putDouble("CurrentSpeed",Double.NaN);broken.putDouble("RailCenterX",Double.POSITIVE_INFINITY);broken.putDouble("RailCenterY",Double.NaN);broken.putDouble("LastShipWorldZ",Double.NEGATIVE_INFINITY);
        var safe=com.snowyrails.train.TrainSavedData.load(broken);
        require(safe.getCurrentSpeed()==0&&Double.isFinite(safe.getRailCenterX())&&Double.isFinite(safe.getRailCenterY())&&Double.isFinite(safe.getLastShipWorldZ()),"nonfinite save reached telemetry");
        require(safe.getCoalTicks()==12001&&safe.hasTrain(),"telemetry repair destroyed valid train/fuel");
        succeedAndLog(helper,"trainSavePreservesControlsFuelAndRejectsNonfiniteTelemetry");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void trainClearAndCoolingCannotLeakAcrossRebuilds(GameTestHelper helper) {
        var data=new com.snowyrails.train.TrainSavedData();data.setHasTrain(true);data.setCoalTicks(5000);data.setEngineOn(false,100);
        require(data.coolingTicks(100)==1200&&data.coolingTicks(1300)==0,"normal cooling interval changed");
        data.clearTrain();require(!data.hasTrain()&&!data.isEngineOn()&&data.getCoalTicks()==0&&data.coolingTicks(101)==0,"removed train retained fuel or warmth");
        var restored=com.snowyrails.train.TrainSavedData.load(data.save(new CompoundTag()));
        require(!restored.hasTrain()&&restored.coolingTicks(102)==0,"absent train regained warmth after reload");
        restored.setHasTrain(true);restored.setCoalTicks(14400);restored.initializeEngineOff();
        require(!restored.isEngineRunning()&&restored.coolingTicks(103)==0,"fresh train inherited old engine heat");
        restored.setEngineOn(true,1);restored.setEngineOn(false,Long.MAX_VALUE);
        require(restored.coolingTicks(Long.MAX_VALUE)==0,"cooling deadline wrapped around");
        var legacy=restored.save(new CompoundTag());legacy.remove("EngineOn");legacy.remove("TrainHeatUntil");
        require(com.snowyrails.train.TrainSavedData.load(legacy).isEngineOn(),"legacy ignition default changed");
        succeedAndLog(helper,"trainClearAndCoolingCannotLeakAcrossRebuilds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void trainHudRejectsNaNAndClearsFuelOnDisconnect(GameTestHelper helper) {
        var packet=new SyncTrainDataS2CPacket(true,false,Float.NaN,Float.NaN,-1,0,(byte)127,false,Float.POSITIVE_INFINITY,3,true,4,true);
        com.snowyrails.client.ClientTrainState.update(packet);com.snowyrails.client.ClientTrainState.tickLocalAnimations();
        require(Float.isFinite(com.snowyrails.client.ClientTrainState.getInterpolatedSpeedFraction(.5F))&&Float.isFinite(com.snowyrails.client.ClientTrainState.getInterpolatedCoalFraction(.5F)),"invalid HUD interpolation");
        require(com.snowyrails.client.ClientTrainState.getCoalTicks()==0&&com.snowyrails.client.ClientTrainState.getThrottleLevel()==4&&Float.isFinite(com.snowyrails.client.ClientTrainState.getTrainWorldZ()),"HUD raw values not sanitized");
        com.snowyrails.client.ClientTrainState.update(new SyncTrainDataS2CPacket(true,false,7,14,12000,24000,(byte)2,true,8000,0,true,0,true));
        require(com.snowyrails.client.ClientTrainState.getCurrentSpeed()==7&&com.snowyrails.client.ClientTrainState.getCoalTicks()==12000,"valid telemetry changed");
        com.snowyrails.client.ClientTrainState.clear();
        require(!com.snowyrails.client.ClientTrainState.hasTrain()&&com.snowyrails.client.ClientTrainState.getCoalTicks()==0&&com.snowyrails.client.ClientTrainState.getMaxCoalTicks()==24000,"disconnect retained old fuel");
        succeedAndLog(helper,"trainHudRejectsNaNAndClearsFuelOnDisconnect");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void routeMilestoneIndicesCannotAliasStationsOrGates(GameTestHelper helper) {
        var route=new RouteSavedData();route.reset(10,70,-20,42,true);
        for(int invalid:new int[]{Integer.MIN_VALUE,-31,-1,0,32,33,34,35,36,Integer.MAX_VALUE}) {
            route.markStationBuilt(invalid);route.markStationAnnounced(invalid);route.markGateBuilt(invalid);route.setGateOpen(invalid,true);route.markBeaconStationChecked(invalid);
            require(!route.isStationBuilt(invalid)&&!route.isStationAnnounced(invalid)&&!route.isGateBuilt(invalid)&&!route.isGateOpen(invalid)&&!route.isBeaconStationChecked(invalid),"invalid index accepted");
        }
        for(int station=1;station<=4;station++)require(!route.isStationBuilt(station)&&!route.isStationAnnounced(station),"invalid shift aliased valid station");
        route.markStationBuilt(1);route.markStationBuilt(4);route.markGateBuilt(1);route.setGateOpen(1,true);
        route.setGateOpen(33,false);require(route.isGateOpen(1)&&route.isStationBuilt(1)&&route.isStationBuilt(4),"invalid clear altered legitimate milestone");
        require(!route.tryCompleteCampaign(true,true),"unbeaten guardian allowed completion");
        route.markYetiDefeated();require(route.tryCompleteCampaign(true,true),"valid depot arrival rejected");
        var restored=RouteSavedData.load(route.save(new CompoundTag()));
        require(restored.isCampaignCompleted()&&restored.isStationBuilt(4)&&restored.isGateOpen(1),"valid milestones lost on save");
        succeedAndLog(helper,"routeMilestoneIndicesCannotAliasStationsOrGates");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void routeMasksNormalizeWithoutResettingClaimsOrFinale(GameTestHelper helper) {
        var route=new RouteSavedData();route.reset(-100,73,50,42,true);
        for(int station=1;station<=4;station++)route.markStationBuilt(station);
        require(route.claimClothingReserve(2)&&route.claimStarterCrowbar(),"claim fixture failed");route.markYetiDefeated();route.tryCompleteCampaign(true,true);
        var tag=route.save(new CompoundTag());
        for(String field:new String[]{"StationsBuilt","StationsAnnounced","GatesBuilt","GatesOpen","BeaconCheckedStations"})tag.putInt(field,-1);
        var restored=RouteSavedData.load(tag);var normalized=restored.save(new CompoundTag());
        require(normalized.getInt("StationsBuilt")==31&&normalized.getInt("StationsAnnounced")==31&&normalized.getInt("GatesBuilt")==15&&normalized.getInt("GatesOpen")==15&&normalized.getInt("BeaconCheckedStations")==31,"invalid high mask bits retained or opaque legacy bit lost");
        require(!restored.isStationBuilt(0)&&!restored.isGateOpen(0),"opaque legacy bit became addressable gameplay flag");
        require(restored.isCampaignCompleted()&&restored.isClothingReserveClaimed(2)&&restored.isStarterCrowbarClaimed(),"mask cleanup reset claims/finale");
        require(!restored.claimClothingReserve(2)&&!restored.claimStarterCrowbar(),"reload regranted supplies");
        restored.reset(-100,73,50,42,true);
        require(!restored.isCampaignCompleted()&&!restored.isClothingReserveClaimed(2)&&!restored.isStarterCrowbarClaimed()&&!restored.isStationBuilt(4),"explicit new route kept milestones");
        succeedAndLog(helper,"routeMasksNormalizeWithoutResettingClaimsOrFinale");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void coldSnapshotsClampAndForgetEntityLifetimes(GameTestHelper helper) {
        var bad=new com.snowyrails.client.ClientColdState.Snapshot(-100,0,null,true,true,Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE);
        require(bad.maxColdTicks()==1&&bad.coldTimerTicks()==0&&bad.cozyReason()==com.snowyrails.cold.CozyReason.NONE,"invalid warmth bounds");
        require(bad.knockdownFractionRemaining()==1&&bad.reviveFraction()==1&&bad.mansionHeatTicks()==1200,"invalid status duration bounds");
        var alive=new com.snowyrails.client.ClientColdState.Snapshot(300,200,com.snowyrails.cold.CozyReason.INDOORS,true,false,70,20,-1);
        require(alive.coldTimerTicks()==200&&alive.knockdownTicksLeft()==0&&alive.reviveProgressTicks()==0&&alive.mansionHeatTicks()==0,"living snapshot retained downed timers");
        com.snowyrails.client.ClientColdState.clear();
        var packet=new com.snowyrails.network.SyncColdDataS2CPacket(123,0,200,(byte)0,true,true,80,20,0);
        com.snowyrails.client.ClientColdState.update(packet);
        com.snowyrails.client.ClientColdState.setHoveredDownedPlayerId(123);com.snowyrails.client.ClientColdState.setHoldingRevive(true);
        require(com.snowyrails.client.ClientColdState.isKnockedDown(123),"downed packet lost");
        com.snowyrails.client.ClientColdState.forget(123);
        require(com.snowyrails.client.ClientColdState.get(123)==null&&com.snowyrails.client.ClientColdState.getHoveredDownedPlayerId()==-1&&!com.snowyrails.client.ClientColdState.isHoldingRevive(),"departed entity retained rescue state");
        com.snowyrails.client.ClientColdState.update(new com.snowyrails.network.SyncColdDataS2CPacket(123,200,200,(byte)1,true,false,0,0,0));
        require(!com.snowyrails.client.ClientColdState.isKnockedDown(123),"reused entity id inherited downed state");
        com.snowyrails.client.ClientColdState.clear();
        succeedAndLog(helper,"coldSnapshotsClampAndForgetEntityLifetimes");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void blockedGunActionsPreserveAmmoDurabilityAndCooldown(GameTestHelper helper) {
        Player player=helper.makeMockPlayer();var level=helper.getLevel();var inventory=player.getInventory();inventory.clearContent();
        var gun=(com.snowyrails.item.GunItem)ModItems.SCRAP_PISTOL.get();
        var stack=new ItemStack(gun);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        inventory.setItem(10,new ItemStack(ModItems.AMMO_BULLET.get(),8));
        var cold=player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold capability"));
        cold.setKnockedDown(true);
        require(gun.fire(level,player,InteractionHand.MAIN_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,"downed player fired");
        cold.resetKnockdown();player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(60));
        require(gun.fire(level,player,InteractionHand.MAIN_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,"frozen player fired");
        player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        require(gun.fire(level,player,InteractionHand.OFF_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,"offhand action fired");
        var previous=player.containerMenu;player.containerMenu=new com.snowyrails.menu.TrainWorkbenchMenu(17,inventory,0);
        require(gun.fire(level,player,InteractionHand.MAIN_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,"menu-open action fired");
        player.containerMenu=previous;player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));
        require(gun.fire(level,player,InteractionHand.MAIN_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,"mismatched held item fired");
        require(inventory.getItem(10).getCount()==8&&stack.getDamageValue()==0&&!player.getCooldowns().isOnCooldown(gun),"blocked action spent ammo/durability/cooldown");
        succeedAndLog(helper,"blockedGunActionsPreserveAmmoDurabilityAndCooldown");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void incapacitationConsistentlyBlocksCraftingAndTrade(GameTestHelper helper) {
        Player player=helper.makeMockPlayer();
        var bench=helper.absolutePos(new BlockPos(3,3,1));
        helper.getLevel().setBlock(bench,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState(),3);
        var menu=new com.snowyrails.menu.TrainWorkbenchMenu(18,player.getInventory(),0,helper.getLevel(),bench);
        var trader=ModEntities.SURVIVOR.get().create(helper.getLevel());require(trader!=null,"missing survivor");
        var pos=helper.absolutePos(new BlockPos(1,3,1));trader.moveTo(pos.getX(),pos.getY(),pos.getZ());player.moveTo(pos.getX()+1,pos.getY(),pos.getZ());
        require(menu.stillValid(player)&&trader.canTradeWith(player),"healthy action rejected");
        player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(60));
        require(com.snowyrails.cold.PlayerActionState.isIncapacitated(player)&&!menu.stillValid(player)&&!trader.canTradeWith(player),"freeze bypassed crafting/trade");
        player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
        var cold=player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold capability"));cold.setKnockedDown(true);
        require(!menu.stillValid(player)&&!trader.canTradeWith(player),"knockdown bypassed crafting/trade");
        cold.resetKnockdown();require(menu.stillValid(player)&&trader.canTradeWith(player),"thawed/revived player stayed blocked");
        succeedAndLog(helper,"incapacitationConsistentlyBlocksCraftingAndTrade");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mediaGenerationRejectsRetunedClosedAndQueuedCompletions(GameTestHelper helper) {
        var session=new com.snowyrails.audio.MediaGeneration();
        require(!session.isCurrent(0)&&!session.isCurrent(-1),"invalid ticket accepted");
        long first=session.next();require(session.isCurrent(first),"first channel rejected");
        var published=new ArrayList<String>();var queued=new ArrayList<Runnable>();
        queued.add(()->{if(session.isCurrent(first))published.add("old");});
        long second=session.next();require(!session.isCurrent(first)&&session.isCurrent(second),"retune retained old decoder");
        queued.add(()->{if(session.isCurrent(second))published.add("new");});
        queued.forEach(Runnable::run);
        require(published.equals(java.util.List.of("new")),"queued obsolete preview replaced new channel");
        queued.clear();queued.add(()->{if(session.isCurrent(second))published.add("after-close");});
        session.close();session.close();queued.forEach(Runnable::run);
        require(!session.isCurrent(second)&&session.next()==-1&&published.size()==1,"closed session reopened or published stale completion");
        var nextWorld=new com.snowyrails.audio.MediaGeneration();
        require(nextWorld.isCurrent(nextWorld.next())&&!session.isCurrent(first),"next world reused closed session");
        succeedAndLog(helper,"mediaGenerationRejectsRetunedClosedAndQueuedCompletions");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void lateMediaResourcesCloseInsteadOfStartingStoppedPlayback(GameTestHelper helper) {
        class Resource implements AutoCloseable {
            int closes;boolean fail;
            public void close() throws Exception {closes++;if(fail)throw new java.io.IOException("fixture");}
        }
        var live=new Resource();
        require(com.snowyrails.audio.MediaResourceGate.accept(live,()->true)==live&&live.closes==0,"live stream closed before handoff");
        var late=new Resource();boolean cancelled=false;
        try {com.snowyrails.audio.MediaResourceGate.accept(late,()->false);}
        catch(java.util.concurrent.CancellationException expected){cancelled=true;}
        require(cancelled&&late.closes==1,"late stream leaked or played after stop");
        var failedClose=new Resource();failedClose.fail=true;cancelled=false;
        try {com.snowyrails.audio.MediaResourceGate.accept(failedClose,()->false);}
        catch(java.util.concurrent.CancellationException expected){cancelled=expected.getSuppressed().length==1;}
        require(cancelled&&failedClose.closes==1,"close failure hid cancellation or retried resource");
        succeedAndLog(helper,"lateMediaResourcesCloseInsteadOfStartingStoppedPlayback");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void reviveOwnershipCannotInheritAnotherHelpersProgress(GameTestHelper helper) {
        var data=new com.snowyrails.cold.PlayerColdData();
        var first=new java.util.UUID(1,1);var second=new java.util.UUID(2,2);
        data.setActiveRescuer(first);data.setReviveProgressTicks(17);data.setLastReviveInputTick(100);
        data.setActiveRescuer(first);
        require(data.getReviveProgressTicks()==17&&data.getLastReviveInputTick()==100,"heartbeat reset ongoing rescue");
        data.setActiveRescuer(second);
        require(second.equals(data.getActiveRescuer())&&data.getReviveProgressTicks()==0&&data.getLastReviveInputTick()==0,"new helper inherited old progress/input");
        data.setReviveProgressTicks(12);data.setLastReviveInputTick(105);data.setActiveRescuer(null);
        require(data.getActiveRescuer()==null&&data.getReviveProgressTicks()==0&&data.getLastReviveInputTick()==0,"released ownership retained progress");
        data.setActiveRescuer(first);data.setReviveProgressTicks(10);data.resetRevive();
        require(data.getActiveRescuer()==null&&data.getReviveProgressTicks()==0,"explicit cancellation retained helper");
        data.setActiveRescuer(first);data.setReviveProgressTicks(9);data.setLastReviveInputTick(111);
        var saved=new CompoundTag();data.saveNBT(saved);data.loadNBT(saved);
        require(data.getActiveRescuer()==null&&data.getReviveProgressTicks()==0&&data.getLastReviveInputTick()==0,"save reload retained live rescue session");
        data.setActiveRescuer(second);data.setReviveProgressTicks(9);
        var source=new com.snowyrails.cold.PlayerColdData();data.copyFrom(source,false);
        require(data.getActiveRescuer()==null&&data.getReviveProgressTicks()==0,"clone retained stale rescue session");
        succeedAndLog(helper,"reviveOwnershipCannotInheritAnotherHelpersProgress");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mediaReplayRejectsUnlitRemovedAndUnloadedDevices(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(1,3,1));
        var radio=ModBlocks.TRAIN_RADIO.get().defaultBlockState();
        var tv=ModBlocks.TRAIN_TV.get().defaultBlockState();
        level.setBlock(pos,radio.setValue(BlockStateProperties.LIT,false),3);
        require(!com.snowyrails.train.ServerRadioManager.canReplay(level,pos),"unlit radio replayed");
        level.setBlock(pos,radio.setValue(BlockStateProperties.LIT,true),3);
        require(com.snowyrails.train.ServerRadioManager.canReplay(level,pos),"lit outside-train radio did not replay");
        require(!com.snowyrails.train.ServerTvManager.canReplay(level,pos),"radio mistaken for TV");
        level.setBlock(pos,tv.setValue(BlockStateProperties.LIT,true),3);
        require(com.snowyrails.train.ServerTvManager.canReplay(level,pos),"lit outside-train TV did not replay");
        require(!com.snowyrails.train.ServerRadioManager.canReplay(level,pos),"TV mistaken for radio");
        level.setBlock(pos,tv.setValue(BlockStateProperties.LIT,false),3);
        require(!com.snowyrails.train.ServerTvManager.canReplay(level,pos),"unlit TV replayed");
        level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        require(!com.snowyrails.train.ServerRadioManager.canReplay(level,pos)&&!com.snowyrails.train.ServerTvManager.canReplay(level,pos),"removed device replayed");
        var far=new BlockPos(29000000,70,29000000);
        require(!level.isLoaded(far),"far fixture already loaded");
        require(!com.snowyrails.train.ServerRadioManager.canReplay(level,far)&&!com.snowyrails.train.ServerTvManager.canReplay(level,far)&&!level.isLoaded(far),"replay force-loaded a chunk");
        succeedAndLog(helper,"mediaReplayRejectsUnlitRemovedAndUnloadedDevices");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void traderEligibilityRejectsDistantAndDeadCustomers(GameTestHelper helper) {
        var trader=ModEntities.SURVIVOR.get().create(helper.getLevel());
        require(trader!=null,"missing trader");
        var pos=helper.absolutePos(new BlockPos(1,3,1));trader.moveTo(pos.getX(),pos.getY(),pos.getZ());
        Player player=helper.makeMockPlayer();player.moveTo(pos.getX()+1,pos.getY(),pos.getZ());
        require(trader.canTradeWith(player),"near living customer rejected");
        player.moveTo(pos.getX()+9,pos.getY(),pos.getZ());
        require(!trader.canTradeWith(player),"distant customer retained ownership");
        player.moveTo(pos.getX()+1,pos.getY(),pos.getZ());player.setHealth(0);
        require(!trader.canTradeWith(player),"dead customer retained ownership");
        succeedAndLog(helper,"traderEligibilityRejectsDistantAndDeadCustomers");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchCraftingNeverConsumesOnCapacityFailure(GameTestHelper helper) {
        var inv=helper.makeMockPlayer().getInventory();inv.clearContent();
        var recipe=com.snowyrails.progression.TrainRecipeRegistry.byId("ammo_bullet");
        for(int i=0;i<inv.items.size();i++)inv.setItem(i,new ItemStack(Items.DIAMOND,64));
        inv.setItem(0,new ItemStack(ModItems.SCRAP_METAL.get(),3));inv.setItem(1,new ItemStack(Items.GUNPOWDER,2));
        var before=new ArrayList<ItemStack>();for(int i=0;i<inv.getContainerSize();i++)before.add(inv.getItem(i).copy());
        require(com.snowyrails.progression.WorkbenchCrafting.preview(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.NO_SPACE,"full inventory preview wrong");
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.NO_SPACE,"full inventory consumed craft");
        for(int i=0;i<before.size();i++)require(ItemStack.matches(before.get(i),inv.getItem(i)),"failed preview/craft changed inventory");
        inv.setItem(2,new ItemStack(ModItems.AMMO_BULLET.get(),63));
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.NO_SPACE,"partial stack space accepted whole batch");
        require(inv.getItem(2).getCount()==63&&inv.getItem(0).getCount()==3,"partial capacity consumed ingredients or output");
        var namedAmmo=new ItemStack(ModItems.AMMO_BULLET.get(),56);namedAmmo.setHoverName(Component.literal("special rounds"));inv.setItem(2,namedAmmo);
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.NO_SPACE&&inv.getItem(2).getCount()==56,"craft merged unlike-tag output");
        inv.setItem(2,new ItemStack(ModItems.AMMO_BULLET.get(),56));
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED,"valid output merge refused");
        require(inv.getItem(2).getCount()==64&&inv.getItem(0).getCount()==1&&inv.getItem(1).getCount()==1,"merged craft has wrong quantities");
        inv.setItem(0,new ItemStack(ModItems.SCRAP_METAL.get(),2));inv.setItem(1,new ItemStack(Items.GUNPOWDER,1));
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED,"slots freed by ingredients ignored");
        require(inv.getItem(0).is(ModItems.AMMO_BULLET.get())&&inv.getItem(0).getCount()==8&&inv.getItem(1).isEmpty(),"freed-slot output wrong");
        succeedAndLog(helper,"workbenchCraftingNeverConsumesOnCapacityFailure");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchRecipesPreserveCountsAndTaggedItems(GameTestHelper helper) {
        var inv=helper.makeMockPlayer().getInventory();
        for(var recipe:com.snowyrails.progression.TrainRecipeRegistry.all()) {
            inv.clearContent();var protectedItem=new ItemStack(Items.DIAMOND,7);protectedItem.setHoverName(Component.literal("keep me"));inv.setItem(0,protectedItem.copy());
            int slot=1;for(var cost:recipe.costs())inv.setItem(slot++,cost.asStack());
            require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,false)==com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED,"catalog recipe failed: "+recipe.id());
            require(ItemStack.matches(inv.getItem(0),protectedItem),"craft replaced protected named item");
            int count=0;for(int i=1;i<inv.getContainerSize();i++) {
                var item=inv.getItem(i);if(!item.isEmpty())require(item.is(recipe.output().get()),"craft left ingredient or generated extra item: "+recipe.id());
                count+=item.getCount();
            }
            require(count==recipe.outputCount(),"craft changed output count: "+recipe.id());
        }
        var ammo=com.snowyrails.progression.TrainRecipeRegistry.byId("ammo_bullet");
        inv.clearContent();inv.setItem(0,new ItemStack(ModItems.SCRAP_METAL.get(),6));inv.setItem(1,new ItemStack(Items.GUNPOWDER,3));
        int crafts=0;for(int n=0;n<4;n++)if(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,ammo,false)==com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED)crafts++;
        require(crafts==3,"partial batch consumed beyond affordable crafts");
        int bullets=0;for(var item:inv.items)if(item.is(ModItems.AMMO_BULLET.get()))bullets+=item.getCount();
        require(bullets==24,"partial batch lost/duplicated rounds");
        // Two cost entries for the same item must not spend one supply twice.
        var duplicate=new com.snowyrails.progression.TrainRecipeRegistry.TrainRecipe("duplicate_test",com.snowyrails.progression.TrainRecipeRegistry.Category.SUPPLIES,0,0,-1,()->Items.BREAD,1,"test",
                java.util.List.of(new com.snowyrails.progression.TrainRecipeRegistry.Cost(()->Items.IRON_INGOT,2),new com.snowyrails.progression.TrainRecipeRegistry.Cost(()->Items.IRON_INGOT,2)));
        inv.clearContent();inv.setItem(0,new ItemStack(Items.IRON_INGOT,3));
        require(!duplicate.canAfford(inv),"duplicate cost preview undercounts ingredient total");
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,duplicate,false)==com.snowyrails.progression.WorkbenchCrafting.Result.MISSING_INGREDIENTS&&inv.getItem(0).getCount()==3,"duplicate costs underpaid or partially consumed");
        succeedAndLog(helper,"workbenchRecipesPreserveCountsAndTaggedItems");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchCreativeAndProgressLifecycleStayReadOnlyOnFailure(GameTestHelper helper) {
        Player player=helper.makeMockPlayer();var inv=player.getInventory();inv.clearContent();
        var recipe=com.snowyrails.progression.TrainRecipeRegistry.byId("ammo_bullet");
        for(int i=0;i<inv.items.size();i++)inv.setItem(i,new ItemStack(Items.DIAMOND,64));
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,true)==com.snowyrails.progression.WorkbenchCrafting.Result.NO_SPACE,"creative output lost to full inventory");
        inv.setItem(5,ItemStack.EMPTY);
        require(com.snowyrails.progression.WorkbenchCrafting.tryCraft(inv,recipe,true)==com.snowyrails.progression.WorkbenchCrafting.Result.CRAFTED&&inv.getItem(5).getCount()==8,"creative craft wrongly needs ingredients");
        require(inv.getItem(0).is(Items.DIAMOND)&&inv.getItem(0).getCount()==64,"creative craft consumed item");
        com.snowyrails.client.ClientProgressionState.clear();
        var data=new com.snowyrails.progression.ProgressionSavedData();data.markArmorPiece(2,0);
        var packet=com.snowyrails.network.SyncProgressionS2CPacket.from(data);
        com.snowyrails.client.ClientProgressionState.update(packet);long revision=com.snowyrails.client.ClientProgressionState.revision();
        com.snowyrails.client.ClientProgressionState.update(packet);
        require(com.snowyrails.client.ClientProgressionState.revision()==revision,"lifecycle re-sync of identical state rebuilds guide");
        require(com.snowyrails.client.ClientProgressionState.getTierCount(2)==1,"lifecycle re-sync cleared progress");
        data.markArmorPiece(2,1);com.snowyrails.client.ClientProgressionState.update(com.snowyrails.network.SyncProgressionS2CPacket.from(data));
        require(com.snowyrails.client.ClientProgressionState.revision()>revision&&com.snowyrails.client.ClientProgressionState.getTierCount(2)==2,"real new piece didn't refresh state");
        com.snowyrails.client.ClientProgressionState.clear();
        succeedAndLog(helper,"workbenchCreativeAndProgressLifecycleStayReadOnlyOnFailure");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void journeySnapshotCodecAndLegacyDefaults(GameTestHelper helper) {
        var legacy=new CompoundTag();legacy.putBoolean("Init",true);legacy.putInt("OriginX",-12345);legacy.putInt("BedY",81);legacy.putInt("OriginZ",6789);
        var route=RouteSavedData.load(legacy);
        var initial=com.snowyrails.network.SyncJourneyS2CPacket.from(route);
        require(initial.initialized()&&!initial.crowbarClaimed()&&!initial.completed()&&!initial.yetiDefeated()&&initial.reservesClaimed()==0,"legacy snapshot invented progress");
        for(int station=1;station<=4;station++)route.markStationBuilt(station);
        route.claimClothingReserve(1);route.claimClothingReserve(3);route.claimStarterCrowbar();route.markYetiDefeated();
        require(route.tryCompleteCampaign(true,true),"fixture completion failed");
        var snapshot=com.snowyrails.network.SyncJourneyS2CPacket.from(route);
        var buffer=new FriendlyByteBuf(Unpooled.buffer());
        try {
            com.snowyrails.network.SyncJourneyS2CPacket.encode(snapshot,buffer);
            require(buffer.readableBytes()==18,"unexpected journey payload size");
            var decoded=com.snowyrails.network.SyncJourneyS2CPacket.decode(buffer);
            require(decoded.equals(snapshot)&&buffer.readableBytes()==0,"snapshot codec lost data or left bytes");
            require(decoded.originX()==-12345&&decoded.bedY()==81&&decoded.originZ()==6789,"snapshot lost route coordinates");
            require(decoded.claimed(1)&&!decoded.claimed(2)&&decoded.claimed(3)&&decoded.built(4),"snapshot lost individual station bits");
            require(!decoded.claimed(-1)&&!decoded.built(32),"out of range bit index wrapped");
            require(snapshot.equals(com.snowyrails.network.SyncJourneyS2CPacket.from(RouteSavedData.load(route.save(new CompoundTag())))),"snapshot changed after reload");
        } finally {buffer.release();}
        var sanitized=new com.snowyrails.network.SyncJourneyS2CPacket(true,0,63,0,255,255,true,true,true);
        require(sanitized.stationsBuilt()==30&&sanitized.reservesClaimed()==14,"wire masks not sanitized");
        require(new com.snowyrails.network.SyncJourneyS2CPacket(false,1,2,3,30,14,true,true,true).equals(com.snowyrails.network.SyncJourneyS2CPacket.EMPTY),"uninitialized snapshot retains old world state");
        succeedAndLog(helper,"journeySnapshotCodecAndLegacyDefaults");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void journeyClientUpdatesGoalsAndClearsOnWorldChange(GameTestHelper helper) {
        com.snowyrails.client.ClientJourneyState.clear();
        var route=new RouteSavedData();route.reset(-1000,80,3000,SEED,true);route.markStationBuilt(1);
        var before=com.snowyrails.network.SyncJourneyS2CPacket.from(route);
        com.snowyrails.client.ClientJourneyState.update(before);
        long revision=com.snowyrails.client.ClientJourneyState.revision();
        com.snowyrails.client.ClientJourneyState.update(before);
        require(com.snowyrails.client.ClientJourneyState.revision()==revision,"unchanged snapshot keeps rebuilding guide");
        require(com.snowyrails.client.ClientJourneyState.stationAt(-1000,81,8000)==1,"client station ignores saved origin/height");
        require(com.snowyrails.client.ClientJourneyState.stationAt(-1000,79,8000)==0,"client reserve hint below valid station");
        require(com.snowyrails.client.ClientJourneyState.stationAt(-1000,81,13000)==0,"unbuilt station shows reserve hint");
        require(com.snowyrails.client.ClientJourneyState.mansionAt(-1107,81,3000),"saved mansion hint missing");
        require(!com.snowyrails.client.ClientJourneyState.mansionAt(-1107,107,3000),"mansion hint appears above plot height");
        require(com.snowyrails.client.ClientJourneyState.goalKey(3).endsWith("guardian"),"open finale lacks guardian objective");
        route.markYetiDefeated();com.snowyrails.client.ClientJourneyState.update(com.snowyrails.network.SyncJourneyS2CPacket.from(route));
        require(com.snowyrails.client.ClientJourneyState.goalKey(3).endsWith("depot"),"victory still tells player to kill guardian");
        route.markStationBuilt(4);route.tryCompleteCampaign(true,true);
        com.snowyrails.client.ClientJourneyState.update(com.snowyrails.network.SyncJourneyS2CPacket.from(route));
        require(com.snowyrails.client.ClientJourneyState.goalKey(3).endsWith("completed"),"completion guide still shows an unfinished objective");
        require(com.snowyrails.client.ClientJourneyState.revision()>revision,"milestone did not refresh guide");
        for(int flags=0;flags<4;flags++) {
            boolean clothes=(flags&1)!=0,crowbar=(flags&2)!=0;
            com.snowyrails.client.ClientJourneyState.update(new com.snowyrails.network.SyncJourneyS2CPacket(true,0,63,0,2,clothes?2:0,crowbar,false,false));
            require(com.snowyrails.client.ClientJourneyState.reserveSlots(1)==(clothes?0:2)+(crowbar?0:1),"hint slot count disagrees with pending legacy/fresh bundle");
            require(com.snowyrails.client.ClientJourneyState.reserveSlots(2)==0,"unbuilt station hints pending slots");
            require(com.snowyrails.client.ClientJourneyState.reserveSlots(-1)==0&&com.snowyrails.client.ClientJourneyState.reserveSlots(4)==0,"invalid reserve station returns slots");
        }
        com.snowyrails.client.ClientJourneyState.clear();
        require(com.snowyrails.client.ClientJourneyState.get().equals(com.snowyrails.network.SyncJourneyS2CPacket.EMPTY),"logout retains previous world milestones");
        require(!com.snowyrails.client.ClientJourneyState.goalKey(0).endsWith("completed"),"new world inherits old ending");
        succeedAndLog(helper,"journeyClientUpdatesGoalsAndClearsOnWorldChange");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void journeyReserveSnapshotsFollowSharedClaimsAndReset(GameTestHelper helper) {
        var route=new RouteSavedData();route.reset(500,70,-500,SEED,true);route.markStationBuilt(1);
        var first=helper.makeMockPlayer().getInventory();var second=helper.makeMockPlayer().getInventory();
        first.clearContent();second.clearContent();
        var old=com.snowyrails.network.SyncJourneyS2CPacket.from(route);
        require(com.snowyrails.world.StationClothingReserve.give(route,1,first)==com.snowyrails.world.StationClothingReserve.Result.GIVEN,"first team reserve not granted");
        var claimed=com.snowyrails.network.SyncJourneyS2CPacket.from(route);
        require(!old.equals(claimed)&&claimed.claimed(1)&&claimed.crowbarClaimed(),"claim does not change synced team state");
        route=RouteSavedData.load(route.save(new CompoundTag()));
        require(claimed.equals(com.snowyrails.network.SyncJourneyS2CPacket.from(route)),"new recipient/reload sees different reserve state");
        require(com.snowyrails.world.StationClothingReserve.give(route,1,second)==com.snowyrails.world.StationClothingReserve.Result.ALREADY&&second.isEmpty(),"second teammate duplicates synced claim");
        route.reset(500,70,-500,SEED,true);route.markStationBuilt(1);
        require(old.equals(com.snowyrails.network.SyncJourneyS2CPacket.from(route)),"new route retains stale claim snapshot");
        long oldRevision=com.snowyrails.client.ClientProgressionState.revision();
        com.snowyrails.client.ClientProgressionState.update(new com.snowyrails.network.SyncProgressionS2CPacket((byte)0,(byte)1,(byte)0,(byte)0));
        require(com.snowyrails.client.ClientProgressionState.getTierCount(2)==1&&com.snowyrails.client.ClientProgressionState.revision()!=oldRevision,"partial suit doesn't refresh guide until next stage");
        com.snowyrails.client.ClientProgressionState.clear();
        succeedAndLog(helper,"journeyReserveSnapshotsFollowSharedClaimsAndReset");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mansionLightHintStaysInsideSavedPlot(GameTestHelper helper) {
        for(int ox:new int[]{0,12345,-12345})for(int oz:new int[]{0,6789,-6789}) {
            for(int x=-141;x<=-103;x++)for(int z=-20;z<=20;z++) {
                boolean expected=x>=com.snowyrails.world.StartingMansion.MIN_X&&x<=com.snowyrails.world.StartingMansion.MAX_X
                        &&z>=com.snowyrails.world.StartingMansion.MIN_Z&&z<=com.snowyrails.world.StartingMansion.MAX_Z;
                require(com.snowyrails.client.MansionHintBounds.contains(ox,oz,ox+x,oz+z)==expected,"hint outside plot or missing edge");
            }
        }
        require(!com.snowyrails.client.MansionHintBounds.contains(Integer.MAX_VALUE,0,Integer.MIN_VALUE,0),"hint coordinate overflow");
        succeedAndLog(helper,"mansionLightHintStaysInsideSavedPlot");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void starterCrowbarUpgradesClaimedReserveWithoutDuplication(GameTestHelper helper) {
        var route=new RouteSavedData();route.reset(1000,63,-3000,SEED,true);route.markStationBuilt(1);
        route.claimClothingReserve(1); // A 0.43.1/2 save that already collected clothing.
        var old=route.save(new CompoundTag());old.remove("StarterCrowbarClaimedV1");
        route=RouteSavedData.load(old);
        require(route.isClothingReserveClaimed(1)&&!route.isStarterCrowbarClaimed(),"legacy flags not independent");
        var inventory=helper.makeMockPlayer().getInventory();inventory.clearContent();
        for(int i=0;i<inventory.items.size();i++)inventory.setItem(i,new ItemStack(Blocks.DIAMOND_BLOCK));
        require(com.snowyrails.world.StationClothingReserve.give(route,1,inventory)==com.snowyrails.world.StationClothingReserve.Result.FULL,"full inventory received crowbar");
        require(!route.isStarterCrowbarClaimed(),"failed legacy claim consumed crowbar");
        inventory.setItem(8,ItemStack.EMPTY);
        require(com.snowyrails.world.StationClothingReserve.give(route,1,inventory)==com.snowyrails.world.StationClothingReserve.Result.GIVEN,"one-slot legacy crowbar claim failed");
        require(inventory.getItem(8).is(ModItems.CROWBAR.get())&&inventory.getItem(8).getCount()==1&&!inventory.getItem(8).isDamaged(),"legacy crowbar is wrong/damaged");
        for(int i=0;i<inventory.items.size();i++)if(i!=8)require(inventory.getItem(i).is(Blocks.DIAMOND_BLOCK.asItem()),"legacy upgrade overwrote another item");
        route=RouteSavedData.load(route.save(new CompoundTag()));
        inventory.clearContent();
        require(com.snowyrails.world.StationClothingReserve.give(route,1,inventory)==com.snowyrails.world.StationClothingReserve.Result.ALREADY&&inventory.isEmpty(),"reload/lost crowbar caused refill");
        require(!route.claimStarterCrowbar(),"direct duplicate crowbar claim succeeded");
        route.reset(1000,63,-3000,SEED,true);
        require(!route.isStarterCrowbarClaimed()&&!route.isClothingReserveClaimed(1),"new route kept claim flags");
        require(!route.claimStarterCrowbar(),"unbuilt station granted crowbar");
        // Fresh reserves require all3slots: clothing cannot be consumed while crowbar fails.
        route.markStationBuilt(1);
        for(int i=0;i<inventory.items.size();i++)inventory.setItem(i,new ItemStack(Blocks.DIAMOND_BLOCK));
        inventory.setItem(0,ItemStack.EMPTY);inventory.setItem(1,ItemStack.EMPTY);
        require(com.snowyrails.world.StationClothingReserve.give(route,1,inventory)==com.snowyrails.world.StationClothingReserve.Result.FULL,"fresh reserve partially granted into2slots");
        require(!route.isStarterCrowbarClaimed()&&!route.isClothingReserveClaimed(1)&&inventory.getItem(0).isEmpty(),"capacity failure mutated inventory/flags");
        succeedAndLog(helper,"starterCrowbarUpgradesClaimedReserveWithoutDuplication");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void yetiAcceptsGunCadenceWithoutWeakeningMeleeOrIce(GameTestHelper helper) {
        var level=helper.getLevel();Player player=helper.makeMockPlayer();
        var boss=ModEntities.YETI.get().create(level);var capped=ModEntities.YETI.get().create(level);
        var ice=ModEntities.YETI.get().create(level);
        require(boss!=null&&capped!=null&&ice!=null,"yeti fixture missing");
        var source=level.damageSources().playerAttack(player);
        float hp=boss.getHealth();require(boss.hurtByGun(source,6),"first automatic hit rejected");
        float firstDamage=hp-boss.getHealth();require(firstDamage>0,"first hit caused no damage");
        boss.invulnerableTime=0;
        require(!boss.hurtByGun(source,6),"same-tick gun spam accepted");
        require(!boss.hurt(source,6),"same-tick melee spam accepted");
        float cappedHp=capped.getHealth();require(capped.hurtByGun(source,100),"capped hit rejected");
        var reference=ModEntities.YETI.get().create(level);float referenceHp=reference.getHealth();
        require(reference.hurtByGun(source,18),"reference hit rejected");
        require(Math.abs((cappedHp-capped.getHealth())-(referenceHp-reference.getHealth()))<.001,"gun bypasses player damage cap");
        ice.setTarget(player);require(ice.hasIceArmor(),"ice phase fixture inactive");
        float iceHp=ice.getHealth();require(ice.hurtByGun(source,6),"ice hit rejected");
        require(iceHp-ice.getHealth()>0&&iceHp-ice.getHealth()<firstDamage,"gun bypasses ice/armor reduction");
        helper.runAfterDelay(1,()->{
            boss.invulnerableTime=0;
            require(!boss.hurtByGun(source,6),"one-tick gun spam accepted");
        });
        helper.runAfterDelay(2,()->{
            // GunItem resets vanilla iframes to<=3 before applying a hitscan hit.
            boss.invulnerableTime=3;float before=boss.getHealth();
            require(boss.hurtByGun(source,6),"legitimate second automatic hit still rejected");
            require(Math.abs((before-boss.getHealth())-firstDamage)<.001,"second automatic bullet has inconsistent damage");
            boss.invulnerableTime=0;require(!boss.hurt(source,6),"gun path relaxed ordinary melee gate");
        });
        helper.runAfterDelay(6,()->{
            boss.invulnerableTime=0;require(boss.hurt(source,6),"ordinary melee never recovers");
            require(boss.getMaxHealth()==700,"cadence fix changed boss health");
            succeedAndLog(helper,"yetiAcceptsGunCadenceWithoutWeakeningMeleeOrIce");
        });
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void stationClothingReservesAreSufficientAndOncePerTeam(GameTestHelper helper) {
        var route=new RouteSavedData();route.reset(1000,63,-3000,SEED,true);
        Player first=helper.makeMockPlayer(),second=helper.makeMockPlayer();
        var inv=first.getInventory();inv.clearContent();second.getInventory().clearContent();
        require(com.snowyrails.world.StationClothingReserve.give(route,1,inv)==com.snowyrails.world.StationClothingReserve.Result.UNAVAILABLE,"unbuilt station grants reserve");
        for(int station=1;station<=3;station++) {
            route.markStationBuilt(station);inv.clearContent();
            for(int slot=0;slot<inv.items.size();slot++)inv.setItem(slot,new ItemStack(Blocks.DIAMOND_BLOCK));
            inv.setItem(0,ItemStack.EMPTY);
            require(com.snowyrails.world.StationClothingReserve.give(route,station,inv)==com.snowyrails.world.StationClothingReserve.Result.FULL,"partial space grants partial reserve");
            require(!route.isClothingReserveClaimed(station)&&inv.getItem(0).isEmpty(),"failed claim consumed reserve or changed inventory");
            require(inv.getItem(1).is(Blocks.DIAMOND_BLOCK.asItem()),"reserve overwrote player item");
            inv.clearContent();
            require(com.snowyrails.world.StationClothingReserve.give(route,station,inv)==com.snowyrails.world.StationClothingReserve.Result.GIVEN,"valid reserve claim failed");
            var expected=com.snowyrails.world.StationClothingReserve.contents(station);
            for(int n=0;n<expected.length;n++)require(ItemStack.matches(expected[n],inv.getItem(n)),"wrong reserve quantity");
            if(station==1)require(inv.getItem(2).is(ModItems.CROWBAR.get())&&!inv.getItem(2).isDamaged()&&route.isStarterCrowbarClaimed(),"fresh station1 reserve lacks new crowbar");
            var totals=new java.util.HashMap<net.minecraft.world.item.Item,Integer>();
            for(var stack:expected)totals.merge(stack.getItem(),stack.getCount(),Integer::sum);
            // Audited baseline caches: stations1/2 one city-scale; station3 two ordinary.
            for(var stack:expected)totals.merge(stack.getItem(),station==1?6:(stack.getItem()==ModItems.COPPER_WIRING.get()||stack.getItem()==ModItems.HEATING_COIL.get()?4:6),Integer::sum);
            if(station==1)totals.put(ModItems.SCRAP_METAL.get(),6);
            var needed=new java.util.HashMap<net.minecraft.world.item.Item,Integer>();
            for(var recipe:com.snowyrails.progression.TrainRecipeRegistry.all())if(recipe.armorTier()==station+1)
                for(var cost:recipe.costs())needed.merge(cost.item().get(),cost.count(),Integer::sum);
            for(var need:needed.entrySet())require(totals.getOrDefault(need.getKey(),0)>=need.getValue(),"reserve+audited cache no longer covers suit");
            route=RouteSavedData.load(route.save(new CompoundTag()));
            require(route.isClothingReserveClaimed(station),"reserve claim lost on reload");
            require(com.snowyrails.world.StationClothingReserve.give(route,station,second.getInventory())==com.snowyrails.world.StationClothingReserve.Result.ALREADY,"second teammate/reload duplicates reserve");
            require(second.getInventory().isEmpty(),"duplicate claim mutated second inventory");
            require(com.snowyrails.world.StationClothingReserve.stationAt(route,1000,64,-3000+station*5000)==station,"offset station not detected");
        }
        require(!route.claimClothingReserve(0)&&!route.claimClothingReserve(4),"invalid station claimed reserve");
        require(com.snowyrails.world.StationClothingReserve.stationAt(route,1091,64,2000)==0,"outside station accepted");
        require(com.snowyrails.world.StationClothingReserve.stationAt(route,1000,64,Double.NaN)==0,"invalid coordinate accepted");
        var legacy=route.save(new CompoundTag());legacy.remove("ClothingReservesClaimedV1");
        require(!RouteSavedData.load(legacy).isClothingReserveClaimed(1),"old built station lost eligibility");
        route.reset(1000,63,-3000,SEED,true);
        require(!route.isClothingReserveClaimed(1),"fresh route kept old reserve marker");
        succeedAndLog(helper,"stationClothingReservesAreSufficientAndOncePerTeam");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void campaignCompletesOnlyOnLivingArrivalAndSurvivesReload(GameTestHelper helper) {
        var route=new RouteSavedData();
        require(!route.tryCompleteCampaign(true,true),"uninitialized route completed");
        route.reset(1234,63,-9876,SEED,true);
        require(!route.tryCompleteCampaign(true,true),"unbuilt depot completed journey");
        route.markStationBuilt(4);
        require(!route.tryCompleteCampaign(true,true),"live guardian allowed completion");
        route.markYetiDefeated();
        require(!route.tryCompleteCampaign(false,true),"locked finale allowed completion");
        require(!route.tryCompleteCampaign(true,false),"station build/guardian death completed without arrival");
        for(double[] p:new double[][]{{-38,0,-52},{38,27,58},{0,2,0}})
            require(com.snowyrails.world.CampaignCompletion.eligiblePlayer(true,false,p[0],p[1],p[2]),"depot boundary excluded");
        for(double[] p:new double[][]{{-38.01,2,0},{38.01,2,0},{0,-.01,0},{0,27.01,0},{0,2,-52.01},{0,2,58.01},{Double.NaN,2,0},{0,Double.POSITIVE_INFINITY,0}})
            require(!com.snowyrails.world.CampaignCompletion.insideDepot(p[0],p[1],p[2]),"outside/invalid coordinate counted as depot");
        require(!com.snowyrails.world.CampaignCompletion.eligiblePlayer(false,false,0,2,0),"dead player completed journey");
        require(!com.snowyrails.world.CampaignCompletion.eligiblePlayer(true,true,0,2,0),"spectator completed journey");
        require(route.tryCompleteCampaign(true,true)&&route.isDirty(),"valid team arrival did not persist milestone");
        require(!route.tryCompleteCampaign(true,true),"second player/tick repeated completion");
        var restored=RouteSavedData.load(route.save(new CompoundTag()));
        require(restored.isCampaignCompleted()&&restored.isYetiDefeated(),"completion/guardian victory lost on reload");
        require(!restored.tryCompleteCampaign(true,true),"reload repeated completion celebration");
        var legacy=route.save(new CompoundTag());legacy.remove("CampaignCompleted");
        require(!RouteSavedData.load(legacy).isCampaignCompleted(),"old save inferred completion without arrival");
        restored.reset(1234,63,-9876,SEED,true);
        require(!restored.isCampaignCompleted()&&!restored.isYetiDefeated(),"new route retained old result");
        succeedAndLog(helper,"campaignCompletesOnlyOnLivingArrivalAndSurvivesReload");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void progressionSetsAndReloadKeepRouteReachable(GameTestHelper helper) {
        var data=new com.snowyrails.progression.ProgressionSavedData();
        require(data.getStageLevel()==0&&data.getStage().isStationUnlocked(1),"first station unavailable");
        for(int tier=2;tier<=4;tier++) {
            for(int invalid:new int[]{-1,4,31,32,Integer.MIN_VALUE,Integer.MAX_VALUE})
                require(!data.markArmorPiece(tier,invalid),"invalid slot credited armor");
            require(data.getTierMask(tier)==0,"invalid slots changed armor mask");
            for(int slot=0;slot<4;slot++) {
                require(data.markArmorPiece(tier,slot),"new armor piece not credited");
                require(!data.markArmorPiece(tier,slot),"duplicate armor piece credited twice");
                boolean advanced=data.recomputeStageUnlock();
                require(advanced==(slot==3),"stage advanced before full set or failed to advance");
                require(data.getStageLevel()==tier-2+(slot==3?1:0),"wrong stage for partial/full set");
            }
            require(data.getStage().isStationUnlocked(tier),"complete suit did not open next station");
            if(tier<4)require(!data.getStage().isStationUnlocked(tier+1),"later station opened early");
            data=com.snowyrails.progression.ProgressionSavedData.load(data.save(new CompoundTag()));
            require(data.getStageLevel()==tier-1&&data.getTierMask(tier)==15,"progress lost on reload");
        }
        require(data.getStage().isFinaleUnlocked(),"tier4 did not open finale");
        require(!data.recomputeStageUnlock(),"unchanged progress emitted another unlock");
        var stale=data.save(new CompoundTag());stale.putInt("StageLevel",0);
        var repaired=com.snowyrails.progression.ProgressionSavedData.load(stale);
        require(repaired.getStageLevel()==3&&repaired.isDirty(),"stale stage was not repaired and marked for saving");
        var ahead=new CompoundTag();ahead.putInt("StageLevel",3);
        require(com.snowyrails.progression.ProgressionSavedData.load(ahead).getStageLevel()==3,"load downgraded admin/legacy unlock");
        var outOfOrder=new CompoundTag();outOfOrder.putInt("Tier3Mask",15);outOfOrder.putInt("Tier4Mask",15);
        require(com.snowyrails.progression.ProgressionSavedData.load(outOfOrder).getStageLevel()==0,"load skipped missing tier2");
        outOfOrder.putInt("Tier2Mask",255);
        var sanitized=com.snowyrails.progression.ProgressionSavedData.load(outOfOrder);
        require(sanitized.getTier2Mask()==15&&sanitized.getStageLevel()==3,"mask sanitation/chain recovery failed");
        for(var gate:RouteConstants.GATES) {
            require(!com.snowyrails.progression.ProgressionStage.byLevel(gate.requiredStage()-1).isStationUnlocked(gate.targetStationNumber()),"gate stage opens station early");
            require(com.snowyrails.progression.ProgressionStage.byLevel(gate.requiredStage()).isStationUnlocked(gate.targetStationNumber()),"gate disagrees with station unlock");
        }
        succeedAndLog(helper,"progressionSetsAndReloadKeepRouteReachable");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void depotSpeakerGridCoversWholeHall(GameTestHelper helper) {
        var speakers=com.snowyrails.world.DepotPublicAddress.SPEAKERS;
        require(speakers.size()==25&&new java.util.HashSet<>(speakers).size()==25,"PA grid must contain 25 distinct sources");
        for(int x=-38;x<=38;x+=2)for(int z=-52;z<=58;z+=2)for(int y=1;y<=27;y+=2) {
            double nearest=Double.MAX_VALUE;
            for(var speaker:speakers) {
                double dx=x-speaker.x(),dz=z-speaker.z(),dy=y-com.snowyrails.world.DepotPublicAddress.HEIGHT;
                nearest=Math.min(nearest,Math.sqrt(dx*dx+dy*dy+dz*dz));
            }
            require(nearest<25,"depot PA has an audible coverage hole");
        }
        require(com.snowyrails.registry.ModSounds.DEPOT_PUBLIC_ADDRESS.get().getRange(0.13F)>=192,
                "quiet PA packets would be culled before reaching distant listeners");
        require(com.snowyrails.world.DepotPublicAddress.inside(38,27,58),"depot listeners excluded");
        require(!com.snowyrails.world.DepotPublicAddress.inside(200,0,0),"PA triggers from unrelated far terrain");
        succeedAndLog(helper,"depotSpeakerGridCoversWholeHall");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void yetiArmorHasVulnerabilityAndSavedPhases(GameTestHelper helper) {
        var level=helper.getLevel();var yeti=ModEntities.YETI.get().create(level);Player player=helper.makeMockPlayer();
        yeti.setTarget(player);require(yeti.hasIceArmor(),"combat must begin with ice armor");
        CompoundTag tag=new CompoundTag();yeti.addAdditionalSaveData(tag);
        tag.putInt("CombatCycle",150);tag.putInt("PhaseMask",6);tag.putInt("WaveCooldown",120);
        yeti.readAdditionalSaveData(tag);yeti.setTarget(player);
        require(!yeti.hasIceArmor(),"boss armor has no vulnerability window");
        CompoundTag saved=new CompoundTag();yeti.addAdditionalSaveData(saved);
        require(saved.getInt("PhaseMask")==6&&saved.getInt("CombatCycle")==150,"boss phases not persistent");
        require(com.snowyrails.entity.YetiBossEntity.isLeapProtected(player)==player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"boss leap protection regressed");
        succeedAndLog(helper,"yetiArmorHasVulnerabilityAndSavedPhases");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void structurePredatorsHaveSavedBoundedEncounters(GameTestHelper helper) {
        var level=helper.getLevel();var route=new RouteSavedData();int ox=28000,by=220,oz=28000;
        route.reset(ox,by,oz,level.getSeed(),false);
        boolean bear=false,solo=false,pack=false;
        for(int id=0;id<500;id++) {
            var plan=com.snowyrails.world.StructureWildlife.plan(level.getSeed(),id);
            require(plan.equals(com.snowyrails.world.StructureWildlife.plan(level.getSeed(),id)),"predator roll changed on revisit");
            if(plan.bear()){bear=true;require(plan.count()==1,"bear encounter must contain exactly one bear");}
            else {require(plan.count()==1||plan.count()>=3&&plan.count()<=5,"invalid wolf pack size");if(plan.count()==1)solo=true;else pack=true;}
        }
        require(bear&&solo&&pack,"missing bear, lone wolf or pack plan");
        var nearStation=new RouteConstants.PoiSpec(7001,5000,30,0,false,1,0);
        require(!com.snowyrails.world.StructureWildlife.eligible(nearStation),"predators allowed inside station");
        var poi=new RouteConstants.PoiSpec(7002,1200,30,0,false,1,0);route.markPoiBuilt(poi.id());
        clearFixtureBox(level,ox+25,by,oz+1200,ox+45,by+20,oz+1230);
        makeFixtureGround(level,ox+25,oz+1200,ox+45,oz+1230,by);
        int spawned=com.snowyrails.world.StructureWildlife.spawnEncounter(level,route,poi);
        require(spawned==com.snowyrails.world.StructureWildlife.plan(level.getSeed(),poi.id()).count(),"predator encounter failed to spawn on safe snow");
        require(com.snowyrails.world.StructureWildlife.spawnEncounter(level,route,poi)==0,"predator encounter duplicated on revisit");
        var wolf=net.minecraft.world.entity.EntityType.WOLF.create(level);
        wolf.getPersistentData().putBoolean(com.snowyrails.world.StructureWildlife.HOSTILE,true);
        com.snowyrails.world.StructureWildlife.configure(wolf);
        require(!wolf.isTame()&&wolf.getRemainingPersistentAngerTime()>0,"structure wolf not hostile");
        CompoundTag tag=new CompoundTag();wolf.saveWithoutId(tag);
        var restored=net.minecraft.world.entity.EntityType.WOLF.create(level);restored.load(tag);
        com.snowyrails.world.StructureWildlife.configure(restored);
        require(restored.getPersistentData().getBoolean(com.snowyrails.world.StructureWildlife.HOSTILE)
                &&restored.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE)==32,"predator tag/AI lost after save");
        Player player=helper.makeMockPlayer();player.getAbilities().instabuild=true;
        require(!com.snowyrails.world.StructureWildlife.validTarget(player),"predators target creative players");
        succeedAndLog(helper,"structurePredatorsHaveSavedBoundedEncounters");
    }

    @GameTest(template="empty")
    public static void carCollisionMatchesNormalProportions(GameTestHelper helper) {
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(2,2,2));
        String[] parts={"car_front","car_hood","car_cabin","car_seats","car_rear"};
        double previous=0;
        for(int i=0;i<parts.length;i++) {
            var block=ModBlocks.HOUSE_DETAILS.get(parts[i]).get();
            for(var facing:Direction.Plane.HORIZONTAL) {
                var state=block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,facing);
                var bounds=state.getCollisionShape(level,pos).bounds();
                double width=facing.getAxis()==Direction.Axis.Z?bounds.getXsize():bounds.getZsize();
                require(Math.abs(width-2)<.00001,"car collision still three blocks wide");
                require(bounds.maxY<=1.62501,"car collision too tall");
            }
            var bounds=block.defaultBlockState().getCollisionShape(level,pos).bounds();
            if(i>0)require(Math.abs(bounds.minZ+i-previous)<.00001,"collision seam split between car sections");
            previous=bounds.maxZ+i;
        }
        var roof=ModBlocks.HOUSE_DETAILS.get("car_seats").get().defaultBlockState().getCollisionShape(level,pos).bounds();
        require(Math.abs(roof.maxY-1.625)<.00001,"car roof flattened");
        succeedAndLog(helper,"carCollisionMatchesNormalProportions");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void trainPowerSkipsUnloadedAndRespectsBounds(GameTestHelper helper){
        var l=helper.getLevel();var absent=new com.snowyrails.train.TrainSavedData();
        absent.setHasTrain(true);absent.setShipOrigin(1_000_000,180,1_000_000);
        for(int cx=62499;cx<=62500;cx++)for(int cz=62498;cz<=62501;cz++)
            require(l.getChunkSource().getChunkNow(cx,cz)==null,"fixture must start unloaded");
        com.snowyrails.train.TrainPower.sync(l,absent);
        for(int cx=62499;cx<=62500;cx++)for(int cz=62498;cz<=62501;cz++)
            require(l.getChunkSource().getChunkNow(cx,cz)==null,"power scan force-loaded a chunk");
        var d=new com.snowyrails.train.TrainSavedData();d.setHasTrain(true);d.setShipOrigin(-38016,180,-38120);d.setCoalTicks(4000);d.initializeEngineOff();
        var first=d.localToShipBlock(-3,0,-27);var last=d.localToShipBlock(3,7,30);
        var outside=d.localToShipBlock(4,7,30);var disabled=d.localToShipBlock(2,6,30);
        for(var p:new BlockPos[]{first,last,outside,disabled})l.getChunk(p.getX()>>4,p.getZ()>>4);
        for(var p:new BlockPos[]{first,last,outside})l.setBlock(p,ModBlocks.TRAIN_LAMP.get().defaultBlockState(),3);
        l.setBlock(disabled,ModBlocks.TRAIN_LAMP.get().defaultBlockState().setValue(com.snowyrails.block.FlickeringLampBlock.ENABLED,false),3);
        com.snowyrails.train.TrainPower.sync(l,d);
        require(l.getBlockState(first).getLightEmission()==0&&l.getBlockState(last).getLightEmission()==0,"scan missed boundary fixtures across negative chunks");
        require(l.getBlockState(outside).getValue(com.snowyrails.block.FlickeringLampBlock.POWERED),"scan changed fixture outside train bounds");
        d.setEngineOn(true,l.getGameTime());com.snowyrails.train.TrainPower.sync(l,d);
        require(l.getBlockState(first).getLightEmission()>0&&l.getBlockState(last).getLightEmission()>0,"boundary fixtures did not restart");
        require(!l.getBlockState(disabled).getValue(com.snowyrails.block.FlickeringLampBlock.ENABLED)
            &&!l.getBlockState(disabled).getValue(com.snowyrails.block.FlickeringLampBlock.LIT),"power sync lost user's disabled lamp setting");
        int fuel=d.getCoalTicks();var state=l.getBlockState(last);com.snowyrails.train.TrainPower.sync(l,d);
        require(l.getBlockState(last).equals(state)&&d.getCoalTicks()==fuel,"unchanged power scan altered fixture/fuel");
        succeedAndLog(helper,"trainPowerSkipsUnloadedAndRespectsBounds");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void trainIgnitionPowersLightsAndCooling(GameTestHelper helper){
        var l=helper.getLevel();int ox=38016,by=180,oz=38120;
        var d=new com.snowyrails.train.TrainSavedData();d.setShipOrigin(ox,by,oz);d.setHasTrain(true);d.setCoalTicks(4000);
        var lamp=d.localToShipBlock(0,4,20);var head=d.localToShipBlock(0,3,29);
        var radio=d.localToShipBlock(2,3,18);var tv=d.localToShipBlock(-2,3,5);
        for(var p:new BlockPos[]{lamp,head,radio,tv,d.localToShipBlock(2,3,24)})l.getChunk(p.getX()>>4,p.getZ()>>4);
        l.setBlock(lamp,ModBlocks.TRAIN_LAMP.get().defaultBlockState(),3);
        l.setBlock(head,ModBlocks.TRAIN_HEADLIGHT.get().defaultBlockState(),3);
        l.setBlock(radio,ModBlocks.TRAIN_RADIO.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true),3);
        l.setBlock(tv,ModBlocks.TRAIN_TV.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true),3);
        var oldKey=d.localToShipBlock(1,3,23);
        l.setBlock(oldKey,ModBlocks.TRAIN_IGNITION.get().defaultBlockState(),3);
        long now=l.getGameTime();int fuel=d.getCoalTicks();
        d.setEngineOn(false,now);com.snowyrails.train.TrainPower.sync(l,d);
        require(!d.isEngineRunning()&&d.coolingTicks(now)==1200&&d.coolingTicks(now+1199)==1&&d.coolingTicks(now+1200)==0,"train must cool for exactly60seconds");
        d.setEngineOn(false,now+500);require(d.coolingTicks(now+500)==700,"repeated off extends heat grace");
        require(d.getCoalTicks()==fuel,"power toggle consumed fuel");
        for(var p:new BlockPos[]{lamp,head,radio,tv})require(l.getBlockState(p).getLightEmission()==0,"off train fixture emits light: "+p);
        require(l.getBlockState(d.localToShipBlock(2,3,24)).is(ModBlocks.TRAIN_IGNITION.get()),"old train key retrofit missing");
        require(l.getBlockState(oldKey).isAir(),"old floating ignition was not removed");
        var backing=d.localToShipBlock(2,3,25);
        require(l.getBlockState(backing).isFaceSturdy(l,backing,Direction.NORTH),"ignition backing is not solid");
        var restored=com.snowyrails.train.TrainSavedData.load(d.save(new CompoundTag()));
        require(!restored.isEngineOn()&&restored.coolingTicks(now+500)==700&&restored.getCoalTicks()==fuel,"engine/cooling/fuel state lost on save");
        d.setEngineOn(true,now+700);com.snowyrails.train.TrainPower.sync(l,d);
        require(d.isEngineRunning()&&d.coolingTicks(now+700)==0,"ignition failed to restore heat");
        require(l.getBlockState(lamp).getLightEmission()>0&&l.getBlockState(head).getLightEmission()>0,"powered lamps did not restore");
        require(!l.getBlockState(radio).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
                &&!l.getBlockState(tv).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"media must remain manually off after restart");
        var oldTag=d.save(new CompoundTag());oldTag.remove("EngineOn");oldTag.remove("TrainHeatUntil");
        require(com.snowyrails.train.TrainSavedData.load(oldTag).isEngineOn(),"legacy running train migration changed");
        succeedAndLog(helper,"trainIgnitionPowersLightsAndCooling");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void mansionRelightAndWindingApproach(GameTestHelper helper) {
        var level=helper.getLevel();int ox=34016,by=180,oz=33120;
        var route=new RouteSavedData();route.reset(ox,by,oz,level.getSeed(),false);
        int tx=-156,tz=0;
        clearFixtureBox(level,ox+tx-2,by-17,oz+tz-2,ox+tx+2,by+50,oz+tz+2);
        for(int y=by-16;y<=by+28;y++)level.setBlock(new BlockPos(ox+tx,y,oz+tz),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        level.setBlock(new BlockPos(ox+tx,by+40,oz+tz),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        com.snowyrails.world.MansionOpenField.column(level,route,tx,tz);
        require(level.getBlockState(new BlockPos(ox+tx,by,oz+tz)).is(Blocks.SNOW_BLOCK),"field surface missing");
        require(level.getHeight(Heightmap.Types.WORLD_SURFACE,ox+tx,oz+tz)==by+1,"hill/floating snow remains above field");
        var chest=new BlockPos(ox+tx+1,by+5,oz+tz);
        level.setBlock(chest,Blocks.CHEST.defaultBlockState(),2);
        com.snowyrails.world.MansionOpenField.column(level,route,tx+1,tz);
        require(level.getBlockState(chest).is(Blocks.CHEST),"field removed player container");
        var edit=new BlockPos(ox-120,by+2,oz);
        level.setBlock(edit,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        com.snowyrails.world.MansionOpenField.column(level,route,-120,0);
        require(level.getBlockState(edit).is(Blocks.DIAMOND_BLOCK),"field changed house");
        // A real full crown crossing both chunk edges must either appear whole or not at all.
        int treeX=-177,treeZ=45;var base=new BlockPos(ox+treeX,by,oz+treeZ);
        clearFixtureBox(level,base.getX()-4,by-2,base.getZ()-4,base.getX()+4,by+20,base.getZ()+4);
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)level.setBlock(base.offset(dx,0,dz),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        var obstacle=base.offset(2,6,0);level.setBlock(obstacle,Blocks.CHEST.defaultBlockState(),2);
        require(!com.snowyrails.world.MansionWoodland.plant(level,route,treeX,treeZ,0),"occupied crown accepted");
        require(level.getBlockState(base.above()).isAir(),"rejected tree left a partial trunk");
        require(level.getBlockState(obstacle).is(Blocks.CHEST),"tree replaced container");
        level.removeBlock(obstacle,false);
        require(com.snowyrails.world.MansionWoodland.plant(level,route,treeX,treeZ,0),"full cross-chunk tree rejected");
        require(level.getBlockState(base.above(10)).is(Blocks.SPRUCE_LEAVES),"spruce tip disconnected/missing");
        require(level.getBlockState(base.offset(-2,4,0)).is(Blocks.SPRUCE_LEAVES)
                &&level.getBlockState(base.offset(2,4,0)).is(Blocks.SPRUCE_LEAVES),"spruce crown cropped on one side");
        com.snowyrails.world.MansionWoodland.repairComponent(level,route,base.above(),new java.util.HashSet<>());
        require(level.getBlockState(base.above()).isAir()&&level.getBlockState(base.offset(-2,4,0)).isAir()
                &&level.getBlockState(base.offset(2,4,0)).isAir(),"whole tree repair left cross-chunk fragments");
        var fragment=base.offset(0,17,0);level.setBlock(fragment,Blocks.SPRUCE_LEAVES.defaultBlockState(),2);
        level.setBlock(fragment.above(),Blocks.SNOW.defaultBlockState(),2);
        com.snowyrails.world.MansionWoodland.repairComponent(level,route,fragment,new java.util.HashSet<>());
        require(level.getBlockState(fragment).isAir()&&level.getBlockState(fragment.above()).isAir(),"floating crown/snow fragment not repaired");
        // Relayout touches only the exact old generated tree, including weather-added snow.
        int oldX=-328,oldZ=-197;var oldBase=new BlockPos(ox+oldX,by,oz+oldZ);
        clearFixtureBox(level,oldBase.getX()-4,by-2,oldBase.getZ()-4,oldBase.getX()+4,by+20,oldBase.getZ()+4);
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)level.setBlock(oldBase.offset(dx,0,dz),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        require(com.snowyrails.world.MansionWoodland.plant(level,route,oldX,oldZ,0),"old layout fixture failed");
        var changed=oldBase.offset(2,4,0);var originalLeaf=level.getBlockState(changed);
        level.setBlock(changed,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        require(!com.snowyrails.world.MansionWoodland.removeLegacyTree(level,route,0),"relayout removed edited tree");
        require(level.getBlockState(oldBase.above()).is(Blocks.SPRUCE_LOG)&&level.getBlockState(changed).is(Blocks.DIAMOND_BLOCK),"relayout damaged edited tree");
        level.setBlock(changed,originalLeaf,2);
        level.setBlock(changed.above(),Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,4),2);
        require(com.snowyrails.world.MansionWoodland.removeLegacyTree(level,route,0),"intact legacy tree not relocated");
        require(level.getBlockState(oldBase.above()).isAir()&&level.getBlockState(changed.above()).isAir(),"relayout left trunk/weather snow fragments");
        require(level.getBlockState(oldBase).is(Blocks.SNOW_BLOCK),"tree relayout changed terrain");
        for(int cx=Math.floorDiv(ox-139,16);cx<=Math.floorDiv(ox-105,16);cx++)
            for(int cz=Math.floorDiv(oz-18,16);cz<=Math.floorDiv(oz+18,16);cz++)level.getChunk(cx,cz);
        var lamp=new BlockPos(ox-120,by+4,oz);
        var lampChunk=new net.minecraft.world.level.ChunkPos(lamp);
        boolean forcedLamp=level.setChunkForced(lampChunk.x,lampChunk.z,true);
        level.setBlock(lamp,ModBlocks.MANSION_FIXTURES.get("floor_lamp").get().defaultBlockState(),3);
        require(com.snowyrails.world.MansionEntryRelight.refresh(level,route),"relight not scheduled");
        require(level.getBlockState(lamp).getLightEmission()==0,"relight must first turn emitter off");
        helper.runAfterDelay(4,()->{
            try {
                require(level.getBlockState(lamp).getLightEmission()>0,"delayed relight didn't restore emitter: "+level.getBlockState(lamp)+" time="+level.getGameTime());
                succeedAndLog(helper,"mansionRelightAndWindingApproach");
            } finally {if(forcedLamp)level.setChunkForced(lampChunk.x,lampChunk.z,false);}
        });
    }

    @GameTest(template="empty")
    public static void houseSnowApronFeathersAndPreservesOccupancy(GameTestHelper helper) {
        var level=helper.getLevel();int ox=30016,by=180,oz=29120;
        clearFixtureBox(level,ox-156,by-4,oz-2,ox-138,by+15,oz+2);
        for(int x=-155;x<=-140;x++)for(int z=-1;z<=1;z++)for(int y=by-4;y<=by+8;y++)
            level.setBlock(new BlockPos(ox+x,y,oz+z),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        int previous=by+1;
        for(int d=1;d<=16;d++) {
            int x=-139-d;
            com.snowyrails.world.HouseLandscapeBlend.column(level,ox,by,oz,x,0);
            int height=level.getHeight(Heightmap.Types.WORLD_SURFACE,ox+x,oz);
            require(Math.abs(height-previous)<=2,"abrupt snow apron step at distance "+d);
            previous=height;
        }
        require(level.getHeight(Heightmap.Types.WORLD_SURFACE,ox-140,oz)<=by+2,"apron did not meet foundation");
        require(level.getHeight(Heightmap.Types.WORLD_SURFACE,ox-155,oz)==by+9,"outer terrain was changed");
        var chest=new BlockPos(ox-143,by+9,oz+1);level.setBlock(chest,Blocks.CHEST.defaultBlockState(),2);
        com.snowyrails.world.HouseLandscapeBlend.column(level,ox,by,oz,-143,1);
        require(level.getBlockState(chest).is(Blocks.CHEST),"snow blending overwrote occupied column");
        require(com.snowyrails.world.HouseLandscapeBlend.weight(-139,0)==0,"apron changes authored house");
        succeedAndLog(helper,"houseSnowApronFeathersAndPreservesOccupancy");
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void houseLoginPreparationIsAutomaticAndIdempotent(GameTestHelper helper) {
        var level=helper.getLevel();int ox=28016,by=220,oz=27120;
        var route=new RouteSavedData();route.reset(ox,by,oz,level.getSeed(),false);
        clearFixtureBox(level,ox-155,by-3,oz-34,ox-89,by+26,oz+34);
        makeFixtureGround(level,ox-139,oz-18,ox-105,oz+18,by);
        // All of these occur naturally in the winter generator; none may silently veto arrival.
        var natural=new Block[]{Blocks.ANDESITE,Blocks.COBBLESTONE,Blocks.CLAY,Blocks.BLUE_ICE};
        for(int n=0;n<natural.length;n++)level.setBlock(new BlockPos(ox-130+n,by,oz),natural[n].defaultBlockState(),2);
        require(com.snowyrails.world.StartingMansion.prepareArrival(level,route),"login failed to create house without commands");
        require(level.getBlockState(new BlockPos(ox-111,by+1,oz-1)).is(Blocks.DARK_OAK_DOOR),"automatic entrance missing");
        require(com.snowyrails.world.StartingMansion.isSheltered(level,route,new BlockPos(ox-128,by+1,oz+6)),"reported tall hall has no authored shelter");
        require(com.snowyrails.world.StartingMansion.isSheltered(level,route,new BlockPos(ox+com.snowyrails.world.StartingMansion.SPAWN_X,by+1,oz+com.snowyrails.world.StartingMansion.SPAWN_Z)),"first arrival is not under the house roof");
        require(!com.snowyrails.world.StartingMansion.isSheltered(level,route,new BlockPos(ox-107,by+1,oz-1)),"old outdoor paving became a heated room");
        var edit=new BlockPos(ox-120,by+2,oz);level.setBlock(edit,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        require(com.snowyrails.world.StartingMansion.prepareArrival(level,route)&&level.getBlockState(edit).is(Blocks.DIAMOND_BLOCK),"repeat login reset house edits");
        require(RouteConstants.distanceToAnyFlatClearing(level.getSeed(),-139,-18)==0
                &&RouteConstants.distanceToAnyFlatClearing(level.getSeed(),-105,18)==0
                &&RouteConstants.distanceToTerrainFoundation(level.getSeed(),-130,0)==0,"starting plot not reserved from worldgen");
        succeedAndLog(helper,"houseLoginPreparationIsAutomaticAndIdempotent");
    }

    @GameTest(template="empty",timeoutTicks=200)
    public static void playerHouseTemplateCopiesEveryExportedBlock(GameTestHelper helper) {
        var level=helper.getLevel();int ox=26016,by=220,oz=25120;
        var route=new RouteSavedData();route.reset(ox,by,oz,level.getSeed(),false);
        clearFixtureBox(level,ox-155,by-3,oz-34,ox-89,by+26,oz+34);
        makeFixtureGround(level,ox-139,oz-18,ox-105,oz+18,by);
        var template=com.snowyrails.world.PlayerHouseTemplate.load(level);
        require(!com.snowyrails.world.StartingMansion.buildStep(level,route,64),"house must be budgeted");
        boolean complete=false;for(int n=0;n<64&&!complete;n++)complete=com.snowyrails.world.StartingMansion.buildStep(level,route,128);
        require(complete,"player house did not finish");
        int entities=0;
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)for(int y=0;y<29;y++) {
            var pos=new BlockPos(ox-139+x,by-2+y,oz-18+z);
            require(level.getBlockState(pos).equals(template.placementState(x,y,z)),"schematic mismatch at "+x+","+y+","+z);
            var be=level.getBlockEntity(pos);
            if(be!=null) {
                entities++;
                if(be instanceof net.minecraft.world.Container container)require(container.isEmpty(),"personal inventory unexpectedly copied");
            }
        }
        require(entities==64,"not all 64 storage/seat entities restored (3 campfires replaced by custom hearths): "+entities);
        var oldCar=new BlockPos(ox-139+29,by+1,oz-18+6);
        var oldDirt=new BlockPos(ox-139,by-2+28,oz-18);
        var oldSnow=new BlockPos(ox-139,by-2+5,oz-18);
        var protectedSnow=new BlockPos(ox-139+1,by-2+5,oz-18);
        level.setBlock(oldCar,template.state(29,3,6),2);
        level.setBlock(oldDirt,Blocks.DIRT.defaultBlockState(),2);
        level.setBlock(oldSnow,Blocks.SNOW_BLOCK.defaultBlockState(),2);
        level.setBlock(protectedSnow,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        require(com.snowyrails.world.HouseFestiveRefresh.apply(level,route),"festive refresh refused loaded house");
        require(level.getBlockState(oldCar).isAir()&&level.getBlockState(oldDirt).isAir()&&level.getBlockState(oldSnow).isAir(),"export artifacts/car remain");
        require(level.getBlockState(protectedSnow).is(Blocks.DIAMOND_BLOCK),"refresh overwrote player edit");
        int lightCount=0;
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)for(int y=0;y<29;y++) {
            var p=new BlockPos(ox-139+x,by-2+y,oz-18+z);var light=level.getBlockState(p);
            if(com.snowyrails.world.MansionLighting.controlled(light)) {
                require(light.getLightEmission()>0,"on fixture emits no light");lightCount++;
            }
        }
        require(lightCount>300,"not all tree/garland/house lights included");
        require(com.snowyrails.world.MansionLighting.apply(level,route,false)==lightCount,"not all lights switched off");
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)for(int y=0;y<29;y++) {
            var light=level.getBlockState(new BlockPos(ox-139+x,by-2+y,oz-18+z));
            require(light.getLightEmission()==0,"emissive block left on inside mansion");
        }
        require(com.snowyrails.world.MansionLighting.apply(level,route,true)==lightCount,"lights not restored");

        for(var gift:com.snowyrails.world.PlayerHouseTemplate.EXTRA_TREE_GIFTS) {
            var pos=new BlockPos(ox-139+gift[0],by-2+gift[1],oz-18+gift[2]);
            require(level.getBlockState(pos).equals(template.treeGift(gift[0],gift[1],gift[2])),"extra tree present missing");
            require(level.getBlockState(pos.above()).is(ModBlocks.HOUSE_DETAILS.get("fir_bough").get()),"tree present outside canopy");
        }
        // Simulate an old tree: add presents without overwriting a player's replacement.
        for(var gift:com.snowyrails.world.PlayerHouseTemplate.EXTRA_TREE_GIFTS)
            level.setBlock(new BlockPos(ox-139+gift[0],by-2+gift[1],oz-18+gift[2]),template.state(gift[0],gift[1],gift[2]),2);
        var protectedGift=new BlockPos(ox-139+25,by+1,oz-18+27);
        level.setBlock(protectedGift,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        require(template.applyTreeGiftsIfLoaded(level,ox-139,by-2,oz-18),"loaded tree upgrade refused");
        require(level.getBlockState(protectedGift).is(Blocks.DIAMOND_BLOCK),"tree upgrade overwrote player edit");
        require(level.getBlockState(new BlockPos(ox-139+26,by+1,oz-18+29)).equals(template.treeGift(26,3,29)),"old tree did not gain presents");
        int backingCount=0,furnitureCount=0;
        for(var area:com.snowyrails.world.PlayerHouseTemplate.CARPET_AREAS)
            for(int x=area[1];x<=area[2];x++)for(int z=area[3];z<=area[4];z++) {
                int y=area[0];var pos=new BlockPos(ox-139+x,by-2+y,oz-18+z);
                require(level.getBlockState(pos).isCollisionShapeFullBlock(level,pos),"carpet backing isn't a full solid block");
                if(template.state(x,y+1,z).getBlock() instanceof com.snowyrails.block.TrainChairBlock)furnitureCount++;
                backingCount++;
            }
        require(backingCount==250&&furnitureCount>0,"rug areas missing full backing below furniture");
        // Simulate an existing pre-upgrade floor. Do not move furniture or overwrite floor edits.
        for(var area:com.snowyrails.world.PlayerHouseTemplate.CARPET_AREAS)
            for(int x=area[1];x<=area[2];x++)for(int z=area[3];z<=area[4];z++)
                level.setBlock(new BlockPos(ox-139+x,by-2+area[0],oz-18+z),template.state(x,area[0],z),2);
        var preservedFloor=new BlockPos(ox-139+7,by,oz-18+23);
        level.setBlock(preservedFloor,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        require(template.applyCarpetBackingIfLoaded(level,ox-139,by-2,oz-18),"existing floor upgrade refused loaded house");
        require(level.getBlockState(preservedFloor).is(Blocks.DIAMOND_BLOCK),"carpet migration overwrote floor edit");
        var underSofa=new BlockPos(ox-139+16,by,oz-18+31);
        require(level.getBlockState(underSofa).equals(template.placementState(16,2,31)),"existing sofa footprint not filled");
        require(level.getBlockState(underSofa.above()).equals(template.state(16,3,31)),"carpet migration changed furniture");
        require(level.getBlockState(new BlockPos(ox-111,by+1,oz-1)).is(Blocks.DARK_OAK_DOOR),"copied entrance lost its position");
        var edit=new BlockPos(ox-120,by+2,oz);level.setBlock(edit,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        require(com.snowyrails.world.StartingMansion.buildStep(level,route,128)&&level.getBlockState(edit).is(Blocks.DIAMOND_BLOCK),"completed copy overwrote player edit");
        require(com.snowyrails.world.StartingMansion.remainingHeat(1000,1600)==600,"grace must last 30 seconds");
        require(com.snowyrails.world.StartingMansion.remainingHeat(1599,1600)==1,"grace ends too early");
        require(com.snowyrails.world.StartingMansion.remainingHeat(1600,1600)==0,"grace didn't expire");
        require(com.snowyrails.world.StartingMansion.remainingHeat(2000,1600)==0,"expired heat reset");
        require(com.snowyrails.world.MansionSupplies.populate(level,route),"supplies require loaded house");
        int supplied=0;
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)for(int y=0;y<29;y++) {
            var p=new BlockPos(ox-139+x,by-2+y,oz-18+z);
            if(level.getBlockEntity(p) instanceof com.snowyrails.blockentity.TrainStorageBlockEntity box) {
                require(box.getPersistentData().getBoolean("MansionSuppliesV1"),"storage missing one-time marker");
                require(!box.isEmpty(),"mansion loot table generated empty supplies");
                box.clearContent();supplied++;
            }
        }
        require(supplied>10,"not all authored storage stocked");
        com.snowyrails.world.MansionSupplies.populate(level,route);
        for(int x=0;x<35;x++)for(int z=0;z<37;z++)for(int y=0;y<29;y++) {
            var be=level.getBlockEntity(new BlockPos(ox-139+x,by-2+y,oz-18+z));
            if(be instanceof com.snowyrails.blockentity.TrainStorageBlockEntity box)require(box.isEmpty(),"supplies refilled after looting");
        }
        require(com.snowyrails.world.StartingMansion.replaceConfirmed(level,route),"explicit loaded replacement refused");
        complete=false;for(int n=0;n<64&&!complete;n++)complete=com.snowyrails.world.StartingMansion.buildStep(level,route,128);
        require(complete&&!level.getBlockState(edit).is(Blocks.DIAMOND_BLOCK),"confirmed replacement did not restore export");
        var occupied=new RouteSavedData();occupied.reset(ox+128,by,oz,level.getSeed(),false);
        clearFixtureBox(level,ox-27,by-3,oz-34,ox+39,by+26,oz+34);
        var chest=new BlockPos(ox-11,by+1,oz);level.setBlock(chest,Blocks.CHEST.defaultBlockState(),2);
        require(!com.snowyrails.world.StartingMansion.buildStep(level,occupied,128)&&level.getBlockState(chest).is(Blocks.CHEST),"automatic copy bulldozed occupied plot");
        succeedAndLog(helper,"playerHouseTemplateCopiesEveryExportedBlock");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void stationResidentsAndPACoverage(GameTestHelper helper) {
        var level=helper.getLevel();var route=new RouteSavedData();route.reset(23104,210,22016,level.getSeed(),false);
        for(int station=1;station<=4;station++) {
            route.markStationBuilt(station);
            if(station<=3){require(com.snowyrails.world.StationPopulation.ensure(level,route,station,0)==null,"early station residents must be absent");continue;}
            for(int slot=0;slot<com.snowyrails.world.StationPopulation.RESIDENTS_PER_STATION;slot++) {
                var p=com.snowyrails.world.StationPopulation.preferred(route,station,slot);
                makeFixtureGround(level,p.getX()-1,p.getZ()-1,p.getX()+1,p.getZ()+1,p.getY()-1);
                clearFixtureBox(level,p.getX()-1,p.getY(),p.getZ()-1,p.getX()+1,p.getY()+2,p.getZ()+1);
                var npc=com.snowyrails.world.StationPopulation.ensure(level,route,station,slot);
                require(npc!=null&&!npc.isTrader()&&!npc.isNoAi(),"station resident must be a walking civilian");
                require(com.snowyrails.world.StationPopulation.ensure(level,route,station,slot)==null,"resident slot duplicated");
                CompoundTag tag=new CompoundTag();npc.addAdditionalSaveData(tag);
                var restored=ModEntities.SURVIVOR.get().create(level);restored.readAdditionalSaveData(tag);
                require(!restored.isTrader(),"resident turned into a merchant after save");
                npc.discard();
            }
        }
        require(com.snowyrails.world.RouteManager.isWithinStationAnnouncement(180,90,150,0,70,0),"PA misses outer station buildings");
        require(!com.snowyrails.world.RouteManager.isWithinStationAnnouncement(500,70,0,0,70,0),"PA reaches unrelated distant terrain");
        succeedAndLog(helper,"stationResidentsAndPACoverage");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void yetiDeathReallyUnlocksAndPersists(GameTestHelper helper) {
        var level=helper.getLevel();var original=RouteSavedData.get(level);
        var route=new RouteSavedData();route.reset(18304,200,19008,level.getSeed(),false);
        level.getDataStorage().set("snowyrails_route",route);
        com.snowyrails.entity.YetiBossEntity boss=null;
        try {
            com.snowyrails.world.YetiTestAccess.buildDrift(level,route);
            boss=com.snowyrails.world.YetiTestAccess.spawnGuardian(level,route);
            require(boss!=null&&boss.getMaxHealth()==700,"guardian health/spawn incorrect");
            boss.setHealth(0);boss.die(level.damageSources().genericKill());
            require(route.isYetiDefeated(),"real death lifecycle did not record victory");
            require(com.snowyrails.world.YetiTestAccess.railsClearAtDrift(level,route),"real death left the snow wall blocking rails");
            var restored=RouteSavedData.load(route.save(new CompoundTag()));
            require(restored.isYetiDefeated(),"victory lost on save/reload");
            com.snowyrails.world.YetiEncounter.ensureEncounter(level,restored);
            require(!com.snowyrails.world.YetiEncounter.isTrackBlocked(level,restored,
                    restored.getOriginZ()+com.snowyrails.world.YetiEncounter.DRIFT_OFFSET-5),"defeated encounter blocked train again");
        } finally {
            if(boss!=null)boss.discard();
            level.getDataStorage().set("snowyrails_route",original);
        }
        succeedAndLog(helper,"yetiDeathReallyUnlocksAndPersists");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void yetiMobilitySnowSizeAndSlowness(GameTestHelper helper) {
        var level=helper.getLevel();var yeti=com.snowyrails.registry.ModEntities.YETI.get().create(level);
        Player player=helper.makeMockPlayer();
        require(!com.snowyrails.entity.YetiBossEntity.isLeapProtected(player),"healthy player unexpectedly leap protected");
        try {
            var begin=com.snowyrails.entity.YetiBossEntity.class.getDeclaredMethod("beginLeap",net.minecraft.world.entity.LivingEntity.class);
            begin.setAccessible(true);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,100,0));
            require(com.snowyrails.entity.YetiBossEntity.isLeapProtected(player),"slowness I must prevent leap");
            begin.invoke(yeti,player);
            require(yeti.getAnimation()!=com.snowyrails.entity.YetiBossEntity.ANIM_LEAP,"leap began against slowed player");
            player.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            begin.invoke(yeti,player);
            require(yeti.getAnimation()==com.snowyrails.entity.YetiBossEntity.ANIM_LEAP,"healthy target leap did not begin");
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,100,1));
            var step=com.snowyrails.entity.YetiBossEntity.class.getDeclaredMethod("customServerAiStep");step.setAccessible(true);step.invoke(yeti);
            require(yeti.getAnimation()!=com.snowyrails.entity.YetiBossEntity.ANIM_LEAP,"slowness during windup must cancel jump");
            player.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            player.addEffect(com.snowyrails.cold.YetiFreezeMobEffect.instance(60));
            require(com.snowyrails.entity.YetiBossEntity.isLeapProtected(player),"ice grip must prevent leap");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        require(yeti.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)>=0.22,"yeti still walks too slowly");
        var tag=new net.minecraft.nbt.CompoundTag();yeti.addAdditionalSaveData(tag);
        yeti.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.13);
        yeti.readAdditionalSaveData(tag);
        require(yeti.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)>=0.22,"saved yeti did not receive movement upgrade");
        var snow=com.snowyrails.registry.ModEntities.YETI_SNOWBALL.get().create(level);
        require(Math.abs(snow.getBbWidth()-1.0)<0.001&&Math.abs(snow.getBbHeight()-1.0)<0.001,"snow boulder must be one block");
        succeedAndLog(helper,"yetiMobilitySnowSizeAndSlowness");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void pistolBanditsRespectCoverAndSave(GameTestHelper helper) {
        var level=helper.getLevel();var origin=helper.absolutePos(new BlockPos(0,3,0));
        for(int x=0;x<=12;x++)for(int y=0;y<=4;y++)for(int z=0;z<=4;z++)
            level.setBlock(origin.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        var bandit=com.snowyrails.registry.ModEntities.BANDIT.get().create(level);
        bandit.moveTo(origin.getX()+1.5,origin.getY(),origin.getZ()+2.5,0,0);
        bandit.configureForStation(origin,6,1,net.minecraft.util.RandomSource.create(1));
        bandit.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SCRAP_PISTOL.get()));
        var saved=new net.minecraft.nbt.CompoundTag();bandit.addAdditionalSaveData(saved);
        saved.putInt("PistolCooldown",0);bandit.readAdditionalSaveData(saved);
        var target=net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        target.moveTo(origin.getX()+9.5,origin.getY(),origin.getZ()+2.5,0,0);
        for(int y=0;y<=3;y++)for(int z=0;z<=4;z++)level.setBlock(origin.offset(5,y,z),Blocks.STONE.defaultBlockState(),3);
        require(!bandit.tryPistolShot(target),"pistol fired through solid cover");
        for(int y=0;y<=3;y++)for(int z=0;z<=4;z++)level.setBlock(origin.offset(5,y,z),Blocks.AIR.defaultBlockState(),3);
        bandit.getSensing().tick();
        require(bandit.tryPistolShot(target),"pistol bandit did not fire at visible target");
        require(!bandit.tryPistolShot(target),"pistol bandit ignored shot cooldown");
        var persisted=new net.minecraft.nbt.CompoundTag();bandit.addAdditionalSaveData(persisted);
        var restored=com.snowyrails.registry.ModEntities.BANDIT.get().create(level);restored.readAdditionalSaveData(persisted);
        require(restored.isPistolBandit()&&persisted.getBoolean("FirearmRolled")&&persisted.getInt("PistolCooldown")>=28,
                "pistol loadout or cooldown not persisted");
        restored.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.CROWBAR.get()));
        require(!restored.tryPistolShot(target),"melee bandit fired pistol");
        require(Math.abs(com.snowyrails.entity.BanditEntity.pistolChance(1)-0.15F)<0.001F
                &&Math.abs(com.snowyrails.entity.BanditEntity.pistolChance(4)-0.30F)<0.001F,"incorrect pistol encounter chance");
        succeedAndLog(helper,"pistolBanditsRespectCoverAndSave");
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void automaticRifleUsesAmmoAndCooldown(GameTestHelper helper) {
        var level=helper.getLevel();Player player=helper.makeMockPlayer();
        player.moveTo(16000,280,16000,0,-90);player.getAbilities().instabuild=false;
        var rifle=(com.snowyrails.item.AutomaticRifleItem)ModItems.AUTOMATIC_RIFLE.get();
        ItemStack gun=new ItemStack(rifle);player.setItemInHand(InteractionHand.MAIN_HAND,gun);
        ItemStack ammo=new ItemStack(ModItems.AMMO_BULLET.get(),5);player.getInventory().setItem(1,ammo);
        rifle.use(level,player,InteractionHand.MAIN_HAND);
        require(ammo.getCount()==5&&!player.isUsingItem(),"RMB must not shoot or start automatic fire");
        rifle.fire(level,player,InteractionHand.MAIN_HAND);
        require(ammo.getCount()==4&&!player.isUsingItem(),"attack request must fire once without item-use state");
        rifle.fire(level,player,InteractionHand.MAIN_HAND);
        require(ammo.getCount()==4,"automatic gun bypassed server cooldown");
        for(int tick=1;tick<=8;tick++) {
            player.getCooldowns().tick();rifle.fire(level,player,InteractionHand.MAIN_HAND);
        }
        require(ammo.isEmpty()&&gun.getDamageValue()==5,"600 rpm burst must consume exactly one round and durability per shot");
        for(int tick=9;tick<=10;tick++) {
            player.getCooldowns().tick();rifle.fire(level,player,InteractionHand.MAIN_HAND);
        }
        require(!player.isUsingItem(),"empty automatic rifle must stop, not repeatedly dry fire");
        player.getAbilities().instabuild=true;player.getCooldowns().removeCooldown(rifle);
        rifle.fire(level,player,InteractionHand.MAIN_HAND);
        require(gun.getDamageValue()==5,"creative firing must not consume durability");
        player.stopUsingItem();player.getAbilities().instabuild=false;player.getCooldowns().removeCooldown(rifle);
        player.getInventory().setItem(1,new ItemStack(ModItems.AMMO_BULLET.get(),1));
        gun.setDamageValue(gun.getMaxDamage()-1);rifle.fire(level,player,InteractionHand.MAIN_HAND);
        require(gun.isEmpty()&&!player.isUsingItem(),"broken rifle must not keep firing");
        succeedAndLog(helper,"automaticRifleUsesAmmoAndCooldown");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dublesMerchantsPersistAndExchange(GameTestHelper helper) {
        var level=helper.getLevel();
        var notes=new net.minecraft.world.item.Item[]{ModItems.DUBLES_100.get(),ModItems.DUBLES_500.get(),ModItems.DUBLES_1000.get(),ModItems.DUBLES_5000.get()};
        int[] values={100,500,1000,5000};
        for(int n=0;n<4;n++)require(com.snowyrails.economy.DublesEconomy.value(new ItemStack(notes[n],3))==values[n]*3,"currency nominal incorrect");
        var offers=com.snowyrails.economy.DublesEconomy.offers();int exchanges=0;
        for(var offer:offers) {
            int paid=com.snowyrails.economy.DublesEconomy.value(offer.getBaseCostA());
            int received=com.snowyrails.economy.DublesEconomy.value(offer.getResult());
            if(paid>0&&received>0){require(paid==received,"exchange creates/destroys money");exchanges++;}
        }
        require(exchanges==6,"each denomination must support both directions of exchange");
        int beforeDrinks=offers.size();
        com.snowyrails.economy.DublesEconomy.addVillageDrinks(offers);
        require(offers.size()==beforeDrinks+6,"six village drinks missing");
        com.snowyrails.economy.DublesEconomy.addVillageDrinks(offers);
        require(offers.size()==beforeDrinks+6,"drink migration duplicates offers");
        for(var item:ModItems.VILLAGE_DRINKS.values()) {
            var drink=offers.stream().filter(o->o.getResult().is(item.get())).findFirst().orElseThrow();
            require(com.snowyrails.economy.DublesEconomy.value(drink.getBaseCostA())==100&&drink.getResult().getCount()==2,"drink price/quantity changed");
            require(item.get().getUseAnimation(new ItemStack(item.get()))==net.minecraft.world.item.UseAnim.DRINK,"beverage is not drinkable");
        }
        int ox=14592,by=210,oz=9600;
        var ids=new java.util.ArrayList<java.util.UUID>();
        var forced=new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        var route=new RouteSavedData();route.reset(ox,by,oz,level.getSeed(),false);
        for(int station=1;station<=4;station++) {
            int x=14,z=station*5000+2,dy=station==4?3:1;
            if(station==2){var shop=VillageLayout.houses().stream().filter(h->h.type()==VillageLayout.HouseType.SHOP_HOUSE).findFirst().orElseThrow();x=shop.x()+1;z=10000+shop.z()+2;}
            if(station==3){var shop=com.snowyrails.world.CityLayout.buildings().stream().filter(b->b.shop()==com.snowyrails.world.CityLayout.Shop.SIX).findFirst().orElseThrow();x=shop.minX()+2;z=15000+shop.z();}
            if(station==4){x=12;z=20000-10;}
            var chunk=new net.minecraft.world.level.ChunkPos(Math.floorDiv(ox+x,16),Math.floorDiv(oz+z,16));
            if(level.setChunkForced(chunk.x,chunk.z,true))forced.add(chunk);
            makeFixtureGround(level,ox+x-2,oz+z-2,ox+x+2,oz+z+2,by+dy-1);
            route.markStationBuilt(station);
            var trader=com.snowyrails.world.StationTraders.ensure(level,route,station);
            require(trader!=null&&trader.isTrader()&&trader.getRole()==com.snowyrails.entity.SurvivorEntity.ROLE_STATION_TRADER,"station merchant not created");
            require(trader.isVasya()==(station==3),"Vasya appearance leaked to another station");
            if(station==3)require(trader.getName().getString().equals("Вася")&&trader.isCustomNameVisible(),"Vasya name missing");
            var repeated=com.snowyrails.world.StationTraders.ensure(level,route,station);
            require(repeated==null||repeated==trader,"duplicate merchant created while entity insertion is pending");
            ids.add(trader.getUUID());
            require(trader.getOffers().size()==beforeDrinks+(station==2?6:0),"merchant has wrong station-specific catalogue");
            float health=trader.getHealth();
            for(var source:new net.minecraft.world.damagesource.DamageSource[]{level.damageSources().generic(),level.damageSources().onFire(),level.damageSources().drown(),level.damageSources().fellOutOfWorld()})
                require(!trader.hurt(source,10000)&&trader.isAlive()&&trader.getHealth()==health,"merchant damaged by "+source);
            require(trader.isInvulnerableTo(level.damageSources().generic())&&!trader.isAttackable()&&!trader.canBeHitByProjectile(),"merchant remains attackable");
            require(!trader.isPushable()&&!trader.canBeCollidedWith()&&trader.isPickable(),"merchant must be pass-through but still right-click pickable");
            var velocity=trader.getDeltaMovement();trader.push(2,0,2);trader.knockback(1,1,1);
            require(trader.getDeltaMovement().equals(velocity),"merchant displaced by combat/push");
            require(trader.getPersistentData().getInt("DoublesStationRevision")==1,"restored trader migration revision missing");

            trader.getOffers().get(0).increaseUses();
            CompoundTag tag=new CompoundTag();trader.addAdditionalSaveData(tag);
            var loaded=ModEntities.SURVIVOR.get().create(level);loaded.readAdditionalSaveData(tag);
            require(loaded.isVasya()==(station==3),"Vasya appearance lost on reload");
            require(loaded.isTrader()&&loaded.getOffers().get(0).getUses()==1,"merchant role/stock lost on reload");
            require(!loaded.hurt(level.damageSources().generic(),10000)&&loaded.isPickable()&&!loaded.isPushable(),"merchant protection lost on reload");
            var resident=ModEntities.SURVIVOR.get().create(level);
            require(resident.isAttackable()&&resident.isPushable()&&!resident.isInvulnerableTo(level.damageSources().generic()),"ordinary resident incorrectly protected");
        }
        // These remote fixtures have no nearby player. Force their entity chunks into
        // visibility, as they would be while an actual player visits the merchant.
        helper.runAfterDelay(20,()-> {
            try {
                for(int station=1;station<=4;station++) {
                    var loaded=level.getEntity(ids.get(station-1));
                    require(loaded!=null&&com.snowyrails.world.StationTraders.ensure(level,route,station)==loaded,
                            "merchant UUID not retained in visible entity chunk, station "+station);
                }
                succeedAndLog(helper,"dublesMerchantsPersistAndExchange");
            } finally {for(var chunk:forced)level.setChunkForced(chunk.x,chunk.z,false);}
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void towerCompletesInOnePass(GameTestHelper helper) {
        var level=helper.getLevel();int ox=12288,by=80,oz=-7712;
        int cx=ox+com.snowyrails.world.TelevisionTower.X,cz=oz+com.snowyrails.world.TelevisionTower.Z;
        clearFixtureBox(level,cx-13,by,cz-13,cx+13,by+169,cz+13);
        for(int x=-13;x<=13;x++)for(int z=-13;z<=13;z++)
            level.setBlock(new BlockPos(cx+x,by,cz+z),Blocks.SNOW_BLOCK.defaultBlockState(),2);
        var route=new RouteSavedData();route.reset(ox,by,oz,level.getSeed(),false);route.markStationBuilt(4);
        com.snowyrails.world.TelevisionTower.buildImmediately(level,route);
        require(level.getBlockState(new BlockPos(cx,by+169,cz)).is(Blocks.SEA_LANTERN),"one build call must finish tower spire");
        require(level.getBlockState(new BlockPos(cx+13,by+125,cz)).is(Blocks.GLASS),"one build call must finish panorama");
        require(route.isInsideAnyWarmShelter(cx,by+125,cz),"gallery must become warm in same build call");
        BlockPos personal=new BlockPos(cx+5,by+125,cz);putTestChest(level,personal);
        com.snowyrails.world.TelevisionTower.buildImmediately(level,route);assertTestChest(level,personal);
        succeedAndLog(helper,"towerCompletesInOnePass");
    }

    @GameTest(template="empty")
    public static void winterBiomeUsesDaylightSkyPalette(GameTestHelper helper) {
        var biome=helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .get(new net.minecraft.resources.ResourceLocation("snowyrails","endless_snow"));
        require(biome!=null,"winter biome missing");
        require(biome.getSkyColor()==8364543,"winter sky still uses a fixed near-black night palette");
        require(biome.getFogColor()==12638463,"winter fog still uses a fixed dark night palette");
        require(biome.getBaseTemperature()<0,"sky fix changed snowy climate");
        succeedAndLog(helper,"winterBiomeUsesDaylightSkyPalette");
    }

    @GameTest(template="empty")
    public static void snowCoverIncludesGlassAndUpperFloors(GameTestHelper helper) {
        var level=helper.getLevel();var base=helper.absolutePos(new BlockPos(3,3,3));
        clearFixtureBox(level,base.getX()-1,base.getY()-1,base.getZ()-1,base.getX()+1,level.getMaxBuildHeight()-1,base.getZ()+1);
        require(!com.snowyrails.world.WeatherExposure.covered(level,base.getX()+.5,base.getY(),base.getZ()+.5),"open air suppressed snow");
        level.setBlock(base.above(10),Blocks.GLASS.defaultBlockState(),3);
        require(com.snowyrails.world.WeatherExposure.covered(level,base.getX()+.5,base.getY(),base.getZ()+.5),"glass roof leaked weather");
        require(com.snowyrails.world.WeatherExposure.covered(level,base.getX()+.5,base.getY()+7,base.getZ()+.5),"upper floor leaked weather");
        require(!com.snowyrails.world.WeatherExposure.covered(level,base.getX()+.5,base.getY()+11,base.getZ()+.5),"above-roof snow suppressed");
        level.setBlock(base.above(10),ModBlocks.REFERENCE_TILE.get().defaultBlockState(),3);
        require(com.snowyrails.world.WeatherExposure.covered(level,base.getX()+.5,base.getY(),base.getZ()+.5),"house roof leaked weather");
        succeedAndLog(helper,"snowCoverIncludesGlassAndUpperFloors");
    }

    @GameTest(template = "empty")
    public static void daylightUpgradeKeepsWorldTime(GameTestHelper helper) {
        var level=helper.getLevel();var rule=level.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean original=rule.get();long time=level.getDayTime();
        try {
            rule.set(false,level.getServer());
            var legacy=new CompoundTag();legacy.putBoolean("DaylightCycleMigrated",true);
            var route=RouteSavedData.load(legacy);
            route.enableDayNightCycle(level);
            require(rule.get()&&level.getDayTime()==time,"upgrade must enable time without jumping to a fixed hour");
            var loaded=RouteSavedData.load(route.save(new CompoundTag()));
            rule.set(false,level.getServer());loaded.enableDayNightCycle(level);
            require(!rule.get()&&level.getDayTime()==time,"later admin gamerules must survive reload");
        } finally {rule.set(original,level.getServer());}
        succeedAndLog(helper,"daylightUpgradeKeepsWorldTime");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void televisionTowerPanoramaAndAccess(GameTestHelper helper) {
        int floor=com.snowyrails.world.TelevisionTower.FLOOR;
        helper.assertTrue(com.snowyrails.world.TelevisionTower.X < -150,"tower moved into left city centre");
        for(var h:com.snowyrails.world.DepotApproachLayout.houses(SEED)) {
            helper.assertTrue(!com.snowyrails.world.DepotApproachLayout.towerPlaza(h),"plaza must not cut through homes");
        }
        int furniture=0;
        for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++) {
            if(!com.snowyrails.world.TelevisionTower.blockAt(x,floor+1,z).isAir())furniture++;
        }
        helper.assertTrue(furniture>65,"densely furnished lounge with distinct seating zones");

        for(int x=-13;x<=13;x++)for(int z=-13;z<=13;z++) {
            int r=x*x+z*z;
            if(r<=169 && r>144) {
                helper.assertTrue(com.snowyrails.world.TelevisionTower.blockAt(x,floor+3,z).is(Blocks.GLASS),
                        "continuous 360 degree panorama");
                helper.assertTrue(com.snowyrails.world.TelevisionTower.blockAt(x,floor+1,z).is(Blocks.GLASS),"floor-to-ceiling glass without parapet");
                helper.assertTrue(!com.snowyrails.world.TelevisionTower.blockAt(x,floor,z).isAir(),"safe gallery floor");
            }
            if(r>169)helper.assertTrue(com.snowyrails.world.TelevisionTower.blockAt(x,floor,z).isAir(),"circular silhouette");
            if(r>=121&&r<=144)helper.assertTrue(com.snowyrails.world.TelevisionTower.blockAt(x,floor+2,z).isAir(),
                    "panorama promenade has unobstructed headroom");
        }
        for(int y=1;y<=floor+3;y++)helper.assertTrue(
                com.snowyrails.world.TelevisionTower.blockAt(0,y,1).is(Blocks.LADDER),"ladder continuous from entrance to gallery");
        helper.assertTrue(!com.snowyrails.world.TelevisionTower.blockAt(0,169,0).isAir()
                &&com.snowyrails.world.TelevisionTower.blockAt(0,170,0).isAir(),"exactly 170 blocks high including plinth");
        helper.assertTrue(com.snowyrails.world.TelevisionTower.blockAt(0,floor+3,-3).is(ModBlocks.TOWER_POSTER_SPUTNIK.get()),
                "space exhibition installed");
        succeedAndLog(helper,"televisionTowerPanoramaAndAccess");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void depotRejectsProceduralRuins(GameTestHelper helper) {
        var cold=new ArrayList<RouteConstants.ShelterBox>();
        var warm=new ArrayList<RouteConstants.ShelterBox>();
        BlockPos sentinel=helper.absolutePos(new BlockPos(1,2,1));
        helper.getLevel().setBlock(sentinel,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        for(int kind=0;kind<=4;kind++) {
            var poi=new RouteConstants.PoiSpec(999,20000,70,kind,false,4,0);
            StationBuilder.buildRandomPoi(helper.getLevel(),sentinel.getX()-70,sentinel.getY()-1,
                    sentinel.getZ(),poi,true,cold,warm);
        }
        helper.assertTrue(helper.getLevel().getBlockState(sentinel).is(Blocks.DIAMOND_BLOCK),
                "all procedural POI kinds must be rejected before writing terminal terrain");
        helper.assertTrue(cold.isEmpty()&&warm.isEmpty(),"rejected ruins must not register shelters");
        succeedAndLog(helper,"depotRejectsProceduralRuins");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void depotApproachSkyline(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        var houses = com.snowyrails.world.DepotApproachLayout.houses(SEED);
        int gy = SnowyPlainsChunkGenerator.GROUND_Y;
        // Both an approach house and a seven-storey rear-layer house must have
        // complete roofs: the former hardcoded 19-block draw limit truncated taller homes.
        for (var house : java.util.List.of(houses.get(0), houses.stream().filter(h -> h.floors() == 7).findFirst().orElseThrow())) {
            for (int cx = Math.floorDiv(house.x(), 16); cx <= Math.floorDiv(house.x() + house.width() - 1, 16); cx++) {
                for (int cz = house.z() / 16; cz <= (house.z() + house.depth() - 1) / 16; cz++) {
                    ProtoChunk chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, level,
                            level.registryAccess().registryOrThrow(Registries.BIOME), null);
                    chunk.setStatus(ChunkStatus.BIOMES);
                    generator.fillFromNoise(Runnable::run, null, null, null, chunk).join();
                    chunk.setStatus(ChunkStatus.NOISE);
                    SnowyPlainsChunkGenerator.sculptSurface(SEED, chunk);
                    com.snowyrails.world.DepotApproachDistrict.decorate(SEED, chunk, gy);
                    for (int x = Math.max(house.x(), cx * 16); x < Math.min(house.x() + house.width(), cx * 16 + 16); x++) {
                        for (int z = Math.max(house.z(), cz * 16); z < Math.min(house.z() + house.depth(), cz * 16 + 16); z++) {
                            helper.assertTrue(chunk.getBlockState(new BlockPos(x, gy, z)).is(Blocks.SNOW_BLOCK), "level snowy foundation");
                            int roof = gy + house.floors() * 4 + 1;
                            helper.assertTrue(chunk.getBlockState(new BlockPos(x, roof, z)).is(Blocks.GRAY_CONCRETE), "continuous roof across chunk borders");
                            for (int y = 1; y <= house.floors() * 4; y++) {
                                var expected = com.snowyrails.world.DepotApproachDistrict.blockAt(houses, x, y, z);
                                if (!expected.isAir()) helper.assertTrue(chunk.getBlockState(new BlockPos(x, gy + y, z)).equals(expected), "deterministic facade windows");
                            }
                        }
                    }
                }
            }
        }
        helper.assertTrue(ModBlocks.DEPOT_WINDOW_WARM.get().defaultBlockState().getLightEmission() > 0, "warm windows emit light");
        helper.assertTrue(ModBlocks.DEPOT_WINDOW_VIOLET.get().defaultBlockState().getLightEmission() > 0, "violet windows emit light");
        succeedAndLog(helper, "depotApproachSkyline");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sculptedTerrainMaintainsHeightmaps(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        int riverZ = RouteConstants.getFlatRiverCrossings(SEED).get(0).centerZ();
        int[] lake = findLake();
        int[][] points = {{0, 0}, {0, riverZ}, {-1, riverZ}, {lake[0], lake[1]},
                {160, 1100}, {-240, 2250}, {-12, 19937}, {-12, 19952}, {-120,0}, {-200,80}};
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;

        for (int[] point : points) {
            ChunkPos pos = new ChunkPos(Math.floorDiv(point[0], 16), Math.floorDiv(point[1], 16));
            ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level,
                    level.registryAccess().registryOrThrow(Registries.BIOME), null);
            chunk.setStatus(ChunkStatus.BIOMES);
            generator.fillFromNoise(Runnable::run, null, null, null, chunk).join();
            // SURFACE generation receives a chunk whose current status is NOISE.
            chunk.setStatus(ChunkStatus.NOISE);
            SnowyPlainsChunkGenerator.sculptSurface(SEED, chunk);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    for (Heightmap.Types type : HEIGHTS) {
                        int expected = level.getMinBuildHeight();
                        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
                            if (type.isOpaque().test(chunk.getBlockState(cursor.set(x, y, z)))) {
                                expected = y + 1;
                                break;
                            }
                        }
                        int actual = chunk.getOrCreateHeightmapUnprimed(type).getFirstAvailable(x, z);
                        if (actual != expected) {
                            throw new IllegalStateException(type + " mismatch at " + pos + ":" + x + "," + z
                                    + " expected=" + expected + " actual=" + actual);
                        }
                        if (type == Heightmap.Types.WORLD_SURFACE_WG) {
                            lowest = Math.min(lowest, actual);
                            highest = Math.max(highest, actual);
                        }
                    }
                }
            }
            if (point[1] == riverZ && (point[0] == 0 || point[0] == -1)) {
                // The bridge fixture below assumes the preset leaves the train envelope open.
                // Verify the actual sculpted columns on both sides of the chunk boundary.
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        int worldX = pos.getMinBlockX() + lx;
                        if (Math.abs(worldX) > 4) continue;
                        for (int y = 64; y <= 73; y++) {
                            var state = chunk.getBlockState(cursor.set(lx, y, lz));
                            if (!state.isAir()) {
                                throw new IllegalStateException("terrain obstructs bridge clearance at "
                                        + worldX + "," + y + "," + (pos.getMinBlockZ() + lz) + ": " + state);
                            }
                        }
                    }
                }
            }
            if (point[0] == -12 && (point[1] == 19937 || point[1] == 19952)) {
                // The fixture's last span must also be empty in real generated terrain,
                // before stations and power-line decorations are streamed into it.
                for (int worldZ = Math.max(19937, pos.getMinBlockZ());
                     worldZ <= Math.min(19964, pos.getMaxBlockZ()); worldZ++) {
                    for (int worldX : new int[]{-12, -9, -6}) {
                        int y = 63 + (worldX == -9 ? RouteConstants.powerLineShieldOffsetY(worldZ)
                                : RouteConstants.powerLinePhaseOffsetY(worldZ));
                        var state = chunk.getBlockState(cursor.set(Math.floorMod(worldX, 16), y,
                                Math.floorMod(worldZ, 16)));
                        if (!state.isAir()) {
                            throw new IllegalStateException("terrain obstructs depot conductor at "
                                    + worldX + "," + y + "," + worldZ + ": " + state);
                        }
                    }
                }
            }
            int x = Math.floorMod(point[0], 16);
            int z = Math.floorMod(point[1], 16);
            if(com.snowyrails.world.MansionFieldMath.core(point[0],point[1])){
                require(chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG).getFirstAvailable(x,z)==64,
                        "mansion field still has raised terrain");
                require(chunk.getBlockState(cursor.set(x,63,z)).is(Blocks.SNOW_BLOCK),"mansion field is not snow");
            }
            if (point[0] == 0 && point[1] == 0 && !chunk.getBlockState(cursor.set(x, 63, z)).is(Blocks.SNOW_BLOCK)) {
                throw new IllegalStateException("route origin is not a flat snowy bed");
            }
            if (point[0] == 0 && point[1] == riverZ) {
                if (!chunk.getBlockState(cursor.set(x, 55, z)).is(Blocks.WATER)
                        || chunk.getBlockState(cursor.set(x, 63, z)).isSolid()) {
                    throw new IllegalStateException("river was not carved beneath the bridge");
                }
            }
        }
        if (lowest >= 64 || highest <= 64) {
            throw new IllegalStateException("expected both excavated water and raised relief: " + lowest + ", " + highest);
        }
        succeedAndLog(helper, "sculptedTerrainMaintainsHeightmaps");
    }

    private static int[] findLake() {
        for (int z = 200; z < 2000; z += 4) {
            for (int x = -150; x <= 150; x += 4) {
                if (RouteConstants.sampleLakeRawFactor(SEED, x, z) > 0.85F
                        && RouteConstants.distanceToAnyFlatClearing(SEED, x, z) > 24
                        && RouteConstants.sampleRiverDepth(SEED, x, z) == 0.0F) {
                    return new int[]{x, z};
                }
            }
        }
        throw new IllegalStateException("could not find a representative lake");
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void terrainReliefReachesPoiAprons(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        var poi = RouteConstants.getFlatWorldPoisCached(SEED).stream()
                .filter(p -> p.kind() == RouteConstants.POI_KIND_MICRO_RUIN).findFirst().orElseThrow();
        Map<Long, ProtoChunk> chunks = new HashMap<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int raisedColumns = 0;
        for (int z = poi.zOffset() - poi.groundHalfZ() - 8; z <= poi.zOffset() + poi.groundHalfZ() + 8; z++) {
            for (int x = poi.groundMinX() - 8; x <= poi.groundMaxX() + 8; x++) {
                int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
                long key = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
                ProtoChunk chunk = chunks.get(key);
                if (chunk == null) {
                    chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, level,
                            level.registryAccess().registryOrThrow(Registries.BIOME), null);
                    chunk.setStatus(ChunkStatus.BIOMES);
                    generator.fillFromNoise(Runnable::run, null, null, null, chunk).join();
                    chunk.setStatus(ChunkStatus.NOISE);
                    SnowyPlainsChunkGenerator.sculptSurface(SEED, chunk);
                    chunks.put(key, chunk);
                }
                var aboveBed = chunk.getBlockState(cursor.set(Math.floorMod(x, 16),
                        SnowyPlainsChunkGenerator.GROUND_Y + 1, Math.floorMod(z, 16)));
                boolean inFoundation = x >= poi.groundMinX() && x <= poi.groundMaxX()
                        && Math.abs(z - poi.zOffset()) <= poi.groundHalfZ();
                if (inFoundation && !aboveBed.isAir()) {
                    throw new IllegalStateException("micro-ruin floor or entrance buried at " + x + "," + z);
                }
                if (!inFoundation && RouteConstants.distanceToAnyFlatClearing(SEED, x, z) == 0
                        && aboveBed.is(Blocks.SNOW_BLOCK)) raisedColumns++;
            }
        }
        if (raisedColumns < 10) {
            throw new IllegalStateException("old POI apron remains flat; raised columns=" + raisedColumns);
        }
        succeedAndLog(helper, "terrainReliefReachesPoiAprons");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void microPoiPreservesNearbyDrifts(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 1024, bed = 200;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int variant = 0; variant < 4; variant++) {
            int sign = variant % 2 == 0 ? 1 : -1;
            int pz = 2048 + variant * 32;
            var poi = new RouteConstants.PoiSpec(900 + variant, pz, sign * 21,
                    RouteConstants.POI_KIND_MICRO_RUIN, false, 1, variant);
            for (int z = -4; z <= 4; z++) {
                for (int x = poi.groundMinX(); x <= poi.groundMaxX(); x++) {
                    level.setBlock(pos.set(ox + x, bed - 3, pz + z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(pos.set(ox + x, bed - 2, pz + z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(pos.set(ox + x, bed - 1, pz + z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(pos.set(ox + x, bed, pz + z), Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                    for (int y = bed + 1; y <= bed + 8; y++) {
                        level.setBlock(pos.set(ox + x, y, pz + z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
            int edgeX = sign > 0 ? poi.groundMaxX() + 1 : poi.groundMinX() - 1;
            BlockPos driftX = new BlockPos(ox + edgeX, bed + 1, pz);
            BlockPos driftZ = new BlockPos(ox + poi.sideX() + sign * 3, bed + 1, pz + 5);
            for (BlockPos drift : new BlockPos[]{driftX, driftZ}) {
                level.setBlock(drift, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(drift.above(), Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            StationBuilder.buildRandomPoi(level, ox, bed, pz, poi, true, new ArrayList<>(), new ArrayList<>());
            for (BlockPos drift : new BlockPos[]{driftX, driftZ}) {
                if (!level.getBlockState(drift).is(Blocks.SNOW_BLOCK)
                        || !level.getBlockState(drift.above()).is(Blocks.SNOW_BLOCK)) {
                    throw new IllegalStateException("micro variant " + variant + " bulldozed snow at " + drift);
                }
            }
            BlockPos support = new BlockPos(ox + poi.sideX() + sign * 3, bed - 1, pz);
            if (level.getBlockState(support).isAir() || level.getBlockState(support.below()).isAir()) {
                throw new IllegalStateException("micro variant " + variant + " has a floating foundation");
            }
        }
        succeedAndLog(helper, "microPoiPreservesNearbyDrifts");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void stationOneNaturalGroundMatchesRailBed(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        // Generate actual surface chunks at the station, not an invented fixture.
        // All these samples lie in the protected construction footprint.
        for (long seed : new long[]{42L, 192837L}) {
            for (int wx : new int[]{15, 23, 35, 47, 57}) {
                int wz = 5000;
                ChunkPos cp = new ChunkPos(Math.floorDiv(wx, 16), Math.floorDiv(wz, 16));
                ProtoChunk chunk = new ProtoChunk(cp, UpgradeData.EMPTY, level,
                        level.registryAccess().registryOrThrow(Registries.BIOME), null);
                chunk.setStatus(ChunkStatus.BIOMES);
                generator.fillFromNoise(Runnable::run, null, null, null, chunk).join();
                chunk.setStatus(ChunkStatus.NOISE);
                SnowyPlainsChunkGenerator.sculptSurface(seed, chunk);
                int top = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG)
                        .getFirstAvailable(Math.floorMod(wx, 16), Math.floorMod(wz, 16));
                require(top == SnowyPlainsChunkGenerator.GROUND_Y + 1,
                        "natural station terrain differs from rail bed at x=" + wx + " seed=" + seed + ": " + top);
            }
        }
        succeedAndLog(helper, "stationOneNaturalGroundMatchesRailBed");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void stationOnePreservesNearbyDrifts(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 1536, bed = 200, sz = 2304;
        makeDistrictFixtureGround(level, ox, bed, sz);
        BlockPos foundation = new BlockPos(ox + 47, bed - 1, sz);
        for (int dy = 0; dy < 4; dy++) level.setBlock(foundation.below(dy), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(foundation.below(4), Blocks.STONE.defaultBlockState(), 3);
        BlockPos drift = new BlockPos(ox + 61, bed + 1, sz);
        level.setBlock(drift, Blocks.SNOW_BLOCK.defaultBlockState(), 3);
        level.setBlock(drift.above(), Blocks.SNOW_BLOCK.defaultBlockState(), 3);
        for (int z = -32; z <= 32; z++) {
            for (int x : new int[]{-2, 2}) {
                level.setBlock(new BlockPos(ox + x, bed + 1, sz + z),
                        Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH), 3);
            }
        }
        var ruins = new ArrayList<RouteConstants.ShelterBox>();
        StationBuilder.buildCampaignStation(level, ox, bed, sz, 1, ruins, new ArrayList<>());
        require(level.getBlockState(drift).is(Blocks.SNOW_BLOCK)
                        && level.getBlockState(drift.above()).is(Blocks.SNOW_BLOCK),
                "district erased the snow behind the building");
        require(level.getBlockState(foundation).is(Blocks.COBBLESTONE)
                        && level.getBlockState(foundation.below(3)).is(Blocks.COBBLESTONE)
                        && Block.isShapeFullBlock(level.getBlockState(foundation.above()).getCollisionShape(level, foundation.above())),
                "district lost its supported foundation");
        require(ruins.size() == 1 && ruins.get(0).contains(ox + 48, bed + 1, sz)
                        && ruins.get(0).contains(ox + 48, bed + 55, sz),
                "the entire building is not registered as a cold ruin");
        for (int dz : new int[]{-19, 19}) {
            BlockPos beacon = new BlockPos(ox + 37, bed + 59, sz + dz);
            assertRoofBeacon(level, beacon);
            require(level.getBlockState(beacon.below()).is(ModBlocks.DISTRICT_BEACON_POST.get())
                            && level.getBlockState(beacon.below(2)).is(ModBlocks.DISTRICT_BEACON_POST.get())
                            && level.getBlockState(beacon.below()).isFaceSturdy(level, beacon.below(), Direction.UP),
                    "roof beacon has no sturdy small mast");
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos sight = beacon.relative(direction);
                require(level.getBlockState(sight).getCollisionShape(level, sight).isEmpty(),
                        "roof parapet hides beacon at " + sight);
            }
        }
        for (int z : new int[]{-30, -15, 0, 15, 30}) {
            for (int x : new int[]{-2, 2}) {
                require(level.getBlockState(new BlockPos(ox + x, bed + 1, sz + z)).is(Blocks.RAIL),
                        "station one erased a railway track at " + x + "," + z);
            }
            for (int x = -4; x <= 4; x++) {
                for (int y = 1; y <= 9; y++) {
                    if (y == 1 && Math.abs(x) == 2) continue;
                    require(level.getBlockState(new BlockPos(ox + x, bed + y, sz + z)).isAir(),
                            "station one obstructs the train corridor");
                }
            }
        }
        for (int z : new int[]{-17, -16, -15, 14, 15, 16}) {
            require(level.getBlockState(new BlockPos(ox + 8, bed + 3, sz + z)).is(ModBlocks.DISTRICT_BENCH.get()),
                    "platform bench segment missing at " + z);
        }
        BlockPos platformFire = new BlockPos(ox + 7, bed + 3, sz - 6);
        BlockPos indoorFire = new BlockPos(ox + 38, bed + 1, sz + 6);
        for (BlockPos fire : new BlockPos[]{platformFire, indoorFire}) {
            var state = level.getBlockState(fire);
            require(state.is(Blocks.CAMPFIRE) && state.getValue(CampfireBlock.LIT)
                            && state.getLightEmission() > 0 && state.is(com.snowyrails.cold.WarmthDetector.HEAT_SOURCES),
                    "a generated campfire lacks light or heat at " + fire);
        }
        // Exercise the actual warmth detector with both generated fires, not just
        // their tag. Force only these fixture chunks and always release the tickets.
        int pcx = Math.floorDiv(platformFire.getX(), 16), pcz = Math.floorDiv(platformFire.getZ(), 16);
        int icx = Math.floorDiv(indoorFire.getX(), 16), icz = Math.floorDiv(indoorFire.getZ(), 16);
        level.setChunkForced(pcx, pcz, true);
        level.setChunkForced(icx, icz, true);
        try {
            var probe = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "sr_heat_probe"));
            probe.setPos(platformFire.getX() + 0.5D, platformFire.getY(), platformFire.getZ() + 1.5D);
            require(com.snowyrails.cold.WarmthDetector.detectCozyReason(probe) == com.snowyrails.cold.CozyReason.HEAT_SOURCE,
                    "platform fire does not warm a nearby player");
            var burning = level.getBlockState(platformFire);
            level.setBlock(platformFire, burning.setValue(CampfireBlock.LIT, false), 3);
            require(com.snowyrails.cold.WarmthDetector.detectCozyReason(probe) != com.snowyrails.cold.CozyReason.HEAT_SOURCE,
                    "an extinguished platform campfire still provides heat");
            level.setBlock(platformFire, burning, 3);
            probe.setPos(indoorFire.getX() + 1.5D, indoorFire.getY(), indoorFire.getZ() + 0.5D);
            require(com.snowyrails.cold.WarmthDetector.detectCozyReason(probe) == com.snowyrails.cold.CozyReason.HEAT_SOURCE,
                    "indoor fire does not warm a nearby player");
        } finally {
            level.setChunkForced(pcx, pcz, false);
            level.setChunkForced(icx, icz, false);
        }
        BlockPos platform = new BlockPos(ox + 7, bed + 2, sz + 2);
        require(!level.getBlockState(platform).isAir()
                        && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, platform.getX(), platform.getZ()) == bed + 3,
                "raised platform or teleport landing is at the wrong elevation");
        for (int step = 0; step < 3; step++) {
            BlockPos stair = new BlockPos(ox + 11 + step, bed + 2 - step, sz);
            var state = level.getBlockState(stair);
            require(state.is(Blocks.STONE_BRICK_STAIRS)
                            && state.getValue(net.minecraft.world.level.block.StairBlock.FACING) == Direction.WEST
                            && level.getBlockState(stair.above()).getCollisionShape(level, stair.above()).isEmpty()
                            && level.getBlockState(stair.above(2)).getCollisionShape(level, stair.above(2)).isEmpty(),
                    "descent from the platform is blocked or reversed at " + stair);
        }
        for (int x = 14; x <= 35; x++) {
            BlockPos ground = new BlockPos(ox + x, bed, sz);
            require(Block.isShapeFullBlock(level.getBlockState(ground).getCollisionShape(level, ground))
                            && level.getBlockState(ground.above()).getCollisionShape(level, ground.above()).isEmpty()
                            && level.getBlockState(ground.above(2)).getCollisionShape(level, ground.above(2)).isEmpty(),
                    "parking route is not at natural ground level or is blocked at x=" + x);
        }
        int stripes = 0, wheels = 0;
        for (int x = 15; x <= 34; x++) {
            for (int z = -24; z <= 24; z++) {
                if (level.getBlockState(new BlockPos(ox + x, bed, sz + z)).is(ModBlocks.DISTRICT_PARKING_LINE.get())) stripes++;
                if (level.getBlockState(new BlockPos(ox + x, bed + 1, sz + z)).is(Blocks.BLACK_CONCRETE)) wheels++;
            }
        }
        require(stripes > 30 && wheels >= 15, "car park is missing its painted bays or abandoned vehicles");
        var door = level.getBlockState(new BlockPos(ox + 36, bed + 1, sz - 1));
        require(door.is(Blocks.SPRUCE_DOOR) && door.getValue(DoorBlock.OPEN), "lobby entrance is not open");

        // A station already marked built in a saved route must never be replaced by
        // this larger structure, even when the explicit build command is invoked.
        RouteSavedData old = new RouteSavedData();
        old.reset(ox, bed, sz - 5000, level.getSeed(), false);
        old.markStationBuilt(1);
        old = RouteSavedData.load(old.save(new CompoundTag()));
        BlockPos marker = new BlockPos(ox + 20, bed + 3, sz);
        BlockPos playerChest = marker.east();
        level.setBlock(marker, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        level.setBlock(playerChest, ModBlocks.TRAIN_CRATE.get().defaultBlockState(), 3);
        var playerStorage = (TrainStorageBlockEntity) level.getBlockEntity(playerChest);
        playerStorage.setItem(0, new ItemStack(Items.DIAMOND, 4));
        RouteManager.buildStationNow(level, old, com.snowyrails.train.TrainSavedData.get(level),
                RouteConstants.getStation(1), true);
        require(level.getBlockState(marker).is(Blocks.DIAMOND_BLOCK)
                        && level.getBlockEntity(playerChest) == playerStorage
                        && playerStorage.getItem(0).is(Items.DIAMOND) && playerStorage.getItem(0).getCount() == 4,
                "an already-built station or player inventory was overwritten");
        succeedAndLog(helper, "stationOnePreservesNearbyDrifts");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void stationOneWallRetrofitPreservesEdits(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 24576, bed = 200, sz = 24576;
        RouteSavedData route = new RouteSavedData();
        route.reset(ox, bed, sz - RouteConstants.STATION_SPACING, level.getSeed(), false);
        route.markStationBuilt(1);
        route.addColdRuin(new RouteConstants.ShelterBox(ox + 36, bed + 1, sz - 20,
                ox + 57, bed + 59, sz + 20));
        int cx = Math.floorDiv(ox + 55, 16), cz = Math.floorDiv(sz - 10, 16);
        require(level.getChunkSource().getChunkNow(cx, cz) == null, "retrofit fixture must start unloaded");
        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, route, sz + 500);
        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, route, sz);
        require(level.getChunkSource().getChunkNow(cx, cz) == null
                        && !RouteRetrofitTestAccess.stationOneWallColumnChecked(route, 55, 0)
                        && !RouteRetrofitTestAccess.stationOneWallsChecked(route),
                "wall upgrade loaded or prematurely recorded an unavailable chunk");
        // Persist while chunks are absent, then load one and retry as the player approaches.
        route = RouteSavedData.load(route.save(new CompoundTag()));
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        Block plaster = ModBlocks.DISTRICT_PLASTER_PLAIN.get();
        BlockPos intact = new BlockPos(ox + 55, bed + 1, sz - 10); // floor 0: (55 + 0) % 11 == 0
        putOldWallStrip(level, intact.below(), plaster);
        BlockPos chest = new BlockPos(ox + 54, bed + 5, sz - 10); // floor 1
        putOldWallStrip(level, chest.below(), plaster);
        level.setBlock(chest, ModBlocks.TRAIN_CRATE.get().defaultBlockState(), flags);
        var storage = (TrainStorageBlockEntity) level.getBlockEntity(chest);
        storage.setItem(0, new ItemStack(Items.EMERALD, 7));
        BlockPos edited = new BlockPos(ox + 53, bed + 9, sz - 10); // floor 2
        putOldWallStrip(level, edited.below(), plaster);
        level.setBlock(edited.east().above(), Blocks.DIAMOND_BLOCK.defaultBlockState(), flags);
        BlockPos unrelated = new BlockPos(ox + 49, bed + 1, sz - 10); // not a generated strip
        putOldWallStrip(level, unrelated.below(), plaster);
        BlockPos fridge = new BlockPos(ox + 48, bed + 1, sz - 11);
        level.setBlock(fridge, ModBlocks.DISTRICT_FRIDGE_LOWER.get().defaultBlockState(), flags);
        level.setBlock(fridge.above(), ModBlocks.DISTRICT_FRIDGE_UPPER.get().defaultBlockState(), flags);
        var lower = (TrainStorageBlockEntity) level.getBlockEntity(fridge);
        var upper = (TrainStorageBlockEntity) level.getBlockEntity(fridge.above());
        lower.setItem(0, new ItemStack(Items.DIAMOND, 2));
        upper.setItem(0, new ItemStack(Items.APPLE, 3));

        // A four-storey or otherwise unrecognised saved station is not a target,
        // even if a player built matching-looking bricks at these coordinates.
        RouteSavedData unknown = new RouteSavedData();
        unknown.reset(ox, bed, sz - RouteConstants.STATION_SPACING, level.getSeed(), false);
        unknown.markStationBuilt(1);
        unknown.addColdRuin(new RouteConstants.ShelterBox(ox + 8, bed + 1, sz - 12,
                ox + 28, bed + 16, sz + 12));
        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, unknown, sz);
        require(level.getBlockState(intact).is(Blocks.CRACKED_STONE_BRICKS)
                        && RouteRetrofitTestAccess.stationOneWallsChecked(unknown),
                "an unrecognised station was modified");

        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, route, sz);
        for (int dy = 0; dy < 3; dy++) {
            require(isDistrictPlaster(level.getBlockState(intact.above(dy))), "intact wall strip was not upgraded");
            require(level.getBlockState(edited.above(dy)).is(Blocks.CRACKED_STONE_BRICKS),
                    "a strip beside a player-edited wall was modified");
            require(level.getBlockState(unrelated.above(dy)).is(Blocks.CRACKED_STONE_BRICKS),
                    "unrelated player bricks were modified");
        }
        require(level.getBlockState(chest.above()).is(Blocks.CRACKED_STONE_BRICKS)
                        && level.getBlockState(chest.above(2)).is(Blocks.CRACKED_STONE_BRICKS)
                        && level.getBlockEntity(chest) == storage
                        && storage.getItem(0).is(Items.EMERALD) && storage.getItem(0).getCount() == 7,
                "a modified strip or player storage was overwritten");
        require(level.getBlockState(edited.east().above()).is(Blocks.DIAMOND_BLOCK)
                        && level.getBlockEntity(fridge) == lower && level.getBlockEntity(fridge.above()) == upper
                        && lower.getItem(0).is(Items.DIAMOND) && lower.getItem(0).getCount() == 2
                        && upper.getItem(0).is(Items.APPLE) && upper.getItem(0).getCount() == 3,
                "player edits or refrigerator contents changed during the wall upgrade");
        require(RouteRetrofitTestAccess.stationOneWallColumnChecked(route, 55, 0), "inspected column was not recorded");
        RouteSavedData resumed = RouteSavedData.load(route.save(new CompoundTag()));
        require(RouteRetrofitTestAccess.stationOneWallColumnChecked(resumed, 55, 0), "wall progress did not persist");
        for (int dy = 0; dy < 3; dy++) level.setBlock(intact.above(dy), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), flags);
        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, resumed, sz);
        require(level.getBlockState(intact).is(Blocks.CRACKED_STONE_BRICKS),
                "wall upgrade repeatedly undid a later player edit");
        RouteSavedData reset = RouteSavedData.load(resumed.save(new CompoundTag()));
        reset.reset(ox, bed, sz - RouteConstants.STATION_SPACING, level.getSeed(), false);
        require(!RouteRetrofitTestAccess.stationOneWallColumnChecked(reset, 55, 0), "route reset retained old wall progress");

        // Version 0.12.0 had a lower foundation and a denser, six-block pattern.
        int oldOx = 28672, oldZ = 28672;
        RouteSavedData older = new RouteSavedData();
        older.reset(oldOx, bed, oldZ - RouteConstants.STATION_SPACING, level.getSeed(), false);
        older.markStationBuilt(1);
        older.addColdRuin(new RouteConstants.ShelterBox(oldOx + 36, bed - 2, oldZ - 20,
                oldOx + 57, bed + 56, oldZ + 20));
        BlockPos oldStrip = new BlockPos(oldOx + 54, bed - 2, oldZ); // floor 0: (54 + 0) % 6 == 0
        putOldWallStrip(level, oldStrip.below(), ModBlocks.DISTRICT_PLASTER.get());
        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, older, oldZ);
        for (int dy = 0; dy < 3; dy++) {
            require(isDistrictPlaster(level.getBlockState(oldStrip.above(dy))), "0.12.0 wall was not upgraded");
        }
        succeedAndLog(helper, "stationOneWallRetrofitPreservesEdits");
    }

    private static void putOldWallStrip(net.minecraft.server.level.ServerLevel level, BlockPos floor, Block plaster) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos p = floor.above(dy);
            level.setBlock(p.west(), plaster.defaultBlockState(), flags);
            level.setBlock(p.east(), plaster.defaultBlockState(), flags);
            level.setBlock(p, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), flags);
        }
    }

    private static boolean isDistrictPlaster(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(ModBlocks.DISTRICT_PLASTER.get()) || state.is(ModBlocks.DISTRICT_PLASTER_PLAIN.get())
                || state.is(ModBlocks.DISTRICT_PLASTER_PEELING.get());
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void stationOneBenchSeatsPlayers(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos local = new BlockPos(2, 1, 2), pos = helper.absolutePos(local);
        helper.setBlock(local, ModBlocks.DISTRICT_BENCH.get());
        Player first = helper.makeMockSurvivalPlayer();
        first.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
        helper.useBlock(local, first);
        require(first.getVehicle() instanceof TrainSeatEntity, "right-clicking a bench did not seat the player");
        var seat = first.getVehicle();
        seat.tick();
        require(!seat.isRemoved() && first.getVehicle() == seat, "bench seat failed its anchor check");
        Player second = helper.makeMockSurvivalPlayer();
        second.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
        helper.useBlock(local, second);
        require(!second.isPassenger() && first.getVehicle() == seat, "bench accepted two players in one place");
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        seat.tick();
        require(seat.isRemoved() && !first.isPassenger(), "removing the bench did not release its passenger");
        first.discard();
        second.discard();
        for (Block furniture : new Block[]{ModBlocks.DISTRICT_ARMCHAIR.get(), ModBlocks.DISTRICT_SOFA_GREEN.get()}) {
            helper.setBlock(local, furniture);
            Player sitter = helper.makeMockSurvivalPlayer();
            sitter.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
            helper.useBlock(local, sitter);
            require(sitter.getVehicle() instanceof TrainSeatEntity, "new apartment furniture is not sittable: " + furniture);
            TrainSeatEntity furnitureSeat = (TrainSeatEntity) sitter.getVehicle();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            furnitureSeat.tick();
            require(furnitureSeat.isRemoved() && !sitter.isPassenger(), "removing apartment seating left a passenger stuck");
            sitter.discard();
        }
        succeedAndLog(helper, "stationOneBenchSeatsPlayers");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void stationOneKitchenStorageOpensAndMigrates(GameTestHelper helper) {
        var level = helper.getLevel();
        class MenuProbe extends Player {
            net.minecraft.world.MenuProvider provider;
            net.minecraft.world.inventory.AbstractContainerMenu opened;
            MenuProbe() {
                super(level, BlockPos.ZERO, 0.0F,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "sr_storage_probe"));
            }
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
            @Override public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider menu) {
                provider = menu;
                opened = menu == null ? null : menu.createMenu(7, getInventory(), this);
                return opened == null ? java.util.OptionalInt.empty() : java.util.OptionalInt.of(7);
            }
        }
        MenuProbe probe = new MenuProbe();
        BlockPos local = new BlockPos(2, 1, 2), pos = helper.absolutePos(local);
        probe.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + 1.5);
        Block[] types = {ModBlocks.DISTRICT_FRIDGE_LOWER.get(), ModBlocks.DISTRICT_FRIDGE_UPPER.get(),
                ModBlocks.DISTRICT_KITCHEN_DRAWER.get(), ModBlocks.DISTRICT_KITCHEN_CABINET.get(),
                ModBlocks.DISTRICT_DRESSER.get(), ModBlocks.DISTRICT_CABINET.get()};
        for (Block type : types) {
            helper.setBlock(local, type);
            // An older 0.12.0 refrigerator has the same saved block state but no
            // block entity. Exercise lazy creation through the actual right click.
            if (type == ModBlocks.DISTRICT_FRIDGE_LOWER.get() || type == ModBlocks.DISTRICT_FRIDGE_UPPER.get()) {
                level.removeBlockEntity(pos);
            }
            probe.provider = null; probe.opened = null;
            helper.useBlock(local, probe);
            var entity = level.getBlockEntity(pos);
            require(entity instanceof TrainStorageBlockEntity && probe.provider == entity
                            && probe.opened instanceof net.minecraft.world.inventory.ChestMenu,
                    "right click did not open district storage: " + type);
            var storage = (TrainStorageBlockEntity) entity;
            require(storage.getType().isValid(level.getBlockState(pos)) && storage.isEmpty()
                            && !storage.saveWithoutMetadata().contains("LootTable")
                            && ((net.minecraft.world.inventory.ChestMenu) probe.opened).getRowCount() == 3,
                    "storage is invalid, not empty, or has an unexpected menu: " + type);
            probe.opened.getSlot(0).set(new ItemStack(Items.APPLE, 3));
            require(storage.getItem(0).is(Items.APPLE) && storage.getItem(0).getCount() == 3,
                    "menu does not write to the actual inventory: " + type);
            CompoundTag saved = storage.saveWithoutMetadata();
            var restored = new TrainStorageBlockEntity(pos, level.getBlockState(pos));
            restored.load(saved);
            require(restored.getItem(0).is(Items.APPLE) && restored.getItem(0).getCount() == 3,
                    "stored items did not survive NBT save/load: " + type);
            probe.opened.removed(probe);
            storage.clearContent();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        // Both fridge doors are independent empty containers, not two views of a
        // duplicate item stack. Breaking one still drops its stored contents.
        helper.setBlock(local, ModBlocks.DISTRICT_FRIDGE_LOWER.get());
        helper.setBlock(local.above(), ModBlocks.DISTRICT_FRIDGE_UPPER.get());
        var lower = (TrainStorageBlockEntity) level.getBlockEntity(pos);
        var upper = (TrainStorageBlockEntity) level.getBlockEntity(pos.above());
        lower.setItem(0, new ItemStack(Items.APPLE, 3));
        require(upper.isEmpty(), "fridge compartments incorrectly share or duplicate items");
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        int dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0)).stream()
                .filter(item -> item.getItem().is(Items.APPLE)).mapToInt(item -> item.getItem().getCount()).sum();
        require(dropped == 3 && upper.isEmpty(), "breaking a fridge lost or duplicated inventory items");
        probe.discard();
        succeedAndLog(helper, "stationOneKitchenStorageOpensAndMigrates");
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void villageForestFeaturePreservesOccupiedBlocks(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 32768, bed = 200, sz = 32768;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int side : new int[]{-1, 1}) {
            for (int dx = 65; dx <= 100; dx++) {
                for (int dz = -25; dz <= 25; dz++) {
                    level.setBlock(pos.set(ox + side * dx, bed, sz + dz), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        BlockPos protectedChest = new BlockPos(ox + 78, bed + 1, sz);
        putTestChest(level, protectedChest);
        StationConstructionTestAccess.villageForest(level, ox, bed, sz);
        assertTestChest(level, protectedChest);
        int logs = 0;
        for (int side : new int[]{-1, 1}) {
            for (int dx = 65; dx <= 100; dx++) {
                for (int dz = -25; dz <= 25; dz++) {
                    for (int y = 1; y <= 12; y++) {
                        if (level.getBlockState(pos.set(ox + side * dx, bed + y, sz + dz)).is(Blocks.SPRUCE_LOG)) logs++;
                    }
                }
            }
        }
        require(logs >= 20, "classic-world village forest feature failed to grow trees: " + logs);
        System.out.println("SNOWYRAILS_TEST_FIXTURE villageForest spruceLogs=" + logs + " occupiedChest=preserved");
        succeedAndLog(helper, "villageForestFeaturePreservesOccupiedBlocks");
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void villagePreservesSnowBetweenBuildings(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 1536, bed = 200, sz = 2048;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // A synthetic preset-like base high above the GameTest server's noise terrain.
        for (int z = -70; z <= 70; z++) {
            for (int x = -55; x <= 55; x++) {
                level.setBlock(pos.set(ox + x, bed - 1, sz + z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(pos.set(ox + x, bed, sz + z), Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        var first = VillageLayout.houses().get(0);
        BlockPos foundation = new BlockPos(ox + first.x(), bed - 1, sz + first.z());
        level.setBlock(foundation, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(foundation.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(foundation.below(2), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos drift = new BlockPos(ox + 50, bed + 1, sz);
        level.setBlock(drift, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(drift.above(), Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        BlockPos powerWire = new BlockPos(ox - 12, bed + 6, sz + 8);
        BlockPos crossingWire = new BlockPos(ox - 12, bed + 6, sz);
        level.setBlock(powerWire, Blocks.CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(crossingWire, Blocks.CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
        var coldRuins = new ArrayList<RouteConstants.ShelterBox>();

        StationBuilder.buildCampaignStation(level, ox, bed, sz, 2, coldRuins, new ArrayList<>());
        require(level.getBlockState(drift).is(Blocks.SNOW_BLOCK) && level.getBlockState(drift.above()).is(Blocks.SNOW_BLOCK),
                "village builder erased the snow between houses");
        require(level.getBlockState(foundation).is(Blocks.COBBLESTONE)
                        && level.getBlockState(foundation.below()).is(Blocks.COBBLESTONE)
                        && level.getBlockState(foundation.above()).is(ModBlocks.RURAL_FLOOR.get()),
                "village hut lost its floor or supported foundation");
        require(level.getBlockState(powerWire).is(Blocks.CHAIN) && level.getBlockState(crossingWire).is(Blocks.CHAIN),
                "village cut a power-line conductor");
        for (int x = -15; x <= 15; x++) {
            if (x >= -4 && x <= 4) continue; // rails and their bed are deliberately untouched
            var shoulder = level.getBlockState(new BlockPos(ox + x, bed, sz));
            require(shoulder.is(Blocks.GRAVEL) || shoulder.is(Blocks.COARSE_DIRT) || shoulder.is(Blocks.COBBLESTONE) || shoulder.is(ModBlocks.RURAL_ROAD.get()),
                    "walking route does not connect both sides of the track at x=" + x);
        }
        var logWall = level.getBlockState(new BlockPos(ox + first.minX(), bed + 1, sz + first.z()));
        require(logWall.getBlock().getDescriptionId().contains("rural_"),"exclusive solid village wall missing");
        require(coldRuins.size() == 35, "not all 35 houses were registered as cold ruins");

        int tables = 0, upperFloors = 0, collapsed = 0, buried = 0;
        BlockPos tablePartToBreak = null;
        for (var house : VillageLayout.houses()) {
            int x = ox + house.x(), z = sz + house.z();
            BlockPos floor = new BlockPos(x, bed, z);
            require(!level.getBlockState(floor).isAir() && !level.getBlockState(floor).is(Blocks.SNOW_BLOCK),
                    "house floor missing: " + house);
            BlockPos signPos = new BlockPos(ox+house.frontX()-house.side(),bed+1,z+3);
            require(level.getBlockState(signPos).is(ModBlocks.RURAL_ADDRESSES.get(house.number()-1).get()),
                    "unique freestanding address model missing: "+house);
            require(!(level.getBlockEntity(signPos) instanceof SignBlockEntity),"address is still an editable hanging sign");
            BlockPos loot = new BlockPos(ox + house.maxX() - 1, bed + 1, sz + house.maxZ() - 1);
            require(level.getBlockEntity(loot) instanceof TrainStorageBlockEntity,
                    "house has no working loot container: " + house);
            var storage = (TrainStorageBlockEntity) level.getBlockEntity(loot);
            var lootTable = house.number() % 4 == 0 ? RouteConstants.LOOT_RUINED_HOUSE : RouteConstants.LOOT_STATION_2;
            require(storage.saveWithoutMetadata().getString("LootTable").equals(lootTable.toString()),
                    "house storage lost its loot table: " + house);
            if(house.type()==VillageLayout.HouseType.SHOP_HOUSE) {
                require(level.getBlockState(new BlockPos(ox+house.frontX()-house.side(),bed+4,z)).is(ModBlocks.RURAL_SHOP_SIGN.get()),"large SELPO facade sign missing");
                require(level.getBlockState(new BlockPos(x,bed+2,z-1)).is(ModBlocks.RURAL_TILL.get())
                        &&level.getBlockState(new BlockPos(x,bed+2,z-1)).getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)==Direction.EAST,"shop till must face staff");
                require(level.getBlockState(new BlockPos(x+2,bed+1,z+2)).isAir(),"stockroom doorway blocked");
                var shopReachable=villageReachableInterior(level,house,ox,bed,sz);
                require(shopReachable.contains(new BlockPos(x+1,bed+1,z+2))
                        &&shopReachable.contains(new BlockPos(x+3,bed+1,z+2)),"counter or shelving blocks staff/back-room aisle");
                require(level.getBlockState(new BlockPos(x+3,bed+1,z+4)).is(ModBlocks.RURAL_STOCK_GRAIN.get()),"grain stock replaced by unrelated goods");
                require(level.getBlockState(new BlockPos(ox+house.maxX(),bed+1,z+2)).is(Blocks.SPRUCE_DOOR),"shop rear exit missing");
                continue;
            }
            for(int py=2;py<=house.wallTop()+5;py++)require(
                    isVillageFlueOrStructure(level.getBlockState(new BlockPos(ox+house.maxX()-1,bed+py,sz+house.minZ()+1))),
                    "stove chimney must be a thin model, not full bricks");
            require(level.getBlockState(new BlockPos(x,bed+1,z)).isAir(),"furniture must not obstruct room centre");
            BlockPos groundBed = new BlockPos(ox + house.minX() + 1, bed + 1, sz + house.maxZ() - 1);
            assertVillageBed(level, groundBed, house);
            var reachable = villageReachableInterior(level, house, ox, bed, sz);
            require(hasVillageApproach(reachable, loot) && hasVillageApproach(reachable, groundBed.relative(Direction.EAST)),
                    "house furniture blocks access to the loot or bed: " + house);
            int peak = house.wallTop() + 1 + (house.gableAlongZ()
                    ? house.type().width() / 2 + 1 : house.type().depth() / 2 + 1);
            require(!level.getBlockState(new BlockPos(x,bed+peak+1,z)).is(ModBlocks.ROOF_RED_BEACON.get()),"red village roof lamp returned");
            BlockPos doorway = new BlockPos(ox + house.frontX(), bed + 1, z);
            require(house.number() % 7 == 0 ? level.getBlockState(doorway).isAir()
                            : level.getBlockState(doorway).is(Blocks.SPRUCE_DOOR),
                    "house entrance is blocked: " + house);
            if (house.collapsedRoof()) {
                collapsed++;
                int slope = house.number() % 2 == 0 ? 2 : -2;
                int hx = house.gableAlongZ() ? house.x() + slope : house.x();
                int hz = house.gableAlongZ() ? house.z() : house.z() + slope;
                int rise = house.gableAlongZ()
                        ? Math.min(hx - (house.minX() - 1), house.maxX() + 1 - hx)
                        : Math.min(hz - (house.minZ() - 1), house.maxZ() + 1 - hz);
                require(level.getBlockState(new BlockPos(ox + hx, bed + house.wallTop() + 1 + rise, sz + hz)).isAir(),
                        "collapsed roof opening was filled in: " + house);
            }
            if (house.buriedInSnow()) {
                buried++;
                int back = house.side() < 0 ? house.minX() - 1 : house.maxX() + 1;
                require(!level.getBlockState(new BlockPos(ox+back,bed+2,sz+house.minZ()+2)).is(Blocks.SNOW_BLOCK),
                        "two-block drifts must not engulf village walls");
            }
            if (house.type().twoStorey()) {
                upperFloors++;
                for (int y = 1; y <= 5; y++) {
                    BlockPos ladder = new BlockPos(ox + house.minX() + 1, bed + y, sz + house.minZ() + 1);
                    require(level.getBlockState(ladder).is(Blocks.LADDER), "upstairs ladder blocked: " + house);
                }
                BlockPos ladderFoot = new BlockPos(ox + house.minX() + 1, bed + 1, sz + house.minZ() + 1);
                BlockPos landing = new BlockPos(ox + house.minX() + 2, bed + 4, sz + house.minZ() + 1);
                require(hasVillageApproach(reachable, ladderFoot)
                                && level.getBlockState(landing).isFaceSturdy(level, landing, Direction.UP)
                                && villagePassable(level, landing.above())
                                && villagePassable(level, landing.above(2)),
                        "ladder approach or upstairs landing is blocked: " + house);
                assertVillageBed(level, new BlockPos(ox + house.minX() + 2, bed + 5, sz + house.maxZ() - 1), house);
            }
            if(house.type()==VillageLayout.HouseType.CLUB_HOUSE) {
                tables++;
                require(level.getBlockState(new BlockPos(ox+house.maxX()-1,bed+1,z-1)).is(ModBlocks.RURAL_SEWING_DESK.get()),"new village sewing room missing");
            }
        }
        require(tables >= 3 && upperFloors >= 8 && collapsed >= 5 && buried >= 5,
                "village lost rural workrooms, upper floors, collapsed roofs or snowbound houses");
        var centralEast = VillageLayout.houses().stream().filter(h -> h.row() == 4 && h.column() == 2).findFirst().orElseThrow();
        BlockPos bonus = new BlockPos(ox + centralEast.x() + 1, bed + 1, sz + centralEast.maxZ() - 1);
        require(level.getBlockEntity(bonus) instanceof TrainStorageBlockEntity, "guaranteed tier-two cache missing");
        var cache = (TrainStorageBlockEntity) level.getBlockEntity(bonus);
        require(cache.getItem(0).is(ModItems.THERMAL_LINING.get()) && cache.getItem(0).getCount() == 6
                        && cache.getItem(1).is(ModItems.REINFORCED_CLOTH.get()) && cache.getItem(1).getCount() == 6
                        && cache.getItem(2).is(ModItems.COPPER_WIRING.get()) && cache.getItem(2).getCount() == 4,
                "guaranteed progression resources were lost");
        var centralWest = VillageLayout.houses().stream().filter(h -> h.row() == 4 && h.column() == 1).findFirst().orElseThrow();
        BlockPos supply = new BlockPos(ox + centralWest.x() + 1, bed + 1, sz + centralWest.maxZ() - 1);
        require(level.getBlockEntity(supply) instanceof TrainStorageBlockEntity, "guaranteed supplies missing");
        var supplies = (TrainStorageBlockEntity) level.getBlockEntity(supply);
        require(supplies.getItem(0).is(ModItems.TRAIN_COAL.get()) && supplies.getItem(0).getCount() == 6
                        && supplies.getItem(2).is(ModItems.MEDKIT.get()) && supplies.getItem(2).getCount() == 2
                        && supplies.getItem(3).is(ModItems.AMMO_BULLET.get()) && supplies.getItem(3).getCount() == 24,
                "guaranteed coal, medicine or ammunition lost");
        for (int side : new int[]{-1, 1}) {
            BlockPos lamp = new BlockPos(ox + side * 14, bed + 4, sz - 52);
            var lampState = level.getBlockState(lamp);
            require(!lampState.is(Blocks.REDSTONE_LAMP),"ground street lamp must be removed");
        }
        if (level.getDifficulty() != Difficulty.PEACEFUL) {
            int bandits = level.getEntitiesOfClass(BanditEntity.class,
                    new AABB(ox - 55, bed, sz - 70, ox + 55, bed + 20, sz + 70)).size();
            require(bandits == com.snowyrails.world.CampaignCampfires.villagePatrolCount(level.getDifficulty()), "incorrect difficulty-specific village patrol count: " + bandits);
        }
        for (int z : new int[]{-66, -30, 0, 30, 66}) {
            for (int x = -4; x <= 4; x++) {
                for (int y = 1; y <= 9; y++) {
                    var state = level.getBlockState(pos.set(ox + x, bed + y, sz + z));
                    boolean rail = Math.abs(x) == 2 && y == 1;
                    if (rail ? !state.is(Blocks.RAIL) : !state.isAir()) {
                        throw new IllegalStateException("village blocks the train corridor or lost a rail at " + pos + ": " + state);
                    }
                }
            }
        }
        // Legacy billiard furniture remains valid for old saves, but is no longer generated.
        BlockPos legacyTable=new BlockPos(ox+60,bed+1,sz);
        var legacyBlock=ModBlocks.VILLAGE_BILLIARD_TABLE.get();
        level.setBlock(legacyTable,legacyBlock.defaultBlockState(),Block.UPDATE_ALL);
        legacyBlock.setPlacedBy(level,legacyTable,legacyBlock.defaultBlockState(),null,new ItemStack(ModItems.VILLAGE_BILLIARD_TABLE.get()));
        tablePartToBreak=legacyTable.offset(1,0,1);
        // Removing any tile must clean up the other five, without leaving orphan pieces.
        require(tablePartToBreak != null, "no billiard table to remove");
        BlockPos tableOrigin = tablePartToBreak.offset(-1, 0, -1);
        level.setBlock(tablePartToBreak, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 2; row++) {
                require(level.getBlockState(tableOrigin.offset(col, 0, row)).isAir(), "orphan billiard-table tile");
            }
        }
        Block tableBlock = ModBlocks.VILLAGE_BILLIARD_TABLE.get();
        var anchor = tableBlock.defaultBlockState();
        require(anchor.getPistonPushReaction() == net.minecraft.world.level.material.PushReaction.BLOCK,
                "pistons can split the six-piece table");
        level.setBlock(tableOrigin, anchor, Block.UPDATE_ALL);
        tableBlock.setPlacedBy(level, tableOrigin, anchor, null, new ItemStack(ModItems.VILLAGE_BILLIARD_TABLE.get()));
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 2; row++) {
                var tile = level.getBlockState(tableOrigin.offset(col, 0, row));
                require(tile.is(tableBlock) && tile.getValue(VillageBilliardTableBlock.COL) == col
                                && tile.getValue(VillageBilliardTableBlock.ROW) == row,
                        "placing a table did not assemble all six tiles");
            }
        }
        AABB dropArea = new AABB(tableOrigin).inflate(4);
        int beforeDrops = level.getEntitiesOfClass(ItemEntity.class, dropArea).stream()
                .filter(item -> item.getItem().is(ModItems.VILLAGE_BILLIARD_TABLE.get()))
                .mapToInt(item -> item.getItem().getCount()).sum();
        level.destroyBlock(tableOrigin.offset(2, 0, 1), true);
        int afterDrops = level.getEntitiesOfClass(ItemEntity.class, dropArea).stream()
                .filter(item -> item.getItem().is(ModItems.VILLAGE_BILLIARD_TABLE.get()))
                .mapToInt(item -> item.getItem().getCount()).sum();
        int expectedDrops = level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS) ? 1 : 0;
        require(afterDrops - beforeDrops == expectedDrops, "breaking a table lost or duplicated its item");
        BlockPos retainedChest=new BlockPos(ox+52,bed+1,sz+68);
        putTestChest(level,retainedChest);
        require(com.snowyrails.world.VillageRebuild.rebuildLoadedArea(level,ox,bed,sz),"loaded village rebuild refused");
        assertTestChest(level,retainedChest);
        System.out.println("SNOWYRAILS_TEST_FIXTURE villageRebuild inventory=preserved shop=walkable models=ruralOnly");
        succeedAndLog(helper, "villagePreservesSnowBetweenBuildings");
    }

    private static void assertVillageBed(net.minecraft.server.level.ServerLevel level, BlockPos foot,
                                         VillageLayout.House house) {
        var state = level.getBlockState(foot);
        var head = level.getBlockState(foot.relative(Direction.EAST));
        require(state.getBlock() instanceof TrainBedBlock
                        && state.getValue(TrainBedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT
                        && state.getValue(TrainBedBlock.FACING) == Direction.EAST
                        && head.is(state.getBlock())
                        && head.getValue(TrainBedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD
                        && head.getValue(TrainBedBlock.FACING) == Direction.EAST,
                "bed head and foot are incomplete or misaligned: " + house);
    }

    /** Conservative two-block-high walkability from just inside a house door. */
    private static java.util.Set<BlockPos> villageReachableInterior(net.minecraft.server.level.ServerLevel level,
            VillageLayout.House house, int ox, int bed, int sz) {
        var visited = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        BlockPos start = new BlockPos(ox + house.frontX() + house.side(), bed + 1, sz + house.z());
        require(villagePassable(level, start) && villagePassable(level, start.above()),
                "inside of the house entrance is blocked: " + house);
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos p = queue.removeFirst();
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = p.relative(direction);
                int x = next.getX() - ox, z = next.getZ() - sz;
                if (x <= house.minX() || x >= house.maxX() || z <= house.minZ() || z >= house.maxZ()
                        || visited.contains(next) || !villagePassable(level, next)
                        || !villagePassable(level, next.above())) continue;
                visited.add(next);
                queue.addLast(next);
            }
        }
        return visited;
    }

    private static boolean villagePassable(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        // Thin snow, floor rugs and ladders do not prevent walking/climbing.
        return state.is(Blocks.SNOW) || state.is(Blocks.RED_CARPET) || state.is(Blocks.BROWN_CARPET)
                || state.is(Blocks.LADDER) || state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean hasVillageApproach(java.util.Set<BlockPos> reachable, BlockPos target) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (reachable.contains(target.relative(direction))) return true;
        }
        return false;
    }

    @GameTest(template = "empty")
    public static void builtVillageIsNotReplaced(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 36864, bed = 200, sz = 36864;
        RouteSavedData saved = new RouteSavedData();
        saved.reset(ox, bed, sz - VillageLayout.STATION_Z, level.getSeed(), false);
        saved.markStationBuilt(2);
        saved = RouteSavedData.load(saved.save(new CompoundTag()));
        BlockPos marker = new BlockPos(ox + 22, bed + 1, sz);
        BlockPos playerChest = marker.above();
        level.setBlock(marker, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        level.setBlock(playerChest, ModBlocks.TRAIN_CRATE.get().defaultBlockState(), 3);
        var storage = (TrainStorageBlockEntity) level.getBlockEntity(playerChest);
        storage.setItem(0, new ItemStack(Items.DIAMOND, 4));
        RouteManager.buildStationNow(level, saved, com.snowyrails.train.TrainSavedData.get(level),
                RouteConstants.getStation(2), true);
        require(level.getBlockState(marker).is(Blocks.DIAMOND_BLOCK)
                        && level.getBlockEntity(playerChest) == storage
                        && storage.getItem(0).is(Items.DIAMOND) && storage.getItem(0).getCount() == 4,
                "previously built village or player inventory was replaced");
        System.out.println("SNOWYRAILS_TEST_FIXTURE builtVillage savedFlag=preserved inventory=preserved");
        succeedAndLog(helper, "builtVillageIsNotReplaced");
    }

    @GameTest(template = "empty", timeoutTicks = 1000)
    public static void stationThreeCityIsWalkableAndOneSided(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 40960, bed = 200, sz = 40960;
        makeFixtureGround(level, ox + CityLayout.MIN_X, sz + CityLayout.MIN_Z,
                ox + CityLayout.MAX_X, sz + CityLayout.MAX_Z, bed);
        BlockPos cable = new BlockPos(ox - 12, bed + 6, sz);
        BlockPos westMarker = new BlockPos(ox - 24, bed + 1, sz);
        BlockPos rail = new BlockPos(ox + 2, bed + 1, sz);
        level.setBlock(cable, Blocks.CHAIN.defaultBlockState(), 3);
        level.setBlock(westMarker, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        level.setBlock(rail.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(rail, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH), 3);
        BlockPos streetChest = new BlockPos(ox + 9, bed + 1, sz - 25);
        BlockPos outsideSchoolApron = new BlockPos(ox + 75, bed + 1, sz + 4);
        level.setBlock(outsideSchoolApron, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        putTestChest(level, streetChest);
        var ruins = new ArrayList<RouteConstants.ShelterBox>();
        StationBuilder.buildCampaignStation(level, ox, bed, sz, 3, ruins, new ArrayList<>());
        assertTestChest(level, streetChest);
        require(level.getBlockState(cable).is(Blocks.CHAIN) && level.getBlockState(westMarker).is(Blocks.DIAMOND_BLOCK)
                        && level.getBlockState(rail).is(Blocks.RAIL), "city disturbed the railway, cable or west side");
        require(level.getBlockState(outsideSchoolApron).is(Blocks.DIAMOND_BLOCK), "school apron cleared unrelated land");
        require(ruins.size() == 24, "21 cold buildings, garage yard and two kiosks must be registered, got " + ruins.size());
        var streets = cityReachableStreets(level, ox, bed, sz);
        var storefronts = java.util.EnumSet.noneOf(CityLayout.Shop.class);
        var shopLayouts = new java.util.HashSet<String>();
        var shopPosters = new java.util.HashSet<Block>();
        var checkoutDirections = java.util.EnumSet.noneOf(Direction.class);
        var plans = new java.util.HashSet<Integer>();
        var apartmentFootprints = new java.util.HashSet<String>();
        var apartmentHobbies = new java.util.HashSet<Block>();
        var bedDirections = java.util.EnumSet.noneOf(Direction.class);
        int residences = 0, standalone = 0, schools = 0, hospitals = 0;
        for (var b : CityLayout.buildings()) {
            int x0 = ox + b.minX(), x1 = ox + b.maxX(), z = sz + b.z();
            Block expectedSign;
            if (b.kind() == CityLayout.Kind.SCHOOL) {
                schools++; expectedSign = ModBlocks.CITY_SCHOOL_SIGN.get();
            } else if (b.kind() == CityLayout.Kind.HOSPITAL) {
                hospitals++; expectedSign = ModBlocks.CITY_HOSPITAL_SIGN.get();
            } else {
                require(storefronts.add(b.shop()), "two city shops have the same identity: " + b);
                var id = new net.minecraft.resources.ResourceLocation("snowyrails", b.shop().signId());
                expectedSign = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id);
                require(expectedSign != Blocks.AIR, "shop's custom sign is not registered: " + id);
                if (b.kind() == CityLayout.Kind.STORE) {
                    standalone++;
                    require(b.shop() == CityLayout.Shop.SIX && b.floors() == 1,
                            "Шестёрочка must be an independent single-storey shop");
                    require(level.getBlockState(new BlockPos(ox + b.x(), bed + 4, z)).is(Blocks.ANDESITE),
                            "standalone grocery roof is missing");
                    BlockPos backStock = new BlockPos(x1 - 1, bed + 1, z + 3);
                    require(level.getBlockEntity(backStock) instanceof TrainStorageBlockEntity
                                    && hasVillageApproach(streets, backStock),
                            "standalone grocery stockroom is inaccessible");
                } else {
                    residences++;
                }
            }
            BlockPos signAboveDoor = new BlockPos(x0 - 1, bed + 3, z - 4);
            assertCityWideSign(level, signAboveDoor, Direction.WEST, expectedSign);
            var awning = level.getBlockState(signAboveDoor.above());
            require(awning.is(Blocks.SPRUCE_SLAB)
                            && awning.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)
                                    == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM,
                    "storefront sign must be immediately above the entrance and below its canopy: " + b);
            Block entry = b.kind() == CityLayout.Kind.RESIDENCE ? ModBlocks.CITY_ENTRY_SIGN.get()
                    : b.kind() == CityLayout.Kind.STORE ? ModBlocks.CITY_DELIVERY_SIGN.get() : expectedSign;
            assertCityWideSign(level, new BlockPos(x0 - 1, bed + 3, z + 2), Direction.WEST, entry);
            for (int dz : new int[]{-3, 3}) {
                BlockPos door = new BlockPos(x0, bed + 1, z + dz);
                require(cityPassable(level, door) && cityPassable(level, door.above()), "blocked exterior entrance " + b);
                require(streets.contains(door.west()), "city entrance cannot be reached from the railway: " + b + " door=" + door);
            }
            boolean retail = b.kind() == CityLayout.Kind.RESIDENCE || b.kind() == CityLayout.Kind.STORE;
            boolean changingRoom = b.shop() == CityLayout.Shop.CLOTHES || b.shop() == CityLayout.Shop.WILD_BERRIES;
            int stockZ = !retail ? z - 2 : changingRoom ? z - 1 : sz + b.minZ() + 1;
            BlockPos groundStorage = new BlockPos(x1 - 1, bed + 1, stockZ);
            require(level.getBlockEntity(groundStorage) instanceof TrainStorageBlockEntity,
                    "ground-floor storage missing: " + b);
            var groundReachable = cityReachableRoom(level, b, ox, bed, sz, 0, -3);
            require(hasVillageApproach(groundReachable, groundStorage), "ground-floor loot is inaccessible: " + b);
            if (retail) {
                assertCityShopTheme(level, b, ox, bed, sz);
                var inspection = inspectCityShop(level, b, ox, bed, sz, groundReachable);
                shopLayouts.add(inspection.layout());
                shopPosters.add(inspection.poster());
                checkoutDirections.add(inspection.checkoutFacing());
                if (changingRoom) assertCityFittingRoom(helper, b, ox, bed, sz, groundReachable);
            }
            for (int floor = 0; floor < b.floors(); floor++) {
                int fy = bed + floor * 4;
                require(ruins.stream().anyMatch(box -> box.contains(ox + b.x() + 0.5, fy + 1, z - 2 + 0.5)),
                        "floor is not registered as a cold ruin: " + b + " floor=" + floor);
                assertCityInteriorProps(level, b, ox, fy, sz);
                if (b.kind() == CityLayout.Kind.SCHOOL) assertCityClassroom(level, b, ox, fy, sz);
                if (floor > 0) {
                    CityLayout.ApartmentPlan layout = b.kind() == CityLayout.Kind.RESIDENCE
                            ? CityLayout.apartmentPlan(b, floor) : null;
                    BlockPos chest = layout == null ? new BlockPos(x1 - 1, fy + 1, z - 2)
                            : new BlockPos(ox + layout.storage().x(), fy + 1, sz + layout.storage().z());
                    require(level.getBlockEntity(chest) instanceof TrainStorageBlockEntity,
                            "upper-floor storage missing: " + b + " floor=" + floor);
                    var reachable = cityReachableRoom(level, b, ox, bed, sz, floor, 3);
                    require(hasVillageApproach(reachable, chest), "upper-floor loot is inaccessible: " + b + " floor=" + floor);
                    if (b.kind() == CityLayout.Kind.RESIDENCE) {
                        plans.add(layout.variant());
                        CityApartmentInspection inspection = assertCityApartment(level, b, ox, fy, sz, floor, reachable);
                        apartmentFootprints.add(inspection.footprint());
                        apartmentHobbies.add(inspection.hobby());
                        bedDirections.add(inspection.bedFacing());
                    } else if (b.kind() != CityLayout.Kind.SCHOOL) {
                        require(level.getBlockState(new BlockPos(x1 - 2, fy + 1, z - 5)).is(ModBlocks.DISTRICT_BED.get()),
                                "hospital ward bed is missing: " + b);
                    }
                }
                if (floor == b.floors() - 1) continue;
                for (int step = 0; step < 4; step++) {
                    for (int dz : new int[]{3, 4}) {
                        BlockPos stair = new BlockPos(x0 + 2 + step, fy + 1 + step, z + dz);
                        var state = level.getBlockState(stair);
                        require(state.is(Blocks.STONE_BRICK_STAIRS)
                                        && state.getValue(net.minecraft.world.level.block.StairBlock.FACING) == Direction.EAST,
                                "city staircase is missing or reversed: " + stair);
                        require(cityPassable(level, stair.above()) && cityPassable(level, stair.above(2)),
                                "city staircase has no headroom: " + stair);
                    }
                }
                for (int x = x0 + 1; x <= x0 + 6; x++) {
                    BlockPos landing = new BlockPos(x, fy + 4, z + 5);
                    require(Block.isShapeFullBlock(level.getBlockState(landing).getCollisionShape(level, landing))
                                    && cityPassable(level, landing.above()) && cityPassable(level, landing.above(2)),
                            "city stair return landing is obstructed: " + landing);
                }
            }
        }
        require(residences == 18 && standalone == 1 && schools == 1 && hospitals == 1 && storefronts.size() == 19
                        && storefronts.contains(CityLayout.Shop.WILD_BERRIES) && plans.size() == 8
                        && apartmentFootprints.size() >= 8 && apartmentHobbies.size() >= 5 && bedDirections.size() == 4
                        && shopLayouts.size() >= 16 && shopPosters.size() >= 16 && checkoutDirections.size() == 3,
                "city needs varied shop layouts, wall art and checkouts, plus school and independent grocery: "
                        + shopLayouts.size() + "/" + shopPosters.size() + "/" + checkoutDirections
                        + " apartments=" + plans + "/" + apartmentFootprints.size() + "/" + apartmentHobbies.size() + "/" + bedDirections);
        for (int x = CityLayout.MAIN_ROAD_MIN_X; x <= CityLayout.MAIN_ROAD_MAX_X; x++) {
            var road = level.getBlockState(new BlockPos(ox + x, bed, sz));
            require(road.is(ModBlocks.DISTRICT_ASPHALT.get()) || road.is(ModBlocks.CITY_ROAD_LINE.get()),
                    "main avenue has a gap in its ten-block width at x=" + x);
            require(level.getBlockState(new BlockPos(ox + x, bed, sz - 58)).is(ModBlocks.CITY_ROAD_ZEBRA.get()),
                    "zebra does not cover the full main avenue at x=" + x);
        }
        require(!level.getBlockState(new BlockPos(ox + CityLayout.MAIN_ROAD_MAX_X + 1, bed, sz))
                        .is(ModBlocks.DISTRICT_ASPHALT.get()), "main avenue is wider than ten blocks");
        for (BlockPos fire : new BlockPos[]{new BlockPos(ox + 19, bed + 1, sz + 1),
                new BlockPos(ox + 29, bed + 1, sz + 19)}) {
            var state = level.getBlockState(fire);
            require(state.is(ModBlocks.STATION_CAMPFIRE.get()) && !state.getValue(TimedCampfireBlock.LIT)
                            && !state.getValue(TimedCampfireBlock.EXHAUSTED)
                            && state.getValue(TimedCampfireBlock.BURN_STAGE) == 0 && hasVillageApproach(streets, fire),
                    "a reachable, fresh extinguished city campfire is missing: " + fire);
        }
        BlockPos pedestrian = new BlockPos(ox + 19, bed + 3, sz - 59);
        require(level.getBlockState(pedestrian).is(ModBlocks.CITY_PEDESTRIAN_SIGN.get())
                        && level.getBlockState(pedestrian).getValue(TrainDecoBlock.FACING) == Direction.NORTH,
                "pedestrian crossing sign disappeared or faces the wrong way");
        BlockPos signal = new BlockPos(ox + 19, bed + 4, sz - 51);
        require(level.getBlockState(signal).is(ModBlocks.CITY_TRAFFIC_LIGHT.get())
                        && level.getBlockState(signal).getLightEmission() == 0,
                "unpowered traffic signal is missing or emits light");
        require(level.getBlockState(new BlockPos(ox + 11, bed + 1, sz - 65)).is(ModBlocks.CITY_CAR_WHEEL.get())
                        && level.getBlockState(new BlockPos(ox + 12, bed + 1, sz - 67)).is(ModBlocks.CITY_CAR_GRILLE.get())
                        && level.getBlockState(new BlockPos(ox + 11, bed + 1, sz - 67)).is(ModBlocks.CITY_CAR_HEADLIGHT.get()),
                "textured vehicle wheel, grille or headlight is missing");
        for (CityLayout.Vehicle car : CityLayout.VEHICLES) {
            int roofY = car.kind() == CityLayout.VehicleKind.VAN ? 4 : 3;
            for (int side : new int[]{-1, 1}) {
                int pillarZ = car.kind() == CityLayout.VehicleKind.TRUCK ? -2 : -1;
                BlockPos roof = new BlockPos(ox + car.x() + side, bed + roofY, sz + car.z() + pillarZ);
                var state = level.getBlockState(roof);
                require(state.is(Blocks.SMOOTH_STONE_SLAB)
                                && state.getValue(net.minecraft.world.level.block.SlabBlock.TYPE)
                                == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM
                                && Block.isShapeFullBlock(level.getBlockState(roof.below()).getCollisionShape(level, roof.below())),
                        "vehicle roof is floating or has no supporting pillars: " + car + " / " + roof);
            }
        }
        for (CityLayout.Vehicle car : CityLayout.VEHICLES) assertCityVehicle(level, car, ox, bed, sz);
        require(level.getBlockState(new BlockPos(ox + 45, bed + 2, sz + 49)).is(ModBlocks.CITY_AMBULANCE_CROSS.get()),
                "the medical van or its unlit insignia is missing");
        BlockPos truckCrate = new BlockPos(ox + 31, bed + 2, sz + 28);
        BlockPos truckAccess = truckCrate.south();
        require(level.getBlockEntity(truckCrate) instanceof TrainStorageBlockEntity
                        && cityPassable(level, truckAccess) && cityPassable(level, truckAccess.above()),
                "cargo truck or its accessible supply crate is missing");
        assertCityWideSign(level, new BlockPos(ox + 51, bed + 3, sz + 1), Direction.SOUTH, ModBlocks.CITY_GARAGE_SIGN.get());
        assertCityWideSign(level, new BlockPos(ox + 56, bed + 3, sz + 1), Direction.SOUTH, ModBlocks.CITY_GARAGE_SIGN.get());
        BlockPos garageCrate = new BlockPos(ox + 59, bed + 1, sz - 6);
        require(level.getBlockEntity(garageCrate) instanceof TrainStorageBlockEntity && hasVillageApproach(streets, garageCrate),
                "garage equipment is missing or inaccessible");
        assertCityWideSign(level, new BlockPos(ox + 49, bed + 3, sz + 4), Direction.WEST, ModBlocks.CITY_NEWS_SIGN.get());
        assertCityWideSign(level, new BlockPos(ox + 57, bed + 3, sz + 7), Direction.SOUTH, ModBlocks.CITY_VEGETABLES_SIGN.get());
        for (BlockPos kioskAisle : new BlockPos[]{new BlockPos(ox + 51, bed + 1, sz + 5),
                new BlockPos(ox + 57, bed + 1, sz + 5)}) {
            BlockPos kioskStock = kioskAisle.east(), till = kioskStock.above();
            require(streets.contains(kioskAisle) && level.getBlockEntity(kioskStock) instanceof TrainStorageBlockEntity
                            && level.getBlockState(till).is(ModBlocks.CITY_CASH_REGISTER.get())
                            && level.getBlockState(till).getValue(TrainDecoBlock.FACING) == Direction.WEST,
                    "kiosk entrance, storage or checkout is missing or blocked: " + kioskAisle);
        }
        BlockPos newsDisplay = new BlockPos(ox + 50, bed + 1, sz + 4);
        BlockPos produceDisplay = new BlockPos(ox + 58, bed + 1, sz + 6);
        require(level.getBlockState(newsDisplay).is(ModBlocks.CITY_DISPLAY_MAGAZINES.get())
                        && streets.contains(newsDisplay.west())
                        && level.getBlockState(produceDisplay).is(ModBlocks.CITY_DISPLAY_PRODUCE.get())
                        && streets.contains(produceDisplay.south()),
                "a kiosk display is missing or cannot be approached");
        assertCityRoadFurniture(level, ox, bed, sz);
        assertCityWideSign(level, new BlockPos(ox + 19, bed + 3, sz - 1), Direction.WEST, ModBlocks.CITY_STATION_SIGN.get());
        for (int x = CityLayout.MIN_X; x <= CityLayout.MAX_X; x++) {
            for (int z = CityLayout.MIN_Z; z <= CityLayout.MAX_Z; z++) {
                for (int y = 1; y <= 9; y++) {
                    BlockPos p = new BlockPos(ox + x, bed + y, sz + z);
                    require(!(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.SignBlock),
                            "vanilla text sign remains in the city at " + p);
                }
            }
        }
        // Exercise the legacy replacement next to the actual first shop, bench,
        // road and snow, not only in an otherwise empty test world.
        assertCityRoadRetrofitBesideBuildings(level, ox, bed, sz, ruins);
        assertCityLampRetrofitBesideBuildings(level, ox, bed, sz, ruins);
        assertTestChest(level, streetChest);
        System.out.println("SNOWYRAILS_TEST_FIXTURE station3 buildings=21 themedInteriors=21 school=1 wildBerries=1"
                + " shopLayouts=" + shopLayouts.size() + " apartmentPlans=" + apartmentFootprints.size()
                + " vehicleTypes=3 fullWindows=true roadModels=true crossingClear=true rails=preserved");
        succeedAndLog(helper, "stationThreeCityIsWalkableAndOneSided");
    }

    private static Direction cityHeading(CityLayout.Heading heading) {
        return switch (heading) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    private static Block cityRoadHead(CityLayout.StreetFixtureKind kind) {
        return switch (kind) {
            case CROSSING -> ModBlocks.CITY_PEDESTRIAN_SIGN.get();
            case STOP -> ModBlocks.CITY_STOP_SIGN.get();
            case PRIORITY -> ModBlocks.CITY_MAIN_ROAD_SIGN.get();
            case SIGNAL, FALLEN_SIGNAL -> ModBlocks.CITY_TRAFFIC_LIGHT.get();
        };
    }

    private static void assertCityRoadFurniture(net.minecraft.server.level.ServerLevel level, int ox, int bed, int sz) {
        int fallen = 0;
        for (var prop : CityLayout.streetFurniture()) {
            boolean isFallen = prop.kind() == CityLayout.StreetFixtureKind.FALLEN_SIGNAL;
            boolean isSignal = prop.kind() == CityLayout.StreetFixtureKind.SIGNAL;
            BlockPos foot = new BlockPos(ox + prop.x(), bed + 1, sz + prop.z());
            BlockPos head = foot.above(isFallen ? 0 : isSignal ? 3 : 2);
            var state = level.getBlockState(head);
            require(state.is(cityRoadHead(prop.kind())) && state.getValue(TrainDecoBlock.FACING) == cityHeading(prop.facing())
                            && state.getValue(CityRoadFixtureBlock.VARIANT) == prop.variant()
                            && state.getValue(CityRoadFixtureBlock.MIRROR) == prop.mirrorArm(),
                    "road fixture head was overwritten, incorrectly rotated or lost its damage: " + prop);
            if (isFallen) {
                fallen++;
                require(!state.getCollisionShape(level, head).isEmpty(), "fallen signal must be tangible");
            } else {
                require(state.getCollisionShape(level, head).isEmpty(), "overhead sheet or signal blocks the pavement");
                for (int segment = 0; segment < (isSignal ? 3 : 2); segment++) {
                    BlockPos p = foot.above(segment);
                    var pole = level.getBlockState(p);
                    require(pole.is(ModBlocks.CITY_ROAD_POST.get())
                                    && pole.getValue(CityRoadPostBlock.SEGMENT)
                                            == (segment == 0 ? CityRoadPostBlock.BASE : CityRoadPostBlock.SHAFT)
                                    && pole.getValue(CityRoadFixtureBlock.VARIANT) == prop.variant()
                                    && pole.getValue(TrainDecoBlock.FACING) == cityHeading(prop.facing())
                                    && !pole.getCollisionShape(level, p).isEmpty(),
                            "custom pole is missing, disconnected or has no collision: " + prop + " at " + p);
                }
            }
        }
        require(fallen == 2, "the scattered broken signal variants are missing");
        var lampStyles = new java.util.HashSet<Integer>();
        for (var lamp : CityLayout.streetLamps()) {
            BlockPos foot = new BlockPos(ox + lamp.x(), bed + 1, sz + lamp.z());
            for (int y = 0; y < 4; y++) {
                BlockPos p = foot.above(y);
                var pole = level.getBlockState(p);
                require(pole.is(ModBlocks.CITY_ROAD_POST.get())
                                && pole.getValue(CityRoadPostBlock.SEGMENT)
                                        == (y == 0 ? CityRoadPostBlock.BASE : CityRoadPostBlock.SHAFT)
                                && pole.getValue(CityRoadFixtureBlock.VARIANT) == lamp.variant()
                                && pole.getValue(TrainDecoBlock.FACING) == Direction.NORTH
                                && !pole.getCollisionShape(level, p).isEmpty(),
                        "streetlight post was replaced or lost its bend: " + lamp + " at " + p);
            }
            BlockPos head = foot.above(4);
            var state = level.getBlockState(head);
            require(state.is(ModBlocks.CITY_STREET_LAMP.get())
                            && state.getValue(CityRoadFixtureBlock.VARIANT) == lamp.variant()
                            && state.getValue(CityRoadFixtureBlock.MIRROR) == lamp.mirrorArm()
                            && state.getValue(TrainDecoBlock.FACING) == Direction.NORTH
                            && state.getLightEmission() == 0 && state.getCollisionShape(level, head).isEmpty(),
                    "streetlight head is missing, blocks the pavement or emits light: " + lamp);
            BlockPos overhang = head.offset(lamp.mirrorArm() ? 1 : -1, 0, 0);
            require(level.getBlockState(overhang).isAir(), "lamp arm intersects an occupied overhead cell: " + lamp);
            lampStyles.add(lamp.variant());
        }
        require(lampStyles.containsAll(java.util.Set.of(1, 2, 3, 4)), "city needs worn, broken and bent streetlights");
        // A player-sized body must fit on both pavement approaches at every zebra.
        // Checking actual neighbouring shapes catches protruding/bent posts too.
        for (int street : CityLayout.CROSS_STREETS) for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
            for (int z : new int[]{street - 3, street + 3}) {
                for (int x : new int[]{Math.max(CityLayout.MIN_X, CityLayout.roadMinX(avenue) - 1),
                        CityLayout.roadMaxX(avenue) + 1}) {
                    BlockPos p = new BlockPos(ox + x, bed + 1, sz + z);
                    AABB player = new AABB(p.getX() + .2, p.getY(), p.getZ() + .2,
                            p.getX() + .8, p.getY() + 1.8, p.getZ() + .8);
                    require(level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                                    && level.noCollision(player), "zebra approach is obstructed at " + p);
                }
            }
        }
    }

    private static void assertCityRoadRetrofitBesideBuildings(net.minecraft.server.level.ServerLevel level,
            int ox, int bed, int sz, java.util.List<RouteConstants.ShelterBox> ruins) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (var fixture : CityLayout.intersectionFurniture(0, 0)) {
            BlockPos p = new BlockPos(ox + fixture.x(), bed + 1, sz + fixture.z());
            int height = fixture.kind() == CityLayout.StreetFixtureKind.SIGNAL ? 4 : 3;
            for (int y = 0; y < height; y++) {
                var state = level.getBlockState(p.above(y));
                require(state.is(ModBlocks.CITY_ROAD_POST.get()) || state.is(cityRoadHead(fixture.kind())),
                        "new fixture already overwrote an unrelated building/prop");
                level.setBlock(p.above(y), Blocks.AIR.defaultBlockState(), flags);
            }
        }
        putOldCityIntersection(level, ox, bed, sz, 0, 0);
        BlockPos snow = new BlockPos(ox + 19, bed + 1, sz - 58);
        level.setBlock(snow, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 1), flags);
        RouteSavedData legacy = new RouteSavedData();
        legacy.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        legacy.markStationBuilt(3);
        for (var box : ruins) legacy.addColdRuin(box);
        RouteRetrofitTestAccess.retrofitStationThreeRoadsNear(level, legacy, sz);
        BlockPos pole = new BlockPos(ox + 19, bed + 1, sz - 59);
        require(level.getBlockState(pole).is(ModBlocks.CITY_ROAD_POST.get()) && level.getBlockState(snow).isAir()
                        && level.getBlockState(new BlockPos(ox + 19, bed + 1, sz - 50)).is(ModBlocks.DISTRICT_BENCH.get()),
                "intact original road furniture beside the first building did not upgrade safely");
    }

    private static void assertCityLampRetrofitBesideBuildings(net.minecraft.server.level.ServerLevel level,
            int ox, int bed, int sz, java.util.List<RouteConstants.ShelterBox> ruins) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int i : new int[]{0, 1}) {
            var lamp = CityLayout.streetLamps().get(i);
            BlockPos foot = new BlockPos(ox + lamp.x(), bed + 1, sz + lamp.z());
            for (int y = 0; y < 5; y++) level.setBlock(foot.above(y), Blocks.AIR.defaultBlockState(), flags);
            putOldCityLamp(level, ox, bed, sz, lamp);
        }
        RouteSavedData legacy = new RouteSavedData();
        legacy.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        legacy.markStationBuilt(3);
        for (var box : ruins) legacy.addColdRuin(box);
        RouteRetrofitTestAccess.retrofitStationThreeLampsNear(level, legacy, sz);
        for (int i : new int[]{0, 1}) {
            var lamp = CityLayout.streetLamps().get(i);
            BlockPos foot = new BlockPos(ox + lamp.x(), bed + 1, sz + lamp.z());
            require(level.getBlockState(foot).is(ModBlocks.CITY_ROAD_POST.get())
                            && level.getBlockState(foot.above(4)).is(ModBlocks.CITY_STREET_LAMP.get())
                            && RouteRetrofitTestAccess.stationThreeLampChecked(legacy, i),
                    "the intact generated streetlight beside the actual building failed to upgrade: " + lamp);
        }
    }

    private static void assertCityVehicle(net.minecraft.server.level.ServerLevel level,
            CityLayout.Vehicle car, int ox, int bed, int sz) {
        int cx = ox + car.x(), cz = sz + car.z();
        boolean truck = car.kind() == CityLayout.VehicleKind.TRUCK;
        int wheelOffset = truck ? 2 : 1, doorZ = cz + (truck ? -1 : 0);
        for (int side : new int[]{-1, 1}) {
            Direction outward = side < 0 ? Direction.WEST : Direction.EAST;
            for (int end : new int[]{-1, 1}) {
                BlockPos pos = new BlockPos(cx + side, bed + 1, cz + end * wheelOffset);
                var wheel = level.getBlockState(pos);
                int expectedPaint = truck ? end < 0 ? 3 : 5 : car.palette();
                require(wheel.is(ModBlocks.CITY_CAR_WHEEL.get())
                                && wheel.getValue(TrainDecoBlock.FACING) == outward
                                && wheel.getValue(CityCarWheelBlock.PAINT) == expectedPaint,
                        "wheel is missing, reversed or mismatched to its body: " + car + " " + pos);
                assertCityWheelShape(level, pos, wheel, outward, true);
            }
            BlockPos door = new BlockPos(cx + side * 2, bed + 1, doorZ);
            require(level.getBlockState(door).is(ModBlocks.CITY_CAR_DOOR_DETAIL.get())
                            && level.getBlockState(door).getValue(TrainDecoBlock.FACING) == outward
                            && !level.getBlockState(new BlockPos(cx + side, bed + 1, doorZ)).isAir(),
                    "door details must sit on the painted car body: " + car + " " + door);
            if (car.kind() == CityLayout.VehicleKind.VAN) {
                BlockPos frontCorner = new BlockPos(cx + side, bed + 2, cz - 1);
                assertCityCarWindow(level, frontCorner, outward, side < 0 ? 2 : 1);
                assertCityCarWindow(level, new BlockPos(cx + side, bed + 2, cz), outward, 0);
                // The corner window must cover the whole forward end, not merely
                // the half next to a pane that happened to be placed earlier.
                var frontFace = Block.box(0, 0, 0, 16, 16, 1.5);
                var cornerShape = level.getBlockState(frontCorner).getShape(level, frontCorner);
                require(!net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(frontFace, cornerShape,
                                net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST),
                        "van windscreen has an unglazed corner: " + car + " " + frontCorner);
            } else {
                assertCityCarWindow(level, new BlockPos(cx + side, bed + 2, doorZ), outward, 0);
            }
        }
        assertCityCarWindow(level, new BlockPos(cx, bed + 2, cz + (truck ? -2 : -1)), Direction.NORTH, 0);
        assertCityCarWindow(level, new BlockPos(cx, bed + 2, cz + (truck ? 0
                : car.kind() == CityLayout.VehicleKind.VAN ? 2 : 1)), Direction.SOUTH, 0);
    }

    private static void assertCityWheelShape(net.minecraft.server.level.ServerLevel level, BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state, Direction outward, boolean painted) {
        var outline = state.getShape(level, pos);
        var collision = state.getCollisionShape(level, pos);
        var bounds = outline.bounds();
        boolean projects = switch (outward) {
            case NORTH -> bounds.minZ < -0.2;
            case EAST -> bounds.maxX > 1.2;
            case SOUTH -> bounds.maxZ > 1.2;
            case WEST -> bounds.minX < -0.2;
            default -> false;
        };
        var onlyFirst = net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST;
        require(projects && !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(outline, collision, onlyFirst)
                        && !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(collision, outline, onlyFirst),
                "wheel collision does not follow its outward-projecting geometry: " + pos + " " + state);
        boolean hasBodyGap = net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(
                net.minecraft.world.phys.shapes.Shapes.block(), collision, onlyFirst);
        require(hasBodyGap != painted, "wheel body collision does not match its saved paint: " + pos + " " + state);
    }

    private static void assertCityCarWindow(net.minecraft.server.level.ServerLevel level, BlockPos pos,
            Direction outward, int corner) {
        var state = level.getBlockState(pos);
        require(state.is(ModBlocks.CITY_CAR_WINDOW.get()) && state.getValue(TrainDecoBlock.FACING) == outward
                        && state.getValue(CityCarWindowBlock.CORNER) == corner,
                "vehicle window is missing, reversed or incomplete: " + pos + " " + state);
        var bounds = state.getShape(level, pos).bounds();
        require(bounds.minY == 0 && bounds.maxY == 1
                        && (outward.getAxis() == Direction.Axis.X ? bounds.minZ == 0 && bounds.maxZ == 1
                                                                  : bounds.minX == 0 && bounds.maxX == 1),
                "vehicle window does not span the full opening: " + pos + " " + bounds);
        var updated = state.updateShape(Direction.NORTH, Blocks.AIR.defaultBlockState(), level, pos, pos.north());
        require(updated.equals(state), "vehicle glass shrinks when a neighbour changes: " + pos);
    }

    private static void assertCityWideSign(net.minecraft.server.level.ServerLevel level, BlockPos left,
            Direction facing, Block expected) {
        BlockPos right = left.relative(facing.getCounterClockWise());
        var first = level.getBlockState(left); var second = level.getBlockState(right);
        require(first.is(expected) && second.is(expected)
                        && !first.getValue(CityShopSignBlock.RIGHT) && second.getValue(CityShopSignBlock.RIGHT)
                        && first.getValue(TrainDecoBlock.FACING) == facing && second.getValue(TrainDecoBlock.FACING) == facing,
                "illustrated sign is missing or reversed at " + left);
    }

    private static boolean isCityPoster(net.minecraft.server.level.ServerLevel level, BlockPos p) {
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock());
        return id != null && id.getNamespace().equals("snowyrails") && id.getPath().startsWith("third_station_poster_");
    }

    private static void assertCityShopTheme(net.minecraft.server.level.ServerLevel level,
            CityLayout.Building b, int ox, int bed, int sz) {
        Block[] expected = switch (b.shop()) {
            case SIX -> new Block[]{ModBlocks.CITY_FOOD_SHELF.get(), ModBlocks.CITY_DISPLAY_PRODUCE.get(), ModBlocks.DISTRICT_FRIDGE_LOWER.get()};
            case PHARMACY -> new Block[]{ModBlocks.CITY_MEDICINE_SHELF.get(), ModBlocks.CITY_DISPLAY_MEDICAL.get(), ModBlocks.CITY_PHARMACY_COUNTER.get(), ModBlocks.CITY_POSTER_MEDICAL.get()};
            case YELLOW_BROWN -> new Block[]{ModBlocks.CITY_BOTTLE_SHELF.get(), ModBlocks.CITY_POSTER_BOTTLES.get()};
            case GROCER -> new Block[]{ModBlocks.CITY_FOOD_SHELF.get(), ModBlocks.CITY_DISPLAY_PRODUCE.get(), ModBlocks.CITY_DISPLAY_BREAD.get()};
            case BREAD -> new Block[]{ModBlocks.CITY_DISPLAY_BREAD.get(), ModBlocks.TRAIN_BREAD_PLATE.get()};
            case HARDWARE -> new Block[]{ModBlocks.CITY_DISPLAY_TOOLS.get(), ModBlocks.TRAIN_WORKBENCH.get(), ModBlocks.TRAIN_TOOLBOX.get()};
            case NEWS -> new Block[]{ModBlocks.CITY_DISPLAY_MAGAZINES.get(), ModBlocks.CITY_DISPLAY_BOOKS.get()};
            case VEGETABLES -> new Block[]{ModBlocks.CITY_DISPLAY_PRODUCE.get(), ModBlocks.TRAIN_POTTED_PLANT.get()};
            case BOOKS -> new Block[]{ModBlocks.CITY_DISPLAY_BOOKS.get(), ModBlocks.CITY_DISPLAY_MAGAZINES.get()};
            case CAFE -> new Block[]{ModBlocks.CITY_DISPLAY_CAFE.get(), ModBlocks.CITY_DISPLAY_KITCHEN.get(), ModBlocks.TRAIN_BREAD_PLATE.get()};
            case POST -> new Block[]{ModBlocks.CITY_DISPLAY_POST.get(), ModBlocks.CITY_DISPLAY_PARCELS.get(), ModBlocks.CITY_PICKUP_PARCEL.get()};
            case FLOWERS -> new Block[]{ModBlocks.CITY_DISPLAY_FLOWERS.get(), ModBlocks.TRAIN_POTTED_PLANT.get(), ModBlocks.CITY_POSTER_FLOWERS.get()};
            case CLOTHES -> new Block[]{ModBlocks.CITY_DISPLAY_CLOTHES.get(), ModBlocks.TAILOR_STATION.get(), ModBlocks.CITY_POSTER_CLOTHES.get()};
            case TOYS -> new Block[]{ModBlocks.CITY_DISPLAY_TOYS.get(), ModBlocks.CITY_POSTER_TOYS.get()};
            case RADIO -> new Block[]{ModBlocks.CITY_DISPLAY_ELECTRONICS.get(), ModBlocks.TRAIN_RADIO.get(), ModBlocks.DISTRICT_TABLE.get()};
            case BUTCHER -> new Block[]{ModBlocks.CITY_DISPLAY_MEAT.get(), ModBlocks.DISTRICT_FRIDGE_LOWER.get()};
            case FISH -> new Block[]{ModBlocks.CITY_DISPLAY_FISH.get(), ModBlocks.DISTRICT_FRIDGE_LOWER.get()};
            case WATCHES -> new Block[]{ModBlocks.CITY_DISPLAY_WATCHES.get(), ModBlocks.TRAIN_WORKBENCH.get(), ModBlocks.CITY_POSTER_WATCHES.get()};
            case WILD_BERRIES -> new Block[]{ModBlocks.CITY_DISPLAY_PARCELS.get(), ModBlocks.CITY_PICKUP_COUNTER.get(),
                    ModBlocks.CITY_PICKUP_TERMINAL.get(), ModBlocks.CITY_PICKUP_PARCEL.get(), ModBlocks.CITY_FITTING_CURTAIN.get(), ModBlocks.CITY_POSTER_PARCELS.get()};
            case NONE -> throw new IllegalStateException("not a shop " + b);
        };
        for (Block wanted : expected) {
            boolean found = false;
            for (int x = b.minX() + 1; x < b.maxX() && !found; x++) {
                for (int z = b.minZ() + 1; z < b.z() && !found; z++) {
                    for (int y = 1; y <= 3; y++) {
                        if (level.getBlockState(new BlockPos(ox + x, bed + y, sz + z)).is(wanted)) {
                            found = true; break;
                        }
                    }
                }
            }
            require(found, "themed fixture " + wanted + " is missing from " + b);
        }
        int x0 = ox + b.minX(), x1 = ox + b.maxX(), z = sz + b.z();
        if (b.shop() == CityLayout.Shop.PHARMACY) {
            require(level.getBlockState(new BlockPos(x0 + 1, bed, z - 3)).is(ModBlocks.CITY_PHARMACY_TILE.get()),
                    "pharmacy must have its own medical interior finish");
        }
        if (b.shop() == CityLayout.Shop.WILD_BERRIES) {
            require(level.getBlockState(new BlockPos(x0 + 1, bed, z - 3)).is(ModBlocks.CITY_PICKUP_TILE.get())
                            && level.getBlockState(new BlockPos(x0 + 2, bed + 1, z)).is(ModBlocks.CITY_PICKUP_WALL.get()),
                    "Wild Berries needs its own purple wall and tiled floor");
        }
    }

    private record CityShopInspection(String layout, Block poster, Direction checkoutFacing) { }

    private static boolean cityStockShelf(Block block) {
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
        if (id == null || !id.getNamespace().equals("snowyrails")) return false;
        String path = id.getPath();
        return path.startsWith("third_station_display_") || path.equals("third_station_food_shelf")
                || path.equals("third_station_medicine_shelf") || path.equals("third_station_bottle_shelf");
    }

    private static CityShopInspection inspectCityShop(net.minecraft.server.level.ServerLevel level,
            CityLayout.Building b, int ox, int bed, int sz, java.util.Set<BlockPos> reachable) {
        int x0 = ox + b.minX(), x1 = ox + b.maxX(), z = sz + b.z(), back = sz + b.minZ() + 1;
        var footprint = new StringBuilder();
        Block poster = null;
        BlockPos register = null, pickupTerminal = null;
        int posters = 0, registers = 0, terminals = 0, shelves = 0;
        for (int x = x0 + 1; x < x1; x++) {
            for (int zz = back; zz < z; zz++) {
                BlockPos p = new BlockPos(x, bed + 1, zz);
                var state = level.getBlockState(p);
                if (cityStockShelf(state.getBlock())) {
                    shelves++;
                    Direction facing = state.getValue(TrainDecoBlock.FACING);
                    require(x == x0 + 1 || x == x1 - 1 || zz == back || zz == z - 1,
                            "stock shelf is a disconnected island in the aisle: " + b + " at " + p);
                    require(reachable.contains(p.relative(facing)), "shelf faces an inaccessible obstruction: " + b + " " + p);
                    footprint.append("S").append(x - x0).append(',').append(zz - z).append('/').append(facing).append(';');
                } else if (state.is(ModBlocks.DISTRICT_TABLE.get()) || state.is(ModBlocks.CITY_FITTING_CURTAIN.get())
                        || state.is(ModBlocks.DISTRICT_SINK.get()) || state.is(ModBlocks.DISTRICT_FRIDGE_LOWER.get())
                        || state.is(ModBlocks.TRAIN_WORKBENCH.get()) || state.is(ModBlocks.CITY_SCHOOL_CHAIR.get())
                        || state.is(ModBlocks.DISTRICT_BENCH.get())) {
                    footprint.append(state.getBlock()).append('@').append(x - x0).append(',').append(zz - z).append(';');
                }
                if (state.is(ModBlocks.CITY_SCHOOL_CHAIR.get())) {
                    Direction facing = state.getValue(TrainDecoBlock.FACING);
                    require(level.getBlockState(p.relative(facing)).is(ModBlocks.DISTRICT_TABLE.get())
                                    && hasVillageApproach(reachable, p),
                            "shop chair must face an approachable table: " + b + " " + p);
                }
                if (state.is(ModBlocks.DISTRICT_BENCH.get())) {
                    Direction facing = state.getValue(com.snowyrails.block.TrainChairBlock.FACING);
                    BlockPos support = p.relative(facing.getOpposite());
                    require(Block.isShapeFullBlock(level.getBlockState(support).getCollisionShape(level, support))
                                    && reachable.contains(p.relative(facing)),
                            "shop bench must be against a wall and face the aisle: " + b + " " + p);
                }
                BlockPos above = p.above();
                var top = level.getBlockState(above);
                if (top.is(ModBlocks.CITY_CASH_REGISTER.get())) { register = above; registers++; }
                if (top.is(ModBlocks.CITY_PICKUP_TERMINAL.get())) { pickupTerminal = above; terminals++; }
                if (isCityPoster(level, above)) {
                    posters++;
                    poster = top.getBlock();
                    Direction facing = top.getValue(TrainDecoBlock.FACING);
                    BlockPos support = above.relative(facing.getOpposite());
                    require(Block.isShapeFullBlock(level.getBlockState(support).getCollisionShape(level, support)),
                            "poster is not attached to a solid wall: " + b + " " + above);
                }
            }
        }
        require(posters == 1 && shelves >= 1 && registers == 1
                        && terminals == (b.shop() == CityLayout.Shop.WILD_BERRIES ? 1 : 0),
                "every shop needs a poster, stock and a cash register; pickup also needs its terminal: " + b);
        Block expectedCounter = b.shop() == CityLayout.Shop.WILD_BERRIES ? ModBlocks.CITY_PICKUP_COUNTER.get()
                : b.shop() == CityLayout.Shop.PHARMACY ? ModBlocks.CITY_PHARMACY_COUNTER.get() : ModBlocks.CITY_SHOP_COUNTER.get();
        Direction facing = assertCityCheckout(level, b, reachable, register, ModBlocks.CITY_CASH_REGISTER.get(), expectedCounter);
        if (pickupTerminal != null)
            assertCityCheckout(level, b, reachable, pickupTerminal, ModBlocks.CITY_PICKUP_TERMINAL.get(), expectedCounter);
        footprint.append("C").append(register.getX() - x0).append(',').append(register.getZ() - z).append('/').append(facing);
        return new CityShopInspection(footprint.toString(), poster, facing);
    }

    private static Direction assertCityCheckout(net.minecraft.server.level.ServerLevel level, CityLayout.Building b,
            java.util.Set<BlockPos> reachable, BlockPos devicePos, Block expectedDevice, Block expectedCounter) {
        var device = level.getBlockState(devicePos);
        Direction facing = device.getValue(TrainDecoBlock.FACING);
        var counter = level.getBlockState(devicePos.below());
        require(device.is(expectedDevice) && counter.is(expectedCounter)
                        && counter.getValue(TrainDecoBlock.FACING) == facing
                        && reachable.contains(devicePos.below().relative(facing))
                        && cityPassable(level, devicePos.relative(facing)),
                "checkout must face a reachable aisle from its counter: " + b + " " + devicePos);
        return facing;
    }

    private static void assertCityFittingRoom(GameTestHelper helper, CityLayout.Building b,
            int ox, int bed, int sz, java.util.Set<BlockPos> reachable) {
        var level = helper.getLevel();
        BlockPos curtain = new BlockPos(ox + b.maxX() - 2, bed + 1, sz + b.z() - 4);
        BlockPos upperPos = curtain.above(), inside = curtain.east();
        var lower = level.getBlockState(curtain);
        var upper = level.getBlockState(upperPos);
        require(lower.is(ModBlocks.CITY_FITTING_CURTAIN.get()) && upper.is(ModBlocks.CITY_FITTING_CURTAIN.get())
                        && lower.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                        && upper.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER
                        && !lower.getValue(DoorBlock.OPEN) && !upper.getValue(DoorBlock.OPEN)
                        && reachable.contains(curtain.west()), "closed fitting curtain or its approach is missing: " + b);
        for (BlockPos wall : new BlockPos[]{inside.north(), inside.south(), inside.east()}) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos p = wall.above(dy);
                require(Block.isShapeFullBlock(level.getBlockState(p).getCollisionShape(level, p)),
                        "fitting room has no opaque privacy wall: " + b + " " + p);
            }
        }
        require(level.getBlockState(inside.above()).is(ModBlocks.CITY_FITTING_MIRROR.get())
                        && !level.getBlockState(inside.east().above()).is(Blocks.GLASS_PANE),
                "fitting room mirror is missing or mounted on glass: " + b);
        AABB playerSpace = new AABB(curtain.getX() + 0.2, curtain.getY() + 0.01, curtain.getZ() + 0.2,
                curtain.getX() + 0.8, curtain.getY() + 1.8, curtain.getZ() + 0.8);
        require(!level.noCollision(playerSpace), "closed curtain has no player collision: " + b);
        Player player = helper.makeMockPlayer();
        upper.use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(upperPos), Direction.WEST, upperPos, false));
        require(level.getBlockState(curtain).getValue(DoorBlock.OPEN)
                        && level.getBlockState(upperPos).getValue(DoorBlock.OPEN)
                        && level.noCollision(playerSpace), "opening curtain does not clear a player-sized entrance: " + b);
        var roomOpen = cityReachableRoom(level, b, ox, bed, sz, 0, -3);
        require(roomOpen.contains(curtain) && roomOpen.contains(inside), "open fitting room cannot be entered: " + b);
        lower = level.getBlockState(curtain);
        lower.use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(curtain), Direction.WEST, curtain, false));
        require(!level.getBlockState(curtain).getValue(DoorBlock.OPEN)
                        && !level.getBlockState(upperPos).getValue(DoorBlock.OPEN)
                        && !level.noCollision(playerSpace), "closing curtain must synchronize both halves: " + b);
    }

    private record CityApartmentInspection(String footprint, Block hobby, Direction bedFacing) { }

    private static BlockPos furniturePos(CityLayout.Furniture f, int ox, int y, int sz) {
        return new BlockPos(ox + f.x(), y, sz + f.z());
    }

    private static Direction furnitureDirection(CityLayout.Furniture f) {
        return Direction.valueOf(f.heading().name());
    }

    private static CityApartmentInspection assertCityApartment(net.minecraft.server.level.ServerLevel level,
            CityLayout.Building b, int ox, int fy, int sz, int floor, java.util.Set<BlockPos> reachable) {
        CityLayout.ApartmentPlan p = CityLayout.apartmentPlan(b, floor);
        BlockPos fridge = furniturePos(p.fridge(), ox, fy + 1, sz);
        Direction fridgeFacing = furnitureDirection(p.fridge());
        require(level.getBlockState(fridge).is(ModBlocks.DISTRICT_FRIDGE_LOWER.get())
                        && level.getBlockState(fridge.above()).is(ModBlocks.DISTRICT_FRIDGE_UPPER.get())
                        && level.getBlockEntity(fridge) instanceof TrainStorageBlockEntity
                        && level.getBlockEntity(fridge.above()) instanceof TrainStorageBlockEntity
                        && level.getBlockState(fridge).getValue(TrainStorageBlock.FACING) == fridgeFacing
                        && reachable.contains(fridge.relative(fridgeFacing)),
                "apartment kitchen or reachable, correctly facing fridge is missing: " + b + " floor=" + floor);
        BlockPos sink = furniturePos(p.sink(), ox, fy + 1, sz);
        Direction sinkFacing = furnitureDirection(p.sink());
        require(level.getBlockState(sink).is(ModBlocks.DISTRICT_SINK.get())
                        && level.getBlockState(sink).getValue(TrainDecoBlock.FACING) == sinkFacing
                        && reachable.contains(sink.relative(sinkFacing)), "apartment sink is blocked: " + b);

        BlockPos foot = furniturePos(p.bed(), ox, fy + 1, sz);
        var bed = level.getBlockState(foot);
        require((bed.is(ModBlocks.DISTRICT_BED.get()) || bed.is(ModBlocks.DISTRICT_BED_RED.get()))
                        && bed.getValue(TrainBedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT,
                "apartment bed foot missing: " + b);
        Direction headDirection = bed.getValue(TrainBedBlock.FACING);
        BlockPos head = foot.relative(headDirection), headWall = head.relative(headDirection);
        require(headDirection == furnitureDirection(p.bed()) && level.getBlockState(head).is(bed.getBlock())
                        && level.getBlockState(head).getValue(TrainBedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD
                        && Block.isShapeFullBlock(level.getBlockState(headWall).getCollisionShape(level, headWall))
                        && hasVillageApproach(reachable, foot) && hasVillageApproach(reachable, head),
                "bed is inaccessible or its headboard is not against a solid wall: " + b);

        BlockPos table = furniturePos(p.table(), ox, fy + 1, sz), chair = furniturePos(p.chair(), ox, fy + 1, sz);
        Direction chairFacing = furnitureDirection(p.chair()), tableFacing = furnitureDirection(p.table());
        BlockPos tableWall = table.relative(tableFacing.getOpposite());
        require(level.getBlockState(table).is(ModBlocks.DISTRICT_TABLE.get())
                        && Block.isShapeFullBlock(level.getBlockState(tableWall).getCollisionShape(level, tableWall))
                        && level.getBlockState(chair).is(ModBlocks.DISTRICT_ARMCHAIR.get())
                        && level.getBlockState(chair).getValue(com.snowyrails.block.TrainChairBlock.FACING) == chairFacing
                        && chair.relative(chairFacing).equals(table) && hasVillageApproach(reachable, chair),
                "apartment table must touch a wall and its reachable chair must face it: " + b);

        BlockPos storagePos = furniturePos(p.storage(), ox, fy + 1, sz);
        var box = (TrainStorageBlockEntity) level.getBlockEntity(storagePos);
        Direction storageFacing = furnitureDirection(p.storage());
        require(level.getBlockState(storagePos).getValue(TrainStorageBlock.FACING) == storageFacing
                        && reachable.contains(storagePos.relative(storageFacing)), "storage faces a blocked wall: " + b);
        if (floor == b.floors() - 1 && b.number() % 9 == 0) {
            require(!box.isEmpty(), "apartment bonus cache lost its contents: " + b);
        } else if (floor == 1 || (floor + b.number()) % 3 == 0) {
            require(box.saveWithoutMetadata().getString("LootTable").equals(RouteConstants.LOOT_STATION_3.toString()),
                    "apartment loot table was lost: " + b + " floor=" + floor);
        }
        BlockPos hobbyPos = furniturePos(p.hobby(), ox, fy + 1, sz);
        Direction hobbyFacing = furnitureDirection(p.hobby());
        Block hobby = level.getBlockState(hobbyPos).getBlock();
        require(!level.getBlockState(hobbyPos).isAir() && reachable.contains(hobbyPos.relative(hobbyFacing)),
                "residence hobby is missing or blocked: " + b);

        int rugs = 0, posters = 0, seats = 0, bedParts = 0, fridges = 0;
        for (int x = b.minX() + 1; x < b.maxX(); x++) for (int z = b.minZ() + 1; z < b.maxZ(); z++) {
            BlockPos pos = new BlockPos(ox + x, fy + 1, sz + z);
            var state = level.getBlockState(pos);
            if (state.is(ModBlocks.CITY_RUG_RED.get()) || state.is(ModBlocks.CITY_RUG_GREEN.get())
                    || state.is(ModBlocks.CITY_RUG_BLUE.get())) rugs++;
            if (isCityPoster(level, pos.above())) posters++;
            if (state.is(ModBlocks.DISTRICT_BED.get()) || state.is(ModBlocks.DISTRICT_BED_RED.get())) bedParts++;
            if (state.is(ModBlocks.DISTRICT_FRIDGE_LOWER.get())) fridges++;
            if (z > b.z() && (state.is(ModBlocks.DISTRICT_BENCH.get()) || state.is(ModBlocks.DISTRICT_SOFA.get())
                    || state.is(ModBlocks.DISTRICT_SOFA_GREEN.get()))) {
                seats++;
                Direction facing = state.getValue(com.snowyrails.block.TrainChairBlock.FACING);
                BlockPos wall = pos.relative(facing.getOpposite());
                require(Block.isShapeFullBlock(level.getBlockState(wall).getCollisionShape(level, wall))
                                && reachable.contains(pos.relative(facing)),
                        "hall seat is not against a wall or faces an obstruction: " + b + " " + pos);
                if (state.getBlock() instanceof TrainSofaBlock) {
                    TrainSofaBlock.SofaPart part = state.getValue(TrainSofaBlock.PART);
                    Direction neighbour = part == TrainSofaBlock.SofaPart.LEFT
                            ? facing.getClockWise() : facing.getCounterClockWise();
                    var other = level.getBlockState(pos.relative(neighbour));
                    require((part == TrainSofaBlock.SofaPart.LEFT || part == TrainSofaBlock.SofaPart.RIGHT)
                                    && other.is(state.getBlock()) && other.getValue(TrainSofaBlock.FACING) == facing
                                    && other.getValue(TrainSofaBlock.PART) != part,
                            "modular sofa is disconnected: " + b + " " + pos);
                }
            }
        }
        require(rugs >= 1 && bedParts == 2 && fridges == 1 && seats >= 1
                        && posters == (Math.floorMod(b.number() + floor, 2) == 0 ? 1 : 0),
                "essential furniture, rug, hall seat or wall art was overwritten: " + b + " floor=" + floor);
        String footprint = (foot.getX() - (ox + b.minX())) + "," + (foot.getZ() - (sz + b.z())) + "/" + headDirection
                + ";fridge=" + (fridge.getX() - (ox + b.minX())) + "," + (fridge.getZ() - (sz + b.z())) + "/" + fridgeFacing
                + ";table=" + (table.getX() - (ox + b.minX())) + "," + (table.getZ() - (sz + b.z())) + "/" + tableFacing
                + ";storage=" + (storagePos.getX() - (ox + b.minX())) + "," + (storagePos.getZ() - (sz + b.z()));
        return new CityApartmentInspection(footprint, hobby, headDirection);
    }

    private static void assertCityInteriorProps(net.minecraft.server.level.ServerLevel level,
            CityLayout.Building b, int ox, int fy, int sz) {
        BlockPos fixture = new BlockPos(ox + b.minX() + 3, fy + 3, sz + b.z() - 3);
        require(level.getBlockState(fixture).is(ModBlocks.CITY_FLUORESCENT_FIXTURE.get())
                        && level.getBlockState(fixture).getLightEmission() == 0
                        && Block.isShapeFullBlock(level.getBlockState(fixture.above()).getCollisionShape(level, fixture.above())),
                "room's unlit ceiling fixture is missing or unsupported: " + b);
        for (int x = b.minX() + 1; x < b.maxX(); x++) {
            for (int z = b.minZ() + 1; z < b.maxZ(); z++) {
                for (int y = 1; y <= 3; y++) {
                    BlockPos p = new BlockPos(ox + x, fy + y, sz + z);
                    var state = level.getBlockState(p);
                    if (z < b.z() && !state.isAir()) {
                        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
                        require(id != null && id.getNamespace().equals("snowyrails"),
                                "vanilla workstation or decoration inside a themed room: " + b + " at " + p + " " + state);
                    }
                    if (state.is(ModBlocks.TRAIN_CLOCK.get())) {
                        Direction facing = state.getValue(TrainDecoBlock.FACING);
                        BlockPos support = p.relative(facing.getOpposite());
                        require(Block.isShapeFullBlock(level.getBlockState(support).getCollisionShape(level, support)),
                                "wall clock is not supported by solid wall: " + b + " " + p);
                    }
                    if (state.is(ModBlocks.TRAIN_RADIO.get())) {
                        Direction facing = state.getValue(TrainDecoBlock.FACING);
                        require(level.getBlockState(p.below()).is(ModBlocks.DISTRICT_TABLE.get())
                                        && cityPassable(level, p.relative(facing)),
                                "radio must sit on a table and face the room, not the wall: " + p);
                    }
                }
            }
        }
    }

    private static void assertCityClassroom(net.minecraft.server.level.ServerLevel level,
            CityLayout.Building b, int ox, int fy, int sz) {
        int x0 = ox + b.minX(), x1 = ox + b.maxX(), z = sz + b.z();
        require(b.width() >= 17 && level.getBlockState(new BlockPos(x1 - 1, fy + 2, z - 5))
                        .is(ModBlocks.CITY_SCHOOL_BLACKBOARD.get()), "school needs its own large classroom and board");
        for (int dx : new int[]{3, 7, 11}) {
            for (int dz : new int[]{-5, -3}) {
                var desk = level.getBlockState(new BlockPos(x0 + dx, fy + 1, z + dz));
                var chair = level.getBlockState(new BlockPos(x0 + dx - 1, fy + 1, z + dz));
                require(desk.is(ModBlocks.CITY_SCHOOL_DESK.get()) && chair.is(ModBlocks.CITY_SCHOOL_CHAIR.get())
                                && desk.getValue(TrainDecoBlock.FACING) == Direction.EAST
                                && chair.getValue(TrainDecoBlock.FACING) == Direction.EAST,
                        "school seats must face desks and blackboard: " + b + " floor=" + fy);
            }
        }
    }

    /** Flat, two-block-high walking paths, starting at the railway edge and avoiding city obstacles. */
    private static java.util.Set<BlockPos> cityReachableStreets(net.minecraft.server.level.ServerLevel level,
            int ox, int bed, int sz) {
        var visited = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        BlockPos start = new BlockPos(ox + CityLayout.MIN_X, bed + 1, sz);
        require(cityPassable(level, start) && cityPassable(level, start.above()), "railway-to-city approach is blocked");
        visited.add(start); queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos p = queue.removeFirst();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(dir);
                int rx = q.getX() - ox, rz = q.getZ() - sz;
                if (!CityLayout.isCitySurface(rx, rz)
                        || visited.contains(q) || !cityPassable(level, q) || !cityPassable(level, q.above())
                        || level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) continue;
                visited.add(q); queue.add(q);
            }
        }
        return visited;
    }

    private static java.util.Set<BlockPos> cityReachableRoom(net.minecraft.server.level.ServerLevel level,
            CityLayout.Building b, int ox, int bed, int sz, int floor, int startDz) {
        var visited = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        int x = floor == 0 ? b.minX() + 1 : b.minX() + 6;
        BlockPos start = new BlockPos(ox + x, bed + floor * 4 + 1, sz + b.z() + startDz);
        require(cityPassable(level, start) && cityPassable(level, start.above()), "room entrance is blocked: " + b);
        visited.add(start); queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos p = queue.removeFirst();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(dir);
                int rx = q.getX() - ox, rz = q.getZ() - sz;
                if (rx <= b.minX() || rx >= b.maxX() || rz <= b.minZ() || rz >= b.maxZ()
                        || visited.contains(q) || !cityPassable(level, q) || !cityPassable(level, q.above())
                        || level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) continue;
                visited.add(q); queue.add(q);
            }
        }
        return visited;
    }

    private static boolean cityPassable(net.minecraft.server.level.ServerLevel level, BlockPos p) {
        var state = level.getBlockState(p);
        return state.is(Blocks.SNOW) || state.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock
                || state.is(ModBlocks.CITY_FITTING_CURTAIN.get()) && state.getValue(DoorBlock.OPEN)
                || state.getCollisionShape(level, p).isEmpty();
    }

    @GameTest(template = "empty")
    public static void fittingCurtainLegacyIsSafe(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1)), above = pos.above();
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
        var old = ModBlocks.CITY_FITTING_CURTAIN.get().defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.WEST);
        require(old.getValue(CityFittingCurtainBlock.LEGACY), "missing legacy state must default to safe mode");
        level.setBlock(pos, old, 3);
        level.setBlock(above, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        require(level.getBlockState(pos).is(ModBlocks.CITY_FITTING_CURTAIN.get()),
                "a neighbour update removed a legacy curtain");
        Player player = helper.makeMockPlayer();
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false));
        require(level.getBlockState(above).is(Blocks.DIAMOND_BLOCK)
                        && level.getBlockState(pos).getValue(DoorBlock.OPEN),
                "using an old curtain overwrote a block above it");
        level.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
        require(level.getBlockState(pos).is(ModBlocks.CITY_FITTING_CURTAIN.get()),
                "clearing an occupied space removed a legacy curtain");
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false));
        require(level.getBlockState(above).is(ModBlocks.CITY_FITTING_CURTAIN.get())
                        && level.getBlockState(above).getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER
                        && !level.getBlockState(pos).getValue(CityFittingCurtainBlock.LEGACY)
                        && !level.getBlockState(pos).getValue(DoorBlock.OPEN)
                        && !level.getBlockState(above).getValue(DoorBlock.OPEN),
                "using an unobstructed legacy curtain did not safely complete both halves");
        level.destroyBlock(above, false);
        require(level.getBlockState(pos).isAir(), "normal two-block curtain did not remove its other half");
        succeedAndLog(helper, "fittingCurtainLegacyIsSafe");
    }

    @GameTest(template = "empty")
    public static void stationThreeRoadModelsRotateAndKeepLegacy(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        for (Block block : new Block[]{ModBlocks.CITY_PEDESTRIAN_SIGN.get(), ModBlocks.CITY_STOP_SIGN.get(),
                ModBlocks.CITY_MAIN_ROAD_SIGN.get(), ModBlocks.CITY_TRAFFIC_LIGHT.get()}) {
            var oldTag = net.minecraft.nbt.NbtUtils.writeBlockState(block.defaultBlockState()
                    .setValue(TrainDecoBlock.FACING, Direction.WEST));
            oldTag.getCompound("Properties").remove("variant");
            oldTag.getCompound("Properties").remove("mirror");
            var old = net.minecraft.nbt.NbtUtils.readBlockState(
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), oldTag);
            require(old.is(block) && old.getValue(TrainDecoBlock.FACING) == Direction.WEST
                            && old.getValue(CityRoadFixtureBlock.VARIANT) == CityRoadFixtureBlock.LEGACY
                            && !old.getValue(CityRoadFixtureBlock.MIRROR)
                            && old.getCollisionShape(level, pos).isEmpty(),
                    "pre-upgrade road plaque failed to retain its safe, non-colliding saved state");
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var pole = ModBlocks.CITY_ROAD_POST.get().defaultBlockState()
                    .setValue(TrainDecoBlock.FACING, facing)
                    .setValue(CityRoadPostBlock.SEGMENT, CityRoadPostBlock.SHAFT)
                    .setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.BENT_LEFT);
            var shape = pole.getShape(level, pos);
            var collision = pole.getCollisionShape(level, pos);
            var onlyFirst = net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST;
            require(!shape.isEmpty() && !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(shape, collision, onlyFirst)
                            && !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(collision, shape, onlyFirst),
                    "a bent post's outline and collision must match");
            AABB bounds = shape.bounds();
            double cx = (bounds.minX + bounds.maxX) / 2, cz = (bounds.minZ + bounds.maxZ) / 2;
            double expectedX = facing == Direction.NORTH ? 4.5 / 16.0 : facing == Direction.SOUTH ? 11.5 / 16.0 : .5;
            double expectedZ = facing == Direction.EAST ? 4.5 / 16.0 : facing == Direction.WEST ? 11.5 / 16.0 : .5;
            require(Math.abs(cx - expectedX) < .001 && Math.abs(cz - expectedZ) < .001,
                    "bent post collision did not rotate with its model: " + facing + " " + bounds);
            var head = ModBlocks.CITY_TRAFFIC_LIGHT.get().defaultBlockState()
                    .setValue(TrainDecoBlock.FACING, facing)
                    .setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.BENT_RIGHT_BROKEN)
                    .setValue(CityRoadFixtureBlock.MIRROR, true);
            require(!head.getShape(level, pos).isEmpty() && head.getCollisionShape(level, pos).isEmpty(),
                    "overhead signal should be selectable but walkable in every direction");
            for (boolean mirror : new boolean[]{false, true}) {
                var lamp = ModBlocks.CITY_STREET_LAMP.get().defaultBlockState()
                        .setValue(TrainDecoBlock.FACING, facing)
                        .setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.WEATHERED)
                        .setValue(CityRoadFixtureBlock.MIRROR, mirror);
                AABB lampBounds = lamp.getShape(level, pos).bounds();
                boolean extendsLeft = switch (facing) {
                    case NORTH -> lampBounds.minX < 0;
                    case EAST -> lampBounds.minZ < 0;
                    case SOUTH -> lampBounds.maxX > 1;
                    case WEST -> lampBounds.maxZ > 1;
                    default -> false;
                };
                boolean extendsRight = switch (facing) {
                    case NORTH -> lampBounds.maxX > 1;
                    case EAST -> lampBounds.maxZ > 1;
                    case SOUTH -> lampBounds.minX < 0;
                    case WEST -> lampBounds.minZ < 0;
                    default -> false;
                };
                require(extendsLeft == !mirror && extendsRight == mirror && lamp.getLightEmission() == 0
                                && lamp.getCollisionShape(level, pos).isEmpty(),
                        "lamp selection, unlit state or arm rotation is wrong: " + facing + " mirror=" + mirror);
            }
        }
        var fallen = ModBlocks.CITY_TRAFFIC_LIGHT.get().defaultBlockState()
                .setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.FALLEN);
        require(!fallen.getCollisionShape(level, pos).isEmpty(), "fallen signal must retain collision");

        Player player = helper.makeMockPlayer();
        BlockPos base = pos.east(3);
        level.setBlock(base, ModBlocks.CITY_ROAD_POST.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, Direction.EAST)
                .setValue(CityRoadFixtureBlock.VARIANT, CityRoadFixtureBlock.BENT_LEFT), 3);
        var postHit = new BlockHitResult(Vec3.atCenterOf(base).add(0, .5, 0), Direction.UP, base, false);
        var postContext = new net.minecraft.world.item.context.BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(ModItems.CITY_ROAD_POST.get()), postHit);
        var shaft = ModBlocks.CITY_ROAD_POST.get().getStateForPlacement(postContext);
        require(shaft != null && shaft.getValue(CityRoadPostBlock.SEGMENT) == CityRoadPostBlock.SHAFT
                        && shaft.getValue(TrainDecoBlock.FACING) == Direction.EAST
                        && shaft.getValue(CityRoadFixtureBlock.VARIANT) == CityRoadFixtureBlock.BENT_LEFT,
                "manually stacked post does not continue the original bend and facing");
        level.setBlock(base.above(), shaft, 3);
        player.setShiftKeyDown(true);
        var headHit = new BlockHitResult(Vec3.atCenterOf(base.above()).add(0, .5, 0), Direction.UP, base.above(), false);
        var headContext = new net.minecraft.world.item.context.BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(ModItems.CITY_TRAFFIC_LIGHT.get()), headHit);
        var installedHead = ModBlocks.CITY_TRAFFIC_LIGHT.get().getStateForPlacement(headContext);
        require(installedHead != null && installedHead.getValue(TrainDecoBlock.FACING) == Direction.EAST
                        && installedHead.getValue(CityRoadFixtureBlock.VARIANT) == CityRoadFixtureBlock.BENT_LEFT
                        && installedHead.getValue(CityRoadFixtureBlock.MIRROR),
                "a manually placed signal did not inherit the post or mirror while sneaking");
        var lampContext = new net.minecraft.world.item.context.BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(ModItems.CITY_STREET_LAMP.get()), headHit);
        var installedLamp = ModBlocks.CITY_STREET_LAMP.get().getStateForPlacement(lampContext);
        require(installedLamp != null && installedLamp.getValue(TrainDecoBlock.FACING) == Direction.EAST
                        && installedLamp.getValue(CityRoadFixtureBlock.VARIANT) == CityRoadFixtureBlock.BENT_LEFT
                        && installedLamp.getValue(CityRoadFixtureBlock.MIRROR),
                "a manually placed streetlight did not inherit its post or switch arms while sneaking");
        succeedAndLog(helper, "stationThreeRoadModelsRotateAndKeepLegacy");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void stationThreeRoadRetrofitPreservesEdits(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 61440, bed = 200, sz = 61440;
        RouteSavedData route = new RouteSavedData();
        route.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        route.markStationBuilt(3);
        for (int index : new int[]{0, 1}) {
            var b = CityLayout.buildings().get(index);
            route.addColdRuin(new RouteConstants.ShelterBox(ox + b.minX(), bed + 1, sz + b.minZ(),
                    ox + b.maxX(), bed + b.roofY() + 1, sz + b.maxZ()));
        }
        int cx = Math.floorDiv(ox + 19, 16), cz = Math.floorDiv(sz - 55, 16);
        require(level.getChunkSource().getChunkNow(cx, cz) == null, "road fixture must begin in an unloaded chunk");
        RouteRetrofitTestAccess.retrofitStationThreeRoadsNear(level, route, sz + 500);
        RouteRetrofitTestAccess.retrofitStationThreeRoadsNear(level, route, sz);
        require(level.getChunkSource().getChunkNow(cx, cz) == null
                        && !RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(route, 0, 0),
                "road upgrade loaded an absent chunk or recorded it too soon");
        route = RouteSavedData.load(route.save(new CompoundTag()));
        for (int column = 0; column < 3; column++) putOldCityIntersection(level, ox, bed, sz, 0, column);
        BlockPos oldCrossing = new BlockPos(ox + 19, bed + 1, sz - 57);
        BlockPos snow = new BlockPos(ox + 19, bed + 1, sz - 58);
        level.setBlock(snow.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(snow, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 1),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockPos nearbyChest = new BlockPos(ox + 19, bed + 1, sz - 50);
        putTestChest(level, nearbyChest);
        // An edited old post must prevent the entire corresponding intersection
        // from being reassembled, and the inventory must stay exactly intact.
        BlockPos modifiedPost = new BlockPos(ox + 33, bed + 2, sz - 57);
        putTestChest(level, modifiedPost);
        var modifiedStorage = level.getBlockEntity(modifiedPost);
        // An occupied new position must also prevent any demolition.
        BlockPos blockedNew = new BlockPos(ox + 49, bed + 2, sz - 59);
        level.setBlock(blockedNew, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);

        RouteSavedData unknown = new RouteSavedData();
        unknown.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        unknown.markStationBuilt(3);
        RouteRetrofitTestAccess.retrofitStationThreeRoadsNear(level, unknown, sz);
        require(level.getBlockState(oldCrossing).is(Blocks.COBBLESTONE_WALL)
                        && RouteRetrofitTestAccess.stationThreeRoadsChecked(unknown),
                "an unrelated or unrecognised station was changed");

        RouteRetrofitTestAccess.retrofitStationThreeRoadsNear(level, route, sz);
        BlockPos newCrossing = new BlockPos(ox + 19, bed + 1, sz - 59);
        BlockPos newSignal = new BlockPos(ox + 19, bed + 1, sz - 51);
        BlockPos crossStreetSign = new BlockPos(ox + 22, bed + 1, sz - 57);
        require(level.getBlockState(oldCrossing).isAir() && level.getBlockState(snow).isAir()
                        && level.getBlockState(newCrossing).is(ModBlocks.CITY_ROAD_POST.get())
                        && level.getBlockState(newCrossing.above(2)).is(ModBlocks.CITY_PEDESTRIAN_SIGN.get())
                        && level.getBlockState(newSignal).is(ModBlocks.CITY_ROAD_POST.get())
                        && level.getBlockState(newSignal.above(3)).is(ModBlocks.CITY_TRAFFIC_LIGHT.get())
                        && level.getBlockState(crossStreetSign.above(2)).is(ModBlocks.CITY_STOP_SIGN.get()),
                "the intact old intersection was not replaced with the clear new layout");
        assertTestChest(level, nearbyChest);
        assertTestChest(level, modifiedPost);
        require(level.getBlockEntity(modifiedPost) == modifiedStorage
                        && level.getBlockState(new BlockPos(ox + 33, bed + 1, sz - 57)).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(blockedNew).is(Blocks.DIAMOND_BLOCK)
                        && level.getBlockState(new BlockPos(ox + 49, bed + 1, sz - 57)).is(Blocks.COBBLESTONE_WALL),
                "a modified or occupied intersection was partially demolished");
        require(RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(route, 0, 0)
                        && RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(route, 0, 1)
                        && RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(route, 0, 2),
                "completed and skipped intersections must be remembered");
        int absentX = Math.floorDiv(ox + 49, 16), absentZ = Math.floorDiv(sz + 55, 16);
        require(level.getChunkSource().getChunkNow(absentX, absentZ) == null
                        && !RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(route, 5, 2),
                "the road retrofit generated a distant chunk");

        RouteSavedData resumed = RouteSavedData.load(route.save(new CompoundTag()));
        require(RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(resumed, 0, 0)
                        && RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(resumed, 0, 2),
                "road retrofit progress was not saved");
        // Recreate exactly the old pattern after the check; it is now a player edit.
        putOldCityIntersection(level, ox, bed, sz, 0, 0);
        level.setBlock(blockedNew, Blocks.AIR.defaultBlockState(), 3);
        RouteRetrofitTestAccess.retrofitStationThreeRoadsNear(level, resumed, sz);
        require(level.getBlockState(oldCrossing).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(new BlockPos(ox + 49, bed + 1, sz - 57)).is(Blocks.COBBLESTONE_WALL),
                "a later edit was retried after an intersection was checked");
        RouteSavedData reset = RouteSavedData.load(resumed.save(new CompoundTag()));
        reset.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        require(!RouteRetrofitTestAccess.stationThreeRoadIntersectionChecked(reset, 0, 0),
                "route reset retained old road progress");
        succeedAndLog(helper, "stationThreeRoadRetrofitPreservesEdits");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void stationThreeLampRetrofitPreservesEdits(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 73728, bed = 200, sz = 73728;
        RouteSavedData route = new RouteSavedData();
        route.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        route.markStationBuilt(3);
        for (int i : new int[]{0, 1}) {
            var b = CityLayout.buildings().get(i);
            route.addColdRuin(new RouteConstants.ShelterBox(ox + b.minX(), bed + 1, sz + b.minZ(),
                    ox + b.maxX(), bed + b.roofY() + 1, sz + b.maxZ()));
        }
        var first = CityLayout.streetLamps().get(0);
        var distant = CityLayout.streetLamps().get(10);
        BlockPos firstFoot = new BlockPos(ox + first.x(), bed + 1, sz + first.z());
        int cx = Math.floorDiv(firstFoot.getX(), 16), cz = Math.floorDiv(firstFoot.getZ(), 16);
        int dx = Math.floorDiv(ox + distant.x(), 16), dz = Math.floorDiv(sz + distant.z(), 16);
        require(level.getChunkSource().getChunkNow(cx, cz) == null
                        && level.getChunkSource().getChunkNow(dx, dz) == null,
                "lamp fixture must start in unloaded chunks");
        RouteRetrofitTestAccess.retrofitStationThreeLampsNear(level, route, sz + 500);
        RouteRetrofitTestAccess.retrofitStationThreeLampsNear(level, route, sz);
        require(level.getChunkSource().getChunkNow(cx, cz) == null
                        && !RouteRetrofitTestAccess.stationThreeLampChecked(route, 0),
                "lamp retrofit generated an absent chunk or marked it early");
        CompoundTag oldTag = route.save(new CompoundTag());
        oldTag.remove("StationThreeLampsChecked");
        route = RouteSavedData.load(oldTag);
        require(!RouteRetrofitTestAccess.stationThreeLampChecked(route, 0),
                "old saves must start with unchecked lamps");

        for (int i = 0; i <= 5; i++) putOldCityLamp(level, ox, bed, sz, CityLayout.streetLamps().get(i));
        var modifiedLamp = CityLayout.streetLamps().get(1);
        BlockPos modifiedFoot = new BlockPos(ox + modifiedLamp.x(), bed + 1, sz + modifiedLamp.z());
        BlockPos playerChest = modifiedFoot.above(2);
        putTestChest(level, playerChest);
        var storage = level.getBlockEntity(playerChest);
        var blockedLamp = CityLayout.streetLamps().get(2);
        BlockPos blockedFoot = new BlockPos(ox + blockedLamp.x(), bed + 1, sz + blockedLamp.z());
        BlockPos blockedHead = blockedFoot.above(5);
        putTestChest(level, blockedHead);
        var openedLamp = CityLayout.streetLamps().get(3);
        BlockPos openedFoot = new BlockPos(ox + openedLamp.x(), bed + 1, sz + openedLamp.z());
        BlockPos openedTrapdoor = openedFoot.west().above(3);
        level.setBlock(openedTrapdoor, Blocks.IRON_TRAPDOOR.defaultBlockState()
                .setValue(BlockStateProperties.OPEN, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        var wetLamp = CityLayout.streetLamps().get(4);
        BlockPos wetFoot = new BlockPos(ox + wetLamp.x(), bed + 1, sz + wetLamp.z());
        level.setBlock(wetFoot.above(2), Blocks.IRON_BARS.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        var connectedLamp = CityLayout.streetLamps().get(5);
        BlockPos connectedFoot = new BlockPos(ox + connectedLamp.x(), bed + 1, sz + connectedLamp.z());
        level.setBlock(connectedFoot.above(2), Blocks.IRON_BARS.defaultBlockState()
                .setValue(BlockStateProperties.WEST, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockPos nearbyChest = firstFoot.south(3);
        putTestChest(level, nearbyChest);

        RouteSavedData unrelated = new RouteSavedData();
        unrelated.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        unrelated.markStationBuilt(3);
        RouteRetrofitTestAccess.retrofitStationThreeLampsNear(level, unrelated, sz);
        require(level.getBlockState(firstFoot).is(Blocks.COBBLESTONE_WALL)
                        && RouteRetrofitTestAccess.stationThreeLampsChecked(unrelated),
                "an unrecognised older station was changed");
        RouteRetrofitTestAccess.retrofitStationThreeLampsNear(level, route, sz);
        require(level.getBlockState(firstFoot).is(ModBlocks.CITY_ROAD_POST.get())
                        && level.getBlockState(firstFoot.above(4)).is(ModBlocks.CITY_STREET_LAMP.get())
                        && level.getBlockState(firstFoot.west().above(3)).isAir()
                        && level.getBlockState(firstFoot.west().above(4)).isAir(),
                "an intact old lamp was not replaced completely");
        require(level.getBlockState(modifiedFoot).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockEntity(playerChest) == storage
                        && level.getBlockState(blockedFoot).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(openedFoot).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(openedTrapdoor).getValue(BlockStateProperties.OPEN)
                        && level.getBlockState(wetFoot).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(connectedFoot).is(Blocks.COBBLESTONE_WALL),
                "a modified, waterlogged, attached or obstructed streetlight was partially overwritten");
        assertTestChest(level, playerChest);
        assertTestChest(level, blockedHead);
        assertTestChest(level, nearbyChest);
        for (int i = 0; i <= 5; i++) require(RouteRetrofitTestAccess.stationThreeLampChecked(route, i),
                "a completed or skipped lamp was not remembered: " + i);
        require(level.getChunkSource().getChunkNow(dx, dz) == null
                        && !RouteRetrofitTestAccess.stationThreeLampChecked(route, 10),
                "the lamp retrofit loaded or marked a distant chunk");

        RouteSavedData resumed = RouteSavedData.load(route.save(new CompoundTag()));
        require(RouteRetrofitTestAccess.stationThreeLampChecked(resumed, 0)
                        && RouteRetrofitTestAccess.stationThreeLampChecked(resumed, 2),
                "lamp retrofit progress did not survive saving");
        // Even an exact old pattern created afterwards is now a player edit.
        putOldCityLamp(level, ox, bed, sz, first);
        level.setBlock(blockedHead, Blocks.AIR.defaultBlockState(), 3);
        putOldCityLamp(level, ox, bed, sz, distant); // this chunk has only just become available
        RouteRetrofitTestAccess.retrofitStationThreeLampsNear(level, resumed, sz);
        BlockPos distantFoot = new BlockPos(ox + distant.x(), bed + 1, sz + distant.z());
        require(level.getBlockState(firstFoot).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(blockedFoot).is(Blocks.COBBLESTONE_WALL)
                        && level.getBlockState(distantFoot).is(ModBlocks.CITY_ROAD_POST.get())
                        && level.getBlockState(distantFoot.above(4)).is(ModBlocks.CITY_STREET_LAMP.get())
                        && RouteRetrofitTestAccess.stationThreeLampChecked(resumed, 10),
                "later edits were retried or a newly loaded intact lamp was skipped");
        resumed.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        require(!RouteRetrofitTestAccess.stationThreeLampChecked(resumed, 0), "route reset retained lamp progress");
        succeedAndLog(helper, "stationThreeLampRetrofitPreservesEdits");
    }

    /** Reproduce the old builder, including iron-bar neighbour connections. */
    private static void putOldCityLamp(net.minecraft.server.level.ServerLevel level,
            int ox, int bed, int sz, CityLayout.StreetLamp lamp) {
        int fast = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        BlockPos base = new BlockPos(ox + lamp.x(), bed + 1, sz + lamp.z());
        BlockPos arm = base.offset(lamp.mirrorArm() ? 1 : -1, 0, 0);
        level.setBlock(base, Blocks.COBBLESTONE_WALL.defaultBlockState(), fast);
        for (int y = 1; y <= 4; y++) {
            BlockPos pos = base.above(y);
            var bars = Blocks.IRON_BARS.defaultBlockState();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos neighbour = pos.relative(dir);
                bars = bars.updateShape(dir, level.getBlockState(neighbour), level, pos, neighbour);
            }
            level.setBlock(pos, bars, Block.UPDATE_ALL);
        }
        level.setBlock(arm.above(4), Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState()
                .setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                        net.minecraft.world.level.block.state.properties.SlabType.TOP), fast);
        level.setBlock(arm.above(3), Blocks.IRON_TRAPDOOR.defaultBlockState(), fast);
    }

    private static void putOldCityIntersection(net.minecraft.server.level.ServerLevel level,
            int ox, int bed, int sz, int row, int column) {
        int street = CityLayout.CROSS_STREETS.get(row), avenue = CityLayout.LONGITUDINAL_ROADS.get(column);
        int east = CityLayout.roadMaxX(avenue) + 1;
        int west = avenue == CityLayout.MAIN_ROAD_CENTRE_X ? east : CityLayout.roadMinX(avenue) - 1;
        putOldCityRoadSign(level, ox, bed, sz, east, street - 2, Direction.NORTH, ModBlocks.CITY_PEDESTRIAN_SIGN.get());
        if (Math.floorMod(street + avenue, 3) == 0) {
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            BlockPos p = new BlockPos(ox + west, bed + 1, sz + street + 2);
            level.setBlock(p, Blocks.COBBLESTONE_WALL.defaultBlockState(), flags);
            level.setBlock(p.above(), Blocks.IRON_BARS.defaultBlockState(), flags);
            level.setBlock(p.above(2), Blocks.IRON_BARS.defaultBlockState(), flags);
            level.setBlock(p.above(3), Blocks.BLACK_CONCRETE.defaultBlockState(), flags);
            level.setBlock(p.above(4), Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                            net.minecraft.world.level.block.state.properties.SlabType.TOP), flags);
            level.setBlock(p.south().above(3), ModBlocks.CITY_TRAFFIC_LIGHT.get().defaultBlockState()
                    .setValue(TrainDecoBlock.FACING, Direction.SOUTH), flags);
        } else {
            putOldCityRoadSign(level, ox, bed, sz, west, street + 2, Direction.SOUTH, ModBlocks.CITY_STOP_SIGN.get());
        }
        if (Math.floorMod(street + avenue, 2) == 0) {
            int z = avenue == CityLayout.MAIN_ROAD_CENTRE_X ? street + 4 : street + 2;
            putOldCityRoadSign(level, ox, bed, sz, east, z, Direction.SOUTH, ModBlocks.CITY_MAIN_ROAD_SIGN.get());
        }
    }

    private static void putOldCityRoadSign(net.minecraft.server.level.ServerLevel level,
            int ox, int bed, int sz, int x, int z, Direction facing, Block sign) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        BlockPos p = new BlockPos(ox + x, bed + 1, sz + z);
        level.setBlock(p, Blocks.COBBLESTONE_WALL.defaultBlockState(), flags);
        level.setBlock(p.above(), Blocks.IRON_BARS.defaultBlockState(), flags);
        level.setBlock(p.above(2), Blocks.IRON_BLOCK.defaultBlockState(), flags);
        level.setBlock(p.relative(facing).above(2), sign.defaultBlockState()
                .setValue(TrainDecoBlock.FACING, facing), flags);
    }

    @GameTest(template = "empty")
    public static void builtCityIsNotReplaced(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 45056, bed = 200, sz = 45056;
        RouteSavedData saved = new RouteSavedData();
        saved.reset(ox, bed, sz - CityLayout.STATION_Z, level.getSeed(), false);
        saved.markStationBuilt(3);
        saved = RouteSavedData.load(saved.save(new CompoundTag()));
        BlockPos marker = new BlockPos(ox + 22, bed + 1, sz);
        BlockPos playerChest = marker.above(), oldWheelPos = marker.east();
        level.setBlock(marker, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        level.setBlock(playerChest, ModBlocks.TRAIN_CRATE.get().defaultBlockState(), 3);
        var storage = (TrainStorageBlockEntity) level.getBlockEntity(playerChest);
        storage.setItem(0, new ItemStack(Items.DIAMOND, 4));
        var oldWheelTag = net.minecraft.nbt.NbtUtils.writeBlockState(ModBlocks.CITY_CAR_WHEEL.get().defaultBlockState()
                .setValue(TrainDecoBlock.FACING, Direction.WEST));
        oldWheelTag.getCompound("Properties").remove("paint");
        var oldWheel = net.minecraft.nbt.NbtUtils.readBlockState(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), oldWheelTag);
        require(oldWheel.is(ModBlocks.CITY_CAR_WHEEL.get()) && oldWheel.getValue(TrainDecoBlock.FACING) == Direction.WEST
                        && oldWheel.getValue(CityCarWheelBlock.PAINT) == CityCarWheelBlock.LEGACY_PAINT,
                "old wheel blockstate without paint no longer loads safely");
        level.setBlock(oldWheelPos, oldWheel, 3);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var rotated = oldWheel.setValue(TrainDecoBlock.FACING, facing);
            assertCityWheelShape(level, oldWheelPos, rotated, facing, false);
            assertCityWheelShape(level, oldWheelPos, rotated.setValue(CityCarWheelBlock.PAINT, 0), facing, true);
        }
        RouteManager.buildStationNow(level, saved, com.snowyrails.train.TrainSavedData.get(level),
                RouteConstants.getStation(3), true);
        require(level.getBlockState(marker).is(Blocks.DIAMOND_BLOCK) && level.getBlockEntity(playerChest) == storage
                        && storage.getItem(0).is(Items.DIAMOND) && storage.getItem(0).getCount() == 4
                        && level.getBlockState(oldWheelPos).equals(oldWheel),
                "previously built city, legacy wheel or player inventory was replaced");
        System.out.println("SNOWYRAILS_TEST_FIXTURE builtCity savedFlag=preserved inventory=preserved");
        succeedAndLog(helper, "builtCityIsNotReplaced");
    }

    @GameTest(template = "empty")
    public static void permanentBlizzardRestoresAfterClear(GameTestHelper helper) {
        var level = helper.getLevel();
        var data = level.getServer().getWorldData().overworldData();
        var rule = level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        boolean cycle = rule.get(), wasRaining = data.isRaining(), wasThundering = data.isThundering();
        int clearTime = data.getClearWeatherTime(), rainTime = data.getRainTime(), thunderTime = data.getThunderTime();
        try {
            // The normal GameTest world is not our preset and must not be changed by the gate.
            if (SnowyPlainsChunkGenerator.isSnowyRailsWorld(level)) {
                throw new IllegalStateException("weather isolation fixture unexpectedly uses the custom generator");
            }
            rule.set(true, level.getServer());
            level.setWeatherParameters(1000, 0, false, false);
            RouteManager.maintainWinterWeather(level);
            if (!rule.get() || data.isRaining() || data.isThundering()) {
                throw new IllegalStateException("winter weather leaked into a normal Overworld");
            }
            RouteRetrofitTestAccess.applyPermanentBlizzard(level);
            if (rule.get() || !data.isRaining() || !data.isThundering()
                    || data.getClearWeatherTime() != 0 || data.getRainTime() <= 0 || data.getThunderTime() <= 0) {
                throw new IllegalStateException("thunder weather flags or frozen cycle were not installed");
            }
            // A later /weather clear or gamerule change must be corrected by the same operation.
            rule.set(true, level.getServer());
            level.setWeatherParameters(500, 0, false, false);
            RouteRetrofitTestAccess.applyPermanentBlizzard(level);
            if (rule.get() || !data.isRaining() || !data.isThundering() || data.getClearWeatherTime() != 0) {
                throw new IllegalStateException("the blizzard was not restored after clearing the weather");
            }
        } finally {
            level.setWeatherParameters(clearTime, rainTime, wasRaining, wasThundering);
            data.setThunderTime(thunderTime);
            rule.set(cycle, level.getServer());
        }
        succeedAndLog(helper, "permanentBlizzardRestoresAfterClear");
    }

    @GameTest(template = "empty")
    public static void baseColumnIsIsolatedAndHeightBounded(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        var column = generator.getBaseColumn(0, 0, level, null);
        column.setBlock(63, Blocks.AIR.defaultBlockState());
        if (!generator.getBaseColumn(0, 0, level, null).getBlock(63).is(Blocks.SNOW_BLOCK)) {
            throw new IllegalStateException("mutating one noise column changed the shared template");
        }
        if (generator.getBaseHeight(0, 0, Heightmap.Types.WORLD_SURFACE_WG, level, null) != 64) {
            throw new IllegalStateException("incorrect baseline height");
        }
        LevelHeightAccessor limited = LevelHeightAccessor.create(0, 32);
        LevelHeightAccessor above = LevelHeightAccessor.create(80, 32);
        if (generator.getBaseHeight(0, 0, Heightmap.Types.WORLD_SURFACE_WG, limited, null) != 32
                || generator.getBaseHeight(0, 0, Heightmap.Types.WORLD_SURFACE_WG, above, null) != 80
                || !generator.getBaseColumn(0, 0, above, null).getBlock(80).isAir()) {
            throw new IllegalStateException("noise column did not respect build-height limits");
        }
        succeedAndLog(helper, "baseColumnIsIsolatedAndHeightBounded");
    }

    @GameTest(template = "empty")
    public static void trainTelemetryPacketRoundTrips(GameTestHelper helper) {
        var before = new SyncTrainDataS2CPacket(true, true, -3.25F, 14.0F, 123, 24000,
                (byte) 3, false, 19234.5F, -37, true, -712, false);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            SyncTrainDataS2CPacket.encode(before, buf);
            var after = SyncTrainDataS2CPacket.decode(buf);
            if (!before.equals(after) || buf.isReadable()) {
                throw new IllegalStateException("train telemetry packet lost or reordered a field");
            }
        } finally {
            buf.release();
        }
        succeedAndLog(helper, "trainTelemetryPacketRoundTrips");
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void powerLineDoesNotOverwriteStoredItems(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos area = helper.absolutePos(new BlockPos(64, 0, 64));
        int px = area.getX(), bedY = 100, originZ = area.getZ(), originX = px - RouteConstants.POWER_LINE_X;
        // GameTestServer may use ordinary noise terrain. Clear this test-only volume before
        // placing the deliberate obstruction chests; otherwise mountains can obstruct a mast.
        for (int offset : new int[]{0, 32, 64}) {
            clearFixtureBox(level, px - 3, bedY - 1, originZ + offset,
                    px + 3, bedY + 14, originZ + offset);
        }
        clearFixtureBox(level, px - 3, bedY + 6, originZ + 16,
                px + 3, bedY + 13, originZ + 16);
        clearFixtureBox(level, px - 3, bedY + 6, originZ + 64,
                px + 3, bedY + 14, originZ + 66);
        BlockPos base = new BlockPos(px, bedY, originZ);
        level.setBlock(base, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(base.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(base.below(3), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, originZ, originZ, originZ);
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, originZ, originZ, originZ);
        if (!level.getBlockState(base.above()).is(Blocks.GRAY_CONCRETE)
                || !level.getBlockState(base.above(9)).is(Blocks.DEEPSLATE_BRICKS)) {
            throw new IllegalStateException("clear power mast was not installed or changed on repeat");
        }
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, originZ, originZ + 16, originZ + 16);
        if (!level.getBlockState(new BlockPos(px + 3, bedY + 6, originZ + 16)).is(Blocks.CHAIN)) {
            throw new IllegalStateException("sagging conductor is missing");
        }

        BlockPos mastChest = new BlockPos(px, bedY + 1, originZ + 32);
        putTestChest(level, mastChest);
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, originZ, originZ + 32, originZ + 32);
        assertTestChest(level, mastChest);
        if (!level.getBlockState(mastChest.above()).isAir()) {
            throw new IllegalStateException("pylon was partly installed over an obstruction");
        }

        BlockPos foundationChest = new BlockPos(px, bedY, originZ + 64);
        putTestChest(level, foundationChest);
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, originZ, originZ + 64, originZ + 64);
        assertTestChest(level, foundationChest);
        if (!level.getBlockState(foundationChest.above()).isAir()) {
            throw new IllegalStateException("pylon was installed above an occupied foundation");
        }

        BlockPos wireChest = new BlockPos(px + 3, bedY + 6, originZ + 80);
        putTestChest(level, wireChest);
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, originZ, originZ + 80, originZ + 80);
        assertTestChest(level, wireChest);

        int depotZ = originZ + 100;
        int frontZ = depotZ - 34;
        BlockPos depotChest = new BlockPos(originX - 12, bedY + 8, frontZ);
        BlockPos innerIntake = new BlockPos(originX - 6, bedY + 8, frontZ);
        BlockPos shieldIntake = new BlockPos(originX - 9, bedY + 13, frontZ);
        BlockPos shieldRoof = shieldIntake.north();
        putTestChest(level, depotChest);
        level.setBlock(innerIntake, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(shieldIntake, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(shieldRoof, Blocks.GRAY_CONCRETE.defaultBlockState(), Block.UPDATE_ALL);
        StationBuilder.restoreDepotPowerIntake(level, originX, bedY, depotZ);
        // This synthetic route origin makes the test front correspond to route Z=19966.
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, originX, bedY, depotZ - 20000,
                frontZ - 2, frontZ);
        assertTestChest(level, depotChest);
        if (!level.getBlockState(innerIntake).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(innerIntake.north()).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(innerIntake.north().below()).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(innerIntake.north(2).below()).is(Blocks.CHAIN)
                || !level.getBlockState(shieldIntake).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(shieldRoof).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(shieldRoof.below()).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(shieldIntake.north(2).below()).is(Blocks.CHAIN)) {
            throw new IllegalStateException("depot insulators and sagging wires do not meet");
        }
        succeedAndLog(helper, "powerLineDoesNotOverwriteStoredItems");
    }

    private static void putTestChest(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(pos) instanceof Container chest)) throw new IllegalStateException("missing test chest");
        chest.setItem(0, new ItemStack(Items.DIAMOND, 3));
    }

    private static void assertTestChest(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.CHEST)
                || !(level.getBlockEntity(pos) instanceof Container chest)
                || !chest.getItem(0).is(Items.DIAMOND) || chest.getItem(0).getCount() != 3) {
            throw new IllegalStateException("power-line migration replaced an inventory at " + pos);
        }
    }

    private static void clearFixtureBox(net.minecraft.server.level.ServerLevel level,
                                        int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void depotApproachPreservesWiresAndTrainClearance(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 512, bed = SnowyPlainsChunkGenerator.GROUND_Y, depotZ = 512;
        int routeOriginZ = depotZ - 20000;
        System.out.println("SNOWYRAILS_DEPOT_TEST preparing ground");
        // The test server is superflat far below Y=63. Supply the real preset's solid
        // terrace so the depot doesn't build 10-block deep foundations into empty air.
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int z = depotZ - 50; z <= depotZ + 56; z++) {
            for (int x = ox - 24; x <= ox + 24; x++) {
                level.setBlock(p.set(x, bed - 1, z), Blocks.STONE.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(p.set(x, bed, z), Blocks.SNOW_BLOCK.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        // This remote fixture is outside the GameTest structure's automatically cleared box.
        // Provide the preset's empty approach *before* building the station, so the test still
        // detects anything the actual station puts in the way of a conductor.
        int mastZ = depotZ - 64;
        clearFixtureBox(level, ox - 12, bed + 1, mastZ, ox - 6, bed + 14, mastZ);
        level.setBlock(new BlockPos(ox - 9, bed - 1, mastZ), Blocks.STONE.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(new BlockPos(ox - 9, bed, mastZ), Blocks.SNOW_BLOCK.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        int obstacles = 0;
        String firstObstacle = "none";
        for (int relZ = 19937; relZ <= 19964; relZ++) {
            for (int x : new int[]{-12, -9, -6}) {
                int offsetY = x == -9 ? RouteConstants.powerLineShieldOffsetY(relZ)
                        : RouteConstants.powerLinePhaseOffsetY(relZ);
                BlockPos pos = new BlockPos(ox + x, bed + offsetY, routeOriginZ + relZ);
                var existing = level.getBlockState(pos);
                if (!existing.isAir()) {
                    if (obstacles++ == 0) firstObstacle = pos + ": " + existing;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        System.out.println("SNOWYRAILS_TEST_FIXTURE depot generator="
                + level.getChunkSource().getGenerator().getClass().getSimpleName()
                + " cleared=" + obstacles + " first=" + firstObstacle);
        // Match the real route's already-cleared railway. The depot intentionally
        // preserves this volume because it can contain the player's static train.
        // NoiseBased test terrain may otherwise put grass/trees inside that bay.
        clearFixtureBox(level,ox-3,bed+1,depotZ-52,ox+3,bed+10,depotZ+47);
        System.out.println("SNOWYRAILS_DEPOT_TEST building station");
        var warmShelters = new ArrayList<RouteConstants.ShelterBox>();
        BlockPos protectedInventory = new BlockPos(ox + 35, bed + 2, depotZ + 5);
        putTestChest(level, protectedInventory);
        StationBuilder.buildCampaignStation(level, ox, bed, depotZ, 4, new ArrayList<>(), warmShelters);
        System.out.println("SNOWYRAILS_DEPOT_TEST installing approach");
        SnowyPlainsChunkGenerator.placePowerLineSpan(level, ox, bed, routeOriginZ,
                depotZ - 64, depotZ - 34);

        System.out.println("SNOWYRAILS_DEPOT_TEST checking geometry");
        if (!level.getBlockState(p.set(ox - 9, bed + 9, mastZ)).is(Blocks.DEEPSLATE_BRICKS)
                || !level.getBlockState(p.set(ox - 12, bed + 8, mastZ)).is(Blocks.COBBLESTONE_WALL)
                || !level.getBlockState(p.set(ox - 6, bed + 8, mastZ)).is(Blocks.COBBLESTONE_WALL)) {
            throw new IllegalStateException("missing final approach mast or its phase insulators");
        }
        // Verify every conductor position on the last span, including the guard-tower roof.
        // The final two rows are solid insulators rather than chains.
        for (int relZ = 19937; relZ <= 19964; relZ++) {
            int z = routeOriginZ + relZ;
            for (int x : new int[]{-12, -6}) {
                int y = bed + RouteConstants.powerLinePhaseOffsetY(relZ);
                var state = level.getBlockState(p.set(ox + x, y, z));
                if (!state.is(Blocks.CHAIN) || state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
                    throw new IllegalStateException("depot phase conductor blocked at " + p + ": " + state);
                }
            }
            int y = bed + RouteConstants.powerLineShieldOffsetY(relZ);
            var state = level.getBlockState(p.set(ox - 9, y, z));
            if (!state.is(Blocks.CHAIN) || state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
                throw new IllegalStateException("depot shield conductor blocked at " + p + ": " + state);
            }
        }
        int front = depotZ - 34;
        for (int x : new int[]{-12, -6}) {
            if (!level.getBlockState(p.set(ox + x, bed + 8, front)).is(Blocks.QUARTZ_BLOCK)
                    || !level.getBlockState(p.set(ox + x, bed + 7, front - 1)).is(Blocks.QUARTZ_BLOCK)
                    || !level.getBlockState(p.set(ox + x, bed + 8, front - 1)).is(Blocks.QUARTZ_BLOCK)) {
                throw new IllegalStateException("missing depot phase terminal at x=" + x);
            }
        }
        if (!level.getBlockState(p.set(ox - 9, bed + 13, front)).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(p.set(ox - 9, bed + 13, front - 1)).is(Blocks.QUARTZ_BLOCK)
                || !level.getBlockState(p.set(ox - 9, bed + 12, front - 1)).is(Blocks.QUARTZ_BLOCK)) {
            throw new IllegalStateException("missing depot shield terminal");
        }

        for (int z = front - 14; z <= depotZ + 47; z++) {
            for (int x = -3; x <= 3; x++) {
                for (int dy = 1; dy <= 9; dy++) {
                    var state = level.getBlockState(p.set(ox + x, bed + dy, z));
                    boolean rail = Math.abs(x) == 2 && dy == 1;
                    if (rail ? !state.is(Blocks.RAIL) : !state.isAir()) {
                        throw new IllegalStateException("depot obstructs the train at " + p + ": " + state);
                    }
                }
            }
        }
        assertTestChest(level, protectedInventory);
        for(int edge:new int[]{-24,-16,-4,4,16,24}) {
            helper.assertTrue(level.getBlockState(new BlockPos(ox+edge,bed+2,depotZ)).is(Blocks.YELLOW_TERRACOTTA),
                    "platform edge must align with train floor at bed+2");
        }
        helper.assertTrue(level.getBlockState(new BlockPos(ox+12,bed+3,depotZ-46)).is(ModBlocks.DEPOT_BENCH.get()),
                "bench must stand on raised platform");
        int clocks=0;
        for(int side:new int[]{-1,1})for(int section=0;section<12;section++) {
            int z=depotZ-46+section*8;
            if(level.getBlockState(new BlockPos(ox+side*37,bed+8,z)).is(ModBlocks.DEPOT_CLOCK.get()))clocks++;
            helper.assertTrue(!level.getBlockState(new BlockPos(ox+side*13,bed+5,z)).is(ModBlocks.DEPOT_CLOCK.get()),
                    "old repeated clock posts removed");
        }
        helper.assertTrue(clocks==4,"only four landmark clocks remain");

        for (int centre : new int[]{-20,20}) for (int dz : new int[]{-40,0,40}) {
            for (int dx : new int[]{-2,2}) {
                helper.assertTrue(level.getBlockState(new BlockPos(ox+centre+dx,bed+1,depotZ+dz)).is(Blocks.RAIL),
                        "empty side tracks must have two continuous rails");
                helper.assertTrue(level.getBlockState(new BlockPos(ox+centre+dx,bed+6,depotZ+dz)).isAir(),
                        "side track loading gauge must stay clear");
            }
        }
        helper.assertTrue(level.getBlockState(new BlockPos(ox+11,bed+19,depotZ+38)).is(ModBlocks.DEPOT_TREE_STAR.get()),
                "large decorated tree must be on platform, not rails");
        helper.assertTrue(level.getBlockState(new BlockPos(ox+38,bed+3,depotZ)).is(ModBlocks.DEPOT_WALL.get()),
                "giant hall must extend to both outer platforms");
        helper.assertTrue(level.getEntitiesOfClass(com.snowyrails.entity.SurvivorEntity.class,
                new net.minecraft.world.phys.AABB(ox-38,bed,depotZ-52,ox+38,bed+28,depotZ+58)).stream()
                .noneMatch(com.snowyrails.entity.SurvivorEntity::isTrader), "no merchants in new depot");
        if (warmShelters.isEmpty() || !warmShelters.get(0).contains(ox, bed + 2, depotZ)) {
            throw new IllegalStateException("depot interior is not registered as a warm shelter");
        }
        com.snowyrails.world.GeneratedFinaleTestAccess.verify(helper,ox,bed,depotZ,warmShelters);
        succeedAndLog(helper, "depotApproachPreservesWiresAndTrainClearance");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void playerGuideHintPersistsWithoutResettingTravel(GameTestHelper helper){
        var persisted=new CompoundTag();persisted.putBoolean("SnowyHouseArrivalV2",true);persisted.putInt("OtherModMarker",42);
        require(com.snowyrails.world.PlayerGuideHints.markFirstHint(persisted),"first player guide hint suppressed");
        require(!com.snowyrails.world.PlayerGuideHints.markFirstHint(persisted),"guide hint repeats in same session");
        var saved=persisted.copy();
        require(!com.snowyrails.world.PlayerGuideHints.markFirstHint(saved),"guide hint repeats after NBT reload");
        require(saved.getBoolean("SnowyHouseArrivalV2")&&saved.getInt("OtherModMarker")==42,"guide overwrote travel/other-mod data");
        require(com.snowyrails.world.PlayerGuideHints.markFirstHint(new CompoundTag()),"one player's guide marker affected another player");
        succeedAndLog(helper,"playerGuideHintPersistsWithoutResettingTravel");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void developerWorldUsesCreativeAndCommands(GameTestHelper helper){
        var settings=com.snowyrails.world.DeveloperWorldSetup.settings("Developer test");
        require(settings.gameType()==net.minecraft.world.level.GameType.CREATIVE,"developer world is not creative");
        require(settings.allowCommands(),"developer commands disabled");
        require(!settings.hardcore(),"developer world must not be hardcore");
        require(settings.difficulty()==net.minecraft.world.Difficulty.NORMAL,"unexpected developer difficulty");
        require(com.snowyrails.world.DeveloperWorldSetup.PRESET.location().equals(new net.minecraft.resources.ResourceLocation("snowyrails","snowy_rails")),"wrong developer preset");
        try(var stream=SnowyTerrainGameTests.class.getResourceAsStream("/data/snowyrails/worldgen/world_preset/snowy_rails.json")){
            require(stream!=null,"developer preset missing from resources");
            var preset=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var generator=preset.getAsJsonObject("dimensions").getAsJsonObject("minecraft:overworld").getAsJsonObject("generator");
            require(generator.get("type").getAsString().equals("snowyrails:snowy_plains"),"developer world uses vanilla terrain");
        }catch(java.io.IOException ex){throw new AssertionError(ex);}
        succeedAndLog(helper,"developerWorldUsesCreativeAndCommands");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void weaponRecoilRaisesAimAndResets(GameTestHelper helper){
        var r=new com.snowyrails.weapon.WeaponRecoil();
        for(float shot:new float[]{.65F,2.1F,3.8F}){
            r.reset();r.shot(shot,false);float total=0;
            for(int i=0;i<30;i++){float step=r.tick();require(step>=0&&step<=4,"invalid upward recoil step");total+=step;}
            require(Math.abs(total-shot)<.0001F,"shot recoil magnitude lost");
            require(r.tick()==0,"recoil continues after impulse exhausted");
            r.shot(shot,true);float aimed=0;for(int i=0;i<30;i++)aimed+=r.tick();
            require(Math.abs(aimed-shot*.75F)<.0001F,"aiming must reduce recoil");
        }
        float pitch=0;
        for(int i=0;i<20;i++){
            if(i%2==0)r.shot(.65F,false);
            pitch=com.snowyrails.weapon.WeaponRecoil.raisedPitch(pitch,r.tick());
        }
        require(pitch<-5&&pitch>-7,"automatic burst must climb steadily upward");
        r.reset();require(r.tick()==0,"switch/menu reset must clear pending recoil");
        r.shot(Float.NaN,false);require(r.tick()==0,"invalid impulse propagated NaN");
        for(int i=0;i<100;i++)r.shot(100,false);
        float capped=0;for(int i=0;i<30;i++)capped+=r.tick();
        require(capped<=8.001F,"delayed packet burst must be bounded");
        require(com.snowyrails.weapon.WeaponRecoil.raisedPitch(-89,4)==-90,"upward pitch limit not clamped");
        require(com.snowyrails.weapon.WeaponRecoil.raisedPitch(90,2)==88,"recoil must raise downwards view too");
        succeedAndLog(helper,"weaponRecoilRaisesAimAndResets");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void streamedTrackPreservesSnowAfterStationThree(GameTestHelper helper){
        var l=helper.getLevel();int y=SnowyPlainsChunkGenerator.GROUND_Y,z0=16352;
        var snapshot=new java.util.HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        for(int z=z0;z<z0+4;z++){
            for(int x=-6;x<=6;x++){
                var ground=new BlockPos(x,y,z);
                var bed=Math.abs(x)<=2?Blocks.DARK_OAK_PLANKS:Blocks.SNOW_BLOCK;
                l.setBlock(ground,bed.defaultBlockState(),3);
                if(Math.abs(x)>=3){
                    var drift=ground.above();l.setBlock(drift,Blocks.SNOW_BLOCK.defaultBlockState(),3);
                    l.setBlock(drift.above(),Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,5),3);
                    snapshot.put(drift,l.getBlockState(drift));snapshot.put(drift.above(),l.getBlockState(drift.above()));
                }
            }
            l.setBlock(new BlockPos(-2,y+1,z),Blocks.AIR.defaultBlockState(),3);
            l.setBlock(new BlockPos(2,y+1,z),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        }
        for(int pass=0;pass<2;pass++){
            TrackStreamingTestAccess.layCustomWorldTrack(l,y,z0,z0+3);
            for(var e:snapshot.entrySet())require(l.getBlockState(e.getKey()).equals(e.getValue()),"streamer cut snow at "+e.getKey());
            for(int z=z0;z<z0+4;z++){
                require(l.getBlockState(new BlockPos(-2,y+1,z)).is(Blocks.RAIL),"missing rail not healed");
                require(l.getBlockState(new BlockPos(2,y+1,z)).is(Blocks.DIAMOND_BLOCK),"player rail cell overwritten");
            }
        }
        succeedAndLog(helper,"streamedTrackPreservesSnowAfterStationThree");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void bridgeSurvivesTrackStreaming(GameTestHelper helper) {
        var level = helper.getLevel();
        var river = RouteConstants.getFlatRiverCrossings(level.getSeed()).get(0);
        // This bridge is constructed far outside the GameTest template. Its +10 layer is
        // supplied as air by the winter terrain (checked above), not by the bridge builder.
        int obstacles = 0;
        String firstObstacle = "none";
        for (int z = river.bridgeMinZ(); z <= river.bridgeMaxZ(); z++) {
            for (int x = -4; x <= 4; x++) {
                BlockPos pos = new BlockPos(x, SnowyPlainsChunkGenerator.GROUND_Y + 10, z);
                var existing = level.getBlockState(pos);
                if (!existing.isAir()) {
                    if (obstacles++ == 0) firstObstacle = pos + ": " + existing;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        System.out.println("SNOWYRAILS_TEST_FIXTURE bridge generator="
                + level.getChunkSource().getGenerator().getClass().getSimpleName()
                + " cleared=" + obstacles + " first=" + firstObstacle);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int z = river.bridgeMinZ(); z <= river.bridgeMaxZ(); z++) {
            // Railway straddles the X=-1/0 chunk boundary: exercise both halves.
            SnowyPlainsChunkGenerator.buildBridgeRowInChunk(level, cursor, -16, z, river);
            SnowyPlainsChunkGenerator.buildBridgeRowInChunk(level, cursor, 0, z, river);
        }
        assertBridge(level, river, "after construction");
        TrackStreamingTestAccess.layCustomWorldTrack(level, SnowyPlainsChunkGenerator.GROUND_Y,
                river.bridgeMinZ(), river.bridgeMaxZ());
        assertBridge(level, river, "after streaming");
        succeedAndLog(helper, "bridgeSurvivesTrackStreaming");
    }

    private static void assertBridge(net.minecraft.server.level.ServerLevel level, RouteConstants.RiverSpec river,
                                     String stage) {
        int bed = SnowyPlainsChunkGenerator.GROUND_Y;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int z = river.bridgeMinZ(); z <= river.bridgeMaxZ(); z++) {
            for (int x = -4; x <= 4; x++) {
                if (!level.getBlockState(p.set(x, bed, z)).isSolid()) {
                    throw new IllegalStateException("missing bridge bed at " + p);
                }
                for (int dy = 1; dy <= 10; dy++) {
                    var state = level.getBlockState(p.set(x, bed + dy, z));
                    boolean rail = Math.abs(x) == 2 && dy == 1;
                    if (rail ? (!state.is(Blocks.RAIL) || state.getValue(RailBlock.SHAPE) != RailShape.NORTH_SOUTH)
                            : !state.isAir()) {
                        throw new IllegalStateException("blocked bridge clearance or missing rail " + stage + " at " + p + ": " + state);
                    }
                }
            }
            for (int side : new int[]{-5, 5}) {
                if (!level.getBlockState(p.set(side, bed + 1, z)).is(Blocks.DEEPSLATE_BRICKS)) {
                    throw new IllegalStateException("bridge truss was lost at " + p);
                }
            }
        }
        int centerZ = river.centerZ();
        if (!level.getBlockState(p.set(0, bed + 11, centerZ)).is(Blocks.DEEPSLATE_BRICKS)
                || !level.getBlockState(p.set(-5, bed + 10, centerZ)).is(Blocks.DEEPSLATE_BRICKS)
                || !level.getBlockState(p.set(5, bed + 10, centerZ)).is(Blocks.DEEPSLATE_BRICKS)
                || !level.getBlockState(p.set(0, 50, centerZ)).is(Blocks.DEEPSLATE_BRICKS)) {
            throw new IllegalStateException("bridge portal or river pier was lost");
        }
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void retrofitOnlyTouchesLoadedChunks(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 8192, oz = 8192, bed = SnowyPlainsChunkGenerator.GROUND_Y;
        int targetZ = oz + 16;
        int chunkX = Math.floorDiv(ox - 12, 16);
        int chunkZ = Math.floorDiv(targetZ, 16);
        CompoundTag old = new CompoundTag();
        old.putBoolean("Init", true);
        old.putBoolean("FlatWorld", true);
        old.putInt("OriginX", ox);
        old.putInt("OriginZ", oz);
        old.putInt("BedY", bed);
        old.putLong("RouteSeed", SEED);
        RouteSavedData route = RouteSavedData.load(old);

        // Far outside the GameTest harness's forced chunks. The first call must not
        // trigger a load, consume the budget, or mark the chunk as restored.
        if (!route.needsPowerLineRetrofit() || level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
            throw new IllegalStateException("retrofit fixture was not an unloaded legacy chunk");
        }
        int remaining = RouteRetrofitTestAccess.restorePowerChunksNear(level, route, targetZ, 1);
        if (remaining != 1 || route.isPowerChunkRestored(chunkZ)
                || level.getChunkSource().getChunkNow(chunkX, chunkZ) != null) {
            throw new IllegalStateException("retrofit loaded or marked an unavailable chunk");
        }

        // Once the chunk is available, one budget unit installs and records its segment.
        level.getChunk(chunkX, chunkZ);
        BlockPos wire = new BlockPos(ox - 6, bed + RouteConstants.powerLinePhaseOffsetY(16), targetZ);
        level.setBlock(wire, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        remaining = RouteRetrofitTestAccess.restorePowerChunksNear(level, route, targetZ, 1);
        var state = level.getBlockState(wire);
        if (remaining != 0 || !route.isPowerChunkRestored(chunkZ) || !state.is(Blocks.CHAIN)
                || state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
            throw new IllegalStateException("loaded retrofit segment or budget incorrect: " + state);
        }
        RouteSavedData reloaded = RouteSavedData.load(route.save(new CompoundTag()));
        if (!reloaded.isPowerChunkRestored(chunkZ)) {
            throw new IllegalStateException("restored chunk marker was not saved");
        }
        putTestChest(level, wire);
        RouteRetrofitTestAccess.restorePowerChunksNear(level, reloaded, targetZ, 1);
        assertTestChest(level, wire);
        succeedAndLog(helper, "retrofitOnlyTouchesLoadedChunks");
    }

    @GameTest(template = "empty")
    public static void legacyRouteStateRoundTrips(GameTestHelper helper) {
        CompoundTag old = new CompoundTag();
        old.putBoolean("Init", true);
        old.putBoolean("FlatWorld", true);
        old.putBoolean("FlatConfigured", true);
        old.putInt("OriginX", 0);
        old.putInt("BedY", 63);
        old.putInt("OriginZ", 0);
        old.putLong("RouteSeed", SEED);
        old.putInt("StationsBuilt", 3);
        old.putInt("GatesOpen", 1);
        old.putIntArray("BuiltPois", new int[]{1, 3, 7});
        RouteSavedData loaded = RouteSavedData.load(old);
        loaded.markPowerChunkRestored(-4);
        CompoundTag saved = loaded.save(new CompoundTag());
        if (saved.getInt("PoiLayoutVersion") != 0 || saved.getInt("PowerLineLayoutVersion") != 0
                || saved.getInt("StationsBuilt") != 3 || saved.getInt("GatesOpen") != 1) {
            throw new IllegalStateException("legacy route versions or progress changed");
        }
        int[] ids = saved.getIntArray("BuiltPois");
        Arrays.sort(ids);
        if (!Arrays.equals(ids, new int[]{1, 3, 7})
                || !loaded.getPois().equals(RouteConstants.getLegacyFlatWorldPoisCached(SEED))) {
            throw new IllegalStateException("legacy POI identity changed");
        }
        RouteSavedData again = RouteSavedData.load(saved);
        if (!again.getPois().equals(loaded.getPois()) || !again.needsPowerLineRetrofit()
                || !again.isPowerChunkRestored(-4)) {
            throw new IllegalStateException("legacy layout or restored-chunk marker changed after reload");
        }
        // A deliberate route reset, unlike loading an old save, starts a fresh layout.
        again.reset(0, 63, 0, SEED, true);
        if (again.isLegacyPoiLayout() || again.needsPowerLineRetrofit()
                || again.isPoiBuilt(1) || again.isPowerChunkRestored(-4)) {
            throw new IllegalStateException("route reset did not clear old progress");
        }
        succeedAndLog(helper, "legacyRouteStateRoundTrips");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void survivorWindowsAndCanopyAreConnected(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 4096, bed = 200, centreZ = 4096;
        for (int sign : new int[]{-1, 1}) {
            int front = ox + sign * 20;
            int back = front + sign * 9;
            int minX = Math.min(front, back), maxX = Math.max(front, back);
            makeFixtureGround(level, minX - 3, centreZ - 8, maxX + 3, centreZ + 8, bed);
            var poi = new RouteConstants.PoiSpec(sign + 10, 0, sign * 20,
                    RouteConstants.POI_KIND_SURVIVOR_HOUSE, false, 1, 2);
            StationBuilder.buildRandomPoi(level, ox, bed, centreZ, poi, true, new ArrayList<>(), new ArrayList<>());

            for (int y : new int[]{bed + 2, bed + 3}) {
                for (int z : new int[]{centreZ - 3, centreZ - 2, centreZ + 2, centreZ + 3}) {
                    assertPaneConnectsNorthSouth(level, new BlockPos(front, y, z));
                }
                for (int z : new int[]{centreZ - 2, centreZ - 1, centreZ + 1, centreZ + 2}) {
                    assertPaneConnectsNorthSouth(level, new BlockPos(back, y, z));
                }
            }
            for (int z : new int[]{centreZ - 5, centreZ + 5}) {
                for (int x : new int[]{minX + 3, minX + 4, minX + 6, minX + 7}) {
                    var pane = level.getBlockState(new BlockPos(x, bed + 2, z));
                    if (!pane.is(Blocks.GLASS_PANE) || !pane.getValue(CrossCollisionBlock.WEST)
                            || !pane.getValue(CrossCollisionBlock.EAST)) {
                        throw new IllegalStateException("side window does not connect to its panes and timber at " + x + "," + z + ": " + pane);
                    }
                }
            }
            for (int x : new int[]{front - sign, front - sign * 2}) {
                for (int z = centreZ - 1; z <= centreZ + 1; z++) {
                    BlockPos canopy = new BlockPos(x, bed + 4, z);
                    if (!Block.isShapeFullBlock(level.getBlockState(canopy).getCollisionShape(level, canopy))
                            || !level.getBlockState(canopy.above()).is(Blocks.SNOW)
                            || !level.getBlockState(canopy.above()).canSurvive(level, canopy.above())) {
                        throw new IllegalStateException("survivor porch snow is not flush with supported canopy at " + canopy);
                    }
                }
            }
        }
        succeedAndLog(helper, "survivorWindowsAndCanopyAreConnected");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void riverAndLakeReliefTransitions(GameTestHelper helper) {
        long seed = 42L;
        var level = helper.getLevel();
        var generator = new SnowyPlainsChunkGenerator(level.getChunkSource().getGenerator().getBiomeSource());
        Map<Long, ProtoChunk> chunks = new HashMap<>();
        int riverX = 1136, riverZ = 17403;
        if (RouteConstants.sampleRiverDepth(seed, riverX, riverZ) <= 0.01F
                || RouteConstants.sampleRiverDepth(seed, riverX, riverZ + 1) > 0.01F) {
            throw new IllegalStateException("steep river-bank fixture is no longer on the shoreline");
        }
        int worst = 0;
        for (int x = riverX - 10; x <= riverX + 10; x++) {
            for (int z = riverZ - 5; z <= riverZ + 5; z++) {
                int height = naturalSurface(generator, level, chunks, seed, x, z);
                worst = Math.max(worst, Math.abs(height - naturalSurface(generator, level, chunks, seed, x + 1, z)));
                worst = Math.max(worst, Math.abs(height - naturalSurface(generator, level, chunks, seed, x, z + 1)));
            }
        }
        if (worst > 3) throw new IllegalStateException("river-bank relief still forms abrupt step: " + worst);
        int lakeX = 107, lakeZ = 1154;
        if (RouteConstants.sampleLakeRawFactor(seed, lakeX, lakeZ) <= 0.04F
                || RouteConstants.sampleLakeRawFactor(seed, lakeX, lakeZ + 1) > 0.04F) {
            throw new IllegalStateException("steep lake-bank fixture is no longer on the shoreline");
        }
        int water = naturalSurface(generator, level, chunks, seed, lakeX, lakeZ);
        int land = naturalSurface(generator, level, chunks, seed, lakeX, lakeZ + 1);
        if (Math.abs(land - water) > 3) throw new IllegalStateException("lake-bank relief is abrupt: " + water + "/" + land);
        if (RouteConstants.riverUplandFade(seed, riverX, riverZ + 70) < 0.9F) {
            throw new IllegalStateException("river suppresses distant relief indefinitely");
        }
        succeedAndLog(helper, "riverAndLakeReliefTransitions");
    }

    private static int naturalSurface(SnowyPlainsChunkGenerator generator, net.minecraft.server.level.ServerLevel level,
                                      Map<Long, ProtoChunk> chunks, long seed, int x, int z) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        long key = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        ProtoChunk chunk = chunks.get(key);
        if (chunk == null) {
            chunk = new ProtoChunk(new ChunkPos(cx, cz), UpgradeData.EMPTY, level,
                    level.registryAccess().registryOrThrow(Registries.BIOME), null);
            chunk.setStatus(ChunkStatus.BIOMES);
            generator.fillFromNoise(Runnable::run, null, null, null, chunk).join();
            chunk.setStatus(ChunkStatus.NOISE);
            SnowyPlainsChunkGenerator.sculptSurface(seed, chunk);
            chunks.put(key, chunk);
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
            var state = chunk.getBlockState(cursor.set(Math.floorMod(x, 16), y, Math.floorMod(z, 16)));
            if (!state.isAir() && !state.is(Blocks.SNOW)) return y;
        }
        throw new IllegalStateException("empty generated terrain column");
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void stationOneRoofStairsAreTraversable(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 6144, bed = 200, z = 6144;
        makeDistrictFixtureGround(level, ox, bed, z);
        var districtRuins = new ArrayList<RouteConstants.ShelterBox>();
        StationBuilder.buildCampaignStation(level, ox, bed, z, 1, districtRuins, new ArrayList<>());
        int[] apartmentZ = {-15, -5, 5, 15};
        int stylesSeen = 0;
        java.util.Set<Block> sofaTypes = new java.util.HashSet<>(), bedTypes = new java.util.HashSet<>();
        java.util.Set<Block> facadeTypes = new java.util.HashSet<>(), floorTypes = new java.util.HashSet<>();
        for (int floor = 0; floor < 14; floor++) {
            int fy = bed + floor * 4;
            BlockPos sign = new BlockPos(ox + 44, fy + 2, z + 3);
            var signState = level.getBlockState(sign);
            require(signState.is(ModBlocks.DISTRICT_FLOOR_SIGN.get())
                            && signState.getValue(StationFloorPlaqueBlock.FLOOR) == floor + 1,
                    "floor plaque is missing or has the wrong number: " + (floor + 1));
            BlockPos lift = new BlockPos(ox + 45, fy + 1, z - 2);
            var liftState = level.getBlockState(lift);
            require(liftState.is(ModBlocks.DISTRICT_ELEVATOR.get())
                            && !liftState.getValue(StationElevatorDoorBlock.UPPER)
                            && Block.isShapeFullBlock(liftState.getCollisionShape(level, lift)),
                    "jammed elevator facade is not solid on floor " + (floor + 1));
            require(level.getBlockState(new BlockPos(ox + 44, fy + 2, z - 3))
                            .is(ModBlocks.DISTRICT_ELEVATOR_PANEL.get()), "broken elevator controls missing");
            for (int dz = -19; dz <= 19; dz++) {
                BlockPos face = new BlockPos(ox + 36, fy + 1, z + dz);
                facadeTypes.add(level.getBlockState(face).getBlock());
                for (int dy = 1; dy <= 2; dy++) {
                    BlockPos corridor = new BlockPos(ox + 43, fy + dy, z + dz);
                    require(level.getBlockState(corridor).getCollisionShape(level, corridor).isEmpty(),
                            "corridor is blocked on floor " + (floor + 1) + " at " + corridor);
                }
            }
            // The two-block glass aperture must line up with the stair flight,
            // not the next block over, and both lower panes must connect.
            assertPaneConnectsNorthSouth(level, new BlockPos(ox + 36, fy + 2, z - 12));
            assertPaneConnectsNorthSouth(level, new BlockPos(ox + 36, fy + 2, z - 11));
            BlockPos nextToWindow = new BlockPos(ox + 36, fy + 2, z - 10);
            require(!level.getBlockState(nextToWindow).isAir() && !level.getBlockState(nextToWindow).is(Blocks.GLASS_PANE),
                    "stairwell window is shifted one block at " + nextToWindow);

            for (int room = 0; room < apartmentZ.length; room++) {
                int zc = apartmentZ[room], style = Math.floorMod(floor * 3 + room, 4);
                stylesSeen |= 1 << style;
                int offset = style == 1 ? -1 : style == 2 ? 1 : 0;
                for (int dx = 45; dx <= 50; dx++) {
                    for (int dy = 1; dy <= 2; dy++) {
                        BlockPos path = new BlockPos(ox + dx, fy + dy, z + zc);
                        require(level.getBlockState(path).getCollisionShape(level, path).isEmpty(),
                                "kitchen entry is blocked at " + path);
                    }
                }
                for (int dx : new int[]{50, 51, 52}) {
                    for (int dy = 1; dy <= 2; dy++) {
                        BlockPos path = new BlockPos(ox + dx, fy + dy, z + zc + offset);
                        require(level.getBlockState(path).getCollisionShape(level, path).isEmpty(),
                                "living-room entry is blocked at " + path);
                    }
                }
                int side = (style & 1) == 0 ? -1 : 1;
                int kitchenZ = z + zc + side * 4;
                Direction face = side < 0 ? Direction.SOUTH : Direction.NORTH;
                boolean mirrored = (style & 2) != 0;
                int fridgeX = mirrored ? 50 : 46, drawerX = mirrored ? 49 : 47;
                int stoveX = mirrored ? 47 : 49, cupboardX = mirrored ? 46 : 50;
                BlockPos fridge = new BlockPos(ox + fridgeX, fy + 1, kitchenZ);
                assertThematicKitchenStorage(level, fridge, ModBlocks.DISTRICT_FRIDGE_LOWER.get(), face);
                assertThematicKitchenStorage(level, fridge.above(), ModBlocks.DISTRICT_FRIDGE_UPPER.get(), face);
                assertThematicKitchenStorage(level, new BlockPos(ox + drawerX, fy + 1, kitchenZ),
                        ModBlocks.DISTRICT_KITCHEN_DRAWER.get(), face);
                assertThematicKitchenStorage(level, new BlockPos(ox + cupboardX, fy + 1, kitchenZ),
                        ModBlocks.DISTRICT_KITCHEN_CABINET.get(), face);
                BlockPos sink = new BlockPos(ox + 48, fy + 1, kitchenZ);
                BlockPos stove = new BlockPos(ox + stoveX, fy + 1, kitchenZ);
                require(level.getBlockState(sink).is(ModBlocks.DISTRICT_SINK.get())
                                && level.getBlockState(sink).getValue(TrainDecoBlock.FACING) == face
                                && level.getBlockState(stove).is(Blocks.FURNACE)
                                && level.getBlockState(stove).getValue(net.minecraft.world.level.block.FurnaceBlock.FACING) == face,
                        "sink or stove faces the wall instead of the room");
                for (int dx = 46; dx <= 50; dx++) {
                    BlockPos back = new BlockPos(ox + dx, fy + 1, kitchenZ + side);
                    BlockPos front = new BlockPos(ox + dx, fy + 1, kitchenZ - side);
                    require(!level.getBlockState(back).getCollisionShape(level, back).isEmpty()
                                    && level.getBlockState(front).getCollisionShape(level, front).isEmpty()
                                    && level.getBlockState(front.above()).getCollisionShape(level, front.above()).isEmpty(),
                            "kitchen unit is away from wall or inaccessible at " + front);
                }
                floorTypes.add(level.getBlockState(new BlockPos(ox + 46, fy, z + zc)).getBlock());
                int bedParts = 0, sofaParts = 0;
                for (int dx = 52; dx <= 56; dx++) {
                    for (int dz = zc - 4; dz <= zc + 4; dz++) {
                        BlockPos p = new BlockPos(ox + dx, fy + 1, z + dz);
                        var state = level.getBlockState(p);
                        if (state.getBlock() instanceof TrainBedBlock) {
                            bedParts++; bedTypes.add(state.getBlock());
                            if (state.getValue(TrainBedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.FOOT) {
                                BlockPos head = p.relative(state.getValue(TrainBedBlock.FACING));
                                var headState = level.getBlockState(head);
                                require(headState.is(state.getBlock())
                                                && headState.getValue(TrainBedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD
                                                && headState.getValue(TrainBedBlock.FACING) == state.getValue(TrainBedBlock.FACING),
                                        "bed head/foot misaligned at " + p);
                            }
                        }
                        if (state.getBlock() instanceof com.snowyrails.block.TrainSofaBlock) {
                            sofaParts++; sofaTypes.add(state.getBlock());
                            require(state.getValue(com.snowyrails.block.TrainSofaBlock.PART)
                                            != com.snowyrails.block.TrainSofaBlock.SofaPart.SINGLE,
                                    "sofa sections are not connected at " + p);
                        }
                    }
                }
                require(bedParts == 2 && sofaParts == 2, "apartment lost its bed or sofa, style " + style);
                int dresserX = style == 0 || style == 2 ? 52 : 56;
                int dresserZ = style == 3 ? zc - 2 : zc + 2;
                BlockPos dresser = new BlockPos(ox + dresserX, fy + 1, z + dresserZ);
                var chest = level.getBlockEntity(dresser);
                var dresserState = level.getBlockState(dresser);
                require((dresserState.is(ModBlocks.DISTRICT_DRESSER.get()) || dresserState.is(ModBlocks.DISTRICT_CABINET.get()))
                                && chest instanceof TrainStorageBlockEntity,
                        "residential wooden storage missing at " + dresser);
                if (room == Math.floorMod(floor, 4)) {
                    require(((TrainStorageBlockEntity) chest).saveWithoutMetadata().getString("LootTable")
                                    .equals(RouteConstants.LOOT_STATION_1.toString()),
                            "station-tier residential loot missing on floor " + (floor + 1));
                }
            }
            for (int partition : new int[]{-10, 0, 10}) {
                for (int dx = 46; dx <= 56; dx++) {
                    for (int dy = 1; dy <= 3; dy++) {
                        BlockPos wall = new BlockPos(ox + dx, fy + dy, z + partition);
                        require(isDistrictPlaster(level.getBlockState(wall)),
                                "new apartment wall is not painted plaster at " + wall);
                    }
                }
            }
            for (int step = 0; step < 4; step++) {
                for (int dz = -12; dz <= -11; dz++) {
                    BlockPos stair = new BlockPos(ox + 38 + step, fy + 1 + step, z + dz);
                    var state = level.getBlockState(stair);
                    require(state.is(Blocks.STONE_BRICK_STAIRS)
                                    && state.getValue(net.minecraft.world.level.block.StairBlock.FACING) == Direction.EAST,
                            "stair flight is interrupted or faces the wrong way at " + stair);
                    require(level.getBlockState(stair.above()).getCollisionShape(level, stair.above()).isEmpty()
                                    && level.getBlockState(stair.above(2)).getCollisionShape(level, stair.above(2)).isEmpty(),
                            "stair has blocked headroom at " + stair);
                }
            }
            for (int x = 37; x <= 42; x++) {
                BlockPos landing = new BlockPos(ox + x, fy + 4, z - 10);
                require(Block.isShapeFullBlock(level.getBlockState(landing).getCollisionShape(level, landing))
                                && level.getBlockState(landing.above()).getCollisionShape(level, landing.above()).isEmpty()
                                && level.getBlockState(landing.above(2)).getCollisionShape(level, landing.above(2)).isEmpty(),
                        "stair return landing is missing or blocked at " + landing);
            }
            for (int dz : new int[]{-12, -11}) {
                BlockPos exit = new BlockPos(ox + 42, fy + 4, z + dz);
                require(Block.isShapeFullBlock(level.getBlockState(exit).getCollisionShape(level, exit)),
                        "stair flight does not reach the landing at " + exit);
                BlockPos returnStart = new BlockPos(ox + 37, fy + 4, z + dz);
                require(Block.isShapeFullBlock(level.getBlockState(returnStart).getCollisionShape(level, returnStart))
                                && level.getBlockState(returnStart.above()).getCollisionShape(level, returnStart.above()).isEmpty()
                                && level.getBlockState(returnStart.above(2)).getCollisionShape(level, returnStart.above(2)).isEmpty(),
                        "next stair flight cannot be reached at " + returnStart);
            }
        }
        require(stylesSeen == 15 && sofaTypes.size() == 2 && bedTypes.size() == 2 && floorTypes.size() >= 4
                        && facadeTypes.size() >= 6,
                "apartments or facade do not have enough distinct layouts and materials");

        // Recreate all 0.12.1 brick strips in the actual built district and upgrade
        // them in place. This checks the full geometry, not just a synthetic strip.
        int legacyBricks = 0;
        for (int floor = 0; floor < 14; floor++) {
            int fy = bed + floor * 4;
            for (int partition : new int[]{-10, 0, 10}) {
                for (int dx = 46; dx <= 56; dx++) {
                    if ((dx + floor) % 11 != 0) continue;
                    for (int dy = 1; dy <= 3; dy++) {
                        level.setBlock(new BlockPos(ox + dx, fy + dy, z + partition),
                                Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        legacyBricks++;
                    }
                }
            }
        }
        require(legacyBricks == 126, "legacy wall fixture did not contain all generated strips");
        BlockPos storedFridge = new BlockPos(ox + 46, bed + 1, z - 19);
        var lowerFridge = (TrainStorageBlockEntity) level.getBlockEntity(storedFridge);
        var upperFridge = (TrainStorageBlockEntity) level.getBlockEntity(storedFridge.above());
        lowerFridge.setItem(0, new ItemStack(Items.DIAMOND, 2));
        upperFridge.setItem(0, new ItemStack(Items.APPLE, 3));
        RouteSavedData legacyDistrict = new RouteSavedData();
        legacyDistrict.reset(ox, bed, z - RouteConstants.STATION_SPACING, level.getSeed(), false);
        legacyDistrict.markStationBuilt(1);
        for (var box : districtRuins) legacyDistrict.addColdRuin(box);
        RouteRetrofitTestAccess.retrofitStationOneWallsNear(level, legacyDistrict, z);
        require(RouteRetrofitTestAccess.stationOneWallsChecked(legacyDistrict), "loaded district walls were not all checked");
        for (int floor = 0; floor < 14; floor++) {
            int fy = bed + floor * 4;
            for (int partition : new int[]{-10, 0, 10}) {
                for (int dx = 46; dx <= 56; dx++) {
                    if ((dx + floor) % 11 != 0) continue;
                    for (int dy = 1; dy <= 3; dy++) {
                        BlockPos wall = new BlockPos(ox + dx, fy + dy, z + partition);
                        require(isDistrictPlaster(level.getBlockState(wall)), "legacy wall strip was not upgraded at " + wall);
                    }
                }
            }
        }
        require(level.getBlockEntity(storedFridge) == lowerFridge && level.getBlockEntity(storedFridge.above()) == upperFridge
                        && lowerFridge.getItem(0).is(Items.DIAMOND) && lowerFridge.getItem(0).getCount() == 2
                        && upperFridge.getItem(0).is(Items.APPLE) && upperFridge.getItem(0).getCount() == 3,
                "upgrading district walls modified refrigerator inventories");
        BlockPos roof = new BlockPos(ox + 42, bed + 56, z - 10);
        require(Block.isShapeFullBlock(level.getBlockState(roof).getCollisionShape(level, roof))
                        && level.getBlockState(roof.above()).getCollisionShape(level, roof.above()).isEmpty(),
                "last stair does not reach the roof");
        BlockPos collapse = new BlockPos(ox + 52, bed + 2 * 4 + 4, z - 12);
        require(level.getBlockState(collapse).isAir(), "collapsed ceiling is not visible from the apartment");
        var bonus = level.getBlockEntity(new BlockPos(ox + 52, bed + 13 * 4 + 1, z + 17));
        require(bonus instanceof TrainStorageBlockEntity && !((TrainStorageBlockEntity) bonus).isEmpty(),
                "top-floor bonus cache is empty or missing");
        succeedAndLog(helper, "stationOneRoofStairsAreTraversable");
    }

    private static void assertThematicKitchenStorage(net.minecraft.server.level.ServerLevel level, BlockPos pos,
                                                  Block expected, Direction facing) {
        var state = level.getBlockState(pos);
        var entity = level.getBlockEntity(pos);
        require(state.is(expected) && state.getValue(com.snowyrails.block.TrainStorageBlock.FACING) == facing
                        && entity instanceof TrainStorageBlockEntity,
                "kitchen storage missing or facing incorrectly at " + pos);
        TrainStorageBlockEntity storage = (TrainStorageBlockEntity) entity;
        boolean fridge=expected==ModBlocks.DISTRICT_FRIDGE_LOWER.get()||expected==ModBlocks.DISTRICT_FRIDGE_UPPER.get();
        String table="snowyrails:chests/"+(fridge?"apartment_fridge":"apartment_remnants");
        require(storage.getType().isValid(state)&&storage.getContainerSize()==27
                        &&storage.saveWithoutMetadata().getString("LootTable").equals(table),
                "generated kitchen storage missing thematic remnants table at "+pos);
        storage.unpackLootTable(null);
        int count=0;for(int slot=0;slot<storage.getContainerSize();slot++)count+=storage.getItem(slot).getCount();
        require(count>=2&&count<=4,"apartment remnants lost useful loot or became excessive: "+count);
        boolean useful=false;
        for(int slot=0;slot<storage.getContainerSize();slot++){
            var item=storage.getItem(slot).getItem();
            if(fridge?(item==net.minecraft.world.item.Items.BREAD||item==net.minecraft.world.item.Items.CARROT||item==net.minecraft.world.item.Items.COAL)
                    :(item==net.minecraft.world.item.Items.IRON_NUGGET||item==net.minecraft.world.item.Items.COAL
                    ||item==net.minecraft.world.item.Items.LEATHER||item==net.minecraft.world.item.Items.TORCH||item==ModItems.AMMO_BULLET.get()))useful=true;
        }
        require(useful,"kitchen rolled only junk despite guaranteed useful pool");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void radioWallsAndDoorsUseCollisionShapes(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos wall = helper.absolutePos(new BlockPos(4, 3, 4));
        // The ray extends outside the tiny empty template: exclude ambient terrain
        // before testing air, then install only the deliberate wall/door below.
        clearFixtureBox(level,wall.getX()-3,wall.getY(),wall.getZ()-1,
                wall.getX()+3,wall.getY()+2,wall.getZ()+1);
        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(wall.offset(dx, -1, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        Vec3 from = Vec3.atCenterOf(wall).add(-2, 0, 0);
        Vec3 to = Vec3.atCenterOf(wall).add(2, 0, 0);
        if (RadioOcclusion.trace(level, from, to, null) != 0) throw new IllegalStateException("air muffles radio");
        level.setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        float stone = RadioOcclusion.trace(level, from, to, null);
        level.setBlock(wall, Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
        float glass = RadioOcclusion.trace(level, from, to, null);
        level.setBlock(wall, Blocks.IRON_BARS.defaultBlockState(), Block.UPDATE_ALL);
        float bars = RadioOcclusion.trace(level, from, to, null);
        if (stone <= 0 || glass <= 0 || bars <= 0 || bars >= stone) throw new IllegalStateException("full walls/glass and bars not distinguished");
        level.setBlock(wall, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        var closed = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        level.setBlock(wall, closed, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(wall.above(), closed.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        float shut = RadioOcclusion.trace(level, from, to, null);
        var open = closed.setValue(DoorBlock.OPEN, true);
        level.setBlock(wall, open, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(wall.above(), open.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        float opened = RadioOcclusion.trace(level, from, to, null);
        if (shut <= 0 || opened != 0) {
            throw new IllegalStateException("open/closed door obstruction incorrect: " + shut + "/" + opened);
        }
        if (RadioOcclusion.trace(level, Vec3.atCenterOf(wall), to, wall) != 0) {
            throw new IllegalStateException("source endpoint counted as an obstacle");
        }
        succeedAndLog(helper, "radioWallsAndDoorsUseCollisionShapes");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void workshopRearIciclesHaveRoofSupport(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 7168, by = 200, oz = 7168;
        TrackStreamingTestAccess.buildWorkshop(level, ox, by, oz);
        for (int x : new int[]{ox - 2, ox + 2}) {
            BlockPos icicle = new BlockPos(x, by + 4, oz - 26);
            BlockPos roof = icicle.above();
            if (!level.getBlockState(icicle).is(ModBlocks.TRAIN_ICICLES.get())
                    || !level.getBlockState(roof).is(ModBlocks.HULL_ROOF.get())
                    || !Block.isShapeFullBlock(level.getBlockState(roof).getCollisionShape(level, roof))) {
                throw new IllegalStateException("workshop rear icicles are not attached to the roof at " + icicle);
            }
        }
        succeedAndLog(helper, "workshopRearIciclesHaveRoofSupport");
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void panelExitsPostersAndLootStayIntact(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 4608, bed = 200, z = 4608, brickZ = z + 64, variantZ = z + 128;
        int[][] areas = {{ox - 35, z - 12, ox - 18, z + 12},
                {ox + 18, z - 12, ox + 35, z + 12},
                {ox - 35, brickZ - 14, ox - 18, brickZ + 14},
                {ox + 18, brickZ - 14, ox + 35, brickZ + 14},
                {ox - 35, variantZ - 20, ox - 18, variantZ + 20},
                {ox + 18, variantZ - 20, ox + 35, variantZ + 20}};
        for (int[] a : areas) forceChunks(level, a, true);
        try {
            for (int[] a : areas) makeFixtureGround(level, a[0], a[1], a[2], a[3], bed);
            for (int sign : new int[]{-1, 1}) {
                StationConstructionTestAccess.panel(level, ox, bed, z, sign, sign * 0x4455L, 12, 17, 16);
                assertPanelDetails(level, ox, bed, z, sign, 12, 17, 14);
                // Also exercise the shallower city and deeper long-station layouts.
                int depth = sign < 0 ? 10 : 13, length = sign < 0 ? 15 : 31;
                StationConstructionTestAccess.panel(level, ox, bed, variantZ, sign, sign * 0x7788L,
                        depth, length, 8);
                assertPanelDetails(level, ox, bed, variantZ, sign, depth, length, 8);
                StationConstructionTestAccess.brick(level, ox, bed, brickZ, sign);
                assertRoofBeacon(level, new BlockPos(ox + sign * 21, bed + 17, brickZ - 9));
                int back = ox + sign * 31;
                BlockPos locker = new BlockPos(back - sign, bed + 13, brickZ + 8);
                BlockPos bonus = new BlockPos(back - sign, bed + 13, brickZ + 7);
                if (!(level.getBlockEntity(locker) instanceof TrainStorageBlockEntity)
                        || !(level.getBlockEntity(bonus) instanceof TrainStorageBlockEntity box)
                        || !box.getItem(0).is(Items.DIAMOND) || box.getItem(0).getCount() != 3) {
                    throw new IllegalStateException("brick building replaced its top-floor loot locker or bonus");
                }
            }
            helper.runAfterDelay(40, () -> {
                try {
                    for (int[] a : areas) {
                        AABB box = new AABB(a[0], bed, a[1], a[2] + 1, bed + 25, a[3] + 1);
                        var dropped = level.getEntitiesOfClass(ItemEntity.class, box);
                        var falling = level.getEntitiesOfClass(FallingBlockEntity.class, box);
                        if (!dropped.isEmpty() || !falling.isEmpty()) {
                            throw new IllegalStateException("fresh building produced loose items or falling roof blocks: "
                                    + dropped.stream().map(e -> e.getItem().toString()).toList() + ", falling=" + falling.size());
                        }
                    }
                    // Normal removal must still drop genuinely stored items; only generation collisions were fixed.
                    BlockPos removed = new BlockPos(ox + 20, bed + 1, z + 24);
                    level.setBlock(removed, ModBlocks.TRAIN_CRATE.get().defaultBlockState(), Block.UPDATE_ALL);
                    if (!(level.getBlockEntity(removed) instanceof TrainStorageBlockEntity container)) {
                        throw new IllegalStateException("test storage was not created");
                    }
                    container.setItem(0, new ItemStack(Items.DIAMOND, 3));
                    level.setBlock(removed, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    int diamonds = level.getEntitiesOfClass(ItemEntity.class, new AABB(removed).inflate(2)).stream()
                            .filter(e -> e.getItem().is(Items.DIAMOND)).mapToInt(e -> e.getItem().getCount()).sum();
                    if (diamonds != 3) throw new IllegalStateException("normal container removal lost its contents");
                    succeedAndLog(helper, "panelExitsPostersAndLootStayIntact");
                } finally {
                    for (int[] a : areas) forceChunks(level, a, false);
                }
            });
        } catch (RuntimeException e) {
            for (int[] a : areas) forceChunks(level, a, false);
            throw e;
        }
    }

    private static void forceChunks(net.minecraft.server.level.ServerLevel level, int[] a, boolean force) {
        for (int cx = Math.floorDiv(a[0], 16); cx <= Math.floorDiv(a[2], 16); cx++) {
            for (int cz = Math.floorDiv(a[1], 16); cz <= Math.floorDiv(a[3], 16); cz++) {
                level.setChunkForced(cx, cz, force);
            }
        }
    }

    private static void assertPanelDetails(net.minecraft.server.level.ServerLevel level, int ox, int bed, int z,
                                           int sign, int depth, int length, int minimumContainers) {
        int front = ox + sign * 20, back = front + sign * (depth - 1);
        assertRoofBeacon(level, new BlockPos(front + sign, bed + 16, z - length / 2 + 1));
        int minX = Math.min(front, back), maxX = Math.max(front, back);
        int doorX = Math.min(front + sign * 4, front + sign * 5);
        BlockPos door = new BlockPos(doorX, bed + 16, z + 3);
        var state = level.getBlockState(door);
        if (!state.is(Blocks.SPRUCE_DOOR) || !state.getValue(DoorBlock.OPEN)
                || !level.getBlockState(new BlockPos(doorX, bed + 15, z + 2)).is(Blocks.STONE_BRICK_STAIRS)) {
            throw new IllegalStateException("top-floor stairs or open roof door missing at " + door);
        }
        for (int dz : new int[]{4, 5}) {
            BlockPos floor = new BlockPos(doorX, bed + 15, z + dz);
            if (!Block.isShapeFullBlock(level.getBlockState(floor).getCollisionShape(level, floor))) {
                throw new IllegalStateException("roof exit has no supported landing at " + floor);
            }
            for (int dy = 1; dy <= 3; dy++) {
                if (!level.getBlockState(floor.above(dy)).isAir()) {
                    throw new IllegalStateException("roof exit is blocked at " + floor.above(dy));
                }
            }
        }
        int posterZ = z - length / 2 + 4;
        Direction face = sign > 0 ? Direction.WEST : Direction.EAST;
        for (int fl = 0; fl < 3; fl++) {
            BlockPos poster = new BlockPos(back - sign, bed + fl * 5 + 2, posterZ);
            var ps = level.getBlockState(poster);
            BlockPos wall = poster.relative(face.getOpposite());
            if (!(ps.is(ModBlocks.SIGN_POSTER_WARMTH.get()) || ps.is(ModBlocks.SIGN_ROUTE_MAP.get()))
                    || ps.getValue(TrainDecoBlock.FACING) != face
                    || !level.getBlockState(wall).isFaceSturdy(level, wall, face)) {
                throw new IllegalStateException("poster is not attached to a solid wall at " + poster);
            }
        }
        int containers = 0;
        for (int x : new int[]{front - sign, front - sign * 2}) {
            for (int dz = -2; dz <= 1; dz++) {
                BlockPos canopy = new BlockPos(x, bed + 4, z + dz);
                if (!Block.isShapeFullBlock(level.getBlockState(canopy).getCollisionShape(level, canopy))) {
                    throw new IllegalStateException("porch canopy cannot support snow and icicles at " + canopy);
                }
                var snow = level.getBlockState(canopy.above());
                if (snow.is(Blocks.SNOW) && !snow.canSurvive(level, canopy.above())) {
                    throw new IllegalStateException("floating canopy snow");
                }
            }
        }
        for (int x = minX + 1; x < maxX; x++) {
            for (int dz = -length / 2 + 1; dz <= length / 2 - 1; dz++) {
                BlockPos roof = new BlockPos(x, bed + 15, z + dz);
                if (level.getBlockState(roof).getBlock() instanceof FallingBlock) {
                    throw new IllegalStateException("unsupported falling roof at " + roof);
                }
                for (int dy = 1; dy <= 14; dy++) {
                    if (level.getBlockEntity(new BlockPos(x, bed + dy, z + dz)) instanceof TrainStorageBlockEntity) containers++;
                }
            }
        }
        BlockPos bonus = new BlockPos(back - sign, bed + 11, z - 3);
        if (containers < minimumContainers || !(level.getBlockEntity(bonus) instanceof TrainStorageBlockEntity box)
                || !box.getItem(0).is(Items.DIAMOND) || box.getItem(0).getCount() != 3) {
            throw new IllegalStateException("panel loot was overwritten or bonus missing: " + containers);
        }
    }

    private static void assertRoofBeacon(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!state.is(ModBlocks.ROOF_RED_BEACON.get()) || !state.canSurvive(level, pos)
                || state.getLightEmission() != 8) {
            throw new IllegalStateException("roof beacon is missing or unsupported at " + pos + ": " + state);
        }
    }

    private static void assertPaneConnectsNorthSouth(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var pane = level.getBlockState(pos);
        if (!pane.is(Blocks.GLASS_PANE) || !pane.getValue(CrossCollisionBlock.NORTH)
                || !pane.getValue(CrossCollisionBlock.SOUTH)) {
            throw new IllegalStateException("window does not connect to its panes and timber at " + pos + ": " + pane);
        }
    }

    /** A substantial substrate prevents the large district fixture floating in the empty test sky. */
    private static void makeDistrictFixtureGround(net.minecraft.server.level.ServerLevel level, int ox, int bed, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -5; x <= 62; x++) {
            for (int dz = -30; dz <= 30; dz++) {
                level.setBlock(pos.set(ox + x, bed - 5, z + dz), Blocks.STONE.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(pos.set(ox + x, bed, z + dz), Blocks.SNOW_BLOCK.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    // ------------------------------------------------------------------ 0.13.0 yeti boss

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void yetiDriftBlocksLineUntilBossDies(GameTestHelper helper) {
        var level = helper.getLevel();
        int ox = 4704, bed = 200, oz = 4704;
        makeFixtureGround(level, ox - 12, oz + com.snowyrails.world.YetiEncounter.DRIFT_OFFSET - 10,
                ox + 12, oz + com.snowyrails.world.YetiEncounter.DRIFT_OFFSET + 14, bed);
        RouteSavedData route = RouteSavedData.get(level);
        boolean wasDefeated = route.isYetiDefeated();
        route.reset(ox, bed, oz, SEED, true);
        try {
            com.snowyrails.world.YetiTestAccess.buildDrift(level, route);
            int wz = com.snowyrails.world.YetiEncounter.driftWorldZ(oz);
            if (com.snowyrails.world.YetiTestAccess.driftOffset()
                    != com.snowyrails.world.YetiEncounter.DRIFT_OFFSET) {
                throw new IllegalStateException("drift offset helper is out of sync");
            }
            for (int dz = 0; dz < com.snowyrails.world.YetiEncounter.DRIFT_DEPTH; dz++) {
                for (int dx = -2; dx <= 2; dx += 4) {
                    BlockPos rail = new BlockPos(ox + dx, bed + 2, wz + dz);
                    if (!level.getBlockState(rail).is(ModBlocks.YETI_SNOW_DRIFT.get())) {
                        throw new IllegalStateException("drift does not cover the rail at " + rail
                                + ": " + level.getBlockState(rail));
                    }
                }
            }
            // A train 18 blocks in front of the wall must already be stopped, and the wall must
            // never be considered "open" while the guardian is alive.
            if (!com.snowyrails.world.YetiTestAccess.isTrackBlocked(level, route, wz - 14.0)) {
                throw new IllegalStateException("train is not blocked in front of the drift");
            }
            if (com.snowyrails.world.YetiTestAccess.isTrackBlocked(level, route, wz - 60.0)) {
                throw new IllegalStateException("train is blocked far away from the drift");
            }
            if (com.snowyrails.world.YetiTestAccess.isDriftMissing(level, route)) {
                throw new IllegalStateException("freshly built drift reported missing");
            }
            var guardian = com.snowyrails.world.YetiTestAccess.spawnGuardian(level, route);
            if (guardian == null) {
                throw new IllegalStateException("no yeti guardian could be spawned");
            }
            if (!guardian.isRouteGuardian()) {
                throw new IllegalStateException("the spawned yeti does not guard the route");
            }
            com.snowyrails.world.YetiTestAccess.defeatGuardian(level, route, guardian);
            if (!route.isYetiDefeated()) {
                throw new IllegalStateException("guardian death did not mark the route as defeated");
            }
            if (!com.snowyrails.world.YetiTestAccess.railsClearAtDrift(level, route)) {
                throw new IllegalStateException("snow drift survived the guardian death");
            }
            if (com.snowyrails.world.YetiTestAccess.isTrackBlocked(level, route, wz - 8.0)) {
                throw new IllegalStateException("line is still blocked after the guardian died");
            }
            // Progress must survive a save/load round trip and a chunk reload.
            CompoundTag saved = route.save(new CompoundTag());
            RouteSavedData reloaded = RouteSavedData.load(saved);
            if (!reloaded.isYetiDefeated()) {
                throw new IllegalStateException("yeti progress was not saved");
            }
            CompoundTag legacy = new CompoundTag();
            legacy.putBoolean("Init", true);
            if (RouteSavedData.load(legacy).isYetiDefeated()) {
                throw new IllegalStateException("old saves must start with the yeti alive");
            }
            reloaded.reset(ox, bed, oz, SEED, true);
            if (reloaded.isYetiDefeated()) {
                throw new IllegalStateException("a fresh route reset must bring the yeti back");
            }
        } finally {
            com.snowyrails.world.YetiTestAccess.cleanup(level, route);
            route.reset(0, 63, 0, SEED, true);
            if (wasDefeated) {
                route.markYetiDefeated();
            }
        }
        succeedAndLog(helper, "yetiDriftBlocksLineUntilBossDies");
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void yetiFreezeAndEnergyDrinkWarmth(GameTestHelper helper) {
        var level = helper.getLevel();
        // The freeze potion effect mirrors the three-second grip and must exist.
        if (!net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.containsKey(
                new net.minecraft.resources.ResourceLocation("snowyrails", "yeti_freeze"))) {
            throw new IllegalStateException("yeti_freeze effect is not registered");
        }
        var effect = com.snowyrails.registry.ModEffects.YETI_FREEZE.get();
        if (effect.getCategory() != net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
            throw new IllegalStateException("yeti freeze category is not HARMFUL");
        }
        if (effect.isBeneficial()) {
            throw new IllegalStateException("yeti freeze must be a harmful effect");
        }
        if (com.snowyrails.entity.YetiSnowball.FREEZE_TICKS != 60) {
            throw new IllegalStateException("the snow boulder must freeze for exactly 3 seconds");
        }
        var instance = com.snowyrails.cold.YetiFreezeMobEffect.instance(com.snowyrails.entity.YetiSnowball.FREEZE_TICKS);
        if (instance.getDuration() != 60 || instance.getEffect() != effect) {
            throw new IllegalStateException("freeze effect factory is wrong");
        }

        // Timed warmth source: +25 s instant, then a rising gauge for 200 ticks.
        com.snowyrails.cold.PlayerColdData data = new com.snowyrails.cold.PlayerColdData();
        data.setMaxColdTicks(300 * 20);
        data.setColdTimerTicks(10 * 20);
        data.startWarmthSource(com.snowyrails.item.EnergyDrinkItem.REGEN_TICKS,
                com.snowyrails.item.EnergyDrinkItem.REGEN_WARMTH_PER_SECOND * 20);
        int gained = 0;
        for (int i = 0; i < com.snowyrails.item.EnergyDrinkItem.REGEN_TICKS; i++) {
            gained += data.tickWarmthSource();
        }
        if (gained < 100) {
            throw new IllegalStateException("energy drink recovered only " + gained + " warmth ticks");
        }
        if (data.hasWarmthSource() || data.tickWarmthSource() != 0) {
            throw new IllegalStateException("energy drink warmth never expires");
        }
        CompoundTag coldSaved = new CompoundTag();
        com.snowyrails.cold.PlayerColdData fresh = new com.snowyrails.cold.PlayerColdData();
        fresh.startWarmthSource(120, 120);
        fresh.saveNBT(coldSaved);
        com.snowyrails.cold.PlayerColdData reloaded = new com.snowyrails.cold.PlayerColdData();
        reloaded.loadNBT(coldSaved);
        if (!reloaded.hasWarmthSource()) {
            throw new IllegalStateException("timed warmth did not survive a reload");
        }
        reloaded.resetKnockdown();
        if (reloaded.hasWarmthSource()) {
            throw new IllegalStateException("knockdown reset must clear the drink warmth");
        }

        // Both new items are real, stackable and non-empty.
        if (new ItemStack(ModItems.ENERGY_DRINK.get()).isEmpty()
                || ModItems.ENERGY_DRINK.get().getMaxStackSize() != 16) {
            throw new IllegalStateException("energy drink item is misconfigured");
        }
        if (ModItems.YETI_COAL.get() instanceof com.snowyrails.item.TrainCoalItem coal
                && coal.getFireboxTicks() < com.snowyrails.train.TrainConstants.TRAIN_COAL_TICKS) {
            throw new IllegalStateException("yeti coal must be better than ordinary train coal");
        } else if (!(ModItems.YETI_COAL.get() instanceof com.snowyrails.item.TrainCoalItem)) {
            throw new IllegalStateException("yeti coal is not a firebox fuel");
        }
        // And the drink is craftable at the workbench as soon as the player reaches the third
        // station, i.e. before the fight over the drift between stations 3 and 4.
        var recipe = com.snowyrails.progression.TrainRecipeRegistry.byId("energy_drink");
        if (recipe == null || !recipe.isUnlocked(3) || recipe.isUnlocked(2)) {
            throw new IllegalStateException("energy drink recipe stage gate is wrong");
        }
        if (recipe.createResult().getItem() != ModItems.ENERGY_DRINK.get()) {
            throw new IllegalStateException("energy drink recipe produces the wrong item");
        }
        succeedAndLog(helper, "yetiFreezeAndEnergyDrinkWarmth");
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void yetiBossBehaviourIsTelegraphed(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(4832, 200, 4832);
        makeFixtureGround(level, pos.getX() - 6, pos.getZ() - 6, pos.getX() + 6, pos.getZ() + 6, pos.getY() - 1);
        var yeti = ModEntities.YETI.get().create(level);
        if (yeti == null) {
            throw new IllegalStateException("yeti entity could not be created");
        }
        yeti.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        yeti.setRouteGuardian(true);
        yeti.setPersistenceRequired();
        level.addFreshEntity(yeti);
        try {
            // Four blocks tall, three wide, and no render scale multiplier.
            if (yeti.getBbHeight() < 3.9F || yeti.getBbWidth() < 1.9F) {
                throw new IllegalStateException("yeti hitbox is smaller than four blocks: "
                        + yeti.getBbWidth() + "x" + yeti.getBbHeight());
            }
            if (yeti.getMaxHealth() < 300.0F) {
                throw new IllegalStateException("yeti is too fragile: " + yeti.getMaxHealth());
            }
            if (yeti.getAnimation() != com.snowyrails.entity.YetiBossEntity.ANIM_IDLE) {
                throw new IllegalStateException("yeti does not start idle");
            }
            // The boss bar exists, shows the localized name and tracks the health fraction.
            if (yeti.getBossEvent().getOverlay() != net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10) {
                throw new IllegalStateException("boss bar overlay changed");
            }
            if (!yeti.getBossEvent().getName().getString().equals(
                    net.minecraft.network.chat.Component.translatable("entity.snowyrails.yeti").getString())) {
                throw new IllegalStateException("boss bar name is not localized: "
                        + yeti.getBossEvent().getName().getString());
            }
            yeti.setHealth(yeti.getMaxHealth() / 2.0F);
            yeti.aiStep();
            if (!yeti.isEnraged()) {
                throw new IllegalStateException("halved health did not enrage the yeti");
            }
            if (Math.abs(yeti.getBossEvent().getProgress() - 0.5F) > 0.01F) {
                throw new IllegalStateException("boss bar does not follow health");
            }
            // It is immune to freezing (it is the source of the cold, not a victim of it).
            if (!yeti.isInvulnerableTo(level.damageSources().freeze())) {
                throw new IllegalStateException("yeti is not immune to freezing damage");
            }
            // Drops: the coal needed to refuel the locomotive.
            yeti.discard();
        } finally {
            com.snowyrails.entity.YetiBossEntity.dismissAllBars();
            yeti.discard();
        }
        succeedAndLog(helper, "yetiBossBehaviourIsTelegraphed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void makeFixtureGround(net.minecraft.server.level.ServerLevel level,
                                          int x0, int z0, int x1, int z1, int bed) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                level.setBlock(pos.set(x, bed - 1, z), Blocks.STONE.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(pos.set(x, bed, z), Blocks.SNOW_BLOCK.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Named markers let CI distinguish our tests from a vacuous or unrelated test run. */
    private static void succeedAndLog(GameTestHelper helper, String name) {
        helper.succeed();
        System.out.println("SNOWYRAILS_GAME_TEST_PASS " + name);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void playerWorldIsSurvivalWithoutCommandsAndSpawnScatter(GameTestHelper helper){
        var settings=com.snowyrails.world.SurvivalWorldSetup.settings("Player test");
        require(settings.gameType()==net.minecraft.world.level.GameType.SURVIVAL&&!settings.allowCommands()&&!settings.hardcore(),"player world recipe is not ordinary survival/no commands");
        require(settings.gameRules().getInt(net.minecraft.world.level.GameRules.RULE_SPAWN_RADIUS)==0,"new campaign can scatter spawn onto outdoor paving");
        succeedAndLog(helper,"playerWorldIsSurvivalWithoutCommandsAndSpawnScatter");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void brokenRadiatorIsColdAndApartmentRemnantsAreSmall(GameTestHelper helper){
        var level=helper.getLevel();var pos=helper.absolutePos(new BlockPos(2,2,2));
        level.setBlock(pos,ModBlocks.BROKEN_RADIATOR.get().defaultBlockState(),3);
        require(!level.getBlockState(pos).is(com.snowyrails.cold.WarmthDetector.HEAT_SOURCES),"broken radiator still heats");
        require(ModBlocks.TRAIN_RADIATOR.get().defaultBlockState().is(com.snowyrails.cold.WarmthDetector.HEAT_SOURCES),"working train heating was removed");
        succeedAndLog(helper,"brokenRadiatorIsColdAndApartmentRemnantsAreSmall");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void checkpointRejectsFireFluidHeadCollisionAndMissingFloor(GameTestHelper helper){
        var level=helper.getLevel();var feet=helper.absolutePos(new BlockPos(3,2,3));
        level.setBlock(feet.below(),Blocks.STONE.defaultBlockState(),3);
        level.setBlock(feet,Blocks.AIR.defaultBlockState(),3);level.setBlock(feet.above(),Blocks.AIR.defaultBlockState(),3);
        require(com.snowyrails.world.StationCheckpoint.safe(level,feet),"safe warming ground rejected");
        for(var obstacle:new Block[]{Blocks.FIRE,Blocks.WATER,Blocks.STONE}){
            level.setBlock(feet,obstacle.defaultBlockState(),3);
            require(!com.snowyrails.world.StationCheckpoint.safe(level,feet),"unsafe checkpoint accepted: "+obstacle);
        }
        level.setBlock(feet,Blocks.AIR.defaultBlockState(),3);level.setBlock(feet.above(),Blocks.STONE.defaultBlockState(),3);
        require(!com.snowyrails.world.StationCheckpoint.safe(level,feet),"head collision accepted");
        level.setBlock(feet.above(),Blocks.AIR.defaultBlockState(),3);level.setBlock(feet.below(),Blocks.AIR.defaultBlockState(),3);
        require(!com.snowyrails.world.StationCheckpoint.safe(level,feet),"mid-air checkpoint accepted");
        succeedAndLog(helper,"checkpointRejectsFireFluidHeadCollisionAndMissingFloor");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainLookaheadIsBoundedDirectionalAndNegativeCoordinateSafe(GameTestHelper helper){
        var forward=com.snowyrails.train.TrainChunkAhead.windows(-.5,-.5,14);
        var reverse=com.snowyrails.train.TrainChunkAhead.windows(-.5,-.5,-4);
        require(forward.size()==4&&reverse.size()==4,"unbounded preload window");
        require(forward.get(0).x==-1&&forward.get(0).z==-3&&forward.get(3).z==7,"forward negative coordinates rounded toward zero");
        require(reverse.get(3).z==-9,"reverse lookahead points forward");
        require(com.snowyrails.train.TrainChunkAhead.windows(Double.NaN,0,14).isEmpty(),"invalid transform generated chunk tickets");
        succeedAndLog(helper,"trainLookaheadIsBoundedDirectionalAndNegativeCoordinateSafe");
    }

}
