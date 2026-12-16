package com.snowyrails.cold;

import net.minecraft.server.level.ServerPlayer;

/** Test-only entry to the existing complete server tick, including detector/sync/knockdown. */
public final class ColdTickTestAccess {
    private ColdTickTestAccess() {}
    public static void tick(ServerPlayer player, PlayerColdData data) {
        try {
            var method=ColdEventHandler.class.getDeclaredMethod("tickServerPlayer",ServerPlayer.class,PlayerColdData.class);
            method.setAccessible(true);
            player.tickCount++;
            method.invoke(null,player,data);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw new IllegalStateException("real cold tick failed",e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
