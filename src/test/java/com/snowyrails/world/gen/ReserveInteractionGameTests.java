package com.snowyrails.world.gen;

import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.StationClothingReserve;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import com.snowyrails.blockentity.TrainStorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class ReserveInteractionGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class TestPlayer extends net.minecraftforge.common.util.FakePlayer {
        Vec3 reportedPosition;
        TestPlayer(ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_static_access"));}
        @Override public Vec3 position(){return reportedPosition==null?super.position():reportedPosition;}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos;
        final net.minecraft.world.level.block.state.BlockState old;
        final RouteSavedData oldRoute;RouteSavedData route=new RouteSavedData();final ProgressionSavedData oldProgress;
        final TestPlayer player;final TrainStorageBlockEntity box;
        Fixture(GameTestHelper h){
            level=h.getLevel();pos=h.absolutePos(new BlockPos(1,3,1));old=level.getBlockState(pos);
            oldRoute=RouteSavedData.get(level);oldProgress=ProgressionSavedData.get(level.getServer().overworld());
            route.reset(pos.getX(),pos.getY()-1,pos.getZ()-5000,level.getSeed(),false);route.markStationBuilt(1);
            level.getDataStorage().set("snowyrails_route",route);level.getServer().overworld().getDataStorage().set("snowyrails_progression",new ProgressionSavedData());
            level.setBlock(pos,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),18);box=(TrainStorageBlockEntity)level.getBlockEntity(pos);check(box!=null,"missing reserve fixture storage");
            box.setLootTable(new net.minecraft.resources.ResourceLocation("snowyrails","chests/station_1"),123456L);
            player=new TestPlayer(level);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setShiftKeyDown(true);player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
        }
        PlayerInteractEvent.RightClickBlock event(){return new PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,pos,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false));}
        PlayerInteractEvent.RightClickBlock claim(){var e=event();StationClothingReserve.interact(e);return e;}
        CompoundTag inventory(){var tag=new CompoundTag();tag.put("Items",player.getInventory().save(new net.minecraft.nbt.ListTag()));return tag;}
        void unclaimed(){check(!route.isClothingReserveClaimed(1)&&!route.isStarterCrowbarClaimed(),"failed action consumed shared claims");}
        void granted(){check(route.isClothingReserveClaimed(1)&&route.isStarterCrowbarClaimed(),"valid event failed to save claims");check(player.getInventory().getItem(0).is(ModItems.WOLF_PELT.get())&&player.getInventory().getItem(1).is(ModItems.THICK_FABRIC.get())&&player.getInventory().getItem(2).is(ModItems.CROWBAR.get()),"event granted wrong reserve");}
        @Override public void close(){player.discard();box.setLootTable(null,0);box.clearContent();level.setBlock(pos,old,18);level.getDataStorage().set("snowyrails_route",oldRoute);level.getServer().overworld().getDataStorage().set("snowyrails_progression",oldProgress);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void reserveEventGrantsOnceAcrossReloadWithoutRollingClickedLoot(GameTestHelper h){
        try(var f=new Fixture(h)){
            var loot=f.box.saveWithoutMetadata();check(f.claim().isCanceled(),"valid reserve event not handled");f.granted();check(loot.equals(f.box.saveWithoutMetadata()),"reserve event rolled/edited clicked loot table");
            f.route=RouteSavedData.load(f.route.save(new CompoundTag()));f.level.getDataStorage().set("snowyrails_route",f.route);f.player.getInventory().clearContent();
            check(f.claim().isCanceled()&&f.player.getInventory().isEmpty(),"reload/depleted items regranted reserve");check(loot.equals(f.box.saveWithoutMetadata()),"repeat event rolled loot");
        }pass(h,"reserveEventGrantsOnceAcrossReloadWithoutRollingClickedLoot");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fullReserveEventDoesNotConsumeClaimsAndCanRetry(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(int i=1;i<36;i++)f.player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
            var inventory=f.inventory();var loot=f.box.saveWithoutMetadata();check(f.claim().isCanceled(),"full reserve event not handled");
            f.unclaimed();check(inventory.equals(f.inventory())&&loot.equals(f.box.saveWithoutMetadata()),"failed reserve event changed player or clicked storage");
            f.player.getInventory().setItem(1,ItemStack.EMPTY);f.player.getInventory().setItem(2,ItemStack.EMPTY);check(f.claim().isCanceled(),"capacity retry not handled");f.granted();
            check(f.player.getInventory().getItem(3).getCount()==64,"reserve overwrote unrelated inventory");
        }pass(h,"fullReserveEventDoesNotConsumeClaimsAndCanRetry");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void incapacitatedReserveEventsCannotClaimUntilRecovery(GameTestHelper h){
        try(var f=new Fixture(h)){
            var loot=f.box.saveWithoutMetadata();f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            check(!f.claim().isCanceled(),"frozen reserve action accepted");f.unclaimed();f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
            var cold=f.player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold capability"));cold.setKnockedDown(true);
            check(!f.claim().isCanceled(),"downed reserve action accepted");f.unclaimed();cold.setKnockedDown(false);
            check(f.player.getInventory().isEmpty()&&loot.equals(f.box.saveWithoutMetadata()),"incapacitated request changed inventory/loot");check(f.claim().isCanceled(),"recovered reserve action not handled");f.granted();
        }pass(h,"incapacitatedReserveEventsCannotClaimUntilRecovery");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void canceledOrOccupiedHandReserveEventsLeaveTeamClaimsUntouched(GameTestHelper h){
        try(var f=new Fixture(h)){
            var loot=f.box.saveWithoutMetadata();var event=f.event();event.setCanceled(true);StationClothingReserve.interact(event);f.unclaimed();check(f.player.getInventory().isEmpty(),"pre-canceled reserve granted items");
            for(var hand:InteractionHand.values()){
                f.player.setItemInHand(hand,new ItemStack(Items.STICK));var before=f.inventory();check(!f.claim().isCanceled(),"occupied hand reserve accepted");f.unclaimed();check(before.equals(f.inventory()),"rejected hand action changed inventory");f.player.setItemInHand(hand,ItemStack.EMPTY);
            }
            check(loot.equals(f.box.saveWithoutMetadata()),"rejected reserve rolled clicked loot");
        }pass(h,"canceledOrOccupiedHandReserveEventsLeaveTeamClaimsUntouched");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deadSpectatorAndRemovedReservePlayerCannotClaim(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);check(!f.claim().isCanceled(),"spectator claimed reserve");f.unclaimed();
            f.player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);f.player.setHealth(0);check(!f.claim().isCanceled(),"dead player claimed reserve");f.unclaimed();
            f.player.setHealth(20);f.player.discard();check(!f.claim().isCanceled(),"removed player claimed reserve");f.unclaimed();check(f.player.getInventory().isEmpty(),"ineligible player received reserve");
        }pass(h,"deadSpectatorAndRemovedReservePlayerCannotClaim");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void reserveEventKeepsSixBlockDistanceAndEmptySlotPolicy(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.setPos(f.pos.getX()+6.50001,f.pos.getY()+.5,f.pos.getZ()+.5);check(!f.claim().isCanceled(),"distant reserve accepted");f.unclaimed();
            f.player.setPos(f.pos.getX()+6.5,f.pos.getY()+.5,f.pos.getZ()+.5);check(f.claim().isCanceled(),"exact six-block reserve rejected");f.granted();
        }pass(h,"reserveEventKeepsSixBlockDistanceAndEmptySlotPolicy");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void nonfiniteReservePositionCannotConsumeTeamClaims(GameTestHelper h){
        try(var f=new Fixture(h)){
            var loot=f.box.saveWithoutMetadata();
            // Synthetic position getter exercises finite validation without moving an entity/chunk to NaN.
            for(var point:new Vec3[]{new Vec3(Double.NaN,0,0),new Vec3(0,Double.NaN,0),new Vec3(0,0,Double.NaN),
                    new Vec3(Double.POSITIVE_INFINITY,0,0),new Vec3(0,Double.NEGATIVE_INFINITY,0),new Vec3(0,0,Double.POSITIVE_INFINITY),new Vec3(Double.MAX_VALUE,0,0)}){
                f.player.reportedPosition=point;
                check(!f.claim().isCanceled(),"nonfinite reserve position accepted");f.unclaimed();check(f.player.getInventory().isEmpty()&&loot.equals(f.box.saveWithoutMetadata()),"invalid position changed items/loot");
            }
            f.player.reportedPosition=null;check(f.claim().isCanceled(),"valid position did not recover reserve");f.granted();
        }pass(h,"nonfiniteReservePositionCannotConsumeTeamClaims");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void reserveSharedClaimCannotBeRepeatedByDifferentPlayerAfterReload(GameTestHelper h){
        try(var f=new Fixture(h)){
            var loot=f.box.saveWithoutMetadata();f.claim();f.granted();var first=f.inventory();
            f.route=RouteSavedData.load(f.route.save(new CompoundTag()));f.level.getDataStorage().set("snowyrails_route",f.route);
            var next=new TestPlayer(f.level);
            try{
                next.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);next.setShiftKeyDown(true);next.setPos(f.player.getX(),f.player.getY(),f.player.getZ());
                var e=new PlayerInteractEvent.RightClickBlock(next,InteractionHand.MAIN_HAND,f.pos,new BlockHitResult(Vec3.atCenterOf(f.pos),Direction.UP,f.pos,false));StationClothingReserve.interact(e);
                check(e.isCanceled()&&next.getInventory().isEmpty(),"second player received already claimed shared reserve after reload");
                check(first.equals(f.inventory())&&loot.equals(f.box.saveWithoutMetadata()),"second claim changed first player or clicked loot");
            }finally{next.discard();}
        }pass(h,"reserveSharedClaimCannotBeRepeatedByDifferentPlayerAfterReload");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void lockedReserveStorageRejectsWithoutRollingLootThenRecovers(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.box.setSurvivorLocked(true);var loot=f.box.saveWithoutMetadata();
            check(!f.claim().isCanceled(),"survivor-locked storage granted reserve");f.unclaimed();
            check(f.player.getInventory().isEmpty()&&loot.equals(f.box.saveWithoutMetadata()),"locked refusal edited loot or inventory");
            f.box.setSurvivorLocked(false);loot=f.box.saveWithoutMetadata();check(f.claim().isCanceled(),"unlocked reserve failed to recover");f.granted();check(loot.equals(f.box.saveWithoutMetadata()),"unlock retry rolled loot");
        }pass(h,"lockedReserveStorageRejectsWithoutRollingLootThenRecovers");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void reserveAdventureOffhandAndNonSneakingCannotConsumeClaims(GameTestHelper h){
        try(var f=new Fixture(h)){
            var loot=f.box.saveWithoutMetadata();f.player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
            check(!f.claim().isCanceled(),"adventure player claimed build-only reserve");f.unclaimed();f.player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var offhand=new PlayerInteractEvent.RightClickBlock(f.player,InteractionHand.OFF_HAND,f.pos,new BlockHitResult(Vec3.atCenterOf(f.pos),Direction.UP,f.pos,false));StationClothingReserve.interact(offhand);
            check(!offhand.isCanceled(),"offhand duplicate event accepted reserve");f.unclaimed();f.player.setShiftKeyDown(false);
            check(!f.claim().isCanceled(),"ordinary open interaction claimed reserve");f.unclaimed();
            check(f.player.getInventory().isEmpty()&&loot.equals(f.box.saveWithoutMetadata()),"ineligible interactions changed inventory or rolled loot");
            f.player.setShiftKeyDown(true);f.claim();f.granted();
        }pass(h,"reserveAdventureOffhandAndNonSneakingCannotConsumeClaims");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void laterStationReserveEventRequiresProgressionAndGrantsExactContents(GameTestHelper h){
        for(int station=2;station<=3;station++)try(var f=new Fixture(h)){
            f.route.reset(f.pos.getX(),f.pos.getY()-1,f.pos.getZ()-com.snowyrails.world.RouteConstants.getStation(station).worldZ(0),f.level.getSeed(),false);f.route.markStationBuilt(station);
            var loot=f.box.saveWithoutMetadata();check(!f.claim().isCanceled()&&!f.route.isClothingReserveClaimed(station),"locked later station gave reserve");
            check(f.player.getInventory().isEmpty()&&loot.equals(f.box.saveWithoutMetadata()),"progression refusal changed inventory/loot");
            ProgressionSavedData.get(f.level.getServer().overworld()).forceSetStage(station-1);check(f.claim().isCanceled(),"unlocked later station refused reserve");
            var expected=StationClothingReserve.contents(station);for(int n=0;n<expected.length;n++)check(ItemStack.matches(expected[n],f.player.getInventory().getItem(n)),"later station reserve contents/count changed");
            check(f.route.isClothingReserveClaimed(station)&&!f.route.isStarterCrowbarClaimed()&&loot.equals(f.box.saveWithoutMetadata()),"later station spent crowbar claim or changed loot");
            // Delivery fills selected slot0: move that item away before repeating the empty-hand gesture.
            f.player.getInventory().setItem(10,f.player.getInventory().removeItemNoUpdate(0));
            var inventory=f.inventory();check(f.claim().isCanceled()&&inventory.equals(f.inventory()),"eligible later station repeat changed inventory");
        }pass(h,"laterStationReserveEventRequiresProgressionAndGrantsExactContents");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void splitStationOneClaimsGrantOnlyStillPendingPart(GameTestHelper h){
        for(boolean clothingAlready:new boolean[]{false,true})try(var f=new Fixture(h)){
            if(clothingAlready)f.route.claimClothingReserve(1);else f.route.claimStarterCrowbar();
            f.route=RouteSavedData.load(f.route.save(new CompoundTag()));f.level.getDataStorage().set("snowyrails_route",f.route);
            int needed=clothingAlready?1:2;
            for(int n=needed;n<36;n++)f.player.getInventory().setItem(n,new ItemStack(Items.COBBLESTONE,64));
            var loot=f.box.saveWithoutMetadata();check(f.claim().isCanceled(),"pending claim part not handled");
            check(f.route.isClothingReserveClaimed(1)&&f.route.isStarterCrowbarClaimed(),"pending part did not commit both completed flags");
            if(clothingAlready)check(f.player.getInventory().getItem(0).is(ModItems.CROWBAR.get()),"clothing-already case did not give only crowbar");
            else{var expected=StationClothingReserve.contents(1);for(int n=0;n<2;n++)check(ItemStack.matches(expected[n],f.player.getInventory().getItem(n)),"crowbar-already case changed clothing contents");}
            for(int n=needed;n<36;n++)check(f.player.getInventory().getItem(n).is(Items.COBBLESTONE)&&f.player.getInventory().getItem(n).getCount()==64,"pending-only grant overwrote unrelated inventory");
            var inventory=f.inventory();f.claim();check(inventory.equals(f.inventory())&&loot.equals(f.box.saveWithoutMetadata()),"split-claim retry duplicated contents or changed loot");
        }pass(h,"splitStationOneClaimsGrantOnlyStillPendingPart");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void failedReserveCapacityDoesNotBlockDifferentPlayerClaim(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(int n=1;n<36;n++)f.player.getInventory().setItem(n,new ItemStack(Items.COBBLESTONE,64));
            var first=f.inventory();f.claim();f.unclaimed();var next=new TestPlayer(f.level);
            try{
                next.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);next.setShiftKeyDown(true);next.setPos(f.player.getX(),f.player.getY(),f.player.getZ());
                var e=new PlayerInteractEvent.RightClickBlock(next,InteractionHand.MAIN_HAND,f.pos,new BlockHitResult(Vec3.atCenterOf(f.pos),Direction.UP,f.pos,false));StationClothingReserve.interact(e);
                check(e.isCanceled()&&f.route.isClothingReserveClaimed(1)&&f.route.isStarterCrowbarClaimed(),"full first player consumed shared eligibility");
                check(next.getInventory().getItem(0).is(ModItems.WOLF_PELT.get())&&next.getInventory().getItem(1).is(ModItems.THICK_FABRIC.get())&&next.getInventory().getItem(2).is(ModItems.CROWBAR.get()),"second player failed legitimate reserve grant");
                f.claim();check(first.equals(f.inventory()),"first full player changed after second player's claim");
            }finally{next.discard();}
        }pass(h,"failedReserveCapacityDoesNotBlockDifferentPlayerClaim");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void laterStationFullInventoryRejectsAtomicallyAndRetriesWithThreeSlots(GameTestHelper h){
        for(int station=2;station<=3;station++)try(var f=new Fixture(h)){
            f.route.reset(f.pos.getX(),f.pos.getY()-1,f.pos.getZ()-com.snowyrails.world.RouteConstants.getStation(station).worldZ(0),f.level.getSeed(),false);f.route.markStationBuilt(station);
            ProgressionSavedData.get(f.level.getServer().overworld()).forceSetStage(station-1);
            for(int n=2;n<36;n++)f.player.getInventory().setItem(n,new ItemStack(Items.COBBLESTONE,64));
            var before=f.inventory();var saved=f.route.save(new CompoundTag());var loot=f.box.saveWithoutMetadata();
            check(f.claim().isCanceled()&&!f.route.isClothingReserveClaimed(station),"two empty slots partially granted three-stack reserve");
            check(before.equals(f.inventory())&&saved.equals(f.route.save(new CompoundTag()))&&loot.equals(f.box.saveWithoutMetadata()),"capacity failure changed player, claims or loot");
            f.route=RouteSavedData.load(saved);f.level.getDataStorage().set("snowyrails_route",f.route);f.player.getInventory().setItem(2,ItemStack.EMPTY);f.claim();
            var expected=StationClothingReserve.contents(station);for(int n=0;n<3;n++)check(ItemStack.matches(expected[n],f.player.getInventory().getItem(n)),"capacity retry failed exact three-stack grant");
            check(f.route.isClothingReserveClaimed(station)&&!f.route.isStarterCrowbarClaimed(),"capacity retry changed wrong claims");
        }pass(h,"laterStationFullInventoryRejectsAtomicallyAndRetriesWithThreeSlots");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void unlockedButUnbuiltStationCannotConsumeReserveBeforeConstruction(GameTestHelper h){
        for(int station=1;station<=3;station++)try(var f=new Fixture(h)){
            f.route.reset(f.pos.getX(),f.pos.getY()-1,f.pos.getZ()-com.snowyrails.world.RouteConstants.getStation(station).worldZ(0),f.level.getSeed(),false);
            ProgressionSavedData.get(f.level.getServer().overworld()).forceSetStage(station-1);var loot=f.box.saveWithoutMetadata();var saved=f.route.save(new CompoundTag());
            check(!f.claim().isCanceled()&&f.player.getInventory().isEmpty()&&saved.equals(f.route.save(new CompoundTag()))&&loot.equals(f.box.saveWithoutMetadata()),"unbuilt station consumed eligibility or changed inventory/loot");
            f.route.markStationBuilt(station);check(f.claim().isCanceled()&&f.route.isClothingReserveClaimed(station),"construction did not recover unlocked reserve");
            check(f.route.isStarterCrowbarClaimed()==(station==1),"construction retry changed wrong crowbar flag");
        }pass(h,"unlockedButUnbuiltStationCannotConsumeReserveBeforeConstruction");
    }

}
