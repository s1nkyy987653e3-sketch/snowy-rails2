package com.snowyrails.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Station-three city parcels in route-relative coordinates. All occupied
 * buildings fit inside the historic station reservation east of the railway;
 * changing neither StationSpec nor the deterministic POI/forest layout keeps
 * old routes and saves stable.
 */
public final class CityLayout {
    public static final int STATION_Z = 15000;
    public static final int MIN_X = 9, MAX_X = 60, MIN_Z = -76, MAX_Z = 76;
    public static final int YARD_MIN_X = 50, YARD_MAX_X = 60, YARD_MIN_Z = -7, YARD_MAX_Z = 7;
    public static final List<Integer> LONGITUDINAL_ROADS = List.of(13, 31, 47);
    public static final List<Integer> CROSS_STREETS = List.of(-55, -33, -11, 11, 33, 55);

    public enum Kind { RESIDENCE, SCHOOL, HOSPITAL }
    public enum Facade { PANEL, RED_BRICK, SILICATE, BLUE_PLASTER, SAND_PLASTER, GREEN_PLASTER }
    public enum Shop {
        SIX, PHARMACY, YELLOW_BROWN, GROCER, BREAD, HARDWARE, NEWS, VEGETABLES, NONE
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

    private static final List<Building> BUILDINGS = create();
    private CityLayout() { }

    private static List<Building> create() {
        List<Building> out = new ArrayList<>(20);
        int[] columns = {23, 39, 55};
        for (int row = 0; row < 7; row++) {
            for (int column = 0; column < columns.length; column++) {
                // The empty parcel is a small garage yard, not a 21st main building.
                if (row == 3 && column == 2) continue;
                Kind kind = row == 1 && column == 2 ? Kind.SCHOOL
                        : row == 5 && column == 2 ? Kind.HOSPITAL : Kind.RESIDENCE;
                int plot = row * 3 + column;
                int width = (kind != Kind.RESIDENCE || plot % 3 != 0) ? 11 : 9;
                int depth = (kind != Kind.RESIDENCE || plot % 4 == 1 || plot % 3 != 1) ? 15 : 13;
                int floors = kind == Kind.SCHOOL ? 2 : kind == Kind.HOSPITAL ? 3
                        : 2 + Math.floorMod(row * 5 + column * 7, 3);
                Facade facade = kind == Kind.SCHOOL ? Facade.SAND_PLASTER
                        : kind == Kind.HOSPITAL ? Facade.SILICATE
                        : Facade.values()[Math.floorMod(row * 5 + column * 2, Facade.values().length)];
                Shop shop = kind == Kind.RESIDENCE ? Shop.values()[Math.floorMod(plot, Shop.NONE.ordinal())] : Shop.NONE;
                out.add(new Building(out.size() + 1, column, row, columns[column], -66 + row * 22,
                        width, depth, floors, kind, facade, shop));
            }
        }
        return List.copyOf(out);
    }

    public static List<Building> buildings() { return BUILDINGS; }
}
