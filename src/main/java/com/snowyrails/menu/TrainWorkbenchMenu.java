package com.snowyrails.menu;

import com.snowyrails.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Menu container for the Wagon 4 Engineer's Workbench & Tailor Station.
 * Safely stays open while riding a moving Valkyrien Skies 2 train ship.
 */
public class TrainWorkbenchMenu extends AbstractContainerMenu {
    private final int initialTab;
    private boolean invalidated;
    private final java.util.UUID owner;
    private final net.minecraft.world.level.Level sourceLevel;
    private final net.minecraft.core.BlockPos sourcePos;
    private final net.minecraft.world.level.block.Block sourceBlock;

    public TrainWorkbenchMenu(int containerId, Inventory playerInventory, int initialTab) {
        this(containerId, playerInventory, initialTab, null, null);
    }

    public TrainWorkbenchMenu(int containerId, Inventory playerInventory, int initialTab,
                              net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        super(ModMenus.TRAIN_WORKBENCH.get(), containerId);
        // The active menu must own inventory mirrors: container-0 updates are ignored by
        // vanilla while a different menu is open. Hidden, read-only slots sync costs/output.
        for(int slot=0;slot<playerInventory.getContainerSize();slot++){
            addSlot(new net.minecraft.world.inventory.Slot(playerInventory,slot,-10000,-10000){
                @Override public boolean mayPlace(ItemStack stack){return false;}
                @Override public boolean mayPickup(Player player){return false;}
                @Override public boolean isActive(){return false;}
            });
        }
        this.owner = playerInventory.player.getUUID();
        this.initialTab = Math.max(0, Math.min(3, initialTab));
        this.sourceLevel = level;
        this.sourcePos = pos == null ? null : pos.immutable();
        this.sourceBlock = level != null && pos != null && level.isLoaded(pos) ? level.getBlockState(pos).getBlock() : null;
    }

    public static TrainWorkbenchMenu fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        int tab = buf.isReadable() ? buf.readByte() : 0;
        return new TrainWorkbenchMenu(containerId, playerInventory, tab);
    }

    public int getInitialTab() {
        return initialTab;
    }

    @Override
    public void removed(Player player){
        invalidated=true;
        super.removed(player);
    }

    /** Block removal may be followed by same-type replacement before the next menu tick. */
    public static void closeForRemovedBlock(net.minecraft.server.level.ServerLevel level,net.minecraft.core.BlockPos pos){
        for(var player:level.players()){
            if(player.containerMenu instanceof TrainWorkbenchMenu menu&&menu.sourceLevel==level&&pos.equals(menu.sourcePos)){
                menu.invalidated=true; // Revoke before notifying/closing; retained references must stay invalid.
                player.closeContainer();
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (invalidated || !owner.equals(player.getUUID()) || !player.isAlive() || player.isRemoved() || player.isSpectator()
                || com.snowyrails.cold.PlayerActionState.isIncapacitated(player)) return false;
        // Client receives only tab selection. The authoritative anchor never comes from a packet.
        if (player.level().isClientSide) return true;
        return sourceLevel != null && sourcePos != null && player.level() == sourceLevel
                && (sourceBlock instanceof com.snowyrails.block.TrainWorkbenchBlock
                    || sourceBlock instanceof com.snowyrails.block.TailorStationBlock)
                && sourceLevel.isLoaded(sourcePos) && sourceLevel.getBlockState(sourcePos).is(sourceBlock)
                && com.snowyrails.train.ShipInteractionReach.canReach(player, sourceLevel, sourcePos, .5, 64.0);
    }
}
