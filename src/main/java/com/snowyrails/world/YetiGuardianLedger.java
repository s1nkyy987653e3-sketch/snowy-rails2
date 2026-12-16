package com.snowyrails.world;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** An unloaded entity is not a missing entity. Keep its identity outside the entity chunk. */
final class YetiGuardianLedger extends SavedData {
    private final CompoundTag entries=new CompoundTag();
    private static YetiGuardianLedger load(CompoundTag tag){var d=new YetiGuardianLedger();d.entries.merge(tag);return d;}
    @Override public CompoundTag save(CompoundTag tag){tag.merge(entries);return tag;}
    static YetiGuardianLedger get(ServerLevel level){return level.getDataStorage().computeIfAbsent(YetiGuardianLedger::load,YetiGuardianLedger::new,"snowyrails_yeti_guardian_v1");}
    private String key(RouteSavedData r){return r.getOriginX()+","+r.getOriginZ();}
    UUID id(RouteSavedData r){return entries.hasUUID(key(r))?entries.getUUID(key(r)):null;}
    boolean forgetDestroyed(RouteSavedData r,UUID expected) {
        if(!expected.equals(id(r)))return false;
        entries.remove(key(r));setDirty();return true;
    }
    void record(RouteSavedData r,UUID id){entries.putUUID(key(r),id);setDirty();}
}
