package com.snowyrails.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Distant lived-in skyline, east of the last kilometre before the safe depot. */
public final class DepotApproachLayout {
    public static final int START_Z = 15900, END_Z = 20180;
    public static final int TERMINAL_START_Z = 19680;
    public static final int MIN_X = 12, MAX_X = 295;
    public static final int MAX_FLOORS = 7;
    private record Plan(long seed, List<House> houses) { }
    private static volatile Plan cached;
    public record House(int id, int x, int z, int width, int depth, int floors, int palette, long lights) {
        public boolean contains(int wx, int wz) {
            return wx >= x && wx < x + width && wz >= z && wz < z + depth;
        }
    }
    public enum Window { DARK, WARM, VIOLET }
    private DepotApproachLayout() { }

    /** Includes the open sightline, but never the depot hall or track/power corridor. */
    public static boolean district(int x, int z) {
        if (z < START_Z || z > END_Z) return false;
        int sideX = z >= TERMINAL_START_Z ? Math.abs(x) : x;
        if (sideX < MIN_X || sideX > MAX_X) return false;
        return !(z >= 19930 && z <= 20070 && Math.abs(x) < 48);
    }
    public static boolean noTrees(int x, int z) {
        if (z < START_Z - 12 || z > END_Z + 12) return false;
        return (z >= TERMINAL_START_Z - 12 ? Math.abs(x) : x) >= 9
                && Math.abs(x) <= MAX_X + 12;
    }
    public static int distance(int x, int z) {
        int east = Math.max(Math.max(MIN_X-x,x-MAX_X),Math.max(START_Z-z,z-END_Z));
        int west = Math.max(Math.max(MIN_X+x,-x-MAX_X),Math.max(TERMINAL_START_Z-z,z-END_Z));
        return Math.min(east,west);
    }
    public static boolean forestSide(int x, int z) {
        return x >= -160 && x <= -24 && z >= START_Z - 32 && z < TERMINAL_START_Z - 32;
    }
    /** Gradual approach: roughly 110 blocks from rails after the yeti, 64 near town. */
    public static int firstRowX(int z) {
        double t = Math.max(0.0, Math.min(1.0, (z - START_Z) / (double) (TERMINAL_START_Z - START_Z)));
        return 125 - (int) Math.round(46 * t);
    }
    private static volatile Plan towerPlan;
    public static List<House> houses(long seed) {
        Plan p=towerPlan;
        if(p!=null&&p.seed()==seed)return p.houses();
        var list=originalHouses(seed).stream().filter(h -> !towerPlaza(h)).toList();
        towerPlan=new Plan(seed,list);return list;
    }
    /** Central left-bank square: remove whole silhouettes, never cut a house in half. */
    public static boolean towerPlaza(House h) {
        return h.x()< -160 && h.x()+h.width()>-200 && h.z()<19952 && h.z()+h.depth()>19912;
    }
    public static List<House> originalHouses(long seed) {
        Plan plan = cached;
        if (plan != null && plan.seed() == seed) return plan.houses();
        synchronized (DepotApproachLayout.class) {
            plan = cached;
            if (plan != null && plan.seed() == seed) return plan.houses();
            Random random = new Random(seed ^ 0x434954595632L);
            List<House> result = new ArrayList<>();
            int id = 0;
            for (int z = START_Z + 8; z < TERMINAL_START_Z - 45; z += 43) {
                for (int row = 0; row < 2; row++) {
                    int x = firstRowX(z) + row * 42 + random.nextInt(13);
                    result.add(new House(id++, x, z + row * 7 + random.nextInt(6),
                            12 + random.nextInt(7), 22 + random.nextInt(6),
                            2 + random.nextInt(5), random.nextInt(4), random.nextLong()));
                }
            }
            // Seven genuinely separate depth layers on EACH side of the terminal.
            // Rear layers are a little taller so the skyline remains visible behind the front.
            for (int z = TERMINAL_START_Z; z < END_Z - 36; z += 42) {
                int front = 79 - Math.min(12, Math.max(0, z - TERMINAL_START_Z) / 26);
                for (int side : new int[]{-1, 1}) for (int row = 0; row < 7; row++) {
                    int width = 12 + random.nextInt(7);
                    int setback = front + row * 30 + random.nextInt(9);
                    int x = side > 0 ? setback : -setback - width;
                    result.add(new House(id++, x, z + row % 3 * 3 + random.nextInt(5), width,
                            22 + random.nextInt(6), 2 + random.nextInt(4) + (row >= 3 ? 2 : 0),
                            random.nextInt(4), random.nextLong()));
                }
            }
            List<House> immutable = List.copyOf(result);
            cached = new Plan(seed, immutable);
            return immutable;
        }
    }
    /** Before the 15-block setback: only for recognising previously generated facades. */
    public static List<House> previousHouses(long seed) {
        return originalHouses(seed).stream().map(h -> new House(h.id(),h.x()+(h.x()<0?15:-15),
                h.z(),h.width(),h.depth(),h.floors(),h.palette(),h.lights())).toList();
    }
    /** Full footprint overlap, not just the centre, of any generated ruin near the terminal. */
    public static boolean ruinFree(int x, int z) {
        return Math.abs(x) <= 400 && z >= 19300 && z <= 20500;
    }
    public static boolean ruinOverlaps(int minX,int maxX,int minZ,int maxZ) {
        return minX<=400 && maxX>=-400 && minZ<=20500 && maxZ>=19300;
    }
    public static List<House> inChunk(List<House> houses, int bx, int bz) {
        return houses.stream().filter(h -> h.x() <= bx + 15 && h.x() + h.width() > bx
                && h.z() <= bz + 15 && h.z() + h.depth() > bz).toList();
    }
    public static List<House> legacyHouses(long seed) {
        Random random = new Random(seed ^ 0x4E455759454152L);
        List<House> result = new ArrayList<>();
        for (int slot = 0; slot < 25; slot++) {
            for (int row = 0; row < 2; row++) {
                int x = (row == 0 ? 62 : 106) + random.nextInt(13);
                int z = 18720 + 8 + slot * 39 + random.nextInt(9) + row * 7;
                result.add(new House(slot * 2 + row, x, z, 12 + random.nextInt(3),
                        23 + random.nextInt(5), 3 + random.nextInt(2), random.nextInt(4), random.nextLong()));
            }
        }
        return List.copyOf(result);
    }
    /** Exact legacy terminal footprints, used ONLY to identify generated blocks during migration. */
    public static List<House> legacyTerminalHouses(long seed) {
        List<House> result = new ArrayList<>();
        for (int n = 0; n < 32; n++) {
            int slot=n/4, row=(n/2)%2, side=n%2==0?-1:1;
            int z=-300+slot*50+(row==1?18:0);
            int taper=Math.max(0,180+z)/18;
            int distance=61+row*30-taper+(slot*7+row*3)%9;
            int x=side>0?distance:-distance-13;
            result.add(new House(100+n,x,z+20000,14,27,3+n%2,n%4,seed^(n*0x632BE59BL)));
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
