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
 * Persistent Overworld state for the winter railway route: anchor coordinates, world-preset mode,
 * world-seeded random POIs, built station/gate/POI records, snowfall toggle, cold ruin boxes,
 * and warm peaceful survivor home boxes.
 */
public class RouteSavedData extends SavedData {
    private static final String DATA_NAME = "snowyrails_route";

    private boolean initialized = false;
    private boolean flatWorld = false;
    private boolean flatWorldConfigured = false;
    private boolean daylightCycleMigrated = false;
    private int originX = 0;
    private int bedY = 63;
    private int originZ = 0;
    private long routeSeed = 0L;

    private boolean depotBuilt = false;
    private int stationsBuiltMask = 0;
    private int stationsAnnouncedMask = 0;
    private int gatesBuiltMask = 0;
    private int gatesOpenMask = 0;
    private final Set<Integer> builtPoiIds = new HashSet<>();
    private boolean snowfallEnabled = true;
    // 0 = existing 0.9.0 route, 1 = river/lake-aware 0.10.0 layout. Persist this so
    // built-POI IDs never silently change meaning after upgrading an existing world.
    private int poiLayoutVersion = 1;
    // Existing 0.9.0 chunks have no power line. They are upgraded lazily only while loaded,
    // never by force-loading the entire 20 km route. One entry per restored Z-chunk.
    private int powerLineLayoutVersion = 1;
    private final Set<Integer> restoredPowerChunks = new HashSet<>();
    // One-time, non-destructive roof-light upgrades for already-built preset structures.
    private final Set<Integer> beaconCheckedPois = new HashSet<>();
    private int beaconCheckedStations = 0;
    // Three apartment partitions x eleven columns. Missing in old saves = unchecked.
    // Persist individual columns so unloaded chunks are retried without revisiting edits.
    static final int STATION_ONE_WALL_COLUMNS = 33;
    private static final long ALL_STATION_ONE_WALL_COLUMNS = (1L << STATION_ONE_WALL_COLUMNS) - 1L;
    private long stationOneWallColumnsChecked = 0L;
    // An old city intersection is checked exactly once when all required chunks
    // are available. Missing from pre-0.12.6 saves means none checked yet.
    static final int STATION_THREE_ROAD_INTERSECTIONS = 18;
    private static final long ALL_STATION_THREE_ROAD_INTERSECTIONS = (1L << STATION_THREE_ROAD_INTERSECTIONS) - 1L;
    private long stationThreeRoadIntersectionsChecked = 0L;
    // Stable per-lamp progress: old saves lack the field and start unchecked.
    static final int STATION_THREE_LAMPS = 11;
    private static final long ALL_STATION_THREE_LAMPS = (1L << STATION_THREE_LAMPS) - 1L;
    private long stationThreeLampsChecked = 0L;
    // Route milestone: the yeti between stations 3 and 4 has been killed, so its drift must stay
    // cleared even after chunks are unloaded and reloaded. Old saves start undefeated.
    private boolean yetiDefeated = false;
    private boolean campaignCompleted = false;
    private int clothingReservesClaimed;
    private boolean starterCrowbarClaimed;

    private final List<ShelterBox> coldRuins = new ArrayList<>();
    private final List<ShelterBox> warmShelters = new ArrayList<>();
    private transient List<PoiSpec> cachedPois = null;

