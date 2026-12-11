package com.snowyrails.world;

/** Two circular tree rows, with a straight positive-X opening toward the train. */
public final class MansionApproachMath {
    public static final int TREES=72;
    public static int treeX(int index){return -122+(int)Math.round(radius(index)*Math.cos(angle(index)));}
    public static int treeZ(int index){return (int)Math.round(radius(index)*Math.sin(angle(index)));}
    private static int radius(int i){return i<32?34:42;}
    private static double angle(int i){return i<32?2*Math.PI*i/32:2*Math.PI*(i-32+.5)/40;}
    public static boolean opening(int x,int z){return x>-122&&Math.abs(z+1)<=6;}
}
