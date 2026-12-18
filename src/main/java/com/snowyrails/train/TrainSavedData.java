package com.snowyrails.train;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class TrainSavedData extends SavedData {
    private static final String DATA_NAME = "snowyrails_train";

    private boolean hasTrain = false;
    private long shipId = -1L;

    // World-space straight rail alignment
    private int trackOriginX = 0;
    private int trackBedY = 64;
    private int trackMinZ = 0;
    private int trackMaxZ = 0;
    private boolean autoExtendTrack = true;

    // 0.14.0: the dining-car TV is retrofitted into a train built by an older version.
    private static final int TV_RETROFIT_VERSION = 1;
    private int tvRetrofitVersion = 0;

    // Exact ship center-of-mass rail reference (in world coordinates)
    private double railCenterX = 0.0;
    private double railCenterY = 0.0;
    private double lastShipWorldZ = 0.0;

    // Blueprint origin (originX, baseY, originZ) in ship-space (or world-space if static)
    private int shipOriginX = 0;
    private int shipOriginY = 0;
    private int shipOriginZ = 0;

    // Ship-space min/max bounding block for clean removal
    private int shipMinX = 0, shipMinY = 0, shipMinZ = 0;
    private int shipMaxX = 0, shipMaxY = 0, shipMaxZ = 0;

    // Controls & telemetry
    private int throttleLevel = 0;
    private boolean brakeEngaged = true;
    private double currentSpeed = 0.0;
    private int coalTicks = TrainConstants.STARTER_COAL_TICKS;
    private boolean outOfCoalNotified = false;
    private boolean engineOn=true; // Preserve running behavior for older saves.
    private long heatUntil=0;
    public boolean isEngineOn(){return engineOn;}
    public boolean isEngineRunning(){return hasTrain&&engineOn&&hasCoal();}
    public int coolingTicks(long now){
        if(!hasTrain||isEngineRunning())return 0;
        long time=Math.max(0L,now);
        if(heatUntil<=time)return 0;
        if(heatUntil-time>1200L){
            // A corrupt/future deadline (or clock rollback) must not grant years of residual heat.
            // Repair once and persist, rather than returning a fresh capped 1200 every query.
            heatUntil=Math.min(Long.MAX_VALUE-1200L,time)+1200L;setDirty();
        }
        return (int)Math.max(0,heatUntil-time);
    }
    public void setEngineOn(boolean on,long now){if(engineOn==on)return;engineOn=on;heatUntil=on?0:Math.min(Long.MAX_VALUE-1200L,Math.max(0L,now))+1200L;setDirty();}
    public void initializeEngineOff(){engineOn=false;heatUntil=0;setDirty();}


    @Nullable
    private UUID catUuid = null;

    public static TrainSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TrainSavedData::load, TrainSavedData::new, DATA_NAME);
    }

    public static TrainSavedData load(CompoundTag tag) {
        TrainSavedData data = new TrainSavedData();
        data.hasTrain = tag.getBoolean("HasTrain");
        data.shipId = tag.contains("ShipId") ? tag.getLong("ShipId") : -1L;
        data.trackOriginX = tag.getInt("TrackOriginX");
        data.trackBedY = tag.getInt("TrackBedY");
        data.trackMinZ = tag.getInt("TrackMinZ");
        data.trackMaxZ = tag.getInt("TrackMaxZ");
        data.autoExtendTrack = !tag.contains("AutoExtendTrack") || tag.getBoolean("AutoExtendTrack");
        data.railCenterX = tag.getDouble("RailCenterX");
        data.railCenterY = tag.getDouble("RailCenterY");
        data.lastShipWorldZ = tag.getDouble("LastShipWorldZ");
        data.shipOriginX = tag.getInt("ShipOriginX");
        data.shipOriginY = tag.getInt("ShipOriginY");
        data.shipOriginZ = tag.getInt("ShipOriginZ");
        data.shipMinX = tag.getInt("ShipMinX");
        data.shipMinY = tag.getInt("ShipMinY");
        data.shipMinZ = tag.getInt("ShipMinZ");
        data.shipMaxX = tag.getInt("ShipMaxX");
        data.shipMaxY = tag.getInt("ShipMaxY");
        data.shipMaxZ = tag.getInt("ShipMaxZ");
        data.throttleLevel = Math.max(TrainConstants.MIN_THROTTLE,
                Math.min(TrainConstants.MAX_THROTTLE, tag.getInt("ThrottleLevel")));
        data.brakeEngaged = !tag.contains("BrakeEngaged") || tag.getBoolean("BrakeEngaged");
        data.currentSpeed = tag.getDouble("CurrentSpeed");
        data.coalTicks = Math.max(0, Math.min(TrainConstants.MAX_COAL_TICKS, tag.getInt("CoalTicks")));
        data.outOfCoalNotified = tag.getBoolean("OutOfCoalNotified");
        data.engineOn=!tag.contains("EngineOn")||tag.getBoolean("EngineOn");
        data.heatUntil=Math.max(0L,tag.getLong("TrainHeatUntil"));
        data.tvRetrofitVersion = Math.max(0,tag.getInt("TvRetrofitVersion"));
        // Reject non-finite legacy/corrupt telemetry before it can reach physics or track streaming.
        if(!TrainMotion.validSpeed(data.currentSpeed)){
            data.currentSpeed=0.0;data.throttleLevel=0;data.brakeEngaged=true;data.setDirty();
        }
        boolean invalidAlignment=!Double.isFinite(data.railCenterX)||!Double.isFinite(data.railCenterY)
                ||!Double.isFinite(data.lastShipWorldZ);
        if(!Double.isFinite(data.railCenterX))data.railCenterX=data.trackOriginX+0.5;
        if(!Double.isFinite(data.railCenterY))data.railCenterY=data.trackBedY+2.5;
        if(!Double.isFinite(data.lastShipWorldZ))data.lastShipWorldZ=data.trackMinZ;
        if(invalidAlignment){
            // Repaired alignment is not permission to resume a saved moving command.
            // Preserve identity/fuel/engine, but require deliberate driver input after repair.
            data.currentSpeed=0;data.throttleLevel=0;data.brakeEngaged=true;data.setDirty();
        }
        // SavedData writes only dirty records. Persist normalization even in an empty
        // server, without relying on a later drive tick or a player changing controls.
        if(data.throttleLevel!=tag.getInt("ThrottleLevel")||data.coalTicks!=tag.getInt("CoalTicks")
                ||data.heatUntil!=tag.getLong("TrainHeatUntil")||data.tvRetrofitVersion!=tag.getInt("TvRetrofitVersion"))data.setDirty();
        if (tag.hasUUID("CatUuid")) {
            data.catUuid = tag.getUUID("CatUuid");
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("EngineOn",engineOn);
        tag.putLong("TrainHeatUntil",heatUntil);
        tag.putBoolean("HasTrain", hasTrain);
        tag.putLong("ShipId", shipId);
        tag.putInt("TrackOriginX", trackOriginX);
        tag.putInt("TrackBedY", trackBedY);
        tag.putInt("TrackMinZ", trackMinZ);
        tag.putInt("TrackMaxZ", trackMaxZ);
        tag.putBoolean("AutoExtendTrack", autoExtendTrack);
        tag.putDouble("RailCenterX", railCenterX);
        tag.putDouble("RailCenterY", railCenterY);
        tag.putDouble("LastShipWorldZ", lastShipWorldZ);
        tag.putInt("ShipOriginX", shipOriginX);
        tag.putInt("ShipOriginY", shipOriginY);
        tag.putInt("ShipOriginZ", shipOriginZ);
        tag.putInt("ShipMinX", shipMinX);
        tag.putInt("ShipMinY", shipMinY);
        tag.putInt("ShipMinZ", shipMinZ);
        tag.putInt("ShipMaxX", shipMaxX);
        tag.putInt("ShipMaxY", shipMaxY);
        tag.putInt("ShipMaxZ", shipMaxZ);
        tag.putInt("ThrottleLevel", throttleLevel);
        tag.putBoolean("BrakeEngaged", brakeEngaged);
        tag.putDouble("CurrentSpeed", currentSpeed);
        tag.putInt("CoalTicks", coalTicks);
        tag.putBoolean("OutOfCoalNotified", outOfCoalNotified);
        tag.putInt("TvRetrofitVersion", tvRetrofitVersion);
        if (catUuid != null) {
            tag.putUUID("CatUuid", catUuid);
        }
        return tag;
    }

    public void clearTrain() {
        hasTrain = false;
        engineOn = false;
        heatUntil = 0;
        coalTicks = 0;
        shipId = -1L;
        throttleLevel = 0;
        brakeEngaged = true;
        currentSpeed = 0.0;
        catUuid = null;
        outOfCoalNotified = false;
        // A train built from now on already contains the TV.
        tvRetrofitVersion = TV_RETROFIT_VERSION;
        setDirty();
    }

    public BlockPos shipOriginPos() {
        return new BlockPos(shipOriginX, shipOriginY, shipOriginZ);
    }

    public BlockPos localToShipBlock(int lx, int ly, int lz) {
        return new BlockPos(shipOriginX + lx, shipOriginY + ly, shipOriginZ + lz);
    }

    public boolean hasTrain() { return hasTrain; }

    public int getTvRetrofitVersion() { return tvRetrofitVersion; }
    public boolean needsTvRetrofit() { return hasTrain && tvRetrofitVersion < TV_RETROFIT_VERSION; }
    public void markTvRetrofitted() {
        tvRetrofitVersion = TV_RETROFIT_VERSION;
        setDirty();
    }
    public void setHasTrain(boolean hasTrain) { this.hasTrain = hasTrain; setDirty(); }

    public long getShipId() { return shipId; }
    public void setShipId(long shipId) { this.shipId = shipId; setDirty(); }
    public boolean isVsAssembled() { return hasTrain && shipId >= 0L; }

    public int getTrackOriginX() { return trackOriginX; }
    public int getTrackBedY() { return trackBedY; }
    public int getTrackMinZ() { return trackMinZ; }
    public int getTrackMaxZ() { return trackMaxZ; }
    public void setTrackBounds(int originX, int bedY, int minZ, int maxZ) {
        this.trackOriginX = originX;
        this.trackBedY = bedY;
        this.trackMinZ = minZ;
        this.trackMaxZ = maxZ;
        setDirty();
    }
    public void setTrackMaxZ(int maxZ) { this.trackMaxZ = maxZ; setDirty(); }
    public void setTrackMinZ(int minZ) { this.trackMinZ = minZ; setDirty(); }

    public boolean isAutoExtendTrack() { return autoExtendTrack; }
    public void setAutoExtendTrack(boolean autoExtendTrack) { this.autoExtendTrack = autoExtendTrack; setDirty(); }

    public double getRailCenterX() { return railCenterX; }
    public double getRailCenterY() { return railCenterY; }
    public double getLastShipWorldZ() { return lastShipWorldZ; }
    public void setRailCenter(double x, double y, double z) {
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return;
        this.railCenterX = x;
        this.railCenterY = y;
        this.lastShipWorldZ = z;
        setDirty();
    }
    public void setLastShipWorldZ(double z) {
        if(!Double.isFinite(z))return;
        this.lastShipWorldZ = z;
        setDirty();
    }

    public int getShipOriginX() { return shipOriginX; }
    public int getShipOriginY() { return shipOriginY; }
    public int getShipOriginZ() { return shipOriginZ; }
    public void setShipOrigin(int x, int y, int z) {
        this.shipOriginX = x;
        this.shipOriginY = y;
        this.shipOriginZ = z;
        setDirty();
    }

    public int getShipMinX() { return shipMinX; }
    public int getShipMinY() { return shipMinY; }
    public int getShipMinZ() { return shipMinZ; }
    public int getShipMaxX() { return shipMaxX; }
    public int getShipMaxY() { return shipMaxY; }
    public int getShipMaxZ() { return shipMaxZ; }
    public void setShipBounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        this.shipMinX = minX;
        this.shipMinY = minY;
        this.shipMinZ = minZ;
        this.shipMaxX = maxX;
        this.shipMaxY = maxY;
        this.shipMaxZ = maxZ;
        setDirty();
    }

    public int getThrottleLevel() { return throttleLevel; }
    public void setThrottleLevel(int throttleLevel) {
        this.throttleLevel = Math.max(TrainConstants.MIN_THROTTLE, Math.min(TrainConstants.MAX_THROTTLE, throttleLevel));
        setDirty();
    }

    public boolean isBrakeEngaged() { return brakeEngaged; }
    public void setBrakeEngaged(boolean brakeEngaged) {
        this.brakeEngaged = brakeEngaged;
        setDirty();
    }

    public double getCurrentSpeed() { return currentSpeed; }
    public void setCurrentSpeed(double currentSpeed) {
        this.currentSpeed = TrainMotion.validSpeed(currentSpeed)?currentSpeed:0.0;
        setDirty();
    }

    public int getCoalTicks() { return coalTicks; }
    public void setCoalTicks(int coalTicks) {
        this.coalTicks = Math.max(0, Math.min(TrainConstants.MAX_COAL_TICKS, coalTicks));
        if (this.coalTicks > 0) {
            this.outOfCoalNotified = false;
        }
        setDirty();
    }

    public boolean hasCoal() { return coalTicks > 0; }
    public float getCoalFraction() { return coalTicks / (float) TrainConstants.MAX_COAL_TICKS; }

    public boolean isOutOfCoalNotified() { return outOfCoalNotified; }
    public void setOutOfCoalNotified(boolean notified) { this.outOfCoalNotified = notified; setDirty(); }

    @Nullable
    public UUID getCatUuid() { return catUuid; }
    public void setCatUuid(@Nullable UUID catUuid) { this.catUuid = catUuid; setDirty(); }
}
