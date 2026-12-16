package com.snowyrails.world;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Test-source only: inspect persisted identity, never exposed in the shipped JAR. */
public final class GuardianLedgerTestAccess {
    public static UUID id(ServerLevel level, RouteSavedData route) { return YetiGuardianLedger.get(level).id(route); }
    public static CompoundTag save(ServerLevel level) { return YetiGuardianLedger.get(level).save(new CompoundTag()); }
    public static void forget(ServerLevel level, RouteSavedData route, UUID id) { YetiGuardianLedger.get(level).forgetDestroyed(route,id); }
}
