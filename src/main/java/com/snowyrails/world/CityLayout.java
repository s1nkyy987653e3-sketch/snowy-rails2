package com.snowyrails.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Station-three parcels in route-relative coordinates. The city remains east
 * of the railway; the new school has its own small protected eastern apron.
 * The saved built-station flag continues to protect existing worlds.
 */
public final class CityLayout {
    public static final int STATION_Z = 15000;
    public static final int MIN_X = 9, CITY_MAX_X = 60, MAX_X = 82, MIN_Z = -76, MAX_Z = 76;
    public static final int YARD_MIN_X = 50, YARD_MAX_X = 60, YARD_MIN_Z = -7, YARD_MAX_Z = 7;
    // A separate school parcel and its short pedestrian apron, not a second
    // empty boulevard extending along the entire edge of the city.
    public static final int SCHOOL_APRON_MIN_X = 61, SCHOOL_APRON_MAX_X = 82;
    public static final int SCHOOL_APRON_MIN_Z = -54, SCHOOL_APRON_MAX_Z = -34;

    public static boolean isCitySurface(int x, int z) {
        return x >= MIN_X && x <= CITY_MAX_X && z >= MIN_Z && z <= MAX_Z
                || x >= SCHOOL_APRON_MIN_X && x <= SCHOOL_APRON_MAX_X
                && z >= SCHOOL_APRON_MIN_Z && z <= SCHOOL_APRON_MAX_Z;
    }

    // The westernmost avenue is exactly ten blocks wide, outside the railway
    // envelope. Its painted centre is one block wide, between the traffic lanes.
    public static final int MAIN_ROAD_MIN_X = 9, MAIN_ROAD_MAX_X = 18, MAIN_ROAD_CENTRE_X = 13;
    public static final List<Integer> LONGITUDINAL_ROADS = List.of(MAIN_ROAD_CENTRE_X, 31, 47);
    public static final List<Integer> CROSS_STREETS = List.of(-55, -33, -11, 11, 33, 55);

    public static int roadMinX(int centre) { return centre == MAIN_ROAD_CENTRE_X ? MAIN_ROAD_MIN_X : centre - 1; }
    public static int roadMaxX(int centre) { return centre == MAIN_ROAD_CENTRE_X ? MAIN_ROAD_MAX_X : centre + 1; }

    public enum Kind { RESIDENCE, STORE, SCHOOL, HOSPITAL }
    public enum Facade { PANEL, RED_BRICK, SILICATE, BLUE_PLASTER, SAND_PLASTER, GREEN_PLASTER }

    /** Every occupied ground-floor shop has its own identity and illustrated sign. */
    public enum Shop {
        SIX("six"), PHARMACY("pharmacy"), YELLOW_BROWN("yellow_brown"), GROCER("grocer"),
        BREAD("bread"), HARDWARE("hardware"), NEWS("news"), VEGETABLES("vegetables"),
        BOOKS("books"), CAFE("cafe"), POST("post"), FLOWERS("flowers"), CLOTHES("clothes"),
        TOYS("toys"), RADIO("radio"), BUTCHER("butcher"), FISH("fish"), WATCHES("watches"),
        WILD_BERRIES("wild_berries"), NONE("");

        private final String signName;
        Shop(String signName) { this.signName = signName; }
        public String signId() {
            if (this == NONE) throw new IllegalStateException("a civic building is not a shop");
            return "third_station_" + signName + "_sign";
        }
    }

    public record Building(int number, int column, int row, int x, int z, int width,
                           int depth, int floors, Kind kind, Facade facade, Shop shop) {
        public int minX() { return x - width / 2; }
        public int maxX() { return x + width / 2; }
        public int minZ() { return z - depth / 2; }
        public int maxZ() { return z + depth / 2; }
        public int roofY() { return floors * 4; }
        public int shopDoorZ() { return z - 3; }
        public int entryZ() { return z + 3; }
    }

