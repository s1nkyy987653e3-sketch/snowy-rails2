package com.snowyrails.world.gen;

import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class MerchantTransactionGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    /** FakePlayer's built-in listener overrides handleContainerClick with a NO-OP. This one does not. */
    private static final class RealClickListener extends ServerGamePacketListenerImpl {
        RealClickListener(FakePlayer player){super(player.server,new Connection(PacketFlow.SERVERBOUND),player);}
        @Override public void send(Packet<?> packet){}
        @Override public void send(Packet<?> packet,PacketSendListener callback){}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;
        final FakePlayer player;final SurvivorEntity trader;final MerchantMenu menu;final RealClickListener listener;
        Fixture(GameTestHelper h){
            level=h.getLevel();var pos=h.absolutePos(new BlockPos(1,3,1));
            player=new FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_trade_packet"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
            trader=ModEntities.SURVIVOR.get().create(level);check(trader!=null,"missing fixture merchant");
            trader.setRole(SurvivorEntity.ROLE_STATION_TRADER);trader.setNoAi(true);trader.setPos(pos.getX()+1.5,pos.getY(),pos.getZ()+.5);
            trader.setTradingPlayer(player);menu=new com.snowyrails.menu.SurvivorMerchantMenu(9,player.getInventory(),trader);player.containerMenu=menu;
            listener=new RealClickListener(player);check(menu.stillValid(player),"fixture trade menu invalid");
        }
        void pay(int offerIndex,int multiples){
            menu.setSelectionHint(offerIndex);var offer=trader.getOffers().get(offerIndex);
            var a=offer.getCostA().copy();a.setCount(a.getCount()*multiples);menu.getSlot(0).set(a);
            var b=offer.getCostB().copy();if(!b.isEmpty())b.setCount(b.getCount()*multiples);menu.getSlot(1).set(b);
            check(!menu.getSlot(2).getItem().isEmpty(),"fixture payment produced no offer");
        }
        void click(int id,int slot,ClickType type){listener.handleContainerClick(new ServerboundContainerClickPacket(id,menu.getStateId(),slot,0,type,ItemStack.EMPTY,new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>()));}
        void take(){click(menu.containerId,2,ClickType.PICKUP);}
        CompoundTag state(){
            var tag=new CompoundTag();tag.put("Inventory",player.getInventory().save(new net.minecraft.nbt.ListTag()));
            tag.put("Carried",menu.getCarried().save(new CompoundTag()));tag.put("Offers",trader.getOffers().createTag());
            for(int i=0;i<3;i++)tag.put("Slot"+i,menu.getSlot(i).getItem().save(new CompoundTag()));return tag;
        }
        int count(net.minecraft.world.item.Item item){int n=0;for(int i=0;i<36;i++)if(player.getInventory().getItem(i).is(item))n+=player.getInventory().getItem(i).getCount();return n;}
        @Override public void close(){
            // Cleanup is not the refund assertion: clear fixture payment/cursor without spawning items.
            menu.setCarried(ItemStack.EMPTY);menu.getSlot(0).set(ItemStack.EMPTY);menu.getSlot(1).set(ItemStack.EMPTY);
            menu.removed(player);player.containerMenu=player.inventoryMenu;player.discard();trader.discard();
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantClickHandlerActuallyConsumesPaymentAndCreditsOneTrade(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,2);f.take();check(f.menu.getCarried().is(Items.BREAD)&&f.menu.getCarried().getCount()==3&&f.menu.getSlot(0).getItem().getCount()==1&&f.trader.getOffers().get(0).getUses()==1,"real server click failed exact first trade");
            f.take();check(f.menu.getCarried().getCount()==6&&f.menu.getSlot(0).getItem().isEmpty()&&f.trader.getOffers().get(0).getUses()==2,"second paid trade changed cost/output");
            f.take();check(f.menu.getCarried().getCount()==6&&f.trader.getOffers().get(0).getUses()==2,"empty payment replayed result");
        }pass(h,"merchantClickHandlerActuallyConsumesPaymentAndCreditsOneTrade");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenCustomerCannotTakePreparedTradeBeforeMerchantAiTick(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);var before=f.state();f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            check(!f.menu.stillValid(f.player)&&f.trader.getTradingPlayer()==null,"frozen customer retained vanilla menu authority");f.take();check(before.equals(f.state()),"pre-AI frozen packet spent/awarded trade");
            f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());check(f.menu.stillValid(f.player),"eligible pending owner did not recover before closure");f.take();check(f.menu.getCarried().getCount()==3,"recovered valid click failed");
        }pass(h,"frozenCustomerCannotTakePreparedTradeBeforeMerchantAiTick");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void downedCustomerCannotTakePreparedTradeBeforeMerchantAiTick(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);var before=f.state();var cold=f.player.getCapability(com.snowyrails.cold.PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold data"));cold.setKnockedDown(true);
            check(!f.menu.stillValid(f.player),"downed customer retained menu authority");f.take();check(before.equals(f.state()),"pre-AI downed packet changed transaction");cold.setKnockedDown(false);
        }pass(h,"downedCustomerCannotTakePreparedTradeBeforeMerchantAiTick");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void distantCustomerCannotTakePreparedTradeBeforeMerchantAiTick(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);var before=f.state();f.player.setPos(f.trader.getX()+8.0001,f.trader.getY(),f.trader.getZ());
            check(!f.menu.stillValid(f.player),"out-of-range customer retained menu authority");f.take();check(before.equals(f.state()),"distant packet changed transaction");
            f.player.setPos(f.trader.getX()+8,f.trader.getY(),f.trader.getZ());check(f.menu.stillValid(f.player),"exact eight-block merchant range changed");f.take();check(f.menu.getCarried().getCount()==3,"boundary trade failed");
        }pass(h,"distantCustomerCannotTakePreparedTradeBeforeMerchantAiTick");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void deadAndRemovedCustomersCannotTakePendingMerchantResult(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);var before=f.state();f.player.setHealth(0);check(!f.menu.stillValid(f.player),"dead customer retained menu");f.take();check(before.equals(f.state()),"dead packet changed transaction");
            // Retain the pending menu deliberately; ordinary Player.remove also closes/refunds it.
            f.player.setHealth(20);f.player.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);check(!f.menu.stillValid(f.player),"removed customer retained menu");f.take();check(before.equals(f.state()),"removed customer packet changed transaction");
        }pass(h,"deadAndRemovedCustomersCannotTakePendingMerchantResult");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void removedMerchantCannotAuthorizePreparedResultPacket(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);var before=f.state();f.trader.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
            check(!f.menu.stillValid(f.player)&&f.trader.getTradingPlayer()==null,"unloaded merchant still authorizes menu");f.take();check(before.equals(f.state()),"removed merchant transaction changed");
        }pass(h,"removedMerchantCannotAuthorizePreparedResultPacket");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void previousMerchantOwnerAndWrongContainerIdCannotTakeResult(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);var before=f.state();f.click(f.menu.containerId-1,2,ClickType.PICKUP);check(before.equals(f.state()),"wrong container packet changed transaction");
            var second=new FakePlayer(f.level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_second_buyer"));
            try{second.setPos(f.player.getX(),f.player.getY(),f.player.getZ());f.trader.setTradingPlayer(second);check(!f.menu.stillValid(f.player)&&f.trader.getTradingPlayer()==second,"old owner retained menu");f.take();check(before.equals(f.state()),"previous owner packet changed transaction");}
            finally{second.discard();}
        }pass(h,"previousMerchantOwnerAndWrongContainerIdCannotTakeResult");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fullInventoryMerchantShiftTakeDoesNotSpendMoneyOrUses(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(int i=0;i<36;i++)f.player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));f.pay(0,1);var before=f.state();
            f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);check(before.equals(f.state()),"full-inventory trade spent payment or uses");
            f.player.getInventory().setItem(8,ItemStack.EMPTY);f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(f.count(Items.BREAD)==3&&f.menu.getSlot(0).getItem().isEmpty()&&f.trader.getOffers().get(0).getUses()==1,"retry shift trade duplicated/lost cost/output");
        }pass(h,"fullInventoryMerchantShiftTakeDoesNotSpendMoneyOrUses");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void canceledMerchantMenuReturnsBothPaymentsOnceAfterFreeze(GameTestHelper h){
        try(var f=new Fixture(h)){
            var a=new ItemStack(ModItems.DUBLES_100.get(),7);a.setHoverName(net.minecraft.network.chat.Component.literal("crew notes"));var b=new ItemStack(Items.DIAMOND,2);b.setHoverName(net.minecraft.network.chat.Component.literal("crew gems"));
            f.menu.getSlot(0).set(a.copy());f.menu.getSlot(1).set(b.copy());f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            check(!f.menu.stillValid(f.player)&&f.trader.getTradingPlayer()==null,"frozen refund fixture menu valid");f.trader.aiStep();
            check(f.player.containerMenu==f.player.inventoryMenu&&f.trader.getTradingPlayer()==null,"close retained merchant ownership");
            check(f.count(ModItems.DUBLES_100.get())==7&&f.count(Items.DIAMOND)==2,"close did not return both payments");
            check(f.player.getInventory().items.stream().anyMatch(s->ItemStack.matches(s,a))&&f.player.getInventory().items.stream().anyMatch(s->ItemStack.matches(s,b)),"refund changed payment tags");
            var inventory=f.player.getInventory().save(new net.minecraft.nbt.ListTag());f.menu.removed(f.player);check(inventory.equals(f.player.getInventory().save(new net.minecraft.nbt.ListTag())),"second close duplicated refund");
        }pass(h,"canceledMerchantMenuReturnsBothPaymentsOnceAfterFreeze");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void allSixMoneyExchangesUseRealClickAndConserveNominalValue(GameTestHelper h){
        int tested=0;
        var catalogue=com.snowyrails.economy.DublesEconomy.offers();
        for(int i=0;i<catalogue.size();i++){
            var original=catalogue.get(i);int paid=com.snowyrails.economy.DublesEconomy.value(original.getBaseCostA());int received=com.snowyrails.economy.DublesEconomy.value(original.getResult());
            if(paid==0||received==0)continue;
            try(var f=new Fixture(h)){
                f.pay(i,1);f.take();check(com.snowyrails.economy.DublesEconomy.value(f.menu.getCarried())==paid&&f.menu.getSlot(0).getItem().isEmpty()&&f.trader.getOffers().get(i).getUses()==1,"real exchange changed nominal or exact cost");tested++;
            }
        }check(tested==6,"did not exercise every exchange direction");pass(h,"allSixMoneyExchangesUseRealClickAndConserveNominalValue");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void twoInputMerchantOfferRequiresBothCostsAndPreservesNamedResult(GameTestHelper h){
        try(var f=new Fixture(h)){
            var output=new ItemStack(Items.IRON_PICKAXE);output.setDamageValue(17);output.setHoverName(net.minecraft.network.chat.Component.literal("bartered tool"));
            var offers=new MerchantOffers();offers.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(),2),new ItemStack(Items.IRON_INGOT),output.copy(),2,0,0));f.trader.overrideOffers(offers);
            f.menu.getSlot(0).set(new ItemStack(ModItems.SCRAP_METAL.get(),2));check(f.menu.getSlot(2).getItem().isEmpty(),"missing secondary cost exposed result");var before=f.state();f.take();check(before.equals(f.state()),"missing-cost click changed transaction");
            f.menu.getSlot(1).set(new ItemStack(Items.IRON_INGOT));f.take();check(ItemStack.matches(f.menu.getCarried(),output)&&f.menu.getSlot(0).getItem().isEmpty()&&f.menu.getSlot(1).getItem().isEmpty()&&offers.get(0).getUses()==1,"two-cost trade lost properties or consumed wrong count");
        }pass(h,"twoInputMerchantOfferRequiresBothCostsAndPreservesNamedResult");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenTradeSelectionCannotMoveNotesBeforeMerchantAiTick(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.getInventory().setItem(9,new ItemStack(ModItems.DUBLES_500.get(),5));var before=f.state();
            f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            f.listener.handleSelectTrade(new net.minecraft.network.protocol.game.ServerboundSelectTradePacket(3));
            check(before.equals(f.state()),"frozen selection moved payment or changed stock before AI cleanup");
            f.player.removeEffect(com.snowyrails.registry.ModEffects.YETI_FREEZE.get());
            f.listener.handleSelectTrade(new net.minecraft.network.protocol.game.ServerboundSelectTradePacket(3));
            check(f.menu.getSlot(0).getItem().is(ModItems.DUBLES_500.get())&&f.menu.getSlot(2).getItem().is(ModItems.TRAIN_COAL.get()),"real valid selection did not prepare fuel offer");
            check(f.count(ModItems.DUBLES_500.get())+f.menu.getSlot(0).getItem().getCount()==5&&f.trader.getOffers().get(3).getUses()==0,"selection spent or duplicated notes before purchase");
        }pass(h,"frozenTradeSelectionCannotMoveNotesBeforeMerchantAiTick");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void exhaustedMerchantOfferCannotReplayAndKeepsUsesOnReload(GameTestHelper h){
        try(var f=new Fixture(h)){
            var offer=f.trader.getOffers().get(0);for(int n=0;n<offer.getMaxUses()-1;n++)offer.increaseUses();
            f.pay(0,2);f.take();check(offer.isOutOfStock()&&offer.getUses()==offer.getMaxUses()&&f.menu.getCarried().getCount()==3&&f.menu.getSlot(0).getItem().getCount()==1,"last available trade changed stock/cost/output");
            var exhausted=f.state();f.take();check(exhausted.equals(f.state()),"out-of-stock click replayed trade or spent remaining note");
            var saved=new CompoundTag();f.trader.addAdditionalSaveData(saved);var restored=ModEntities.SURVIVOR.get().create(f.level);check(restored!=null,"missing restored merchant");
            try{restored.readAdditionalSaveData(saved);check(restored.getOffers().get(0).isOutOfStock()&&f.trader.getOffers().createTag().equals(restored.getOffers().createTag()),"reload reset exhausted stock/prices");}
            finally{restored.discard();}
        }pass(h,"exhaustedMerchantOfferCannotReplayAndKeepsUsesOnReload");
    }

    private static void breadRoom(Fixture f,int room){
        for(int i=0;i<36;i++)f.player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        f.player.getInventory().setItem(8,new ItemStack(Items.BREAD,64-room));
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantShiftRejectsSpaceForOnlyPartOfResult(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,2);f.pay(0,1);var before=f.state();f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(before.equals(f.state()),"partial-capacity shift trade spent cost or delivered partial result");
        }pass(h,"merchantShiftRejectsSpaceForOnlyPartOfResult");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantShiftFitsExactWholeResultWithoutChangingPrice(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,3);f.pay(0,1);f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(f.count(Items.BREAD)==64&&f.menu.getSlot(0).getItem().isEmpty()&&f.trader.getOffers().get(0).getUses()==1,"exact-capacity shift trade lost output or changed cost");
        }pass(h,"merchantShiftFitsExactWholeResultWithoutChangingPrice");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantRepeatedShiftStopsBeforePartialNextResult(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,4);f.pay(0,2);f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(f.count(Items.BREAD)==63&&f.menu.getSlot(0).getItem().getCount()==1&&f.trader.getOffers().get(0).getUses()==1,"repeated shift consumed partial second trade");
        }pass(h,"merchantRepeatedShiftStopsBeforePartialNextResult");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantCursorRejectsPartialSpaceWithoutSpending(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.pay(0,1);f.menu.setCarried(new ItemStack(Items.BREAD,63));var before=f.state();f.take();
            check(before.equals(f.state()),"partial cursor space lost result or exceeded stack limit");
        }pass(h,"merchantCursorRejectsPartialSpaceWithoutSpending");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantShiftDoesNotMergeResultIntoDifferentNbt(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,4);f.player.getInventory().getItem(8).setHoverName(net.minecraft.network.chat.Component.literal("crew bread"));
            f.pay(0,1);var before=f.state();f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);check(before.equals(f.state()),"trade merged incompatible tagged output");
        }pass(h,"merchantShiftDoesNotMergeResultIntoDifferentNbt");
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantShiftCombinesRoomAcrossSeveralCompatibleStacks(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,2);f.player.getInventory().setItem(7,new ItemStack(Items.BREAD,63));f.pay(0,1);f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(f.count(Items.BREAD)==128&&f.menu.getSlot(0).getItem().isEmpty()&&f.trader.getOffers().get(0).getUses()==1,"whole output did not fit across compatible stacks");
        }pass(h,"merchantShiftCombinesRoomAcrossSeveralCompatibleStacks");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantShiftHonorsSmallItemStackLimitBeforeSpending(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,0);f.player.getInventory().setItem(8,new ItemStack(Items.ENDER_PEARL,15));
            var offers=new MerchantOffers();offers.add(new MerchantOffer(new ItemStack(ModItems.DUBLES_100.get()),new ItemStack(Items.ENDER_PEARL,2),64,0,0));f.trader.overrideOffers(offers);f.pay(0,1);
            var before=f.state();f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);check(before.equals(f.state()),"partial sixteen-stack result spent payment");
            f.player.getInventory().setItem(8,new ItemStack(Items.ENDER_PEARL,14));f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(f.count(Items.ENDER_PEARL)==16&&offers.get(0).getUses()==1&&f.menu.getSlot(0).getItem().isEmpty(),"exact sixteen-stack result failed/overflowed");
        }pass(h,"merchantShiftHonorsSmallItemStackLimitBeforeSpending");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantShiftWholeUnstackableResultPreservesDamageAndTags(GameTestHelper h){
        try(var f=new Fixture(h)){
            breadRoom(f,0);f.player.getInventory().setItem(8,ItemStack.EMPTY);
            var tool=new ItemStack(Items.IRON_PICKAXE);tool.setDamageValue(29);tool.setHoverName(net.minecraft.network.chat.Component.literal("shift tool"));tool.enchant(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY,1);
            var offers=new MerchantOffers();offers.add(new MerchantOffer(new ItemStack(ModItems.DUBLES_100.get()),tool.copy(),64,0,0));f.trader.overrideOffers(offers);f.pay(0,1);f.click(f.menu.containerId,2,ClickType.QUICK_MOVE);
            check(ItemStack.matches(f.player.getInventory().getItem(8),tool)&&offers.get(0).getUses()==1&&f.menu.getSlot(0).getItem().isEmpty(),"whole unstackable shift changed result properties/cost");
        }pass(h,"merchantShiftWholeUnstackableResultPreservesDamageAndTags");
    }

}
