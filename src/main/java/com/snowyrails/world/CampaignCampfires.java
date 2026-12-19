package com.snowyrails.world;

import net.minecraft.world.Difficulty;

/** Deterministic coordinate thinning: generation order cannot change which warming stops survive. */
public final class CampaignCampfires {
    private CampaignCampfires() {}
    public static int[] towerPatrolFloors(Difficulty difficulty){
        return switch(difficulty){
            case PEACEFUL->new int[0];
            case EASY->new int[]{0,4,8,13};
            case NORMAL->new int[]{0,2,5,7,10,13};
            case HARD->new int[]{0,1,3,5,7,9,11,13};
        };
    }
    public static int villagePatrolCount(Difficulty difficulty){return switch(difficulty){case PEACEFUL->0;case EASY->5;case NORMAL->8;case HARD->11;};}
    public static boolean includes(Difficulty difficulty,int x,int z){
        int hash=Math.floorMod(x*7349+z*9151,4);
        return switch(difficulty){case PEACEFUL,EASY->true;case NORMAL->hash!=3;case HARD->hash==0;};
    }
}
