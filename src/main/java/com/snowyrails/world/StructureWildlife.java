package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.PlayerColdData;
import com.snowyrails.cold.PlayerColdProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** One saved hostile wildlife encounter per explorable wayside POI, never per visit. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class StructureWildlife {
    public static final String HOSTILE="SnowyRailsStructurePredator";
    private static final Set<Mob> CONFIGURED=Collections.newSetFromMap(new WeakHashMap<>());
    private StructureWildlife(){}
    public record Encounter(boolean bear,int count){}
    public static Encounter plan(long seed,int id) {
        var random=net.minecraft.util.RandomSource.create(seed^((long)id*0x632BE59BD9B4E019L));
        int roll=random.nextInt(100);
        return roll<30?new Encounter(true,1):new Encounter(false,roll<60?1:3+random.nextInt(3));
    }
    private static final class Progress extends SavedData {
        final CompoundTag encounters=new CompoundTag();
        static Progress load(CompoundTag tag){var p=new Progress();p.encounters.merge(tag);return p;}
        @Override public CompoundTag save(CompoundTag tag){tag.merge(encounters);return tag;}
    }
    public static boolean eligible(RouteConstants.PoiSpec poi) {
        if(poi.distant()||poi.zOffset()<250)return false;
        for(var station:RouteConstants.STATIONS)if(Math.abs(poi.zOffset()-station.zOffset())<220)return false;
        return !DepotApproachLayout.ruinOverlaps(poi.sideX()-poi.depthOutwardX()-8,
                poi.sideX()+poi.depthOutwardX()+8,poi.zOffset()-poi.clearHalfZ()-8,poi.zOffset()+poi.clearHalfZ()+8);
    }
    public static void tick(ServerLevel level,RouteSavedData route) {
        if(level.getDifficulty()==Difficulty.PEACEFUL||level.getGameTime()%40!=0)return;
        for(var poi:route.getPois()) {
            if(!route.isPoiBuilt(poi.id())||!eligible(poi))continue;
            int x=route.getOriginX()+poi.sideX(),z=poi.worldZ(route.getOriginZ());
            var player=level.players().stream().filter(p->validTarget(p)&&p.distanceToSqr(x,p.getY(),z)<=64*64).findFirst().orElse(null);
            if(player!=null)spawnEncounter(level,route,poi);
        }
    }
    /** Returns number of new animals. Partial packs resume saved slots, not a fresh roll. */
    public static int spawnEncounter(ServerLevel level,RouteSavedData route,RouteConstants.PoiSpec poi) {
        if(level.getDifficulty()==Difficulty.PEACEFUL||!eligible(poi)||!route.isPoiBuilt(poi.id()))return 0;
        var progress=level.getDataStorage().computeIfAbsent(Progress::load,Progress::new,"snowyrails_structure_predators_v1");
        String key=route.getOriginX()+","+route.getOriginZ()+","+poi.id();
        var saved=progress.encounters.getCompound(key);
        Encounter encounter=plan(level.getSeed(),poi.id());int added=0;
        int frontX=route.getOriginX()+poi.sideX(),z=poi.worldZ(route.getOriginZ());
        for(int slot=0;slot<encounter.count();slot++) {
            if(saved.hasUUID("Animal"+slot))continue;
            // Front garden/flank of the ruin, never the railway corridor or interior.
            int side=poi.sideX()<0?-1:1;
            int x=frontX+side*(3+slot%2*3),pz=z+poi.clearHalfZ()+5+slot/2*3;
            BlockPos pos=findGround(level,x,pz);
            if(pos==null||Math.abs(pos.getX()-route.getOriginX())<13)continue;
            if(level.players().stream().anyMatch(player->player.distanceToSqr(pos.getX(),pos.getY(),pos.getZ())<10*10))continue;
            Mob animal=encounter.bear()?EntityType.POLAR_BEAR.create(level):EntityType.WOLF.create(level);
            if(animal==null)continue;
            animal.getPersistentData().putBoolean(HOSTILE,true);animal.setPersistenceRequired();
            animal.moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,level.random.nextFloat()*360,0);
            configure(animal);
            animal.getAttribute(Attributes.MAX_HEALTH).setBaseValue(encounter.bear()?40:20);
            animal.setHealth(animal.getMaxHealth());
            if(!level.noCollision(animal)||!level.getEntitiesOfClass(Mob.class,animal.getBoundingBox().inflate(0.5)).isEmpty())continue;
            if(level.addFreshEntity(animal)) {
                saved.putUUID("Animal"+slot,animal.getUUID());added++;
            }
        }
        if(added>0){progress.encounters.put(key,saved);progress.setDirty();}
        return added;
    }
    private static BlockPos findGround(ServerLevel level,int x,int z) {
        for(int r=0;r<=3;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++) {
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
            BlockPos column=new BlockPos(x+dx,0,z+dz);if(!level.hasChunkAt(column))continue;
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x+dx,z+dz);
            BlockPos p=new BlockPos(x+dx,y,z+dz);
            // Spawn above snow, not inside a drift; two clear blocks for an adult bear.
            var floor=level.getBlockState(p.below());
            if(!(floor.isFaceSturdy(level,p.below(),Direction.UP)||floor.is(Blocks.SNOW)
                    &&level.getBlockState(p.below(2)).isFaceSturdy(level,p.below(2),Direction.UP))||floor.is(Blocks.MAGMA_BLOCK)
                    ||!level.getBlockState(p).isAir()||!level.getBlockState(p.above()).isAir()
                    ||!level.canSeeSky(p)||level.getBlockEntity(p.below())!=null)continue;
            // Do not place predators on a structure roof or canopy.
            if(!(floor.is(net.minecraft.tags.BlockTags.DIRT)||floor.is(Blocks.SNOW_BLOCK)
                    ||floor.is(Blocks.STONE)||floor.is(Blocks.GRAVEL)||floor.is(Blocks.SNOW)))continue;
            return p;
        }
        return null;
    }
    public static boolean validTarget(Player p) {
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()
                &&!p.getCapability(PlayerColdProvider.PLAYER_COLD).map(PlayerColdData::isKnockedDown).orElse(false);
    }
    public static void configure(Mob animal) {
        if(!(animal instanceof Wolf||animal instanceof PolarBear)||!animal.getPersistentData().getBoolean(HOSTILE)||!CONFIGURED.add(animal))return;
        animal.targetSelector.removeAllGoals(goal->true);
        animal.targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(animal,Player.class,5,true,false,
                target->target instanceof Player player&&validTarget(player)));
        animal.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(32);
        if(animal instanceof Wolf wolf){if(wolf.isTame())wolf.setTame(false);wolf.setOrderedToSit(false);wolf.setRemainingPersistentAngerTime(1200);}
    }
    @SubscribeEvent public static void joined(EntityJoinLevelEvent event) {
        if(!event.getLevel().isClientSide&&event.getEntity() instanceof Mob mob)configure(mob);
    }
    @SubscribeEvent public static void livingTick(LivingEvent.LivingTickEvent event) {
        if(!(event.getEntity() instanceof Mob mob)||mob.level().isClientSide||!mob.getPersistentData().getBoolean(HOSTILE))return;
        if(mob.level().getDifficulty()==Difficulty.PEACEFUL){mob.discard();return;}
        if(mob.getTarget() instanceof Player player&&!validTarget(player)){mob.setTarget(null);mob.getNavigation().stop();}
        if(mob instanceof Wolf wolf&&mob.tickCount%20==0) {
            wolf.setRemainingPersistentAngerTime(1200);
            if(wolf.getTarget()!=null)wolf.setPersistentAngerTarget(wolf.getTarget().getUUID());
        }
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract event) {
        if(event.getTarget().getPersistentData().getBoolean(HOSTILE)) {
            event.setCanceled(true);event.setCancellationResult(net.minecraft.world.InteractionResult.FAIL);
        }
    }
}
