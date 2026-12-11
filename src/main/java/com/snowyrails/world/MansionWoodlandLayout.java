package com.snowyrails.world;

import java.util.ArrayList;
import java.util.Random;

/** Deterministic random scatter with minimum trunk spacing, not jittered rows. */
public final class MansionWoodlandLayout {
    private static final int[][] POINTS=scatter();
    public static final int COUNT=POINTS.length;
    public static int x(int i){return POINTS[i][0];}
    public static int z(int i){return POINTS[i][1];}
    private static int[][] scatter(){
        var random=new Random(0x71A95C3EL);
        var points=new ArrayList<int[]>();
        // Ten-block buckets accelerate distance rejection; buckets never determine positions.
        int[][] heads=new int[34][43];for(var row:heads)java.util.Arrays.fill(row,-1);
        int[] next=new int[780];
        for(int attempt=0;attempt<100000&&points.size()<780;attempt++){
            int x=MansionFieldMath.X0+10+random.nextInt(MansionFieldMath.X1-MansionFieldMath.X0-19);
            int z=MansionFieldMath.Z0+10+random.nextInt(MansionFieldMath.Z1-MansionFieldMath.Z0-19);
            if(!allowed(x,z))continue;
            int gx=(x-MansionFieldMath.X0)/10,gz=(z-MansionFieldMath.Z0)/10;boolean free=true;
            for(int bx=Math.max(0,gx-1);bx<=Math.min(heads.length-1,gx+1)&&free;bx++)
                for(int bz=Math.max(0,gz-1);bz<=Math.min(heads[0].length-1,gz+1)&&free;bz++)
                    for(int p=heads[bx][bz];p>=0;p=next[p]){
                        var old=points.get(p);int dx=x-old[0],dz=z-old[1];
                        if(dx*dx+dz*dz<100){free=false;break;}
                    }
            if(free){int id=points.size();points.add(new int[]{x,z});next[id]=heads[gx][gz];heads[gx][gz]=id;}
        }
        return points.toArray(int[][]::new);
    }
    public static boolean allowed(int x,int z){
        if(x<MansionFieldMath.X0+5||x>MansionFieldMath.X1-5||z<MansionFieldMath.Z0+5||z>MansionFieldMath.Z1-5)return false;
        if(x>=-149&&x<=-95&&z>=-28&&z<=28)return false;
        return !(x>=-105&&Math.abs(z+1)<9); // straight approach including crown clearance
    }
}
