package com.snowyrails.client;

import com.snowyrails.world.StartingMansion;

/** Horizontal preview only; server retains full height/completion/reach/permission checks. */
public final class MansionHintBounds {
    private MansionHintBounds() {}
    public static boolean contains(int originX,int originZ,int x,int z) {
        long dx=(long)x-originX,dz=(long)z-originZ;
        return dx>=StartingMansion.MIN_X&&dx<=StartingMansion.MAX_X
                &&dz>=StartingMansion.MIN_Z&&dz<=StartingMansion.MAX_Z;
    }
}
