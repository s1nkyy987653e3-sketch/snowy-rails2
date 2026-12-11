import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteConstants.PoiSpec;
import com.snowyrails.world.RouteConstants.RiverSpec;
import com.snowyrails.world.VillageLayout;
import com.snowyrails.world.VillageLayout.House;
import com.snowyrails.world.CityLayout;
import com.snowyrails.world.CityLayout.Building;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Dependency-light invariants for deterministic route math, run by tests/test-route-math.sh. */
public final class RouteMathTest {
    private static final long[] SEEDS = {0L, 1L, 42L, -1L, 123456789L, Long.MIN_VALUE, Long.MAX_VALUE};
    // Captured from RouteConstants.generatePois(seed, true) in the shipped 0.9.0 commit b12e9e6.
    private static final String[] LEGACY = {
            "3c08191c5e3243fa70bb0d53c5a0aa82f1bb967d6c36c20e8078169a04bd4a00",
            "75ef308d8bd68d378562b7e8afd1b9a641010202537f04d897a3dc3863624ae6",
            "fb40caa0ba64b48b11c53b7753945040b0aac75931dfb2518be858450226f7ea",
            "d0ee5ee4cb5e675f016d0649f1904b71bbe651f891eea82373ddb28faa81029b",
            "7f6249bc406d1deebd58789d448a259a5d9fb8ab99ecf0e93c16036acefba187",
            "cd9918b82ea0de6d9a24fc0d828210046b674240f561fa42232fe6c40123e0d4",
            "b1c4be3ce16ae3691eabc489dba5d074d3643489f3dd70af458399d58ae7f951"
    };

    // The 0.10/0.11 layout is also persisted in newer worlds; terrain fixes must not reshuffle its POIs.
    private static final String[] CURRENT = {
            "084438a0921583247d7c298a4e4ee3d8c84ef9d9ea6e47c5db29fd62cd1d9ea2",
            "7f23cf82292795c8a4a0287a0369b868da1567f19a29ddf36eb2d72cd5adaf30",
            "5690988c95a3ae254ee4c47bda93b9401998bd4f288c3e69c840bc1a3f825b25",
            "8ae46a040ae4c5589b6f93db09dd3250247774c68708813c6b4e821e294181c9",
            "759d0ac853f9765c1bceeacbe28a4ecde42cee3b6e7ac397db62e6915de774f7",
            "a6ee5060b3f110bd4ddf95e4c551003af6f9cf603ec95a8ae8fc0054ff8bb5e4",
            "1fa038294a04a8375adf422472256ae9ddfae7441cfdb8720f082da295099f5f"
    };

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void testDepotSkyline() {
        for (long seed : SEEDS) {
            var houses = com.snowyrails.world.DepotApproachLayout.houses(seed);
            check(houses.size() >= 300, "extended approach and seven-layer terminal must form a large city");
            check(houses.equals(com.snowyrails.world.DepotApproachLayout.houses(seed)), "skyline deterministic");
            int warm = 0, violet = 0, dark = 0;
            java.util.Set<Long> masks = new java.util.HashSet<>();
            java.util.Set<Integer> setbacks = new java.util.HashSet<>();
            java.util.Set<Integer> heights = new java.util.HashSet<>();
            int leftLayers = 0, rightLayers = 0;
            for (var h : houses) {
                check(h.floors() >= 2 && h.floors() <= 7, "2-7 storey skyline");
                heights.add(h.floors());
                check(h.z() >= 15900 && h.z() + h.depth() <= 20180, "city starts just after yeti and ends behind depot");
                check(com.snowyrails.world.DepotApproachLayout.district(h.x(), h.z())
                        && com.snowyrails.world.DepotApproachLayout.district(h.x()+h.width()-1,h.z()+h.depth()-1),
                        "every house is inside the flat reserved terrain");
                if (h.z() < 19680) {
                    check(h.x() >= com.snowyrails.world.DepotApproachLayout.firstRowX(h.z())-1, "houses remain distant on approach");
                    for (int x=12;x<h.x();x++) check(com.snowyrails.world.DepotApproachLayout.noTrees(x,h.z()),
                            "forest must not obstruct the view from rails");
                } else if (h.z() < 19722) {
                    if (h.x()<0)leftLayers++;else rightLayers++;
                }
                check(masks.add(h.lights()), "houses must not share light patterns");
                setbacks.add(h.x());
                for (var other : houses) {
                    if (h.id() >= other.id()) continue;
                    check(h.x() + h.width() <= other.x() || other.x() + other.width() <= h.x()
                            || h.z() + h.depth() <= other.z() || other.z() + other.depth() <= h.z(), "houses overlap");
                }
                for (int floor = 0; floor < h.floors(); floor++) for (int bay = 0; bay < 6; bay++) {
                    switch (com.snowyrails.world.DepotApproachLayout.window(h, 0, floor, bay)) {
                        case WARM -> warm++;
                        case VIOLET -> violet++;
                        case DARK -> dark++;
                    }
                }
            }
            int trees=0;
            for (int z=16000;z<20100;z+=16) for(int x=24;x<280;x+=8) {
                double h=com.snowyrails.world.DepotLandscape.height(seed,x,z);
                check(h>=0 && h<3,"only gentle snow relief");
                var tree=com.snowyrails.world.DepotLandscape.tree(seed,x,z);
                if(tree.present())trees++;
            }
            check(trees>0 && trees<150,"isolated trees, never a continuous forest");
            for(var h:houses) {
                check(com.snowyrails.world.DepotLandscape.height(seed,h.x(),h.z())==0,"foundations stay flat");
                check(!com.snowyrails.world.DepotLandscape.tree(seed,h.x(),h.z()).present(),"no tree intersects building");
            }
            check(com.snowyrails.world.DepotLandscape.weight(0,20000)==0,"track protected from landscaping");
            check(com.snowyrails.world.DepotLandscape.weight(30,20000)==0,"depot protected from landscaping");
            check(com.snowyrails.world.DepotApproachLayout.ruinOverlaps(70,90,19295,19305),"ruin footprint may not cross safe-city boundary");
            check(!com.snowyrails.world.DepotApproachLayout.ruinFree(70,15000),"station three ruins retained");
            check(setbacks.size() >= 10, "rows must have depth variation");
            check(heights.size() == 6, "all heights from 2 through 7 floors are used");
            check(leftLayers == 7 && rightLayers == 7, "seven depth layers on each side of terminal");
            check(com.snowyrails.world.DepotApproachLayout.firstRowX(15900) == 125
                    && com.snowyrails.world.DepotApproachLayout.firstRowX(19680) == 79, "approach tapers towards depot");
            check(!com.snowyrails.world.DepotApproachLayout.district(30,20000), "never terraform depot hall");
            check(!com.snowyrails.world.DepotApproachLayout.noTrees(0,19000), "never alter track corridor");
            check(!com.snowyrails.world.DepotApproachLayout.district(80,15800), "yeti arena stays unchanged");
            check(violet > 0 && warm > violet * 6 && dark > 0, "rare purple, mostly warm, some dark");
            check(!com.snowyrails.world.DepotApproachLayout.district(-80, 19000), "no houses on forest side");
        }
    }

