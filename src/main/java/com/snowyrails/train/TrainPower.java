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
        var key=d.localToShipBlock(KEY_X,KEY_Y,KEY_Z);
        var backing=key.south(); // forward wall below left windshield; key faces into cab
        if(l.hasChunkAt(key)&&l.hasChunkAt(backing)){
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
            if(l.getBlockState(key).is(ModBlocks.TRAIN_IGNITION.get())&&l.hasChunkAt(old)
                    &&l.getBlockState(old).is(ModBlocks.TRAIN_IGNITION.get()))l.removeBlock(old,false);
        }
        boolean on=d.isEngineRunning();
        for(int x=-3;x<=3;x++)for(int y=0;y<=7;y++)for(int z=-27;z<=30;z++){
            var p=d.localToShipBlock(x,y,z);if(!l.hasChunkAt(p))continue;
            var s=l.getBlockState(p);var block=s.getBlock();
            if(block instanceof FlickeringLampBlock){
                boolean was=s.getValue(FlickeringLampBlock.POWERED);
                var next=s.setValue(FlickeringLampBlock.POWERED,on);
                if(!on||!was)next=next.setValue(FlickeringLampBlock.LIT,on&&s.getValue(FlickeringLampBlock.ENABLED));
                if(!s.equals(next))l.setBlock(p,next,3);
            }else if(block instanceof TrainRadioBlock||block instanceof TrainTvBlock){
                if(!on){
                    if(block instanceof TrainRadioBlock)ServerRadioManager.stopRadio(l,p);else ServerTvManager.stopTv(l,p);
                    if(s.getValue(BlockStateProperties.LIT))l.setBlock(p,s.setValue(BlockStateProperties.LIT,false),3);
                }
            }else if(block instanceof PoweredTrainDecoBlock||block instanceof TrainGaugeBlock||block instanceof TrainFireboxBlock||block instanceof TrainIgnitionBlock){
                if(s.getValue(BlockStateProperties.LIT)!=on)l.setBlock(p,s.setValue(BlockStateProperties.LIT,on),3);
            }
        }
    }
}
