package com.snowyrails.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Station-three parcels in route-relative coordinates. The city remains east
 * of the railway and inside the existing station reservation; the saved
 * built-station flag continues to protect existing worlds.
 */
public final class CityLayout {
    public static final int STATION_Z = 15000;
    public static final int MIN_X = 9, MAX_X = 60, MIN_Z = -76, MAX_Z = 76;
    public static final int YARD_MIN_X = 50, YARD_MAX_X = 60, YARD_MIN_Z = -7, YARD_MAX_Z = 7;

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
        TOYS("toys"), RADIO("radio"), BUTCHER("butcher"), FISH("fish"), WATCHES("watches"), NONE("");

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
        List<Building> out = new ArrayList<>(20);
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
                    kind = Kind.SCHOOL;
                    shop = Shop.NONE;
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
        return List.copyOf(out);
    }

    public static List<Building> buildings() { return BUILDINGS; }
}
