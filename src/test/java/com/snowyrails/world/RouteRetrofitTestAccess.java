package com.snowyrails.world;

import net.minecraft.server.level.ServerLevel;

/** Test-only access to package-private route retrofit and weather operations. */
public final class RouteRetrofitTestAccess {
    private RouteRetrofitTestAccess() { }

    public static int restorePowerChunksNear(ServerLevel level, RouteSavedData route, int anchorZ, int budget) {
        return RouteManager.restorePowerChunksNear(level, route, anchorZ, budget);
    }

    public static void applyPermanentBlizzard(ServerLevel level) {
        RouteManager.applyPermanentBlizzard(level);
    }
}
