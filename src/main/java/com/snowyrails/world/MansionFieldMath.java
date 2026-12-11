package com.snowyrails.world;

/** Rounded house clearing plus straight rail approach; broad smooth relief transition. */
public final class MansionFieldMath {
    public static final int X0=-338,X1=-14,Z0=-208,Z1=208;
    public static boolean contains(int x,int z){return x>=X0&&x<=X1&&z>=Z0&&z<=Z1;}
    public static boolean house(int x,int z){return x>=-139&&x<=-105&&z>=-18&&z<=18;}
    private static double rectDistance(double x,double z,int x0,int x1,int z0,int z1){
        return Math.hypot(Math.max(0,Math.max(x0-x,x-x1)),Math.max(0,Math.max(z0-z,z-z1)));
    }
    public static double reliefWeight(int x,int z){
        if(x>-12)return 1;
        double d=Math.min(rectDistance(x,z,-151,-93,-30,30),rectDistance(x,z,-105,-12,-7,5));
        double t=Math.min(1,d/96.0);
        return t*t*t*(t*(t*6-15)+10); // zero slope and curvature at both ends
    }
    public static boolean core(int x,int z){return reliefWeight(x,z)==0;}
    /** Fade migration to the untouched outer boundary, avoiding a new cut there. */
    public static double edgeWeight(int x,int z){
        double d=Math.min(Math.min(x-X0,X1-x),Math.min(z-Z0,Z1-z));
        double t=Math.max(0,Math.min(1,d/24));return t*t*(3-2*t);
    }
    /** Repeated symmetric box smoothing gives broad round slopes rather than cut faces. */
    public static double[] smooth(double[] input,int w,int h){
        double[] a=input.clone(),b=new double[a.length];
        for(int pass=0;pass<24;pass++){
            for(int x=0;x<w;x++)for(int z=0;z<h;z++){
                double sum=0;int n=0;
                for(int d=-6;d<=6;d++){int xx=Math.max(0,Math.min(w-1,x+d));sum+=a[xx*h+z];n++;}
                b[x*h+z]=sum/n;
            }
            for(int x=0;x<w;x++)for(int z=0;z<h;z++){
                double sum=0;int n=0;
                for(int d=-6;d<=6;d++){int zz=Math.max(0,Math.min(h-1,z+d));sum+=b[x*h+zz];n++;}
                a[x*h+z]=sum/n;
            }
        }
        return a;
    }
}
