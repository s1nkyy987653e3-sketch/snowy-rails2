package com.snowyrails.world.gen;

import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.menu.SurvivorMerchantMenu;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class MerchantSessionGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static class Buyer extends net.minecraftforge.common.util.FakePlayer {
        boolean refuse;
        Buyer(net.minecraft.server.level.ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_trade_handoff"));setGameMode(net.minecraft.world.level.GameType.SURVIVAL);}
        @Override public java.util.OptionalInt openMenu(MenuProvider provider){return refuse?java.util.OptionalInt.empty():super.openMenu(provider);}
    }
    private static final class Fixture implements AutoCloseable {
        final Buyer first,second;final SurvivorEntity a,b;
        final net.minecraft.server.level.ServerLevel level;final com.snowyrails.world.RouteSavedData oldRoute;
        Fixture(GameTestHelper h){
            level=h.getLevel();oldRoute=com.snowyrails.world.RouteSavedData.get(level);
            level.getDataStorage().set("snowyrails_route",new com.snowyrails.world.RouteSavedData());
            var pos=h.absolutePos(new BlockPos(1,3,1));
            first=new Buyer(level);second=new Buyer(level);first.setPos(pos.getX(),pos.getY(),pos.getZ());second.setPos(pos.getX()+1,pos.getY(),pos.getZ());
            a=ModEntities.SURVIVOR.get().create(level);b=ModEntities.SURVIVOR.get().create(level);check(a!=null&&b!=null,"fixture merchants missing");
            for(var trader:new SurvivorEntity[]{a,b}){trader.setRole(SurvivorEntity.ROLE_STATION_TRADER);trader.setNoAi(true);trader.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);}
        }
        SurvivorMerchantMenu open(SurvivorEntity trader,Buyer buyer){
            trader.interact(buyer,InteractionHand.MAIN_HAND);check(buyer.containerMenu instanceof SurvivorMerchantMenu,"production interaction did not create bound merchant menu");
            var menu=(SurvivorMerchantMenu)buyer.containerMenu;check(menu.belongsTo(trader,buyer)&&menu.stillValid(buyer),"production menu bound to wrong customer/merchant");return menu;
        }
        void pay(MerchantMenu menu,String name){var notes=new ItemStack(ModItems.DUBLES_100.get(),7);notes.setHoverName(net.minecraft.network.chat.Component.literal(name));menu.getSlot(0).set(notes);menu.getSlot(1).set(new ItemStack(Items.DIAMOND,2));}
        int count(Buyer buyer,net.minecraft.world.item.Item item){return buyer.getInventory().items.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
        CompoundTag state(Buyer buyer,MerchantMenu menu,SurvivorEntity trader){
            var tag=new CompoundTag();tag.put("Inventory",buyer.getInventory().save(new net.minecraft.nbt.ListTag()));tag.put("Offers",trader.getOffers().createTag());
            for(int i=0;i<3;i++)tag.put("Slot"+i,menu.getSlot(i).getItem().save(new CompoundTag()));return tag;
        }
        @Override public void close(){
            for(var buyer:new Buyer[]{first,second}){buyer.closeContainer();buyer.discard();}
            a.discard();b.discard();level.getDataStorage().set("snowyrails_route",oldRoute);
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void productionMerchantScreenKeepsVanillaTypeAndBindsExactOwner(GameTestHelper h){
        try(var f=new Fixture(h)){
            var menu=f.open(f.a,f.first);check(menu.getType()==net.minecraft.world.inventory.MenuType.MERCHANT,"bound menu changed client screen type");
            check(!menu.belongsTo(f.b,f.first)&&!menu.belongsTo(f.a,f.second)&&!menu.stillValid(f.second),"bound menu accepted another merchant/customer");
        }pass(h,"productionMerchantScreenKeepsVanillaTypeAndBindsExactOwner");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void validMerchantCustomerCannotBeStolenBySecondBuyer(GameTestHelper h){
        try(var f=new Fixture(h)){
            var menu=f.open(f.a,f.first);f.pay(menu,"first buyer");var before=f.state(f.first,menu,f.a);f.a.interact(f.second,InteractionHand.MAIN_HAND);
            check(f.a.getTradingPlayer()==f.first&&f.first.containerMenu==menu&&f.second.containerMenu==f.second.inventoryMenu,"busy interaction stole/closed active trade");
            check(before.equals(f.state(f.first,menu,f.a)),"busy interaction changed payment/stock");
        }pass(h,"validMerchantCustomerCannotBeStolenBySecondBuyer");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void frozenCustomerHandoffRefundsOldMenuBeforeOpeningSuccessor(GameTestHelper h){
        try(var f=new Fixture(h)){
            var old=f.open(f.a,f.first);f.pay(old,"first buyer");f.first.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            var next=f.open(f.a,f.second);
            check(f.first.containerMenu==f.first.inventoryMenu&&f.count(f.first,ModItems.DUBLES_100.get())==7&&f.count(f.first,Items.DIAMOND)==2,"handoff failed to close/refund first buyer");
            check(f.a.getTradingPlayer()==f.second&&f.second.containerMenu==next,"handoff cleared successor owner");
            var before=f.state(f.second,next,f.a);old.removed(f.first);f.a.aiStep();
            check(f.a.getTradingPlayer()==f.second&&f.second.containerMenu==next&&before.equals(f.state(f.second,next,f.a)),"old cleanup disrupted successor trade");
        }pass(h,"frozenCustomerHandoffRefundsOldMenuBeforeOpeningSuccessor");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void retiredMerchantAiCannotCloseAnotherMerchantsCurrentMenu(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.open(f.a,f.first);var current=f.open(f.b,f.first);f.pay(current,"second merchant");var before=f.state(f.first,current,f.b);
            f.a.setTradingPlayer(f.first); // Deliberate stale old-merchant reference after the real screen switch.
            f.a.setPos(f.first.getX()+100,f.first.getY(),f.first.getZ());f.a.aiStep();
            check(f.first.containerMenu==current&&f.b.getTradingPlayer()==f.first&&current.stillValid(f.first),"old merchant AI closed unrelated active menu");
            check(before.equals(f.state(f.first,current,f.b)),"old merchant AI changed unrelated payment/stock");
        }pass(h,"retiredMerchantAiCannotCloseAnotherMerchantsCurrentMenu");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantRoleChangeCannotCloseAnotherMerchantsCurrentMenu(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.open(f.a,f.first);var current=f.open(f.b,f.first);f.pay(current,"second merchant");var before=f.state(f.first,current,f.b);
            f.a.setTradingPlayer(f.first);f.a.setRole(SurvivorEntity.ROLE_HOUSE_RESIDENT);
            check(f.first.containerMenu==current&&f.b.getTradingPlayer()==f.first&&before.equals(f.state(f.first,current,f.b)),"retired merchant role closed/changed unrelated trade");
        }pass(h,"merchantRoleChangeCannotCloseAnotherMerchantsCurrentMenu");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void lateOldMenuRemovalReturnsOwnPaymentWithoutClearingNewBuyer(GameTestHelper h){
        try(var f=new Fixture(h)){
            var old=f.open(f.a,f.first);f.pay(old,"old buyer");
            // Retain old menu deliberately while a successor owner already exists.
            f.a.setTradingPlayer(f.second);f.a.openTradingScreen(f.second,f.a.getDisplayName(),1);
            check(f.second.containerMenu instanceof SurvivorMerchantMenu,"successor menu missing");var next=(SurvivorMerchantMenu)f.second.containerMenu;f.pay(next,"new buyer");var before=f.state(f.second,next,f.a);
            f.first.closeContainer();
            check(f.a.getTradingPlayer()==f.second&&next.stillValid(f.second)&&before.equals(f.state(f.second,next,f.a)),"late old removal cleared successor or touched its payment");
            check(f.count(f.first,ModItems.DUBLES_100.get())==7&&f.count(f.first,Items.DIAMOND)==2,"late removal lost old payments");
            var inventory=f.first.getInventory().save(new net.minecraft.nbt.ListTag());old.removed(f.first);
            check(inventory.equals(f.first.getInventory().save(new net.minecraft.nbt.ListTag()))&&f.a.getTradingPlayer()==f.second,"repeat old removal duplicated payment or cleared successor");
        }pass(h,"lateOldMenuRemovalReturnsOwnPaymentWithoutClearingNewBuyer");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void refusedMerchantScreenDoesNotLeaveInvisibleBusyOwner(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.a.openTradingScreen(null,f.a.getDisplayName(),1);
            f.first.refuse=true;f.a.interact(f.first,InteractionHand.MAIN_HAND);
            check(f.first.containerMenu==f.first.inventoryMenu&&f.a.getTradingPlayer()==null,"refused open retained busy customer");
            check(f.open(f.a,f.second).stillValid(f.second),"second customer blocked after refused open");
        }pass(h,"refusedMerchantScreenDoesNotLeaveInvisibleBusyOwner");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void removedMerchantMenuCannotReviveOrRefundWrongCustomer(GameTestHelper h){
        try(var f=new Fixture(h)){
            var old=f.open(f.a,f.first);f.pay(old,"owned payment");var before=f.state(f.first,old,f.a);old.removed(f.second);
            check(old.stillValid(f.first)&&before.equals(f.state(f.first,old,f.a))&&f.second.getInventory().isEmpty(),"wrong customer removed/refunded owned menu");
            f.first.closeContainer();f.a.setTradingPlayer(f.first);
            check(!old.stillValid(f.first),"removed menu revived when owner matched again");
            f.a.setTradingPlayer(null);
        }pass(h,"removedMerchantMenuCannotReviveOrRefundWrongCustomer");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void merchantRoleChangeRefundsOnlyItsBoundCurrentCustomer(GameTestHelper h){
        try(var f=new Fixture(h)){
            var menu=f.open(f.a,f.first);f.pay(menu,"role change");f.a.setRole(SurvivorEntity.ROLE_DEPOT_RESIDENT);
            check(f.first.containerMenu==f.first.inventoryMenu&&f.a.getTradingPlayer()==null&&!menu.stillValid(f.first),"role change retained active trade");
            check(f.count(f.first,ModItems.DUBLES_100.get())==7&&f.count(f.first,Items.DIAMOND)==2,"role change lost payment");
        }pass(h,"merchantRoleChangeRefundsOnlyItsBoundCurrentCustomer");
    }
}
