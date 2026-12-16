package com.snowyrails.train;

import com.snowyrails.cold.PlayerActionState;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

/** Authority for player controls; admin/internal state setters deliberately remain separate. */
public final class TrainControlAccess {
    private TrainControlAccess() {}
    public enum Control {
        THROTTLE, BRAKE, IGNITION, FIREBOX;
        BlockPos position(TrainSavedData data){
            return switch(this){
                case THROTTLE -> data.localToShipBlock(TrainConstants.THROTTLE_X,TrainConstants.THROTTLE_Y,TrainConstants.THROTTLE_Z);
                case BRAKE -> data.localToShipBlock(TrainConstants.BRAKE_X,TrainConstants.BRAKE_Y,TrainConstants.BRAKE_Z);
                case IGNITION -> data.localToShipBlock(TrainPower.KEY_X,TrainPower.KEY_Y,TrainPower.KEY_Z);
                case FIREBOX -> data.localToShipBlock(TrainConstants.FIREBOX_X,TrainConstants.FIREBOX_Y,TrainConstants.FIREBOX_Z);
            };
        }
        Block block(){return switch(this){
            case THROTTLE -> ModBlocks.THROTTLE_LEVER.get();
            case BRAKE -> ModBlocks.BRAKE_LEVER.get();
            case IGNITION -> ModBlocks.TRAIN_IGNITION.get();
            case FIREBOX -> ModBlocks.TRAIN_FIREBOX.get();
        };}
    }
    public static boolean canUse(ServerLevel level,Player player,BlockPos pos,Control control){
        if(player==null||player.level()!=level||!player.isAlive()||player.isRemoved()||player.isSpectator()
                ||PlayerActionState.isIncapacitated(player))return false;
        var data=TrainSavedData.get(level);
        if(!data.hasTrain()||!control.position(data).equals(pos)||!level.isLoaded(pos))return false;
        return level.getBlockState(pos).is(control.block())&&ShipInteractionReach.canReach(player,level,pos,.5,49);
    }
}
