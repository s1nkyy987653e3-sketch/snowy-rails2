package com.snowyrails.cold;

import net.minecraft.server.level.ServerPlayer;

/** Retire only the departing/incapacitated helper's volatile input, without loading chunks. */
public final class RescueSessions {
    private RescueSessions() {}
    public static void releaseOwnedBy(ServerPlayer rescuer){
        for(var level:rescuer.server.getAllLevels())for(ServerPlayer target:level.players()){
            target.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data->{
                if(rescuer.getUUID().equals(data.getActiveRescuer())){
                    data.resetRevive();
                    ColdEventHandler.syncPlayerToAll(target,data);
                }
            });
        }
    }
}
