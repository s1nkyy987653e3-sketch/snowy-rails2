package com.snowyrails.train;

import com.snowyrails.block.*;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Authoritative train-wide power in shipyard coordinates (also works for static trains). */
public final class TrainPower {
    public static final int KEY_X=2,KEY_Y=3,KEY_Z=24;
    public static boolean aboard(TrainSavedData d,BlockPos p){
        return d.hasTrain()&&p.getX()>=d.getShipOriginX()-3&&p.getX()<=d.getShipOriginX()+3
                &&p.getY()>=d.getShipOriginY()&&p.getY()<=d.getShipOriginY()+7
                &&p.getZ()>=d.getShipOriginZ()-27&&p.getZ()<=d.getShipOriginZ()+30;
    }
    public static boolean canUseDevice(ServerLevel l,BlockPos p){
        var d=TrainSavedData.get(l);return !aboard(d,p)||d.isEngineRunning();
    }
    public static void turnKey(ServerLevel l,BlockPos p,Player player){
        if(!TrainControlAccess.canUse(l,player,p,TrainControlAccess.Control.IGNITION))return;
        var d=TrainSavedData.get(l);
        if(!d.hasTrain()||!p.equals(d.localToShipBlock(KEY_X,KEY_Y,KEY_Z)))return;
        boolean on=!d.isEngineRunning();
        if(on&&!d.hasCoal()){player.displayClientMessage(Component.translatable("message.snowyrails.train.ignition_no_fuel"),true);return;}
        setEngine(l,d,on);
        l.playSound(null,player.getX(),player.getY(),player.getZ(),net.minecraft.sounds.SoundEvents.LEVER_CLICK,net.minecraft.sounds.SoundSource.BLOCKS,.6F,on?1.3F:.7F);
        player.displayClientMessage(Component.translatable(on?"message.snowyrails.train.engine_on":"message.snowyrails.train.engine_off"),true);
    }
    public static void setEngine(ServerLevel l,TrainSavedData d,boolean on){
        if(on&&!d.hasCoal())return;
        d.setEngineOn(on,l.getGameTime());
        d.setThrottleLevel(0);d.setBrakeEngaged(true);
        sync(l,d);TrainManager.syncCabControlBlocks(l,d);TrainManager.broadcastTrainState(l,d);
    }
    public static void sync(ServerLevel l,TrainSavedData d){
        if(!d.hasTrain())return;
        // Runtime playback is not chunk state: retire unloaded sources too, without loading their chunks.
        // Also repairs engine-off saves loaded after an interrupted shutdown.
        if(!d.isEngineRunning()){
            ServerRadioManager.stopTrain(l,d);
            ServerTvManager.stopTrain(l,d);
        }
        var key=d.localToShipBlock(KEY_X,KEY_Y,KEY_Z);
        var backing=key.south(); // forward wall below left windshield; key faces into cab
        if(l.getChunkSource().getChunkNow(key.getX()>>4,key.getZ()>>4)!=null
                &&l.getChunkSource().getChunkNow(backing.getX()>>4,backing.getZ()>>4)!=null){
            var support=l.getBlockState(backing);
            if(support.isAir()||support.is(ModBlocks.HULL_CRIMSON.get())){
                l.setBlock(backing,ModBlocks.HULL_BRASS_TRIM.get().defaultBlockState(),3);
                support=l.getBlockState(backing);
            }
            if(support.isFaceSturdy(l,backing,net.minecraft.core.Direction.NORTH)
                    &&l.getBlockState(key).isAir()){
                l.setBlock(key,ModBlocks.TRAIN_IGNITION.get().defaultBlockState(),3);
            }
            // Only remove the old built-in key after the new mounted one exists.
            var old=d.localToShipBlock(1,3,23);
            if(l.getBlockState(key).is(ModBlocks.TRAIN_IGNITION.get())&&l.getChunkSource().getChunkNow(old.getX()>>4,old.getZ()>>4)!=null
                    &&l.getBlockState(old).is(ModBlocks.TRAIN_IGNITION.get()))l.removeBlock(old,false);
        }
        boolean on=d.isEngineRunning();
        int minX=d.getShipOriginX()-3,maxX=d.getShipOriginX()+3;
        int minZ=d.getShipOriginZ()-27,maxZ=d.getShipOriginZ()+30;
        var cursor=new BlockPos.MutableBlockPos();
        // Look up each FULL chunk once, never force-load or wait for a pending chunk.
        // Use one cursor for unchanged blocks; retain immutable positions only for writes.
        for(int cx=Math.floorDiv(minX,16);cx<=Math.floorDiv(maxX,16);cx++){
            for(int cz=Math.floorDiv(minZ,16);cz<=Math.floorDiv(maxZ,16);cz++){
                var chunk=l.getChunkSource().getChunkNow(cx,cz);
                if(chunk==null)continue;
                int fromX=Math.max(minX,cx*16),toX=Math.min(maxX,cx*16+15);
                int fromZ=Math.max(minZ,cz*16),toZ=Math.min(maxZ,cz*16+15);
                for(int x=fromX;x<=toX;x++)for(int y=d.getShipOriginY();y<=d.getShipOriginY()+7;y++)for(int z=fromZ;z<=toZ;z++){
                    cursor.set(x,y,z);
                    applyPower(l,cursor,chunk.getBlockState(cursor),on);
                }
            }
        }
    }

    private static void applyPower(ServerLevel l,BlockPos p,net.minecraft.world.level.block.state.BlockState s,boolean on){
        var block=s.getBlock();
        if(block instanceof FlickeringLampBlock){
            boolean was=s.getValue(FlickeringLampBlock.POWERED);
            var next=s.setValue(FlickeringLampBlock.POWERED,on);
            if(!on||!was)next=next.setValue(FlickeringLampBlock.LIT,on&&s.getValue(FlickeringLampBlock.ENABLED));
            if(!s.equals(next))l.setBlock(p.immutable(),next,3);
        }else if(block instanceof TrainRadioBlock||block instanceof TrainTvBlock){
            if(!on){
                if(block instanceof TrainRadioBlock)ServerRadioManager.stopRadio(l,p);else ServerTvManager.stopTv(l,p);
                if(s.getValue(BlockStateProperties.LIT))l.setBlock(p.immutable(),s.setValue(BlockStateProperties.LIT,false),3);
            }
        }else if(block instanceof PoweredTrainDecoBlock||block instanceof TrainGaugeBlock||block instanceof TrainFireboxBlock||block instanceof TrainIgnitionBlock){
            if(s.getValue(BlockStateProperties.LIT)!=on)l.setBlock(p.immutable(),s.setValue(BlockStateProperties.LIT,on),3);
        }
    }
}