    private static String digest(List<PoiSpec> pois) throws Exception {
        byte[] bytes = MessageDigest.getInstance("SHA-256")
                .digest(pois.toString().getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(bytes);
    }

    private static void testSavedLayouts() throws Exception {
        for (int i = 0; i < SEEDS.length; i++) {
            long seed = SEEDS[i];
            List<PoiSpec> legacy = RouteConstants.getLegacyFlatWorldPoisCached(seed);
            check(digest(legacy).equals(LEGACY[i]), "0.9.0 POI layout changed for seed " + seed);
            check(legacy.equals(RouteConstants.getLegacyFlatWorldPoisCached(seed)), "legacy cache differs");
            List<PoiSpec> current = RouteConstants.getFlatWorldPoisCached(seed);
            check(digest(current).equals(CURRENT[i]), "0.10/0.11 POI layout changed for seed " + seed);
            check(current.equals(RouteConstants.generatePois(seed, true)), "nondeterministic current layout: " + seed);
            for (int n = 0; n < current.size(); n++) {
                PoiSpec p = current.get(n);
                check(p.id() == n, "non-sequential POI ID");
                check(RouteConstants.isPlainsAreaForPoi(seed, p.sideX(), p.zOffset(), p.clearHalfZ(), p.depthOutwardX()),
                        "accepted POI failed its own placement predicate: " + p);
                int endX = p.sideX() + Integer.signum(p.sideX()) * p.depthOutwardX();
                for (int x = Math.min(p.sideX(), endX); x <= Math.max(p.sideX(), endX); x++) {
                    for (int z = p.zOffset() - p.clearHalfZ(); z <= p.zOffset() + p.clearHalfZ(); z++) {
                        check(RouteConstants.sampleFlatTreeDensityAt(seed, x, z) <= 0.05F,
                                "forest in POI footprint: " + seed + " " + p + " at " + x + "," + z);
                        check(RouteConstants.sampleRiverDepth(seed, x, z) <= 0.01F,
                                "river in POI footprint: " + seed + " " + p + " at " + x + "," + z);
                        check(RouteConstants.sampleLakeRawFactor(seed, x, z) <= 0.04F,
                                "lake in POI footprint: " + seed + " " + p + " at " + x + "," + z);
                        check(RouteConstants.distanceToAnyFlatClearing(seed, x, z) == 0,
                                "POI lacks terrain clearing: " + seed + " " + p);
                    }
                }
                if (p.kind() == RouteConstants.POI_KIND_MICRO_RUIN) {
                    check(Math.abs(p.sideX()) >= 17, "micro POI overlaps power corridor");
                }
            }
        }
    }

    private static void testRiversAndPowerLine() {
        for (long seed : SEEDS) {
            List<RiverSpec> rivers = RouteConstants.getFlatRiverCrossings(seed);
            check(rivers.size() == 12, "expected three bridges per leg");
            for (RiverSpec river : rivers) {
                check(RouteConstants.findBridgeRiverAtZ(seed, river.centerZ()) != null, "missing bridge");
                check(RouteConstants.sampleRiverDepth(seed, 0, river.centerZ()) > 0.99F, "river misses tracks");
                check(river.bridgeMaxZ() - river.bridgeMinZ() >= 28, "bridge too short");
                for (var station : RouteConstants.STATIONS) {
                    check(Math.abs(river.centerZ() - station.zOffset()) > station.halfLengthZ() + 90,
                            "river intersects station apron");
                }
            }
        }
        check(RouteConstants.POWER_LINE_X + 3 <= -6, "conductor overlaps train clearance");
        check(RouteConstants.POWER_LINE_END_Z == RouteConstants.STATIONS.get(3).zOffset() - 34,
                "line does not end at depot intake");
        for (int z = RouteConstants.POWER_LINE_START_Z; z <= RouteConstants.POWER_LINE_END_Z; z++) {
            int phase = RouteConstants.powerLinePhaseOffsetY(z);
            int shield = RouteConstants.powerLineShieldOffsetY(z);
            check(phase >= 6 && phase <= 8 && shield >= 11 && shield <= 13, "invalid wire sag");
            if (Math.floorMod(z, RouteConstants.POWER_LINE_STEP) == 0) {
                check(phase == 8 && shield == 13, "wire does not meet pole insulators");
            }
        }
        for (int crossing : new int[]{14975, 15027}) {
            for (int z = crossing - 6; z <= crossing + 6; z++) {
                check(RouteConstants.isPowerLinePoleSuppressed(z), "pole blocks crossing at " + z);
            }
        }
    }

    private static void testSmallerTerrainFoundations() {
        long seed = 42L;
        for (int z : new int[]{0, 444, 5000, 10000, 15000, 19966, 20000}) {
            for (int x = -12; x <= 8; x++) {
                check(RouteConstants.distanceToTerrainFoundation(seed, x, z) == 0,
                        "railway or power corridor lost clearance at " + x + "," + z);
            }
        }
        for (List<PoiSpec> layout : List.of(RouteConstants.getFlatWorldPoisCached(seed),
                RouteConstants.getLegacyFlatWorldPoisCached(seed))) {
            for (PoiSpec p : layout) {
                for (int x : new int[]{p.groundMinX(), (p.groundMinX() + p.groundMaxX()) / 2, p.groundMaxX()}) {
                    for (int z : new int[]{p.zOffset() - p.groundHalfZ(), p.zOffset(), p.zOffset() + p.groundHalfZ()}) {
                        check(RouteConstants.distanceToTerrainFoundation(seed, x, z) == 0,
                                "POI foundation is not level: " + p + " at " + x + "," + z);
                    }
                }
            }
        }
        PoiSpec micro = RouteConstants.getFlatWorldPoisCached(seed).stream()
                .filter(p -> p.kind() == RouteConstants.POI_KIND_MICRO_RUIN).findFirst().orElseThrow();
        int apronX = micro.sideX() < 0 ? micro.groundMinX() - 4 : micro.groundMaxX() + 4;
        check(RouteConstants.distanceToAnyFlatClearing(seed, apronX, micro.zOffset()) == 0,
                "fixture must be inside the old large reservation");
        check(RouteConstants.distanceToTerrainFoundation(seed, apronX, micro.zOffset()) >= 3,
                "micro-ruin apron is still an entirely level rectangle");
        check(RouteConstants.distanceToAnyFlatClearing(seed, 48, 10000) == 0
                        && RouteConstants.distanceToTerrainFoundation(seed, 48, 10000) > 0,
                "the village is still one level rectangle");
        House first = VillageLayout.houses().get(0);
        check(RouteConstants.distanceToTerrainFoundation(seed, first.x(), VillageLayout.STATION_Z + first.z()) == 0,
                "village hut floor is not reserved");
        check(RouteConstants.distanceToTerrainFoundation(seed, 25, 5000) == 0
                        && RouteConstants.distanceToTerrainFoundation(seed, 57, 5000) == 0
                        && RouteConstants.distanceToTerrainFoundation(seed, 62, 5000) > 0,
                "station district footprint or its natural apron is wrong");
        check(RouteConstants.distanceToTerrainFoundation(seed, 58, 15070) == 0
                        && RouteConstants.distanceToTerrainFoundation(seed, 23, 20055) == 0,
                "city or depot working area is not reserved");
    }

    private static void testVillageLayout() {
        List<House> houses = VillageLayout.houses();
        check(houses.size() == 35, "village must contain exactly 35 parcels");
        var types = java.util.EnumSet.noneOf(VillageLayout.HouseType.class);
        int left = 0, right = 0, small = 0, twoStorey = 0, collapsed = 0, buried = 0, alongZ = 0;
        for (int i = 0; i < houses.size(); i++) {
            House h = houses.get(i);
            types.add(h.type());
            check(h.number() == i + 1, "house numbers must be unique and sequential");
            if (h.side() < 0) left++; else right++;
            if (h.type().width() <= 7 && h.type().depth() <= 7) small++;
            if (h.type().twoStorey()) twoStorey++;
            if (h.collapsedRoof()) collapsed++;
            if (h.buriedInSnow()) buried++;
            if (h.gableAlongZ()) alongZ++;
            check(h.minZ() - 1 >= -70 && h.maxZ() + 1 <= 70
                            && h.minX() - 1 >= -54 && h.maxX() + 1 <= 54,
                    "roof escaped the original station reservation: " + h);
            check(h.side() < 0 ? h.maxX() + 1 < -12 : h.minX() - 1 > 8,
                    "house or roof intersects rails/power line: " + h);
            for (int x : new int[]{h.minX(), h.x(), h.maxX()}) {
                for (int z : new int[]{h.minZ(), h.z(), h.maxZ()}) {
                    int worldZ = VillageLayout.STATION_Z + z;
                    check(RouteConstants.distanceToTerrainFoundation(42L, x, worldZ) == 0,
                            "unprepared house footprint " + h);
                    check(RouteConstants.sampleRiverDepth(42L, x, worldZ) == 0.0F
                                    && RouteConstants.sampleLakeRawFactor(42L, x, worldZ) == 0.0F,
                            "house overlaps water " + h);
                }
            }
            for (int j = i + 1; j < houses.size(); j++) {
                House b = houses.get(j);
                boolean roofOverlap = h.minX() - 1 <= b.maxX() + 1 && h.maxX() + 1 >= b.minX() - 1
                        && h.minZ() - 1 <= b.maxZ() + 1 && h.maxZ() + 1 >= b.minZ() - 1;
                check(!roofOverlap, "house roofs overlap: " + h + " / " + b);
            }
        }
        check(houses.stream().map(House::z).distinct().count()>=25,"village must not form nine regular rows");
        for(House h:houses)check(VillageLayout.paths().contains(VillageLayout.key(h.frontX()-h.side(),h.z())),"every entrance connects to footpath network");
        for(long key:VillageLayout.paths())for(House h:houses) {
            int x=(int)(key>>32),z=(int)key;
            check(!(x>=h.minX()&&x<=h.maxX()&&z>=h.minZ()&&z<=h.maxZ()),"footpath cuts through house");
        }
        check(houses.stream().filter(h->h.type()==VillageLayout.HouseType.SHOP_HOUSE).count()==1,"one village shop only");
        check(houses.stream().map(House::x).distinct().count()>12,"scattered setbacks, not four perfect rows");
        check(types.size() == 8 && left == 18 && right == 17, "missing house type or side");
        check(small >= 3 && twoStorey >= 8 && collapsed >= 5 && buried >= 5,
                "missing small, two-storey or snow-damaged variants");
        check(alongZ > 0 && alongZ < houses.size(), "all roofs have the same direction");
        for (int dz = -1; dz <= 1; dz++) {
            check(Math.floorMod(VillageLayout.STATION_Z + dz, RouteConstants.POWER_LINE_STEP) != 0,
                    "the foot crossing intersects a power-line mast row");
        }
        check(VillageLayout.surroundingForestDensity(78, 0) > 0.5F
                        && VillageLayout.surroundingForestDensity(-78, 0) > 0.5F
                        && VillageLayout.surroundingForestDensity(30, -100) > 0.5F
                        && VillageLayout.surroundingForestDensity(-30, 100) > 0.5F,
                "forest feature does not enclose the village");
        for (int z = -180; z <= 180; z++) {
            for (int x = -12; x <= 8; x++) {
                check(VillageLayout.surroundingForestDensity(x, z) == 0.0F,
                        "forest enters the train or power-line corridor");
            }
        }
        check(VillageLayout.surroundingForestDensity(80, 180) == 0.0F,
                "village forest reaches the semaphore");
        // POI generation must not be shuffled, and neither historical layout may
        // put a POI into a village parcel (including its clearing footprint).
        for (long seed : SEEDS) {
            for (List<PoiSpec> layout : List.of(RouteConstants.getFlatWorldPoisCached(seed),
                    RouteConstants.getLegacyFlatWorldPoisCached(seed))) {
                for (PoiSpec poi : layout) {
                    for (House h : houses) {
                        for (int x : new int[]{h.minX() - 1, h.maxX() + 1}) {
                            for (int z : new int[]{h.minZ() - 1, h.maxZ() + 1}) {
                                check(!poi.overlapsClearing(0, 0, x, VillageLayout.STATION_Z + z, 0),
                                        "saved POI overlaps village: " + poi + " / " + h);
                            }
                        }
                    }
                }
            }
        }
    }

    private record Cell(int x, int z) { }

    private static Cell cell(CityLayout.Furniture f) { return new Cell(f.x(), f.z()); }
    private static Cell front(CityLayout.Furniture f) {
        return new Cell(f.x() + f.heading().dx(), f.z() + f.heading().dz());
    }
    private static Cell behind(CityLayout.Furniture f) {
        return new Cell(f.x() - f.heading().dx(), f.z() - f.heading().dz());
    }
    private static boolean roomWall(Building b, Cell p) {
        return p.x() == b.minX() || p.x() == b.maxX() || p.z() == b.minZ()
                || p.z() == b.z() && p.x() != b.maxX() - 2;
    }
    private static boolean hasApproach(java.util.Set<Cell> reached, Cell c) {
        for (CityLayout.Heading dir : CityLayout.Heading.values())
            if (reached.contains(new Cell(c.x() + dir.dx(), c.z() + dir.dz()))) return true;
        return false;
    }

    /** Check all eight actual furniture footprints in every supported room size. */
    private static void testApartmentPlans() {
        for (int width : new int[]{9, 11}) for (int depth : new int[]{13, 15}) {
            Building b = new Building(1, 0, 0, 0, 0, width, depth, 4,
                    CityLayout.Kind.RESIDENCE, CityLayout.Facade.PANEL, CityLayout.Shop.GROCER);
            var variants = new java.util.HashSet<Integer>();
            var layouts = new java.util.HashSet<String>();
            for (int floor = 0; floor < 8; floor++) {
                CityLayout.ApartmentPlan p = CityLayout.apartmentPlan(b, floor);
                variants.add(p.variant());
                layouts.add(p.bed() + "/" + p.fridge() + "/" + p.table() + "/" + p.storage());
                var occupied = new java.util.HashSet<Cell>();
                for (CityLayout.Furniture f : List.of(p.bed(), p.fridge(), p.sink(), p.table(),
                        p.chair(), p.storage(), p.hobby())) {
                    check(f.x() > b.minX() && f.x() < b.maxX() && f.z() > b.minZ() && f.z() < b.z(),
                            "furniture outside the room: " + b + " " + p + " " + f);
                    check(occupied.add(cell(f)), "two pieces of furniture overlap: " + b + " " + p + " " + f);
                }
                Cell bedHead = front(p.bed());
                check(occupied.add(bedHead), "bed head overlaps furniture: " + b + " " + p);
                Cell headWall = new Cell(bedHead.x() + p.bed().heading().dx(), bedHead.z() + p.bed().heading().dz());
                check(roomWall(b, headWall), "bed head is not against a wall: " + b + " " + p);
                check(front(p.chair()).equals(cell(p.table())) && roomWall(b, behind(p.table())),
                        "chair must face the wall-side table: " + b + " " + p);
                for (CityLayout.Furniture f : List.of(p.fridge(), p.sink(), p.storage(), p.hobby()))
                    check(roomWall(b, behind(f)), "fixture has no wall behind it: " + b + " " + f);

                Cell start = new Cell(b.maxX() - 2, b.z() - 1);
                check(!occupied.contains(start), "apartment doorway is blocked: " + b + " " + p);
                var reached = new java.util.HashSet<Cell>();
                var queue = new java.util.ArrayDeque<Cell>();
                reached.add(start); queue.add(start);
                while (!queue.isEmpty()) {
                    Cell here = queue.removeFirst();
                    for (CityLayout.Heading d : CityLayout.Heading.values()) {
                        Cell n = new Cell(here.x() + d.dx(), here.z() + d.dz());
                        if (n.x() <= b.minX() || n.x() >= b.maxX() || n.z() <= b.minZ() || n.z() >= b.z()
                                || occupied.contains(n) || !reached.add(n)) continue;
                        queue.add(n);
                    }
                }
                for (CityLayout.Furniture f : List.of(p.fridge(), p.sink(), p.storage(), p.hobby()))
                    check(reached.contains(front(f)), "fixture front is inaccessible: " + b + " " + f);
                check(hasApproach(reached, cell(p.chair())) && hasApproach(reached, cell(p.bed()))
                                && hasApproach(reached, bedHead), "chair or bed is inaccessible: " + b + " " + p);
            }
            check(variants.size() == 8 && layouts.size() == 8, "eight real apartment arrangements are required");
        }
        var seen = new java.util.HashSet<Integer>();
        for (Building b : CityLayout.buildings()) if (b.kind() == CityLayout.Kind.RESIDENCE) {
            for (int floor = 1; floor < b.floors(); floor++) {
                int plan = CityLayout.apartmentPlan(b, floor).variant();
                seen.add(plan);
                if (floor > 1) check(plan != CityLayout.apartmentPlan(b, floor - 1).variant(),
                        "adjacent residential floors repeat a plan: " + b);
            }
        }
        check(seen.size() == 8, "not all apartment arrangements occur in the generated city: " + seen);
    }

    private static void testCityLayout() {
        List<Building> buildings = CityLayout.buildings();
        var station = RouteConstants.getStation(3);
        check(buildings.size() == 21 && station != null && station.zOffset() == CityLayout.STATION_Z,
                "station 3 must have 20 original parcels plus the new school");
        var facades = java.util.EnumSet.noneOf(CityLayout.Facade.class);
        var shops = java.util.EnumSet.noneOf(CityLayout.Shop.class);
        var floors = new java.util.HashSet<Integer>();
        int schools = 0, hospitals = 0, standalone = 0, residences = 0;
        check(CityLayout.MAIN_ROAD_MAX_X - CityLayout.MAIN_ROAD_MIN_X + 1 == 10,
                "main avenue must be exactly ten blocks wide");
        for (int i = 0; i < buildings.size(); i++) {
            Building b = buildings.get(i);
            check(b.number() == i + 1 && b.minX() > 8 && b.maxX() <= CityLayout.MAX_X
                            && b.minZ() >= CityLayout.MIN_Z && b.maxZ() <= CityLayout.MAX_Z,
                    "city building escaped the east-side station reservation: " + b);
            check(b.floors() >= 1 && b.floors() <= 4, "invalid floor count: " + b);
            floors.add(b.floors()); facades.add(b.facade());
            if (b.kind() == CityLayout.Kind.SCHOOL) {
                schools++;
                check(b.floors() == 2 && b.width() >= 17 && b.minX() > CityLayout.CITY_MAX_X,
                        "new school must have its own larger two-storey parcel");
            }
            if (b.kind() == CityLayout.Kind.HOSPITAL) { hospitals++; check(b.floors() == 3, "hospital should be small"); }
            if (b.kind() == CityLayout.Kind.STORE) {
                standalone++;
                check(b.shop() == CityLayout.Shop.SIX && b.floors() == 1, "Шестёрочка must be a separate one-storey shop");
            }
            if (b.kind() == CityLayout.Kind.RESIDENCE) {
                residences++;
                check(b.shop() != CityLayout.Shop.NONE && b.shop() != CityLayout.Shop.SIX && b.floors() >= 2,
                        "residence must have its own non-Шестёрочка ground-floor shop");
            }
            if (b.kind() == CityLayout.Kind.SCHOOL || b.kind() == CityLayout.Kind.HOSPITAL) {
                check(b.shop() == CityLayout.Shop.NONE, "civic building mislabelled as a shop");
            } else {
                check(shops.add(b.shop()), "two buildings repeat the same shop identity: " + b);
            }
            for (int road : CityLayout.LONGITUDINAL_ROADS) {
                check(b.maxX() < CityLayout.roadMinX(road) || b.minX() > CityLayout.roadMaxX(road),
                        "building blocks an avenue: " + b);
            }
            for (int road : CityLayout.CROSS_STREETS) {
                check(b.maxZ() < road - 1 || b.minZ() > road + 1, "building blocks a cross street: " + b);
            }
            check(b.maxX() < CityLayout.YARD_MIN_X || b.minX() > CityLayout.YARD_MAX_X
                            || b.maxZ() < CityLayout.YARD_MIN_Z || b.minZ() > CityLayout.YARD_MAX_Z,
                    "garage/kiosk yard overlaps a main building: " + b);
            for (int j = 0; j < i; j++) {
                Building a = buildings.get(j);
                check(a.maxX() < b.minX() || b.maxX() < a.minX()
                                || a.maxZ() < b.minZ() || b.maxZ() < a.minZ(),
                        "city buildings overlap: " + a + " / " + b);
            }
            for (long seed : SEEDS) {
                for (int x : new int[]{b.minX(), b.maxX()}) {
                    for (int z : new int[]{b.minZ(), b.maxZ()}) {
                        int worldZ = CityLayout.STATION_Z + z;
                        check(RouteConstants.sampleFlatTreeDensityAt(seed, x, worldZ) == 0.0F,
                                "city parcel is inside the forest");
                        check(RouteConstants.sampleRiverDepth(seed, x, worldZ) <= 0.01F
                                        && RouteConstants.sampleLakeRawFactor(seed, x, worldZ) <= 0.04F,
                                "water enters the city");
                        check(RouteConstants.distanceToTerrainFoundation(seed, x, worldZ) == 0,
                                "city foundation is not on the station's level terrain");
                    }
                }
                for (List<PoiSpec> layout : List.of(RouteConstants.getFlatWorldPoisCached(seed),
                        RouteConstants.getLegacyFlatWorldPoisCached(seed))) {
                    for (PoiSpec p : layout) {
                        int xEnd = p.sideX() + Integer.signum(p.sideX()) * p.depthOutwardX();
                        int pMinX = Math.min(p.sideX(), xEnd), pMaxX = Math.max(p.sideX(), xEnd);
                        int pMinZ = p.zOffset() - p.clearHalfZ(), pMaxZ = p.zOffset() + p.clearHalfZ();
                        check(pMaxX < b.minX() || b.maxX() < pMinX
                                        || pMaxZ < CityLayout.STATION_Z + b.minZ()
                                        || CityLayout.STATION_Z + b.maxZ() < pMinZ,
                                "saved POI overlaps city: " + p + " / " + b);
                    }
                }
            }
        }
        check(schools == 1 && hospitals == 1 && standalone == 1 && residences == 18
                        && floors.equals(java.util.Set.of(1, 2, 3, 4)),
                "city needs 18 residences, one separate shop, one hospital and the new school");
        check(shops.contains(CityLayout.Shop.WILD_BERRIES)
                        && facades.size() == CityLayout.Facade.values().length && shops.size() == CityLayout.Shop.values().length - 1,
                "city facade, Wild Berries pickup or unique shop variety disappeared");
        check(CityLayout.isCitySurface(72, -44) && CityLayout.isCitySurface(62, -44)
                        && !CityLayout.isCitySurface(72, 0), "school apron must be local, not an empty extra avenue");
        for (CityLayout.Vehicle vehicle : CityLayout.VEHICLES) {
            int reach = vehicle.kind() == CityLayout.VehicleKind.TRUCK ? 4 : 3;
            check(vehicle.x() - 2 >= CityLayout.MIN_X && vehicle.x() + 2 <= CityLayout.MAX_X
                            && vehicle.z() - reach >= CityLayout.MIN_Z && vehicle.z() + reach <= CityLayout.MAX_Z,
                    "vehicle left the east-side reservation: " + vehicle);
            for (Building b : buildings) {
                check(vehicle.x() + 2 < b.minX() || vehicle.x() - 2 > b.maxX()
                                || vehicle.z() + reach < b.minZ() || vehicle.z() - reach > b.maxZ(),
                        "vehicle overlaps a building: " + vehicle + " / " + b);
            }
        }
        check(CityLayout.CITY_MAX_X <= station.clearMaxX() && station.clearMaxX() == 64
                        && CityLayout.MIN_Z >= -station.halfLengthZ() && CityLayout.MAX_Z <= station.halfLengthZ(),
                "old station reservation changed");
        check(RouteConstants.isFlatWorldClearing(42L, 80, CityLayout.STATION_Z - 44)
                        && RouteConstants.distanceToTerrainFoundation(42L, 80, CityLayout.STATION_Z - 44) == 0
                        && RouteConstants.distanceToTerrainFoundation(42L, 80, CityLayout.STATION_Z) > 0,
                "school must be protected without flattening the rest of the new eastern strip");
    }

    private static void testCityStreetFurniture() {
        check(CityLayout.CROSS_STREETS.size() * CityLayout.LONGITUDINAL_ROADS.size() == 18,
                "saved per-intersection upgrade indices changed");
        var positions = new java.util.HashSet<Cell>();
        var headings = java.util.EnumSet.noneOf(CityLayout.Heading.class);
        var styles = new java.util.EnumMap<CityLayout.StreetFixtureKind, java.util.Set<Integer>>(
                CityLayout.StreetFixtureKind.class);
        var mirroredSignals = new java.util.HashSet<Boolean>();
        int fallen = 0;
        for (var prop : CityLayout.streetFurniture()) {
            check(positions.add(new Cell(prop.x(), prop.z())), "two road fixtures occupy one cell: " + prop);
            check(CityLayout.isCitySurface(prop.x(), prop.z()), "fixture left city reservation: " + prop);
            headings.add(prop.facing());
            styles.computeIfAbsent(prop.kind(), ignored -> new java.util.HashSet<>()).add(prop.variant());
            if (prop.kind() == CityLayout.StreetFixtureKind.SIGNAL) mirroredSignals.add(prop.mirrorArm());
            if (prop.kind() == CityLayout.StreetFixtureKind.FALLEN_SIGNAL) fallen++;
            for (Building b : CityLayout.buildings()) {
                check(prop.x() < b.minX() || prop.x() > b.maxX() || prop.z() < b.minZ() || prop.z() > b.maxZ(),
                        "road fixture overlaps a building: " + prop + " / " + b);
            }
            for (int street : CityLayout.CROSS_STREETS) for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
                int min = CityLayout.roadMinX(avenue), max = CityLayout.roadMaxX(avenue);
                boolean acrossAvenue = Math.abs(prop.z() - street) == 3
                        && prop.x() >= Math.max(CityLayout.MIN_X, min - 1) && prop.x() <= max + 1;
                boolean acrossSideStreet = Math.abs(prop.z() - street) <= 1
                        && (prop.x() == Math.max(CityLayout.MIN_X, min - 1) || prop.x() == max + 1);
                check(!acrossAvenue && !acrossSideStreet, "fixture blocks a zebra or its approach: " + prop);
            }
            // These pre-existing amenities are laid out independently after the road props.
            for (int row = 0; row < 7; row++) {
                int z = -66 + row * 22;
                check(!(prop.x() == 19 && (prop.z() == z + 6 || prop.z() == z - 6
                                || prop.z() == z + 5 && row % 2 == 0
                                || prop.z() == z - 5 && row % 2 == 1 || prop.z() == z + 1)),
                        "road fixture overlaps a lamp, bench or snow: " + prop);
                check(!(prop.x() == 45 && row % 2 == 0 && prop.z() == z + 6),
                        "road fixture overlaps a lamp: " + prop);
            }
        }
        check(headings.containsAll(java.util.Set.of(CityLayout.Heading.NORTH, CityLayout.Heading.SOUTH,
                        CityLayout.Heading.EAST)), "fixtures do not serve traffic on both street axes");
        check(styles.get(CityLayout.StreetFixtureKind.CROSSING).containsAll(java.util.Set.of(1, 2, 3)),
                "pedestrian signs must include weathered, broken and bent variants");
        check(styles.get(CityLayout.StreetFixtureKind.SIGNAL).containsAll(java.util.Set.of(1, 2, 3, 4))
                        && mirroredSignals.size() == 2 && fallen == 2,
                "signals need intact, damaged, both bends, both arm directions and a few fallen examples");
        var expectedLamps = java.util.List.of(new Cell(19, -60), new Cell(45, -60), new Cell(19, -38),
                new Cell(19, -16), new Cell(45, -16), new Cell(19, 6), new Cell(19, 28),
                new Cell(45, 28), new Cell(19, 50), new Cell(19, 72), new Cell(45, 72));
        check(CityLayout.streetLamps().size() == expectedLamps.size(), "saved lamp progress count changed");
        var lampStyles = new java.util.HashSet<Integer>();
        for (int i = 0; i < expectedLamps.size(); i++) {
            var lamp = CityLayout.streetLamps().get(i);
            check(new Cell(lamp.x(), lamp.z()).equals(expectedLamps.get(i)), "saved lamp order changed: " + lamp);
            check(positions.add(new Cell(lamp.x(), lamp.z())), "lamp overlaps a road fixture: " + lamp);
            check(CityLayout.isCitySurface(lamp.x(), lamp.z()), "lamp is outside the city: " + lamp);
            check(lamp.mirrorArm() == (lamp.x() == 45), "lamp arm must face its avenue: " + lamp);
            check(lamp.variant() < 3 || lamp.variant() == (lamp.mirrorArm() ? 4 : 3),
                    "bent lamp points toward a facade: " + lamp);
            lampStyles.add(lamp.variant());
            for (Building b : CityLayout.buildings()) {
                check(lamp.x() < b.minX() || lamp.x() > b.maxX() || lamp.z() < b.minZ() || lamp.z() > b.maxZ(),
                        "lamp overlaps a building: " + lamp + " / " + b);
            }
            for (int street : CityLayout.CROSS_STREETS) for (int avenue : CityLayout.LONGITUDINAL_ROADS) {
                int min = CityLayout.roadMinX(avenue), max = CityLayout.roadMaxX(avenue);
                boolean acrossAvenue = Math.abs(lamp.z() - street) == 3
                        && lamp.x() >= Math.max(CityLayout.MIN_X, min - 1) && lamp.x() <= max + 1;
                boolean acrossSideStreet = Math.abs(lamp.z() - street) <= 1
                        && (lamp.x() == Math.max(CityLayout.MIN_X, min - 1) || lamp.x() == max + 1);
                check(!acrossAvenue && !acrossSideStreet, "lamp blocks a zebra approach: " + lamp);
            }
        }
        check(lampStyles.containsAll(java.util.Set.of(1, 2, 3, 4)), "streetlight damage variants are missing");
    }

