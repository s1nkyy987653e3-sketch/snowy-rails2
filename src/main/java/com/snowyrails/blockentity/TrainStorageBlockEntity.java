package com.snowyrails.blockentity;

import com.snowyrails.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;

/**
 * 27-slot working railway storage container shared by Soviet cargo crates, metal lockers,
 * locomotive coal bins, and kitchen buffet cupboards. Persists cleanly across VS2 ship assembly.
 * Supports a {@code survivorLocked} flag for peaceful survivor houses (cannot be opened or looted).
 */
public class TrainStorageBlockEntity extends RandomizableContainerBlockEntity {
    public static final int SLOT_COUNT = 27;
    private static final String TAG_SURVIVOR_LOCKED = "SurvivorLocked";

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean survivorLocked = false;

    public TrainStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRAIN_STORAGE.get(), pos, state);
    }

    public boolean isSurvivorLocked() {
        return survivorLocked;
    }

    public void setSurvivorLocked(boolean locked) {
        this.survivorLocked = locked;
        if (locked) {
            Collections.fill(this.items, ItemStack.EMPTY);
            this.setLootTable(null, 0L);
        }
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState st = getBlockState();
            level.sendBlockUpdated(worldPosition, st, st, 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (survivorLocked) {
            tag.putBoolean(TAG_SURVIVOR_LOCKED, true);
            return;
        }
        if (!this.trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, this.items);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.survivorLocked = tag.getBoolean(TAG_SURVIVOR_LOCKED);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        if (!this.survivorLocked && !this.tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, this.items);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putBoolean(TAG_SURVIVOR_LOCKED, survivorLocked);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> stacks) {
        this.items = stacks;
    }

    @Override
    protected Component getDefaultName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory) {
        return ChestMenu.threeRows(containerId, playerInventory, this);
    }
}
