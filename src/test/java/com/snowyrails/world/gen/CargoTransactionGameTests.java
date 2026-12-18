package com.snowyrails.world.gen;

import com.snowyrails.blockentity.TrainStorageBlockEntity;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Exercises vanilla ChestMenu transfers and the real storage capability, not a transaction mock. */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class CargoTransactionGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static ItemStack named(int count,String name){var s=new ItemStack(Items.DIAMOND,count);s.setHoverName(Component.literal(name));return s;}
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos;
        final net.minecraft.world.level.block.state.BlockState old;
        final net.minecraftforge.common.util.FakePlayer player;
        final TrainStorageBlockEntity box;final AbstractContainerMenu menu;
        Fixture(GameTestHelper h){
            level=h.getLevel();pos=h.absolutePos(new BlockPos(1,3,1));old=level.getBlockState(pos);
            level.setBlock(pos,ModBlocks.TRAIN_CRATE.get().defaultBlockState(),18);
            box=(TrainStorageBlockEntity)level.getBlockEntity(pos);check(box!=null,"fixture storage missing");
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_cargo_transfer"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
            menu=box.createMenu(5,player.getInventory(),player);check(menu!=null&&menu.stillValid(player),"fixture menu unavailable");player.containerMenu=menu;
        }
        void fillPlayer(){for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));}
        void fillBox(){for(int i=0;i<27;i++)box.setItem(i,new ItemStack(Items.COBBLESTONE,64));}
        CompoundTag playerItems(){var t=new CompoundTag();t.put("Items",player.getInventory().save(new net.minecraft.nbt.ListTag()));return t;}
        net.minecraftforge.items.IItemHandler handler(){return box.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(()->new IllegalStateException("missing handler"));}
        int diamonds(){int n=0;for(int i=0;i<36;i++)if(player.getInventory().getItem(i).is(Items.DIAMOND))n+=player.getInventory().getItem(i).getCount();return n;}
        @Override public void close(){
            // No carried stack is allowed to escape into dropped entities during fixture cleanup.
            menu.setCarried(ItemStack.EMPTY);menu.removed(player);player.containerMenu=player.inventoryMenu;
            player.discard();box.clearContent();level.setBlock(pos,old,18);
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoShiftTakeWithFullPlayerInventoryIsLossless(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fillPlayer();f.box.setItem(0,named(17,"expedition"));var before=f.box.saveWithoutMetadata();var inventory=f.playerItems();
            check(f.menu.quickMoveStack(f.player,0).isEmpty(),"full player inventory reported a transfer");
            check(before.equals(f.box.saveWithoutMetadata())&&inventory.equals(f.playerItems()),"failed shift-take changed items");
        }pass(h,"cargoShiftTakeWithFullPlayerInventoryIsLossless");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoPartialShiftTakePreservesExactNamedRemainder(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fillPlayer();f.player.getInventory().setItem(8,named(60,"expedition"));f.box.setItem(0,named(10,"expedition"));
            f.menu.quickMoveStack(f.player,0);
            check(ItemStack.matches(f.box.getItem(0),named(6,"expedition")),"partial shift-take lost source tag/count");
            check(ItemStack.matches(f.player.getInventory().getItem(8),named(64,"expedition"))&&f.diamonds()==64,"partial shift-take duplicated/lost destination cargo");
        }pass(h,"cargoPartialShiftTakePreservesExactNamedRemainder");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoShiftTakeNeverMergesDifferentNbt(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fillPlayer();f.player.getInventory().setItem(8,named(60,"other crew"));f.box.setItem(0,named(10,"expedition"));
            var before=f.box.saveWithoutMetadata();var inventory=f.playerItems();f.menu.quickMoveStack(f.player,0);
            check(before.equals(f.box.saveWithoutMetadata())&&inventory.equals(f.playerItems()),"incompatible tagged cargo merged");
        }pass(h,"cargoShiftTakeNeverMergesDifferentNbt");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoShiftDepositWithFullBoxDoesNotConsumePlayerStack(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fillBox();f.player.getInventory().setItem(9,named(19,"owned deposit"));var before=f.box.saveWithoutMetadata();var inventory=f.playerItems();
            check(f.menu.quickMoveStack(f.player,27).isEmpty(),"full cargo reported deposit");
            check(before.equals(f.box.saveWithoutMetadata())&&inventory.equals(f.playerItems()),"failed deposit changed cargo/player");
        }pass(h,"cargoShiftDepositWithFullBoxDoesNotConsumePlayerStack");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoPartialShiftDepositAndReloadKeepExactCounts(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fillBox();f.box.setItem(0,named(61,"owned deposit"));f.player.getInventory().setItem(9,named(10,"owned deposit"));
            f.menu.quickMoveStack(f.player,27);
            check(ItemStack.matches(f.box.getItem(0),named(64,"owned deposit"))&&ItemStack.matches(f.player.getInventory().getItem(9),named(7,"owned deposit")),"partial shift deposit changed totals/tags");
            var saved=f.box.saveWithoutMetadata();f.box.load(saved);
            check(saved.equals(f.box.saveWithoutMetadata())&&f.diamonds()==7,"reload changed completed deposit");
        }pass(h,"cargoPartialShiftDepositAndReloadKeepExactCounts");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoPickupSplitPlaceRetainsTagsAndTotal(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.box.setItem(0,named(9,"split cargo"));f.menu.clicked(0,1,ClickType.PICKUP,f.player);
            check(ItemStack.matches(f.box.getItem(0),named(4,"split cargo"))&&ItemStack.matches(f.menu.getCarried(),named(5,"split cargo")),"right pickup split wrong");
            f.menu.clicked(1,1,ClickType.PICKUP,f.player);
            check(ItemStack.matches(f.box.getItem(1),named(1,"split cargo"))&&f.menu.getCarried().getCount()==4,"right place wrong");
            f.menu.clicked(0,0,ClickType.PICKUP,f.player);
            check(ItemStack.matches(f.box.getItem(0),named(8,"split cargo"))&&f.menu.getCarried().isEmpty(),"split/place lost or duplicated cargo");
        }pass(h,"cargoPickupSplitPlaceRetainsTagsAndTotal");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoAutomationPartialInsertOwnsInputAndRemainder(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.box.setItem(0,named(62,"automation"));var incoming=named(7,"automation");var original=incoming.copy();
            var rest=f.handler().insertItem(0,incoming,false);
            check(ItemStack.matches(incoming,original)&&ItemStack.matches(rest,named(5,"automation"))&&ItemStack.matches(f.box.getItem(0),named(64,"automation")),"partial automation insert changed totals/input");
            rest.setCount(1);incoming.setCount(2);
            check(ItemStack.matches(f.box.getItem(0),named(64,"automation")),"caller/remainder alias changed cargo");
        }pass(h,"cargoAutomationPartialInsertOwnsInputAndRemainder");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoAutomationPartialSimulationAndExtractionAreIndependent(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.box.setItem(0,named(62,"automation"));var before=f.box.saveWithoutMetadata();var handler=f.handler();
            var remainder=handler.insertItem(0,named(7,"automation"),true);var preview=handler.extractItem(0,70,true);
            check(remainder.getCount()==5&&preview.getCount()==62&&before.equals(f.box.saveWithoutMetadata()),"simulation mutated storage or returned wrong amount");
            preview.setCount(1);remainder.setCount(1);check(before.equals(f.box.saveWithoutMetadata()),"simulation result aliases storage");
            var taken=handler.extractItem(0,70,false);check(ItemStack.matches(taken,named(62,"automation"))&&f.box.getItem(0).isEmpty(),"oversized extraction duplicated/lost cargo");
            check(handler.extractItem(0,1,false).isEmpty(),"empty extraction replayed cargo");
        }pass(h,"cargoAutomationPartialSimulationAndExtractionAreIndependent");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cargoShiftTransferPreservesUnstackableDamageAndEnchantments(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.fillPlayer();f.player.getInventory().setItem(8,ItemStack.EMPTY);var tool=new ItemStack(Items.IRON_PICKAXE);tool.setDamageValue(37);
            tool.enchant(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING,2);tool.setHoverName(Component.literal("crew tool"));var expected=tool.copy();f.box.setItem(0,tool);
            f.menu.quickMoveStack(f.player,0);
            check(f.box.getItem(0).isEmpty()&&ItemStack.matches(f.player.getInventory().getItem(8),expected),"shift-take changed tool damage/enchantment/name");
            f.menu.quickMoveStack(f.player,62);
            check(ItemStack.matches(f.box.getItem(0),expected)&&f.player.getInventory().getItem(8).isEmpty(),"return deposit changed/duplicated tool");
        }pass(h,"cargoShiftTransferPreservesUnstackableDamageAndEnchantments");
    }
}
