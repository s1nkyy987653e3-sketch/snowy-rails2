package com.snowyrails.world.gen;

import com.snowyrails.train.*;
import com.snowyrails.entity.TrainCatEntity;
import com.snowyrails.train.vs.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class TrainCatLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static void tether(net.minecraft.server.level.ServerLevel level,TrainSavedData data){
        try{
            var phase=TrainManager.class.getDeclaredField("tickCounter");phase.setAccessible(true);int old=phase.getInt(null);
            try{phase.setInt(null,100);var method=TrainManager.class.getDeclaredMethod("tetherSleepingCat",net.minecraft.server.level.ServerLevel.class,TrainSavedData.class);method.setAccessible(true);method.invoke(null,level,data);}
            finally{phase.setInt(null,old);}
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final TrainSavedData train=new TrainSavedData();
        final net.minecraftforge.common.util.FakePlayer player;final java.util.List<TrainCatEntity> cats=new java.util.ArrayList<>();
        Fixture(GameTestHelper h){
            level=h.getLevel();var pos=h.absolutePos(new BlockPos(1,3,1));train.setHasTrain(true);train.setShipOrigin(pos.getX(),pos.getY(),pos.getZ());train.setCoalTicks(4321);
            var target=TrainManager.localToWorldIfResolved(level,train,TrainConstants.CAT_LOCAL_X,TrainConstants.CAT_LOCAL_Y,TrainConstants.CAT_LOCAL_Z);
            level.getChunk(BlockPos.containing(target.x,target.y,target.z));
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_cat_recovery"));
            player.setPos(target.x,target.y,target.z);level.addNewPlayer(player);
        }
        TrainCatEntity spawn(){var cat=TrainBuilder.spawnSleepingCat(level,train);if(cat!=null&&!cats.contains(cat))cats.add(cat);return cat;}
        public void close(){for(var cat:cats)if(!cat.isRemoved())cat.discard();level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void knownMissingCatUuidIsNotReplacedAcrossNbt(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var id=java.util.UUID.randomUUID();f.train.setCatUuid(id);check(f.level.getEntity(id)==null,"fixture UUID unexpectedly loaded");
            var before=f.train.save(new CompoundTag());check(f.spawn()==null,"missing known UUID spawned replacement");
            tether(f.level,f.train);var restored=TrainSavedData.load(f.train.save(new CompoundTag()));tether(f.level,restored);
            check(before.equals(f.train.save(new CompoundTag()))&&id.equals(restored.getCatUuid()),"tether forgot or replaced unresolved cat identity");
        }pass(helper,"knownMissingCatUuidIsNotReplacedAcrossNbt");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void catSpawnAcknowledgesJoinAndIsIdempotent(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            java.util.function.Consumer<net.minecraftforge.event.entity.EntityJoinLevelEvent> veto=event->{if(event.getLevel()==f.level&&event.getEntity() instanceof TrainCatEntity)event.setCanceled(true);};
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,veto);
            try{check(f.spawn()==null&&f.train.getCatUuid()==null,"cancelled join saved nonexistent cat UUID");}
            finally{net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(veto);}
            var cat=f.spawn();check(cat!=null&&cat.isBoundToTrain()&&cat.getUUID().equals(f.train.getCatUuid())&&f.level.getEntity(cat.getUUID())==cat,"acknowledged spawn missing saved/live cat");
            check(f.spawn()==cat,"repeated spawn created/replaced known loaded cat");
        }pass(helper,"catSpawnAcknowledgesJoinAndIsIdempotent");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void catSpawnRequiresFiniteResolvedShipTransform(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            f.train.setShipId(7);
            check(f.spawn()==null&&f.train.getCatUuid()==null,"missing lookup spawned raw shipyard cat");
            var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;ship.fail=true;
            check(f.spawn()==null&&f.train.getCatUuid()==null,"failed transform spawned cat");
            ship.fail=false;ship.transform.matrix.identity().translate(Double.NaN,0,0);
            check(f.spawn()==null&&f.train.getCatUuid()==null,"nonfinite transform spawned cat");
            ship.transform.matrix.identity();check(f.spawn()!=null,"recovered transform could not spawn cat");
        }pass(helper,"catSpawnRequiresFiniteResolvedShipTransform");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void boundCatTetherKeepsLastPositionUntilTransformRecovers(GameTestHelper helper){
        try(var f=new Fixture(helper);var bridge=new MissingShipBridgeTestAccess()){
            var cat=f.spawn();check(cat!=null,"fixture cat spawn failed");cat.setPos(cat.getX()+4,cat.getY(),cat.getZ());var before=cat.position();
            f.train.setShipId(7);var ship=new InteractionTransformTestAccess.Ship();bridge.ships.ship=ship;ship.fail=true;
            tether(f.level,f.train);check(cat.position().equals(before),"failed transform moved cat to raw anchor");
            ship.fail=false;ship.transform.matrix.identity().translate(Double.NaN,0,0);tether(f.level,f.train);check(cat.position().equals(before),"nonfinite transform moved cat");
            ship.transform.matrix.identity().translate(2,0,3);tether(f.level,f.train);
            var expected=TrainManager.localToWorldIfResolved(f.level,f.train,TrainConstants.CAT_LOCAL_X,TrainConstants.CAT_LOCAL_Y,TrainConstants.CAT_LOCAL_Z);
            check(cat.position().distanceToSqr(expected.x,expected.y,expected.z)<1e-12&&cat.getDeltaMovement().lengthSqr()==0,"recovered tether did not track world sofa");
            check(cat.getUUID().equals(f.train.getCatUuid())&&f.train.getCoalTicks()==4321,"tether changed unrelated identity/fuel");
        }pass(helper,"boundCatTetherKeepsLastPositionUntilTransformRecovers");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void catSpawnDoesNotLoadDestinationOrCreateWithoutTrain(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            f.train.setShipOrigin(24000000,180,24000000);var target=new BlockPos(24000002,182,24000006);
            check(!f.level.isLoaded(target),"fixture destination unexpectedly loaded");
            check(f.spawn()==null&&!f.level.isLoaded(target)&&f.train.getCatUuid()==null,"spawn forced destination chunk or saved failed identity");
            f.train.setHasTrain(false);check(f.spawn()==null,"absent train spawned cat");
        }pass(helper,"catSpawnDoesNotLoadDestinationOrCreateWithoutTrain");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void tetherDoesNotCaptureUnboundCatOrForgetWrongEntityUuid(GameTestHelper helper){
        try(var f=new Fixture(helper)){
            var cat=f.spawn();check(cat!=null,"fixture cat spawn failed");cat.setBoundToTrain(false);cat.setPos(cat.getX()+4,cat.getY(),cat.getZ());var before=cat.position();
            tether(f.level,f.train);check(cat.position().equals(before)&&f.spawn()==null,"tether captured unbound cat");
            f.train.setCatUuid(f.player.getUUID());tether(f.level,f.train);
            check(f.spawn()==null&&f.player.getUUID().equals(f.train.getCatUuid()),"wrong-entity UUID was forgotten/replaced");
        }pass(helper,"tetherDoesNotCaptureUnboundCatOrForgetWrongEntityUuid");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void trainRemovalDiscardsOnlyBoundTrainCatNotUnrelatedUuid(GameTestHelper helper){
        for(int variant=0;variant<3;variant++)try(var f=new Fixture(helper)){
            var cat=f.spawn();check(cat!=null,"fixture cat spawn failed");
            if(variant==1)cat.setBoundToTrain(false);
            if(variant==2)f.train.setCatUuid(f.player.getUUID());
            var old=TrainSavedData.get(f.level);var origin=f.train.shipOriginPos();var before=f.level.getBlockState(origin);
            f.train.setShipBounds(origin.getX(),origin.getY(),origin.getZ(),origin.getX(),origin.getY(),origin.getZ());
            f.train.setTrackBounds(origin.getX(),origin.getY()-1,origin.getZ(),origin.getZ());f.level.getDataStorage().set("snowyrails_train",f.train);
            try{
                TrainBuilder.removeExistingTrain(f.level);
                check(!f.train.hasTrain()&&!f.player.isRemoved(),"train removal discarded player referenced by corrupt cat UUID");
                check(cat.isRemoved()==(variant==0),"train removal failed bound-cat ownership check: "+variant);
            }finally{f.level.setBlock(origin,before,18);f.level.getDataStorage().set("snowyrails_train",old);}
        }
        pass(helper,"trainRemovalDiscardsOnlyBoundTrainCatNotUnrelatedUuid");
    }

}
