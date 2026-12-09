package com.snowyrails.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Distant lived-in skyline, east of the last kilometre before the safe depot. */
public final class DepotApproachLayout {
    public static final int START_Z = 18720, END_Z = 19720;
    public static final int MIN_X = 52, MAX_X = 142;
    public record House(int id, int x, int z, int width, int depth, int floors, int palette, long lights) {
        public boolean contains(int wx, int wz) {
            return wx >= x && wx < x + width && wz >= z && wz < z + depth;
        }
    }
    public enum Window { DARK, WARM, VIOLET }
    private DepotApproachLayout() { }

    public static boolean district(int x, int z) {
        return x >= MIN_X && x <= MAX_X && z >= START_Z && z <= END_Z;
    }
    public static int distance(int x, int z) {
        return Math.max(Math.max(MIN_X - x, x - MAX_X), Math.max(START_Z - z, z - END_Z));
    }
    public static boolean forestSide(int x, int z) {
        return x >= -140 && x <= -24 && z >= START_Z - 32 && z <= END_Z + 32;
    }
    public static List<House> houses(long seed) {
        Random random = new Random(seed ^ 0x4E455759454152L);
        List<House> result = new ArrayList<>();
        for (int slot = 0; slot < 25; slot++) {
            for (int row = 0; row < 2; row++) {
                int x = (row == 0 ? 62 : 106) + random.nextInt(13);
                int z = START_Z + 8 + slot * 39 + random.nextInt(9) + row * 7;
                result.add(new House(slot * 2 + row, x, z, 12 + random.nextInt(3),
                        23 + random.nextInt(5), 3 + random.nextInt(2), random.nextInt(4), random.nextLong()));
            }
        }
        return List.copyOf(result);
    }
    /** One choice per complete window, not per block. Stable across chunk boundaries/reloads. */
    public static Window window(House house, int face, int floor, int bay) {
        long h = house.lights() ^ (face * 0x632BE59BD9B4E019L)
                ^ (floor * 0x9E3779B97F4A7C15L) ^ (bay * 0x94D049BB133111EBL);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        int roll = (int) Long.remainderUnsigned(h ^ (h >>> 31), 100);
        return roll < 40 ? Window.DARK : roll < 96 ? Window.WARM : Window.VIOLET;
    }
}