    /** Horizontal directions in a furnishing plan, kept independent of Minecraft for offline tests. */
    public enum Heading {
        NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);
        private final int dx, dz;
        Heading(int dx, int dz) { this.dx = dx; this.dz = dz; }
        public int dx() { return dx; }
        public int dz() { return dz; }
    }

    /** For beds the heading points from foot to head; for all other objects it points into the room. */
    public record Furniture(int x, int z, Heading heading) { }
    public record ApartmentPlan(int variant, Furniture bed, Furniture fridge, Furniture sink,
                                Furniture table, Furniture chair, Furniture storage, Furniture hobby) { }

    private static Furniture at(int x, int z, Heading heading) { return new Furniture(x, z, heading); }

    /**
     * Eight genuinely different, wall-based arrangements of the same essential
     * furniture. The doorway at (maxX-2, z) and a route to each front stay free.
     * Plans work for both 9/11-wide and 13/15-deep residential buildings.
     */
    public static ApartmentPlan apartmentPlan(Building b, int floor) {
        int x0 = b.minX(), east = b.maxX() - 1, z = b.z(), back = b.minZ() + 1;
        int variant = Math.floorMod(b.number() * 3 + floor * 5, 8);
        Furniture bed, fridge, sink, table, chair, storage, hobby;
        switch (variant) {
            case 0 -> {
                bed = at(east, back + 1, Heading.NORTH);
                fridge = at(x0 + 1, back, Heading.EAST); sink = at(x0 + 1, back + 1, Heading.EAST);
                table = at(x0 + 3, z - 1, Heading.NORTH); chair = at(x0 + 3, z - 2, Heading.SOUTH);
                storage = at(east, z - 2, Heading.WEST); hobby = at(x0 + 1, z - 1, Heading.EAST);
            }
            case 1 -> {
                bed = at(x0 + 1, back + 1, Heading.NORTH);
                fridge = at(east, back, Heading.WEST); sink = at(east, back + 1, Heading.WEST);
                table = at(x0 + 3, back, Heading.SOUTH); chair = at(x0 + 3, back + 1, Heading.NORTH);
                storage = at(east, z - 2, Heading.WEST); hobby = at(x0 + 1, z - 1, Heading.EAST);
            }
            case 2 -> {
                bed = at(x0 + 2, back, Heading.WEST);
                fridge = at(east, back, Heading.WEST); sink = at(east, back + 1, Heading.WEST);
                table = at(x0 + 3, z - 1, Heading.NORTH); chair = at(x0 + 3, z - 2, Heading.SOUTH);
                storage = at(east, z - 2, Heading.WEST); hobby = at(x0 + 1, z - 2, Heading.EAST);
            }
            case 3 -> {
                bed = at(east - 1, z - 4, Heading.EAST);
                fridge = at(x0 + 1, back, Heading.SOUTH); sink = at(x0 + 2, back, Heading.SOUTH);
                table = at(x0 + 4, z - 1, Heading.NORTH); chair = at(x0 + 4, z - 2, Heading.SOUTH);
                storage = at(east, z - 2, Heading.WEST); hobby = at(x0 + 1, z - 2, Heading.EAST);
            }
            case 4 -> {
                bed = at(x0 + 2, z - 2, Heading.WEST);
                fridge = at(east, back, Heading.WEST); sink = at(east, back + 1, Heading.WEST);
                table = at(x0 + 4, back, Heading.SOUTH); chair = at(x0 + 4, back + 1, Heading.NORTH);
                storage = at(east, z - 2, Heading.WEST); hobby = at(x0 + 1, back + 1, Heading.EAST);
            }
            case 5 -> {
                bed = at(x0 + 3, z - 2, Heading.SOUTH);
                fridge = at(x0 + 1, back, Heading.EAST); sink = at(x0 + 1, back + 1, Heading.EAST);
                table = at(x0 + 4, back, Heading.SOUTH); chair = at(x0 + 4, back + 1, Heading.NORTH);
                storage = at(east, z - 2, Heading.WEST); hobby = at(east, back + 1, Heading.WEST);
            }
            case 6 -> {
                bed = at(east - 1, back + 2, Heading.EAST);
                fridge = at(x0 + 2, back, Heading.SOUTH); sink = at(x0 + 3, back, Heading.SOUTH);
                table = at(x0 + 4, z - 1, Heading.NORTH); chair = at(x0 + 4, z - 2, Heading.SOUTH);
                storage = at(x0 + 1, z - 1, Heading.EAST); hobby = at(east, z - 1, Heading.WEST);
            }
            default -> {
                bed = at(x0 + 4, back + 1, Heading.NORTH);
                fridge = at(x0 + 2, z - 1, Heading.NORTH); sink = at(x0 + 3, z - 1, Heading.NORTH);
                table = at(x0 + 1, z - 3, Heading.EAST); chair = at(x0 + 2, z - 3, Heading.WEST);
                storage = at(east, z - 2, Heading.WEST); hobby = at(east, back + 1, Heading.WEST);
            }
        }
        return new ApartmentPlan(variant, bed, fridge, sink, table, chair, storage, hobby);
    }

    /** Roadside props are planned independently of the renderer and world builder. */
    public enum StreetFixtureKind { CROSSING, STOP, PRIORITY, SIGNAL, FALLEN_SIGNAL }
    public record StreetFixture(int x, int z, Heading facing, StreetFixtureKind kind,
                                int variant, boolean mirrorArm) { }

    /**
     * The two zebra stripes are at street +/- 3. Keep their pavement approaches
     * clear: upright posts are at +/- 4 instead, and cross-street signs are set
     * back from the crossing. The main road has no western pavement inside the
     * city reservation, so both of its posts go on the eastern side.
     */
    public static List<StreetFixture> intersectionFurniture(int streetIndex, int avenueIndex) {
        int street = CROSS_STREETS.get(streetIndex), avenue = LONGITUDINAL_ROADS.get(avenueIndex);
        int east = roadMaxX(avenue) + 1, west = roadMinX(avenue) - 1;
        List<StreetFixture> fixtures = new ArrayList<>(3);
        int crossingStyle = 1 + Math.floorMod(streetIndex * 3 + avenueIndex * 2, 4);
        if (crossingStyle >= 3) crossingStyle = 3; // bend back toward the avenue, not into a facade
        fixtures.add(new StreetFixture(east, street - 4, Heading.NORTH,
                StreetFixtureKind.CROSSING, crossingStyle, false));

        boolean mainRoad = avenue == MAIN_ROAD_CENTRE_X;
        int side = mainRoad ? east : west;
        int selection = Math.floorMod(streetIndex + 2 * avenueIndex, 4);
        StreetFixtureKind kind = selection == 0 ? StreetFixtureKind.SIGNAL
                : selection == 1 ? StreetFixtureKind.PRIORITY : StreetFixtureKind.STOP;
        int style;
        if (kind == StreetFixtureKind.SIGNAL) {
            int previousSignals = 0;
            for (int row = 0; row <= streetIndex; row++) {
                for (int col = 0; col < LONGITUDINAL_ROADS.size(); col++) {
                    if (row == streetIndex && col >= avenueIndex) break;
                    if (Math.floorMod(row + 2 * col, 4) == 0) previousSignals++;
                }
            }
            style = 1 + previousSignals % 4;
        } else {
            style = 1 + Math.floorMod(streetIndex * 5 + avenueIndex * 3 + 1, 4);
        }
        if (style >= 3) style = mainRoad ? 4 : 3; // bend away from the nearest building
        fixtures.add(new StreetFixture(side, street + 4, Heading.SOUTH, kind, style,
                kind == StreetFixtureKind.SIGNAL && mainRoad));

        // A few signs serve drivers approaching from the cross street, rather
        // than all pointing along the avenue or crowding a pedestrian crossing.
        if (Math.floorMod(streetIndex + avenueIndex, 3) == 0) {
            int crossStyle = 1 + Math.floorMod(streetIndex * 7 + avenueIndex, 4);
            fixtures.add(new StreetFixture(roadMaxX(avenue) + 4, street - 2, Heading.EAST,
                    (streetIndex & 1) == 0 ? StreetFixtureKind.STOP : StreetFixtureKind.PRIORITY,
                    crossStyle, false));
        }
        return List.copyOf(fixtures);
    }

    private static List<StreetFixture> createStreetFurniture() {
        List<StreetFixture> out = new ArrayList<>();
        for (int street = 0; street < CROSS_STREETS.size(); street++)
            for (int avenue = 0; avenue < LONGITUDINAL_ROADS.size(); avenue++)
                out.addAll(intersectionFurniture(street, avenue));
        // Isolated fallen signals are away from crossings; the other two lanes
        // of each cross street remain open for players and city exploration.
        out.add(new StreetFixture(25, -34, Heading.NORTH, StreetFixtureKind.FALLEN_SIGNAL, 5, false));
        out.add(new StreetFixture(41, 12, Heading.SOUTH, StreetFixtureKind.FALLEN_SIGNAL, 5, true));
        return List.copyOf(out);
    }

    private static final List<StreetFixture> STREET_FURNITURE = createStreetFurniture();
    public static List<StreetFixture> streetFurniture() { return STREET_FURNITURE; }

    /** Stable order and coordinates are also used for per-lamp old-save upgrades. */
    public record StreetLamp(int x, int z, int variant, boolean mirrorArm) { }

    private static List<StreetLamp> createStreetLamps() {
        List<StreetLamp> out = new ArrayList<>(11);
        for (int row = 0; row < 7; row++) {
            int z = -66 + row * 22 + 6;
            int style = switch (row % 4) { case 0 -> 1; case 1 -> 2; default -> 3; };
            // Westward arm and bends face the road, away from the shop fronts.
            out.add(new StreetLamp(19, z, style, false));
            if (row % 2 == 0) {
                int oppositeStyle = row == 0 ? 2 : row == 4 ? 1 : 4;
                // This side bends and extends eastward, over the other avenue.
                out.add(new StreetLamp(45, z, oppositeStyle, true));
            }
        }
        return List.copyOf(out);
    }

    private static final List<StreetLamp> STREET_LAMPS = createStreetLamps();
    public static List<StreetLamp> streetLamps() { return STREET_LAMPS; }

    public enum VehicleKind { SEDAN, VAN, TRUCK }
    public record Vehicle(int x, int z, int palette, VehicleKind kind) { }
    public static final List<Vehicle> VEHICLES = List.of(
            new Vehicle(12, -64, 0, VehicleKind.SEDAN), new Vehicle(16, -42, 1, VehicleKind.SEDAN),
            new Vehicle(12, -20, 2, VehicleKind.SEDAN), new Vehicle(16, 4, 3, VehicleKind.VAN),
            new Vehicle(12, 26, 4, VehicleKind.SEDAN), new Vehicle(16, 48, 1, VehicleKind.SEDAN),
            new Vehicle(31, -62, 3, VehicleKind.SEDAN), new Vehicle(31, -18, 0, VehicleKind.SEDAN),
            new Vehicle(31, 26, 2, VehicleKind.TRUCK), new Vehicle(47, 48, 1, VehicleKind.VAN));

    private static final List<Building> BUILDINGS = create();
    private CityLayout() { }

    private static List<Building> create() {
        List<Building> out = new ArrayList<>(21);
        int[] columns = {24, 39, 55};
        int shopIndex = 0;
        for (int row = 0; row < 7; row++) {
            for (int column = 0; column < columns.length; column++) {
                // The empty parcel is a garage and kiosk yard, not a main building.
                if (row == 3 && column == 2) continue;
                int plot = row * 3 + column;
                Kind kind;
                Shop shop;
                if (row == 1 && column == 2) {
                    // The former generic school plot becomes a residential pickup
                    // point; the new purpose-built school is a separate parcel.
                    kind = Kind.RESIDENCE;
                    shop = Shop.WILD_BERRIES;
                } else if (row == 5 && column == 2) {
                    kind = Kind.HOSPITAL;
                    shop = Shop.NONE;
                } else {
                    shop = Shop.values()[shopIndex++];
                    kind = shop == Shop.SIX ? Kind.STORE : Kind.RESIDENCE;
                }
                int width = column == 0 ? 9 : 11;
                int depth = (kind != Kind.RESIDENCE || plot % 4 != 1 || plot % 3 != 1) ? 15 : 13;
                int floors = kind == Kind.STORE ? 1 : kind == Kind.SCHOOL ? 2 : kind == Kind.HOSPITAL ? 3
                        : 2 + Math.floorMod(row * 5 + column * 7, 3);
                Facade facade = kind == Kind.STORE ? Facade.GREEN_PLASTER
                        : kind == Kind.SCHOOL ? Facade.SAND_PLASTER
                        : kind == Kind.HOSPITAL ? Facade.SILICATE
                        : Facade.values()[Math.floorMod(row * 5 + column * 2, Facade.values().length)];
                out.add(new Building(out.size() + 1, column, row, columns[column], -66 + row * 22,
                        width, depth, floors, kind, facade, shop));
            }
        }
        // Wider than an ordinary residence: two actual classrooms and a hall.
        // The original shops, hospital, garage and street positions stay intact.
        out.add(new Building(out.size() + 1, 3, 1, 72, -44, 17, 17, 2,
                Kind.SCHOOL, Facade.SAND_PLASTER, Shop.NONE));
        return List.copyOf(out);
    }

    public static List<Building> buildings() { return BUILDINGS; }
}
