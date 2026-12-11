package com.snowyrails.world;

/** Broad level field at the initial house, not a change to the rest of the route. */
public final class MansionFieldMath {
    public static final int X0=-258,X1=-14,Z0=-128,Z1=128;
    public static boolean contains(int x,int z){return x>=X0&&x<=X1&&z>=Z0&&z<=Z1;}
    public static boolean house(int x,int z){return x>=-139&&x<=-105&&z>=-18&&z<=18;}
}
