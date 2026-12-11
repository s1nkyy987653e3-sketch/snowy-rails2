package com.snowyrails.world;

/** Pure route geometry, shared by generation and existing-world upgrades. */
public final class MansionApproachMath {
    public static final int MIN_X=-162;
    private static final int[][] WAYPOINTS={{-105,-1},{-88,3},{-73,17},{-55,22},{-39,14},{-25,-1},{-12,-1}};
    private static final double[][] CURVE=curve();
    private static double[][] curve(){
        double[][] out=new double[(WAYPOINTS.length-1)*16+1][2];
        for(int i=0;i<WAYPOINTS.length-1;i++)for(int j=0;j<16;j++){
            double t=j/16.0;
            for(int axis=0;axis<2;axis++){
                double a=WAYPOINTS[Math.max(0,i-1)][axis],b=WAYPOINTS[i][axis],
                    c=WAYPOINTS[i+1][axis],d=WAYPOINTS[Math.min(WAYPOINTS.length-1,i+2)][axis];
                out[i*16+j][axis]=.5*((2*b)+(-a+c)*t+(2*a-5*b+4*c-d)*t*t+(-a+3*b-3*c+d)*t*t*t);
            }
        }
        out[out.length-1]=new double[]{-12,-1};return out;
    }
    public static double pathWidth(double x){return 1.65+.20*Math.sin(x*.13);}
    public static double pathDistance(double x,double z){
        double best=Double.MAX_VALUE;
        for(int i=1;i<CURVE.length;i++){
            double ax=CURVE[i-1][0],az=CURVE[i-1][1],dx=CURVE[i][0]-ax,dz=CURVE[i][1]-az;
            double t=Math.max(0,Math.min(1,((x-ax)*dx+(z-az)*dz)/(dx*dx+dz*dz)));
            best=Math.min(best,Math.hypot(x-ax-t*dx,z-az-t*dz));
        }
        return best;
    }
    public static double oldPathDistance(double x,double z){
        double best=Double.MAX_VALUE;
        for(int i=1;i<WAYPOINTS.length;i++){
            double ax=WAYPOINTS[i-1][0],az=WAYPOINTS[i-1][1],dx=WAYPOINTS[i][0]-ax,dz=WAYPOINTS[i][1]-az;
            double t=Math.max(0,Math.min(1,((x-ax)*dx+(z-az)*dz)/(dx*dx+dz*dz)));
            best=Math.min(best,Math.hypot(x-ax-t*dx,z-az-t*dz));
        }
        return best;
    }
}