    private static void testWaterTransitions() {
        for (long seed : new long[]{0L, 42L, 123456789L}) {
            for (RiverSpec river : RouteConstants.getFlatRiverCrossings(seed)) {
                for (int x : new int[]{-320, -144, 144, 320, 640}) {
                    int centre = Math.round(river.centerZAtX(x));
                    for (int z = centre - 75; z <= centre + 75; z++) {
                        float depth = RouteConstants.sampleRiverDepth(seed, x, z);
                        float terrainDepth = RouteConstants.riverTerrainDepth(seed, x, z);
                        float fade = RouteConstants.riverUplandFade(seed, x, z);
                        check(terrainDepth >= 0.0F && terrainDepth <= depth + 1.0E-5F,
                                "terrain river exceeded the original reservation");
                        if (depth > 0.01F) check(fade == 0.0F, "upland meets a carved river bank without fading");
                        check(Math.abs(fade - RouteConstants.riverUplandFade(seed, x, z + 1)) < 0.085F,
                                "river valley fade is discontinuous along Z");
                        check(Math.abs(fade - RouteConstants.riverUplandFade(seed, x + 1, z)) < 0.085F,
                                "river valley fade is discontinuous along X");
                    }
                }
            }
            int lakeX = 0, lakeZ = 0;
            boolean found = false;
            for (int z = 200; z < 2500 && !found; z += 4) {
                for (int x = -150; x <= 150; x += 4) {
                    if (RouteConstants.sampleLakeRawFactor(seed, x, z) > 0.9F) {
                        lakeX = x; lakeZ = z; found = true; break;
                    }
                }
            }
            check(found, "no lake fixture for seed " + seed);
            for (int x = lakeX - 55; x <= lakeX + 55; x += 2) {
                for (int z = lakeZ - 55; z <= lakeZ + 55; z += 2) {
                    float depth = RouteConstants.sampleLakeRawFactor(seed, x, z);
                    float fade = RouteConstants.lakeUplandFade(seed, x, z);
                    check(RouteConstants.lakeTerrainDepth(seed, x, z) <= depth + 1.0E-5F,
                            "terrain lake exceeded the original reservation");
                    if (depth > 0.04F) check(fade == 0.0F, "upland meets a carved lake bank without fading");
                    check(Math.abs(fade - RouteConstants.lakeUplandFade(seed, x + 1, z)) < 0.085F,
                            "lake shore fade is discontinuous along X");
                    check(Math.abs(fade - RouteConstants.lakeUplandFade(seed, x, z + 1)) < 0.085F,
                            "lake shore fade is discontinuous along Z");
                }
            }
        }
    }

