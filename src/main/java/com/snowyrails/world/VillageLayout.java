package com.snowyrails.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Fixed station-two parcels in route-relative coordinates. This is deliberately
 * independent of Minecraft classes: terrain preparation and the station builder
 * must agree on the same footprints, and saved POI IDs must not be reshuffled.
 */
public final class VillageLayout {
    public static final int STATION_Z = 10000;

    public enum HouseType {
        SMALL_IZBA(7, 7, false),
        LOG_COTTAGE(9, 9, false),
        FARMHOUSE(11, 9, false),
        WORKSHOP(9, 11, false),
        SHOP_HOUSE(11, 11, false),
        CLUB_HOUSE(11, 11, true),
        TWO_STOREY_LOG(9, 11, true),
        TWO_STOREY_PLASTER(11, 9, true);

        private final int width;
        private final int depth;
        private final boolean twoStorey;

        HouseType(int width, int depth, boolean twoStorey) {
            this.width = width;
            this.depth = depth;
            this.twoStorey = twoStorey;
        }

        public int width() { return width; }
        public int depth() { return depth; }
        public boolean twoStorey() { return twoStorey; }
    }

    /** Each parcel has its own number, palette, damage and decor seed. */
    public record House(int number, int x, int z, HouseType type, int column, int row) {
        public int minX() { return x - type.width() / 2; }
        public int maxX() { return x + type.width() / 2; }
        public int minZ() { return z - type.depth() / 2; }
        public int maxZ() { return z + type.depth() / 2; }
        public int side() { return x < 0 ? -1 : 1; }
        /** Each house faces the lane toward the tracks. */
        public int frontX() { return side() < 0 ? maxX() : minX(); }
        public int laneX() { return side() * (column == 0 || column == 3 ? 34 : 15); }
        public boolean collapsedRoof() { return (number * 7) % 13 <= 2; }
        public boolean buriedInSnow() { return number % 6 == 1 || number % 11 == 0; }
        public boolean gableAlongZ() { return (number + type.ordinal()) % 2 == 0; }
        public int wallTop() { return type.twoStorey() ? 8 : 4; }
    }

    private static final List<House> HOUSES = createHouses();

    private VillageLayout() { }

    private static List<House> createHouses() {
        List<House> houses = new ArrayList<>(35);
        int[] columns = {-45, -24, 24, 45};
        HouseType[] types = HouseType.values();
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < columns.length; column++) {
                // The missing parcel becomes a small village square with a frozen well.
                if (row == 4 && column == 3) continue;
                int xJitter = Math.floorMod(row * 13 + column * 3, 7) - 3;
                int zJitter = new int[]{-2,1,2,-1}[column] + row % 2;
                HouseType type = types[Math.floorMod(row * 3 + column * 5, types.length)];
                if(type == HouseType.SHOP_HOUSE)type=HouseType.FARMHOUSE;
                if(row==3&&column==3)type=HouseType.SHOP_HOUSE;
                houses.add(new House(houses.size() + 1, columns[column] + xJitter,
                        -60 + row * 15 + zJitter, type, column, row));
            }
        }
        return List.copyOf(houses);
    }

    public static List<House> houses() { return HOUSES; }

    /**
     * Additional tree density for the preset's existing spruce feature. It is
     * separate from POI/forest classification so saved route layouts remain bit-for-bit
     * stable. Crowns are still kept away by distanceToAnyFlatClearing in the generator.
     */
    public static float surroundingForestDensity(int x, int stationRelativeZ) {
        int ax = Math.abs(x), az = Math.abs(stationRelativeZ);
        if (ax < 17 || ax > 110 || az > 115) return 0.0F;
        int outside = Math.max(ax - 58, az - 80);
        if (outside < 5) return 0.0F;
        float insideFade = Math.min(1.0F, (outside - 4) / 10.0F);
        float outerFade = Math.min(1.0F, Math.min((111 - ax) / 15.0F, (116 - az) / 15.0F));
        return Math.max(0.0F, 0.92F * insideFade * outerFade);
    }
}
