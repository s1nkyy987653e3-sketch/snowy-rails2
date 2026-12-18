package com.snowyrails.progression;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Shared world-level progression SavedData stored in the Overworld.
 * Tracks unlocked campaign stage and which armor pieces of Tiers 2, 3, and 4
 * have been crafted or collected (4-bit masks: bit 0=head, 1=chest, 2=legs, 3=feet).
 */
public class ProgressionSavedData extends SavedData {
    private static final String DATA_NAME = "snowyrails_progression";
    public static final int FULL_SET_MASK = 0b1111;

    private int stageLevel = 0;
    private int tier2Mask = 0;
    private int tier3Mask = 0;
    private int tier4Mask = 0;

    public static ProgressionSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(
                ProgressionSavedData::load, ProgressionSavedData::new, DATA_NAME);
    }

    public static ProgressionSavedData load(CompoundTag tag) {
        ProgressionSavedData data = new ProgressionSavedData();
        data.stageLevel = Math.max(0, Math.min(3, tag.getInt("StageLevel")));
        data.tier2Mask = tag.getInt("Tier2Mask") & FULL_SET_MASK;
        data.tier3Mask = tag.getInt("Tier3Mask") & FULL_SET_MASK;
        data.tier4Mask = tag.getInt("Tier4Mask") & FULL_SET_MASK;
        // Recover an interrupted/older save with complete masks but a stale stage.
        // Never demote an explicitly unlocked stage or invent missing armor pieces.
        data.recomputeStageUnlock();
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("StageLevel", stageLevel);
        tag.putInt("Tier2Mask", tier2Mask);
        tag.putInt("Tier3Mask", tier3Mask);
        tag.putInt("Tier4Mask", tier4Mask);
        return tag;
    }

    public int getStageLevel() { return stageLevel; }
    public ProgressionStage getStage() { return ProgressionStage.byLevel(stageLevel); }
    public int getTier2Mask() { return tier2Mask; }
    public int getTier3Mask() { return tier3Mask; }
    public int getTier4Mask() { return tier4Mask; }

    public int getTierMask(int tier) {
        return switch (tier) {
            case 2 -> tier2Mask;
            case 3 -> tier3Mask;
            case 4 -> tier4Mask;
            default -> 0;
        };
    }

    /**
     * Marks a piece of Tier 2/3/4 armor (slotBit 0..3) as acquired.
     * Returns true if the mask changed.
     */
    public boolean markArmorPiece(int tier, int slotBit) {
        if (slotBit < 0 || slotBit > 3) return false;
        int bit = 1 << slotBit;
        return switch (tier) {
            case 2 -> {
                if ((tier2Mask & bit) != 0) yield false;
                tier2Mask |= bit;
                setDirty();
                yield true;
            }
            case 3 -> {
                if ((tier3Mask & bit) != 0) yield false;
                tier3Mask |= bit;
                setDirty();
                yield true;
            }
            case 4 -> {
                if ((tier4Mask & bit) != 0) yield false;
                tier4Mask |= bit;
                setDirty();
                yield true;
            }
            default -> false;
        };
    }

    /**
     * Re-evaluates stage level from collected full sets (strictly monotonic: never downgrades naturally).
     * Returns true if a new stage was unlocked!
     */
    public boolean recomputeStageUnlock() {
        int next = stageLevel;
        if (next < 1 && tier2Mask == FULL_SET_MASK) {
            next = 1;
        }
        if (next < 2 && next >= 1 && tier3Mask == FULL_SET_MASK) {
            next = 2;
        }
        if (next < 3 && next >= 2 && tier4Mask == FULL_SET_MASK) {
            next = 3;
        }
        if (next != stageLevel) {
            stageLevel = next;
            setDirty();
            return true;
        }
        return false;
    }

    /** Admin/testing override via /snowyrails progression set <0..3>. */
    public void forceSetStage(int level) {
        int clamped = Math.max(0, Math.min(3, level));
        this.stageLevel = clamped;
        this.tier2Mask = clamped >= 1 ? FULL_SET_MASK : 0;
        this.tier3Mask = clamped >= 2 ? FULL_SET_MASK : 0;
        this.tier4Mask = clamped >= 3 ? FULL_SET_MASK : 0;
        setDirty();
    }

    public static int countBits(int mask) {
        return Integer.bitCount(mask & FULL_SET_MASK);
    }
}
