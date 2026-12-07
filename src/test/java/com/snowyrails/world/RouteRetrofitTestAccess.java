package com.snowyrails.world;

import net.minecraft.server.level.ServerLevel;

/** Test-only access to the actual bounded legacy power-line retrofit. */
public final class RouteRetrofitTestAccess {
    private RouteRetrofitTestAccess() { }

    public static int restorePowerChunksNear(ServerLevel level, RouteSavedData route, int anchorZ, int budget) {
        return RouteManager.restorePowerChunksNear(level, route, anchorZ, budget);
    }
}