    private static void testConcurrentCaches() throws Exception {
        Map<Long, List<PoiSpec>> expected = new HashMap<>();
        for (long seed : SEEDS) expected.put(seed, RouteConstants.generatePois(seed, true));
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            @SuppressWarnings("unchecked") Future<Void>[] tasks = new Future[4];
            for (int worker = 0; worker < tasks.length; worker++) {
                final int w = worker;
                tasks[worker] = pool.submit(() -> {
                    for (int i = 0; i < 5; i++) {
                        long seed = SEEDS[(w + i) % SEEDS.length];
                        check(RouteConstants.getFlatWorldPoisCached(seed).equals(expected.get(seed)),
                                "cross-seed POI cache race: " + seed);
                        check(RouteConstants.getFlatRiverCrossings(seed).size() == 12, "cross-seed river cache race");
                    }
                    return null;
                });
            }
            for (Future<Void> task : tasks) task.get();
        } finally {
            pool.shutdownNow();
        }
    }

    public static void main(String[] args) throws Exception {
        check(com.snowyrails.world.MansionFieldMath.contains(-122,0),"house field missing");
        check(com.snowyrails.world.MansionFieldMath.contains(-20,80),"approach not field");
        check(!com.snowyrails.world.MansionFieldMath.contains(0,5000),"field affects distant route");
        check(com.snowyrails.world.MansionFieldMath.house(-120,0),"house protection missing");
        for(int x=-150;x<=-14;x++)
            check(com.snowyrails.world.MansionFieldMath.reliefWeight(x,-1)==0,"hill blocks straight rail approach");
        double previous=0;
        for(int z=30;z<=126;z++){
            double weight=com.snowyrails.world.MansionFieldMath.reliefWeight(-122,z);
            check(weight>=previous&&weight-previous<.021,"abrupt relief transition");previous=weight;
        }
        check(previous==1,"distant mountains suppressed");
        double[] cliff=new double[201*3];
        for(int x=100;x<201;x++)for(int z=0;z<3;z++)cliff[x*3+z]=34;
        double[] softened=com.snowyrails.world.MansionFieldMath.smooth(cliff,201,3);
        for(int x=1;x<201;x++)check(Math.abs(softened[x*3]-softened[(x-1)*3])<1,"cut face remains after smoothing");
        check(cliff[99*3]==0&&cliff[100*3]==34,"smoothing mutates original snapshot");
        var grove=new java.util.ArrayList<int[]>();
        for(int i=0;i<com.snowyrails.world.MansionWoodlandLayout.COUNT;i++){
            int x=com.snowyrails.world.MansionWoodlandLayout.x(i),z=com.snowyrails.world.MansionWoodlandLayout.z(i);
            if(!com.snowyrails.world.MansionWoodlandLayout.allowed(x,z))continue;
            check(!(x>=-105&&Math.abs(z+1)<9),"woodland blocks railway approach");
            for(int[] other:grove)check(Math.hypot(x-other[0],z-other[1])>=9.9,"trees lack crown spacing");
            grove.add(new int[]{x,z});
        }
        check(grove.size()>600,"mansion woodland is too sparse");
        var distinctX=new java.util.HashSet<Integer>();var distinctZ=new java.util.HashSet<Integer>();
        for(var tree:grove){distinctX.add(tree[0]);distinctZ.add(tree[1]);}
        check(distinctX.size()>180&&distinctZ.size()>220,"woodland still forms narrow rows");
        testDepotSkyline();
        testSavedLayouts();
        testRiversAndPowerLine();
        testSmallerTerrainFoundations();
        testVillageLayout();
        testCityLayout();
        testCityStreetFurniture();
        testApartmentPlans();
        testWaterTransitions();
        testConcurrentCaches();
        System.out.println("Route math, water transitions, foundations, legacy compatibility, bridge/line and concurrent cache invariants passed.");
    }
}