    public static RouteSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(RouteSavedData::load, RouteSavedData::new, DATA_NAME);
    }

    public static RouteSavedData load(CompoundTag tag) {
        RouteSavedData d = new RouteSavedData();
        d.initialized = tag.getBoolean("Init");
        d.flatWorld = tag.getBoolean("FlatWorld");
        d.flatWorldConfigured = tag.getBoolean("FlatConfigured");
        d.daylightCycleMigrated = tag.getBoolean("DaylightCycleRestoredV2");
        d.originX = tag.getInt("OriginX");
        d.bedY = tag.getInt("BedY");
        d.originZ = tag.getInt("OriginZ");
        d.routeSeed = tag.contains("RouteSeed") ? tag.getLong("RouteSeed") : 0x5E0E1201L;
        d.depotBuilt = tag.getBoolean("DepotBuilt");
        // Bit0 is opaque legacy data: preserve on disk, but never expose ID0 as a station/gate.
        d.stationsBuiltMask = tag.getInt("StationsBuilt") & 31;
        d.stationsAnnouncedMask = tag.getInt("StationsAnnounced") & 31;
        d.gatesBuiltMask = tag.getInt("GatesBuilt") & 15;
        d.gatesOpenMask = tag.getInt("GatesOpen") & 15;
        d.snowfallEnabled = !tag.contains("Snowfall") || tag.getBoolean("Snowfall");
        d.poiLayoutVersion = tag.contains("PoiLayoutVersion") ? tag.getInt("PoiLayoutVersion") : 0;
        d.powerLineLayoutVersion = tag.contains("PowerLineLayoutVersion") ? tag.getInt("PowerLineLayoutVersion") : 0;
        if (tag.contains("RestoredPowerChunks", Tag.TAG_INT_ARRAY)) {
            for (int chunkZ : tag.getIntArray("RestoredPowerChunks")) d.restoredPowerChunks.add(chunkZ);
        }
        if (tag.contains("BeaconCheckedPois", Tag.TAG_INT_ARRAY)) {
            for (int id : tag.getIntArray("BeaconCheckedPois")) d.beaconCheckedPois.add(id);
        }
        d.beaconCheckedStations = tag.getInt("BeaconCheckedStations") & 31;
        d.stationOneWallColumnsChecked = tag.getLong("StationOneWallColumnsChecked") & ALL_STATION_ONE_WALL_COLUMNS;
        d.stationThreeRoadIntersectionsChecked = tag.getLong("StationThreeRoadIntersectionsChecked")
                & ALL_STATION_THREE_ROAD_INTERSECTIONS;
        d.stationThreeLampsChecked = tag.getLong("StationThreeLampsChecked") & ALL_STATION_THREE_LAMPS;
        d.yetiDefeated = tag.getBoolean("YetiDefeated");
        d.campaignCompleted = tag.getBoolean("CampaignCompleted");
        d.clothingReservesClaimed = tag.getInt("ClothingReservesClaimedV1") & 14;
        d.starterCrowbarClaimed = tag.getBoolean("StarterCrowbarClaimedV1");

        if (tag.contains("BuiltPois", Tag.TAG_INT_ARRAY)) {
            for (int id : tag.getIntArray("BuiltPois")) {
                d.builtPoiIds.add(id);
            }
        }

        readBoxes(tag.getList("ColdRuins", Tag.TAG_COMPOUND), d.coldRuins);
        readBoxes(tag.getList("WarmShelters", Tag.TAG_COMPOUND), d.warmShelters);
        return d;
    }

    private static void readBoxes(ListTag list, List<ShelterBox> out) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag b = list.getCompound(i);
            out.add(new ShelterBox(
                    b.getInt("x0"), b.getInt("y0"), b.getInt("z0"),
                    b.getInt("x1"), b.getInt("y1"), b.getInt("z1")
            ));
        }
    }

    private static ListTag writeBoxes(List<ShelterBox> boxes) {
        ListTag list = new ListTag();
        for (ShelterBox s : boxes) {
            CompoundTag b = new CompoundTag();
            b.putInt("x0", s.minX());
            b.putInt("y0", s.minY());
            b.putInt("z0", s.minZ());
            b.putInt("x1", s.maxX());
            b.putInt("y1", s.maxY());
            b.putInt("z1", s.maxZ());
            list.add(b);
        }
        return list;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Init", initialized);
        tag.putBoolean("FlatWorld", flatWorld);
        tag.putBoolean("FlatConfigured", flatWorldConfigured);
        tag.putBoolean("DaylightCycleRestoredV2",daylightCycleMigrated);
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
        tag.putInt("PoiLayoutVersion", poiLayoutVersion);
        tag.putInt("PowerLineLayoutVersion", powerLineLayoutVersion);
        tag.putIntArray("RestoredPowerChunks", restoredPowerChunks.stream().mapToInt(Integer::intValue).toArray());
        tag.putIntArray("BeaconCheckedPois", beaconCheckedPois.stream().mapToInt(Integer::intValue).toArray());
        tag.putInt("BeaconCheckedStations", beaconCheckedStations);
        tag.putLong("StationOneWallColumnsChecked", stationOneWallColumnsChecked);
        tag.putLong("StationThreeRoadIntersectionsChecked", stationThreeRoadIntersectionsChecked);
        tag.putLong("StationThreeLampsChecked", stationThreeLampsChecked);
        tag.putBoolean("YetiDefeated", yetiDefeated);
        tag.putBoolean("CampaignCompleted", campaignCompleted);
        tag.putInt("ClothingReservesClaimedV1", clothingReservesClaimed);
        tag.putBoolean("StarterCrowbarClaimedV1", starterCrowbarClaimed);

        int[] arr = new int[builtPoiIds.size()];
        int idx = 0;
        for (int id : builtPoiIds) {
            arr[idx++] = id;
        }
        tag.putIntArray("BuiltPois", arr);
        tag.put("ColdRuins", writeBoxes(coldRuins));
        tag.put("WarmShelters", writeBoxes(warmShelters));
        return tag;
    }

    public void reset(int originX, int bedY, int originZ, long seed, boolean flatWorld) {
        this.initialized = true;
        this.flatWorld = flatWorld;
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
        this.warmShelters.clear();
        this.poiLayoutVersion = 1;
        this.powerLineLayoutVersion = 1;
        this.restoredPowerChunks.clear();
        this.beaconCheckedPois.clear();
        this.beaconCheckedStations = 0;
        this.stationOneWallColumnsChecked = 0L;
        this.stationThreeRoadIntersectionsChecked = 0L;
        this.stationThreeLampsChecked = 0L;
        this.yetiDefeated = false;
        this.campaignCompleted = false;
        this.clothingReservesClaimed = 0;
        this.starterCrowbarClaimed = false;
        this.cachedPois = null;
        setDirty();
    }

    public void reset(int originX, int bedY, int originZ, long seed) {
        reset(originX, bedY, originZ, seed, this.flatWorld);
    }

    public void reset(int originX, int bedY, int originZ) {
        reset(originX, bedY, originZ, this.routeSeed != 0L ? this.routeSeed : 0x5E0E1201L, this.flatWorld);
    }

    public boolean isInitialized() { return initialized; }
    public boolean isFlatWorld() { return flatWorld; }
    /** One-time upgrade: never rewind time or override later admin gamerules. */
    public void enableDayNightCycle(ServerLevel level) {
        if(daylightCycleMigrated)return;
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(true,level.getServer());
        daylightCycleMigrated=true;setDirty();
    }

    public boolean isFlatWorldConfigured() { return flatWorldConfigured; }
    public void setFlatWorldConfigured(boolean configured) { this.flatWorldConfigured = configured; setDirty(); }
    public int getOriginX() { return originX; }
    public int getBedY() { return bedY; }
    public int getOriginZ() { return originZ; }
    public long getRouteSeed() { return routeSeed; }
    public boolean isLegacyPoiLayout() { return flatWorld && poiLayoutVersion == 0; }
    public boolean needsPowerLineRetrofit() { return powerLineLayoutVersion == 0; }
    public boolean isPowerChunkRestored(int chunkZ) { return restoredPowerChunks.contains(chunkZ); }
    public void markPowerChunkRestored(int chunkZ) {
        if (restoredPowerChunks.add(chunkZ)) setDirty();
    }

    public List<PoiSpec> getPois() {
        if (cachedPois == null) {
            cachedPois = !flatWorld ? RouteConstants.generatePois(routeSeed, false)
                    : isLegacyPoiLayout() ? RouteConstants.getLegacyFlatWorldPoisCached(routeSeed)
                    : RouteConstants.getFlatWorldPoisCached(routeSeed);
        }
        return cachedPois;
    }

    public boolean isDepotBuilt() { return depotBuilt; }
    public void setDepotBuilt(boolean built) { this.depotBuilt = built; setDirty(); }

    private static int stationBit(int num) { return num>=1&&num<=4 ? 1<<num : 0; }
    private static int gateBit(int num) { return num>=1&&num<=3 ? 1<<num : 0; }
    public boolean isStationBuilt(int num) { return (stationsBuiltMask & stationBit(num)) != 0; }
    public void markStationBuilt(int num) {
        int next=stationsBuiltMask|stationBit(num);
        if(next!=stationsBuiltMask){stationsBuiltMask=next;setDirty();}
    }
    public boolean isStationAnnounced(int num) { return (stationsAnnouncedMask & stationBit(num)) != 0; }
    public void markStationAnnounced(int num) {
        int next=stationsAnnouncedMask|stationBit(num);
        if(next!=stationsAnnouncedMask){stationsAnnouncedMask=next;setDirty();}
    }
    public boolean isGateBuilt(int num) { return (gatesBuiltMask & gateBit(num)) != 0; }
    public void markGateBuilt(int num) {
        int next=gatesBuiltMask|gateBit(num);
        if(next!=gatesBuiltMask){gatesBuiltMask=next;setDirty();}
    }
    public boolean isGateOpen(int num) { return (gatesOpenMask & gateBit(num)) != 0; }
    public void setGateOpen(int num, boolean open) {
        int bit=gateBit(num);
        int next=open?gatesOpenMask|bit:gatesOpenMask&~bit;
        if(next!=gatesOpenMask){gatesOpenMask=next;setDirty();}
    }

    public boolean isBeaconPoiChecked(int id) { return beaconCheckedPois.contains(id); }
    public void markBeaconPoiChecked(int id) {
        if (beaconCheckedPois.add(id)) setDirty();
    }
    public boolean isBeaconStationChecked(int num) { return (beaconCheckedStations & stationBit(num)) != 0; }
    public void markBeaconStationChecked(int num) {
        int next = beaconCheckedStations | stationBit(num);
        if (next != beaconCheckedStations) { beaconCheckedStations = next; setDirty(); }
    }

    boolean isStationOneWallColumnChecked(int column) {
        return (stationOneWallColumnsChecked & (1L << column)) != 0L;
    }
    boolean areStationOneWallsChecked() {
        return stationOneWallColumnsChecked == ALL_STATION_ONE_WALL_COLUMNS;
    }
    void markStationOneWallColumnChecked(int column) {
        long next = stationOneWallColumnsChecked | (1L << column);
        if (next != stationOneWallColumnsChecked) { stationOneWallColumnsChecked = next; setDirty(); }
    }
    void markStationOneWallsChecked() {
        if (!areStationOneWallsChecked()) {
            stationOneWallColumnsChecked = ALL_STATION_ONE_WALL_COLUMNS;
            setDirty();
        }
    }

    boolean isStationThreeRoadIntersectionChecked(int index) {
        return (stationThreeRoadIntersectionsChecked & (1L << index)) != 0L;
    }
    boolean areStationThreeRoadsChecked() {
        return stationThreeRoadIntersectionsChecked == ALL_STATION_THREE_ROAD_INTERSECTIONS;
    }
    void markStationThreeRoadIntersectionChecked(int index) {
        long next = stationThreeRoadIntersectionsChecked | (1L << index);
        if (next != stationThreeRoadIntersectionsChecked) { stationThreeRoadIntersectionsChecked = next; setDirty(); }
    }
    void markStationThreeRoadsChecked() {
        if (!areStationThreeRoadsChecked()) {
            stationThreeRoadIntersectionsChecked = ALL_STATION_THREE_ROAD_INTERSECTIONS;
            setDirty();
        }
    }

    boolean isStationThreeLampChecked(int index) {
        return (stationThreeLampsChecked & (1L << index)) != 0L;
    }
    public boolean isStarterCrowbarClaimed() { return starterCrowbarClaimed; }
    public boolean claimStarterCrowbar() {
        if(!initialized||!isStationBuilt(1)||starterCrowbarClaimed)return false;
        starterCrowbarClaimed=true;setDirty();return true;
    }

    public boolean isClothingReserveClaimed(int station) {
        return station>=1&&station<=3&&(clothingReservesClaimed&(1<<station))!=0;
    }
    public boolean claimClothingReserve(int station) {
        if(station<1||station>3||!initialized||!isStationBuilt(station)||isClothingReserveClaimed(station))return false;
        clothingReservesClaimed|=1<<station;setDirty();return true;
    }

    public boolean isCampaignCompleted() { return campaignCompleted; }

    /** Team milestone, never inferred merely from generating or announcing the station. */
    public boolean tryCompleteCampaign(boolean finaleUnlocked, boolean eligibleArrival) {
        if(campaignCompleted||!initialized||!isStationBuilt(4)||!yetiDefeated||!finaleUnlocked||!eligibleArrival)return false;
        campaignCompleted=true;setDirty();return true;
    }

    public boolean isYetiDefeated() { return yetiDefeated; }

    public void markYetiDefeated() {
        if (!yetiDefeated) {
            yetiDefeated = true;
            setDirty();
        }
    }

    boolean areStationThreeLampsChecked() {
        return stationThreeLampsChecked == ALL_STATION_THREE_LAMPS;
    }
    void markStationThreeLampChecked(int index) {
        long next = stationThreeLampsChecked | (1L << index);
        if (next != stationThreeLampsChecked) { stationThreeLampsChecked = next; setDirty(); }
    }
    void markStationThreeLampsChecked() {
        if (!areStationThreeLampsChecked()) {
            stationThreeLampsChecked = ALL_STATION_THREE_LAMPS;
            setDirty();
        }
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

    public void removeWarmShelter(ShelterBox box) {
        if(warmShelters.remove(box))setDirty();
    }

    public void addWarmShelter(ShelterBox box) {
        if (!warmShelters.contains(box)) {
            warmShelters.add(box);
            setDirty();
        }
    }

    public boolean isInsideAnyWarmShelter(double x, double y, double z) {
        for (ShelterBox b : warmShelters) {
            if (b.contains(x, y, z)) {
                return true;
            }
        }
        return false;
    }
}
