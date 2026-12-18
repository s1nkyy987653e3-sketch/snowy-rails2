package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.CozyReason;
import com.snowyrails.cold.WarmthDetector;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A new station checkpoint requires stepping onto safe ground at a working heat source, not just driving past. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class StationCheckpoint {
    private StationCheckpoint() {}
    public static boolean safe(ServerLevel level,BlockPos feet){
        if(!level.hasChunkAt(feet)||!level.getWorldBorder().isWithinBounds(feet))return false;
        var floor=feet.below();var below=level.getBlockState(floor);
        if(below.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                ||below.is(net.minecraft.world.level.block.Blocks.CACTUS))return false;
        return Block.isShapeFullBlock(level.getBlockState(floor).getCollisionShape(level,floor))
                &&level.getBlockState(feet).getCollisionShape(level,feet).isEmpty()
                &&level.getBlockState(feet.above()).getCollisionShape(level,feet.above()).isEmpty()
                &&level.getFluidState(feet).isEmpty()&&level.getFluidState(feet.above()).isEmpty()
                &&!level.getBlockState(feet).is(net.minecraft.tags.BlockTags.FIRE);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer player)
                ||player.level().dimension()!=Level.OVERWORLD||player.tickCount%20!=0||!player.isAlive()
                ||player.isSpectator()||player.isCreative()||!player.onGround()||player.isPassenger()
                ||com.snowyrails.cold.PlayerActionState.isIncapacitated(player)||StartupPreparation.pending(player))return;
        var level=player.serverLevel();var route=RouteSavedData.get(level);
        if(!route.isInitialized()||!safe(level,player.blockPosition()))return;
        var persistent=player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        int previous=persistent.getInt("SnowyStationCheckpoint");
        for(int station=3;station>previous;station--){
            int z=RouteConstants.getStation(station).worldZ(route.getOriginZ());
            if(!route.isStationBuilt(station)||Math.abs(player.getX()-route.getOriginX())>110
                    ||Math.abs(player.getZ()-z)>100||Math.abs(player.getY()-route.getBedY())>80)continue;
            if(WarmthDetector.detectCozyReason(player)!=CozyReason.HEAT_SOURCE)return;
            player.setRespawnPosition(Level.OVERWORLD,player.blockPosition(),player.getYRot(),true,false);
            persistent.putInt("SnowyStationCheckpoint",station);
            player.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,persistent);
            player.sendSystemMessage(Component.translatable("message.snowyrails.checkpoint",station));
            return;
        }
    }
}
