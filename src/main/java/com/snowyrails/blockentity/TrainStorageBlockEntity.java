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
    private long capabilityGeneration;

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
        tag.putBoolean(TAG_SURVIVOR_LOCKED, survivorLocked);
        if (survivorLocked) {
            return;
        }
        if (!this.trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, this.items);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // load can reuse a BE (commands, client updates, ship data); never retain an old loot source.
        this.lootTable = null;
        this.lootTableSeed = 0L;
        this.survivorLocked = tag.getBoolean(TAG_SURVIVOR_LOCKED);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        if (!this.survivorLocked && !this.tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, this.items);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        // World/chunk sync needs the lock visual, never inventory or unopened loot metadata.
        CompoundTag tag = new CompoundTag();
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

    /** Mansion power lock hides access, not cargo: never clear items for this temporary lock. */
    public boolean isAccessLocked() {
        return survivorLocked || (level instanceof net.minecraft.server.level.ServerLevel server
                && com.snowyrails.world.StartingMansion.storageLocked(server, worldPosition));
    }

    private boolean isLiveContainer() {
        return !isRemoved() && level != null && level.isLoaded(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }

    public boolean canPlayerAccess(net.minecraft.world.entity.player.Player player) {
        return !isAccessLocked() && isLiveContainer() && player.isAlive() && !player.isRemoved()
                && !player.isSpectator() && !com.snowyrails.cold.PlayerActionState.isIncapacitated(player)
                && com.snowyrails.train.ShipInteractionReach.canReach(player, level, worldPosition, .5, 64.0);
    }

    private boolean canAutomate() {
        return isLiveContainer() && !level.isClientSide && !isAccessLocked();
    }

    @Override
    public void invalidateCaps() {
        capabilityGeneration++;
        super.invalidateCaps();
    }

    @Override
    protected net.minecraftforge.items.IItemHandler createUnSidedHandler() {
        // A consumer may keep the resolved handler after its LazyOptional is invalidated.
        // Recheck this exact BE on every call; never let a stale handler consume cargo.
        final long generation = capabilityGeneration;
        return new net.minecraftforge.items.wrapper.InvWrapper(this) {
            private boolean available() { return generation == capabilityGeneration && canAutomate(); }
            @Override public ItemStack getStackInSlot(int slot) {
                return available() ? super.getStackInSlot(slot) : ItemStack.EMPTY;
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                // InvWrapper's empty-slot fast path stores its input reference. Take our own copy.
                return available() ? super.insertItem(slot, stack.copy(), simulate) : stack;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return available() ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return available() && super.isItemValid(slot, stack);
            }
            @Override public void setStackInSlot(int slot, ItemStack stack) {
                if (available()) super.setStackInSlot(slot, stack.copy());
            }
        };
    }

    @Override
    public boolean canOpen(net.minecraft.world.entity.player.Player player) {
        return canPlayerAccess(player) && super.canOpen(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !isAccessLocked() && super.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItem(net.minecraft.world.Container target, int slot, ItemStack stack) {
        return !isAccessLocked() && super.canTakeItem(target, slot, stack);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!survivorLocked) super.setItem(slot, stack);
    }

    @Override
    public ItemStack getItem(int slot) {
        return survivorLocked ? ItemStack.EMPTY : super.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return survivorLocked ? ItemStack.EMPTY : super.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return survivorLocked ? ItemStack.EMPTY : super.removeItemNoUpdate(slot);
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        return canPlayerAccess(player);
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory) {
        return survivorLocked ? null : ChestMenu.threeRows(containerId, playerInventory, this);
    }
}
