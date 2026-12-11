package com.snowyrails.world;

/** Pure route geometry, shared by generation and existing-world upgrades. */
public final class MansionApproachMath {
    public static final int MIN_X=-162;
    private static final int[][] WAYPOINTS={{-105,-1},{-88,3},{-73,17},{-55,22},{-39,14},{-25,-1},{-12,-1}};
    public static double pathDistance(double x,double z){
        double best=Double.MAX_VALUE;
        for(int i=1;i<WAYPOINTS.length;i++){
            double ax=WAYPOINTS[i-1][0],az=WAYPOINTS[i-1][1],dx=WAYPOINTS[i][0]-ax,dz=WAYPOINTS[i][1]-az;
            double t=Math.max(0,Math.min(1,((x-ax)*dx+(z-az)*dz)/(dx*dx+dz*dz)));
            best=Math.min(best,Math.hypot(x-ax-t*dx,z-az-t*dz));
        }
        return best;
    }
}
