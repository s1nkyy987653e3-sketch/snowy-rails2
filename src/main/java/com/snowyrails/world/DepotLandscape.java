package com.snowyrails.world;

/** Deterministic soft snow apron and widely separated small spruce trees. No Minecraft dependency. */
public final class DepotLandscape {
    public static final int BLEND = 32;
    private DepotLandscape() { }
    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t);
    }
    public static double weight(int x, int z) {
        if (Math.abs(x) <= 12 || z >= 19930 && z <= 20070 && Math.abs(x) < 48) return 0;
        double border = 1 - smooth(Math.max(0, DepotApproachLayout.distance(x,z)) / (double) BLEND);
        return border * smooth((Math.abs(x) - 12) / 20.0);
    }
    public static double height(long seed, int x, int z) {
        int distance = Integer.MAX_VALUE;
        for (var h : DepotApproachLayout.houses(seed)) {
            int d = Math.max(Math.max(h.x()-x, x-h.x()-h.width()+1),
                    Math.max(h.z()-z, z-h.z()-h.depth()+1));
            distance = Math.min(distance, d);
        }
        double pad = smooth((distance-3)/10.0);
        double noise = RouteConstants.smoothValueNoise(seed ^ 0x534E4F5744L, x/19.0F,z/19.0F);
        double swell = RouteConstants.smoothValueNoise(seed ^ 0x4150524F4EL, x/43.0F,z/43.0F);
        return pad * (0.15 + 1.9*noise*noise + 0.45*swell);
    }
    public record Tree(boolean present, int dx, int dz, int base, int height) {
        /** 0 air, 1 trunk, 2 foliage. Shape stays within its own 64-block cell. */
        public int part(int y) {
            if (!present) return 0;
            int dy=y-base;
            if (dx==0 && dz==0 && dy>=1 && dy<=height) return 1;
            int r=dy>=height ? 1 : 2;
            return dy>=3 && dy<=height+1 && Math.abs(dx)<=r && Math.abs(dz)<=r
                    && Math.abs(dx)+Math.abs(dz)<=r+1 ? 2 : 0;
        }
    }
    public static Tree tree(long seed, int x, int z) {
        int cx=Math.floorDiv(x,64),cz=Math.floorDiv(z,64);
        long hash=seed ^ cx*0x632BE59BD9B4E019L ^ cz*0x94D049BB133111EBL;
        hash=(hash^(hash>>>30))*0xBF58476D1CE4E5B9L;
        int tx=cx*64+12+(int)Long.remainderUnsigned(hash,40);
        int tz=cz*64+12+(int)Long.remainderUnsigned(hash>>>17,40);
        if(Math.abs(x-tx)>2 || Math.abs(z-tz)>2 || !DepotApproachLayout.district(tx,tz)
                || Math.abs(tx)<30 || weight(tx,tz)<0.999) return new Tree(false,0,0,0,0);
        for(var h:DepotApproachLayout.houses(seed)) {
            int d=Math.max(Math.max(h.x()-tx,tx-h.x()-h.width()+1),Math.max(h.z()-tz,tz-h.z()-h.depth()+1));
            if(d<13)return new Tree(false,0,0,0,0);
        }
        return new Tree(true,x-tx,z-tz,(int)Math.floor(height(seed,tx,tz)+0.0625),5+(int)Long.remainderUnsigned(hash>>>31,3));
    }
}
