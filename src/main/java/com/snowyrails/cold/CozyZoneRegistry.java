package com.snowyrails.cold;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/**
 * Extension point for custom cozy/warmth zones (e.g., train wagons in later stages).
 */
public final class CozyZoneRegistry {
    private static final List<BiPredicate<ServerPlayer, ServerLevel>> PROVIDERS = new CopyOnWriteArrayList<>();

    private CozyZoneRegistry() {
    }

    public static void register(BiPredicate<ServerPlayer, ServerLevel> provider) {
        PROVIDERS.add(provider);
    }

    public static boolean isInsideCozyZone(ServerPlayer player, ServerLevel level) {
        for (BiPredicate<ServerPlayer, ServerLevel> provider : PROVIDERS) {
            if (provider.test(player, level)) {
                return true;
            }
        }
        return false;
    }
}
