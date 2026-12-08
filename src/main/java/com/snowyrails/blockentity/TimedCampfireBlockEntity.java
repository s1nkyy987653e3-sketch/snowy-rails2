package com.snowyrails.blockentity;

import com.snowyrails.block.TimedCampfireBlock;
import com.snowyrails.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks the 30-second countdown for {@link TimedCampfireBlock} and steps down its burn stage
 * (3 -> 2 -> 1 -> 0) so the fire slowly fades out into glowing embers and then cold ash.
 */
public class TimedCampfireBlockEntity extends BlockEntity {
    private static final String TAG_REMAINING = "BurnTicks";
    private int burnTicks = 0;

    public TimedCampfireBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STATION_CAMPFIRE.get(), pos, state);
    }

    public int getBurnTicks() {
        return burnTicks;
    }

    public int getRemainingSeconds() {
        return burnTicks <= 0 ? 0 : (burnTicks + 19) / 20;
    }

    /** Returns false without changing the timer once the fire has burned to ash. */
    public boolean ignite(int ticks) {
        if (ticks <= 0 || getBlockState().getValue(TimedCampfireBlock.EXHAUSTED)) return false;
        this.burnTicks = ticks;
        syncStateAndClient();
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TimedCampfireBlockEntity be) {
        if (be.burnTicks <= 0 || state.getValue(TimedCampfireBlock.EXHAUSTED)) {
            if (be.burnTicks > 0) {
                be.burnTicks = 0;
                be.setChanged();
            }
            if (state.getValue(TimedCampfireBlock.BURN_STAGE) != 0 || state.getValue(TimedCampfireBlock.LIT)) {
                // Recover a saved burning state with no remaining ticks as spent, rather
                // than accidentally turning it back into a fresh fire on chunk reload.
                BlockState spent = state.setValue(TimedCampfireBlock.LIT, false)
                        .setValue(TimedCampfireBlock.BURN_STAGE, 0)
                        .setValue(TimedCampfireBlock.EXHAUSTED, true);
                level.setBlock(pos, spent, 3);
                be.setChanged();
                level.sendBlockUpdated(pos, state, spent, 3);
            }
            return;
        }

        be.burnTicks--;
        int targetStage = TimedCampfireBlock.stageForTicks(be.burnTicks);
        int curStage = state.getValue(TimedCampfireBlock.BURN_STAGE);

        if (targetStage != curStage) {
            boolean lit = targetStage > 0;
            BlockState updated = state.setValue(TimedCampfireBlock.LIT, lit)
                    .setValue(TimedCampfireBlock.BURN_STAGE, targetStage)
                    .setValue(TimedCampfireBlock.EXHAUSTED, targetStage == 0);
            level.setBlock(pos, updated, 3);
            be.setChanged();
            level.sendBlockUpdated(pos, state, updated, 3);

            if (targetStage == 0) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.55F, 0.85F);
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE,
                            pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5,
                            8, 0.22, 0.12, 0.22, 0.015);
                }
            } else if (targetStage == 1) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.20F, 1.35F);
            }
        } else if ((be.burnTicks % 40) == 0) {
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, 2);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TimedCampfireBlockEntity be) {
        if (be.burnTicks > 0 && state.getValue(TimedCampfireBlock.LIT)) {
            be.burnTicks--;
        } else if (!state.getValue(TimedCampfireBlock.LIT)) {
            be.burnTicks = 0;
        }
    }

    private void syncStateAndClient() {
        if (level == null) {
            return;
        }
        int stage = TimedCampfireBlock.stageForTicks(burnTicks);
        BlockState old = getBlockState();
        BlockState next = old.setValue(TimedCampfireBlock.LIT, stage > 0).setValue(TimedCampfireBlock.BURN_STAGE, stage);
        level.setBlock(worldPosition, next, 3);
        setChanged();
        level.sendBlockUpdated(worldPosition, old, next, 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(TAG_REMAINING, burnTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.burnTicks = Math.max(0, tag.getInt(TAG_REMAINING));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putInt(TAG_REMAINING, burnTicks);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
