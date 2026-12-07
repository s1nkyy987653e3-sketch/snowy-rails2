package com.snowyrails.world;

import com.snowyrails.world.RouteConstants.ShelterBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Persistent Overworld route state: anchors the railway line, tracks which stations,
 * semaphore gates, and roadside vignettes have already been built, and persists
 * guaranteed warm heated shelter boxes inside each station.
 */
public class RouteSavedData extends SavedData {
    private static final String DATA_NAME = "snowyrails_route";

    private boolean initialized = false;
    private int originX = 0;
    private int bedY = 64;
    private int originZ = 0;

    private boolean depotBuilt = false;
    private int stationsBuiltMask = 0;
    private int stationsAnnouncedMask = 0;
    private int gatesBuiltMask = 0;
    private int gatesOpenMask = 0;
    private int vignettesBuiltMask = 0;
    private boolean snowfallEnabled = true;

    private final List<ShelterBox> shelters = new ArrayList<>();

    public static RouteSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(RouteSavedData::load, RouteSavedData::new, DATA_NAME);
    }

    public static RouteSavedData load(CompoundTag tag) {
        RouteSavedData data = new RouteSavedData();
        data.initialized = tag.getBoolean("Initialized");
        data.originX = tag.getInt("OriginX");
        data.bedY = tag.getInt("BedY");
        data.originZ = tag.getInt("OriginZ");
        data.depotBuilt = tag.getBoolean("DepotBuilt");
        data.stationsBuiltMask = tag.getInt("StationsBuiltMask");
        data.stationsAnnouncedMask = tag.getInt("StationsAnnouncedMask");
        data.gatesBuiltMask = tag.getInt("GatesBuiltMask");
        data.gatesOpenMask = tag.getInt("GatesOpenMask");
        data.vignettesBuiltMask = tag.getInt("VignettesBuiltMask");
        data.snowfallEnabled = !tag.contains("SnowfallEnabled") || tag.getBoolean("SnowfallEnabled");

        ListTag list = tag.getList("Shelters", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag s = list.getCompound(i);
            data.shelters.add(new ShelterBox(
                    s.getInt("MinX"), s.getInt("MinY"), s.getInt("MinZ"),
                    s.getInt("MaxX"), s.getInt("MaxY"), s.getInt("MaxZ")
            ));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Initialized", initialized);
        tag.putInt("OriginX", originX);
        tag.putInt("BedY", bedY);
        tag.putInt("OriginZ", originZ);
        tag.putBoolean("DepotBuilt", depotBuilt);
        tag.putInt("StationsBuiltMask", stationsBuiltMask);
        tag.putInt("StationsAnnouncedMask", stationsAnnouncedMask);
        tag.putInt("GatesBuiltMask", gatesBuiltMask);
        tag.putInt("GatesOpenMask", gatesOpenMask);
        tag.putInt("VignettesBuiltMask", vignettesBuiltMask);
        tag.putBoolean("SnowfallEnabled", snowfallEnabled);

        ListTag list = new ListTag();
        for (ShelterBox b : shelters) {
            CompoundTag s = new CompoundTag();
            s.putInt("MinX", b.minX());
            s.putInt("MinY", b.minY());
            s.putInt("MinZ", b.minZ());
            s.putInt("MaxX", b.maxX());
            s.putInt("MaxY", b.maxY());
            s.putInt("MaxZ", b.maxZ());
            list.add(s);
        }
        tag.put("Shelters", list);
        return tag;
    }

    public void reset(int originX, int bedY, int originZ) {
        this.initialized = true;
        this.originX = originX;
        this.bedY = bedY;
        this.originZ = originZ;
        this.depotBuilt = false;
        this.stationsBuiltMask = 0;
        this.stationsAnnouncedMask = 0;
        this.gatesBuiltMask = 0;
        this.gatesOpenMask = 0;
        this.vignettesBuiltMask = 0;
        this.shelters.clear();
        setDirty();
    }

    public boolean isInitialized() { return initialized; }
    public int getOriginX() { return originX; }
    public int getBedY() { return bedY; }
    public int getOriginZ() { return originZ; }

    public boolean isDepotBuilt() { return depotBuilt; }
    public void setDepotBuilt(boolean built) { this.depotBuilt = built; setDirty(); }

    public boolean isStationBuilt(int num) { return (stationsBuiltMask & (1 << num)) != 0; }
    public void markStationBuilt(int num) { this.stationsBuiltMask |= (1 << num); setDirty(); }

    public boolean isStationAnnounced(int num) { return (stationsAnnouncedMask & (1 << num)) != 0; }
    public void markStationAnnounced(int num) { this.stationsAnnouncedMask |= (1 << num); setDirty(); }

    public boolean isGateBuilt(int num) { return (gatesBuiltMask & (1 << num)) != 0; }
    public void markGateBuilt(int num) { this.gatesBuiltMask |= (1 << num); setDirty(); }

    public boolean isGateOpen(int num) { return (gatesOpenMask & (1 << num)) != 0; }
    public void setGateOpen(int num, boolean open) {
        if (open) {
            this.gatesOpenMask |= (1 << num);
        } else {
            this.gatesOpenMask &= ~(1 << num);
        }
        setDirty();
    }

    public boolean isVignetteBuilt(int idx) { return (vignettesBuiltMask & (1 << idx)) != 0; }
    public void markVignetteBuilt(int idx) { this.vignettesBuiltMask |= (1 << idx); setDirty(); }

    public boolean isSnowfallEnabled() { return snowfallEnabled; }
    public void setSnowfallEnabled(boolean enabled) { this.snowfallEnabled = enabled; setDirty(); }

    public void addShelter(ShelterBox box) {
        if (!shelters.contains(box)) {
            shelters.add(box);
            setDirty();
        }
    }

    public List<ShelterBox> getShelters() {
        return Collections.unmodifiableList(shelters);
    }

    public boolean isInsideAnyShelter(double x, double y, double z) {
        for (ShelterBox b : shelters) {
            if (b.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }
}
