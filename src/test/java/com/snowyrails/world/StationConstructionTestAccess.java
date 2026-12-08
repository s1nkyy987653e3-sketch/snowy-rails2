package com.snowyrails.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;

/** Exposes the actual package-private builders to the headless integration tests. */
public final class StationConstructionTestAccess {
    private StationConstructionTestAccess() { }

    public static void panel(ServerLevel level, int ox, int y, int z, int sign, long salt,
                             int depth, int length, int lootCount) {
        var canvas = new StationBuilder.Canvas(level, ox, y, z, salt ^ level.getSeed());
        StationBuilder.buildKhrushchyovka3Story(canvas, sign * 20, sign, 0, depth, length, 0, false,
                RouteConstants.LOOT_KHRUSHCHYOVKA_RICH, lootCount, 0, 2, new ArrayList<>(),
                new ItemStack[]{new ItemStack(Items.DIAMOND, 3)});
    }

    public static void villageForest(ServerLevel level, int ox, int y, int z) {
        VillageForest.plantInClassicWorld(new StationBuilder.Canvas(level, ox, y, z, 0x2200A802L));
    }

    public static void brick(ServerLevel level, int ox, int y, int z, int sign) {
        var canvas = new StationBuilder.Canvas(level, ox, y, z, 0x112233L ^ level.getSeed());
        StationSetpieces.buildBrickKhrushchyovka4Story(canvas, sign * 20, sign, 0, 12, 21,
                RouteConstants.LOOT_STATION_3, new ItemStack[]{new ItemStack(Items.DIAMOND, 3)}, new ArrayList<>());
    }
}
