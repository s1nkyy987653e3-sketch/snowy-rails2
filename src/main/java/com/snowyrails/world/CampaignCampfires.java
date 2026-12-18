package com.snowyrails.world;

import net.minecraft.world.Difficulty;

/** Deterministic coordinate thinning: generation order cannot change which warming stops survive. */
public final class CampaignCampfires {
    private CampaignCampfires() {}
    public static boolean includes(Difficulty difficulty,int x,int z){
        int hash=Math.floorMod(x*7349+z*9151,4);
        return switch(difficulty){case PEACEFUL,EASY->true;case NORMAL->hash%2==0;case HARD->hash==0;};
    }
}
