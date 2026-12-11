package com.snowyrails.world;

/** Spaced full-crown candidates; no tree is trimmed to a boundary or walkway. */
public final class MansionWoodlandLayout {
    public static final int COLS=26,ROWS=34,COUNT=COLS*ROWS;
    public static int x(int i){return MansionFieldMath.X0+10+(i/ROWS)*12+Math.floorMod(i*73+19,3)-1;}
    public static int z(int i){return MansionFieldMath.Z0+10+(i%ROWS)*12+Math.floorMod(i*37+11,3)-1;}
    public static boolean allowed(int x,int z){
        if(x<MansionFieldMath.X0+5||x>MansionFieldMath.X1-5||z<MansionFieldMath.Z0+5||z>MansionFieldMath.Z1-5)return false;
        if(x>=-149&&x<=-95&&z>=-28&&z<=28)return false;
        return !(x>=-105&&Math.abs(z+1)<9); // straight approach including crown clearance
    }
}
