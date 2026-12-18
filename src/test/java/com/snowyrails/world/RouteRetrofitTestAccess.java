package com.snowyrails.world;

import com.snowyrails.train.TrainSavedData;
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

    public static void repairRailsNear(ServerLevel level, RouteSavedData route, TrainSavedData train, double anchorZ) {
        RouteManager.repairRailsNear(level, route, train, anchorZ);
    }

    public static boolean restoreBeaconPoi(ServerLevel level, RouteSavedData route, RouteConstants.PoiSpec poi) {
        return RoofBeaconRetrofit.restorePoiIfLoaded(level, route, poi);
    }

    public static boolean restoreBeaconStation(ServerLevel level, RouteSavedData route, int station) {
        return RoofBeaconRetrofit.restoreStationIfLoaded(level, route, station);
    }

    public static int retrofitRoofBeaconsNear(ServerLevel level, RouteSavedData route, double anchorZ, int budget) {
        return RouteManager.retrofitRoofBeaconsNear(level, route, anchorZ, budget);
    }

    public static void retrofitStationOneWallsNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        StationOneWallRetrofit.applyNear(level, route, anchorZ);
    }

    public static boolean stationOneWallsChecked(RouteSavedData route) {
        return route.areStationOneWallsChecked();
    }

    public static boolean stationOneWallColumnChecked(RouteSavedData route, int relativeX, int partition) {
        return route.isStationOneWallColumnChecked((relativeX - 46) * 3 + partition);
    }

    public static void retrofitStationThreeRoadsNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        StationThreeRoadRetrofit.applyNear(level, route, anchorZ);
    }

    public static boolean stationThreeRoadIntersectionChecked(RouteSavedData route, int row, int column) {
        return route.isStationThreeRoadIntersectionChecked(row * CityLayout.LONGITUDINAL_ROADS.size() + column);
    }

    public static boolean stationThreeRoadsChecked(RouteSavedData route) {
        return route.areStationThreeRoadsChecked();
    }

    public static void retrofitStationThreeLampsNear(ServerLevel level, RouteSavedData route, double anchorZ) {
        StationThreeLampRetrofit.applyNear(level, route, anchorZ);
    }

    public static boolean stationThreeLampChecked(RouteSavedData route, int index) {
        return route.isStationThreeLampChecked(index);
    }

    public static boolean stationThreeLampsChecked(RouteSavedData route) {
        return route.areStationThreeLampsChecked();
    }
}
