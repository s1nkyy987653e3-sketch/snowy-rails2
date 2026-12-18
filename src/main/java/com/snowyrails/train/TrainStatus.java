package com.snowyrails.train;

import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** Read-only diagnostics. Commanded speed and optional VS-reported longitudinal speed are distinct. */
public record TrainStatus(boolean keyOn,boolean running,boolean assembled,boolean bridgeAvailable,
                          long shipId,String detectedMode,Double alongTrackKmh,boolean nativeAcknowledged) {
    public static TrainStatus capture(ServerLevel level,TrainSavedData data){
        boolean present=data.hasTrain(),assembled=data.isVsAssembled(),available=ValkyrienSkiesBridge.isAvailable();
        Double observed=null;boolean acknowledged=false;
        if(assembled&&available){
            var velocity=ValkyrienSkiesBridge.getShipVelocity(level,data.getShipId());
            if(velocity!=null&&Double.isFinite(velocity.x)&&Double.isFinite(velocity.y)&&Double.isFinite(velocity.z)){
                double kmh=velocity.z*3.6; // Signed world-Z component: reverse travel remains visible.
                if(Double.isFinite(kmh))observed=kmh;
            }
            acknowledged=ValkyrienSkiesBridge.isNativePhysTickActive(level,data.getShipId());
        }
        return new TrainStatus(present&&data.isEngineOn(),data.isEngineRunning(),assembled,available,
                data.getShipId(),ValkyrienSkiesBridge.getDetectedMode(),observed,acknowledged);
    }
    public Component physics(){
        if(!assembled)return Component.translatable("command.snowyrails.train.physics_static");
        if(!bridgeAvailable)return Component.translatable("command.snowyrails.train.physics_missing",shipId);
        return Component.literal(detectedMode+" #"+shipId);
    }
    public Component details(){
        return Component.translatable("command.snowyrails.train.status_details",
                state(keyOn),state(running),alongTrackKmh==null?Component.translatable("command.snowyrails.train.unavailable")
                        :Component.literal(String.format(java.util.Locale.ROOT,"%.1f",alongTrackKmh)),
                Component.translatable(nativeAcknowledged?"command.snowyrails.train.native_recent":"command.snowyrails.train.native_none"));
    }
    private static Component state(boolean value){return Component.translatable(value?"command.snowyrails.train.on":"command.snowyrails.train.off");}
}
