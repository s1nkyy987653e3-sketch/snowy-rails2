package com.snowyrails.world;

import com.snowyrails.world.RouteConstants.PoiSpec;
import com.snowyrails.world.RouteConstants.ShelterBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Persistent Overworld state for the winter railway route: anchor coordinates, world-seeded
 * random POIs, built station/gate/POI records, snowfall toggle, and cold ruin bounding boxes.
 */
public class RouteSavedData extends SavedData {
    private static final String DATA_NAME = "snowyrails_route";

    private boolean initialized = false;
    private int originX = 0;
    private int bedY = 64;
    private int originZ = 0;
    private long routeSeed = 0L;

    private boolean depotBuilt = false;
    private int stationsBuiltMask = 0;
    private int stationsAnnouncedMask = 0;
    private int gatesBuiltMask = 0;
    private int gatesOpenMask = 0;
    private final Set<Integer> builtPoiIds = new HashSet<>();
    private boolean snowfallEnabled = true;

    private final List<ShelterBox> coldRuins = new ArrayList<>();
    private transient List<PoiSpec> cachedPois = null;

    public static RouteSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(RouteSavedData::load, RouteSavedData::new, DATA_NAME);
    }

    public static RouteSavedData load(CompoundTag tag) {
        RouteSavedData d = new RouteSavedData();
        d.initialized = tag.getBoolean("Init");
        d.originX = tag.getInt("OriginX");
        d.bedY = tag.getInt("BedY");
        d.originZ = tag.getInt("OriginZ");
        d.routeSeed = tag.contains("RouteSeed") ? tag.getLong("RouteSeed") : 0x5E0E1201L;
        d.depotBuilt = tag.getBoolean("DepotBuilt");
        d.stationsBuiltMask = tag.getInt("StationsBuilt");
        d.stationsAnnouncedMask = tag.getInt("StationsAnnounced");
        d.gatesBuiltMask = tag.getInt("GatesBuilt");
        d.gatesOpenMask = tag.getInt("GatesOpen");
        d.snowfallEnabled = !tag.contains("Snowfall") || tag.getBoolean("Snowfall");

        if (tag.contains("BuiltPois", Tag.TAG_INT_ARRAY)) {
            for (int id : tag.getIntArray("BuiltPois")) {
                d.builtPoiIds.add(id);
            }
        }

        ListTag ruins = tag.getList("ColdRuins", Tag.TAG_COMPOUND);
        for (int i = 0; i < ruins.size(); i++) {
            CompoundTag b = ruins.getCompound(i);
            d.coldRuins.add(new ShelterBox(
                    b.getInt("x0"), b.getInt("y0"), b.getInt("z0"),
                    b.getInt("x1"), b.getInt("y1"), b.getInt("z1")
            ));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Init", initialized);
        tag.putInt("OriginX", originX);
        tag.putInt("BedY", bedY);
        tag.putInt("OriginZ", originZ);
        tag.putLong("RouteSeed", routeSeed);
        tag.putBoolean("DepotBuilt", depotBuilt);
        tag.putInt("StationsBuilt", stationsBuiltMask);
        tag.putInt("StationsAnnounced", stationsAnnouncedMask);
        tag.putInt("GatesBuilt", gatesBuiltMask);
        tag.putInt("GatesOpen", gatesOpenMask);
        tag.putBoolean("Snowfall", snowfallEnabled);

        int[] arr = new int[builtPoiIds.size()];
        int idx = 0;
        for (int id : builtPoiIds) {
            arr[idx++] = id;
        }
        tag.putIntArray("BuiltPois", arr);

        ListTag ruins = new ListTag();
        for (ShelterBox s : coldRuins) {
            CompoundTag b = new CompoundTag();
            b.putInt("x0", s.minX());
            b.putInt("y0", s.minY());
            b.putInt("z0", s.minZ());
            b.putInt("x1", s.maxX());
            b.putInt("y1", s.maxY());
            b.putInt("z1", s.maxZ());
            ruins.add(b);
        }
        tag.put("ColdRuins", ruins);
        return tag;
    }

    public void reset(int originX, int bedY, int originZ, long seed) {
        this.initialized = true;
        this.originX = originX;
        this.bedY = bedY;
        this.originZ = originZ;
        this.routeSeed = seed;
        this.depotBuilt = false;
        this.stationsBuiltMask = 0;
        this.stationsAnnouncedMask = 0;
        this.gatesBuiltMask = 0;
        this.gatesOpenMask = 0;
        this.builtPoiIds.clear();
        this.coldRuins.clear();
        this.cachedPois = null;
        setDirty();
    }

    public void reset(int originX, int bedY, int originZ) {
        reset(originX, bedY, originZ, this.routeSeed != 0L ? this.routeSeed : 0x5E0E1201L);
    }

    public boolean isInitialized() { return initialized; }
    public int getOriginX() { return originX; }
    public int getBedY() { return bedY; }
    public int getOriginZ() { return originZ; }
    public long getRouteSeed() { return routeSeed; }

    public List<PoiSpec> getPois() {
        if (cachedPois == null) {
            cachedPois = RouteConstants.generatePois(routeSeed);
        }
        return cachedPois;
    }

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
        int bit = 1 << num;
        if (open) {
            this.gatesOpenMask |= bit;
        } else {
            this.gatesOpenMask &= ~bit;
        }
        setDirty();
    }

    public boolean isPoiBuilt(int id) { return builtPoiIds.contains(id); }
    public void markPoiBuilt(int id) {
        if (builtPoiIds.add(id)) {
            setDirty();
        }
    }

    public boolean isSnowfallEnabled() { return snowfallEnabled; }
    public void setSnowfallEnabled(boolean enabled) { this.snowfallEnabled = enabled; setDirty(); }

    public void addColdRuin(ShelterBox box) {
        if (!coldRuins.contains(box)) {
            coldRuins.add(box);
            setDirty();
        }
    }

    public List<ShelterBox> getColdRuins() {
        return Collections.unmodifiableList(coldRuins);
    }

    public boolean isInsideAnyColdRuin(double x, double y, double z) {
        for (ShelterBox b : coldRuins) {
            if (b.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }
}
