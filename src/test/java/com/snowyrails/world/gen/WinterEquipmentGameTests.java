package com.snowyrails.world.gen;

import com.snowyrails.cold.ColdEventHandler;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.item.WinterArmorItem;
import com.snowyrails.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class WinterEquipmentGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static java.util.List<WinterArmorItem> armor(){
        return ModItems.ITEMS.getEntries().stream().map(e->e.get()).filter(i->i instanceof WinterArmorItem).map(i->(WinterArmorItem)i).toList();
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraftforge.common.util.FakePlayer player;
        final net.minecraft.world.entity.monster.Zombie target;
        Fixture(GameTestHelper h){
            player=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_equipment"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var pos=h.absolutePos(new net.minecraft.core.BlockPos(1,4,1));player.setPos(pos.getX(),pos.getY(),pos.getZ());
            target=new net.minecraft.world.entity.monster.Zombie(net.minecraft.world.entity.EntityType.ZOMBIE,h.getLevel());
            target.setPos(player.getX()+1,player.getY(),player.getZ());target.setNoAi(true);
        }
        void equip(Item item){player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));}
        @Override public void close(){target.discard();player.discard();}
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void everyWinterArmorPieceContributesOnlyWhenEquipped(GameTestHelper h){
        check(armor().size()==16,"winter armor registry no longer contains four four-piece tiers");
        try(var f=new Fixture(h)){
            for(var item:armor()){
                var stack=new ItemStack(item);f.player.setItemInHand(InteractionHand.MAIN_HAND,stack);f.player.getInventory().setItem(10,stack.copy());
                check(ColdEventHandler.calculateMaxColdTicks(f.player)==200,"held/carried armor increased warmth capacity");
                f.player.setItemSlot(item.getEquipmentSlot(),stack);
                check(ColdEventHandler.calculateMaxColdTicks(f.player)==200+20*item.getColdBonusSeconds(),"equipped armor contribution differs from tooltip");
                f.player.setItemSlot(item.getEquipmentSlot(),ItemStack.EMPTY);
            }
        }pass(h,"everyWinterArmorPieceContributesOnlyWhenEquipped");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fullWinterSetsAndMixedSlotsMatchDeclaredWarmth(GameTestHelper h){
        int[] seconds={30,60,150,300};
        try(var f=new Fixture(h)){
            for(int tier=1;tier<=4;tier++){
                for(var item:armor())if(item.getTier()==tier){f.player.setItemSlot(item.getEquipmentSlot(),new ItemStack(item));check(item.getFullSetColdSeconds()==seconds[tier-1],"full-set tooltip differs from existing balance");}
                check(ColdEventHandler.calculateMaxColdTicks(f.player)==seconds[tier-1]*20,"equipped full-set warmth changed");
            }
            int expected=200;int tier=1;
            for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
                for(var item:armor())if(item.getTier()==tier&&item.getEquipmentSlot()==slot){f.player.setItemSlot(slot,new ItemStack(item));expected+=20*item.getColdBonusSeconds();}tier++;
            }
            check(ColdEventHandler.calculateMaxColdTicks(f.player)==expected,"mixed tiers gained full-set-only bonus or lost slot warmth");
        }pass(h,"fullWinterSetsAndMixedSlotsMatchDeclaredWarmth");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void damagedAndReloadedWinterArmorKeepsWarmthUntilBreak(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(var item:armor()){
                var stack=new ItemStack(item);stack.setDamageValue(stack.getMaxDamage()-1);var loaded=ItemStack.of(stack.save(new net.minecraft.nbt.CompoundTag()));
                check(loaded.getDamageValue()==stack.getDamageValue(),"armor damage did not persist");f.player.setItemSlot(item.getEquipmentSlot(),loaded);
                check(ColdEventHandler.calculateMaxColdTicks(f.player)==200+20*item.getColdBonusSeconds(),"low durability silently reduced warmth");
                loaded.hurtAndBreak(1,f.player,p->p.broadcastBreakEvent(item.getEquipmentSlot()));
                check(loaded.isEmpty()&&ColdEventHandler.calculateMaxColdTicks(f.player)==200,"broken armor retained warmth or did not break");
                f.player.setItemSlot(item.getEquipmentSlot(),ItemStack.EMPTY);
            }
        }pass(h,"damagedAndReloadedWinterArmorKeepsWarmthUntilBreak");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void winterArmorRepairIngredientsAndPowderSnowRemainTierSpecific(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(var item:armor()){
                var stack=new ItemStack(item);Item repair=switch(item.getTier()){case 1,2->Items.LEATHER;case 3->Items.IRON_INGOT;default->Items.DIAMOND;};
                check(item.isValidRepairItem(stack,new ItemStack(repair))&&!item.isValidRepairItem(stack,new ItemStack(Items.DIRT)),"winter repair ingredient policy changed");
                check(item.canWalkOnPowderedSnow(stack,f.player)==(item.getEquipmentSlot()==EquipmentSlot.FEET),"non-boots gained powder-snow support or boots lost it");
            }
        }pass(h,"winterArmorRepairIngredientsAndPowderSnowRemainTierSpecific");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void incapacitatedRealMeleeAttackCannotDamageSpendOrFreeze(GameTestHelper h){
        for(var item:new Item[]{ModItems.CROWBAR.get(),ModItems.FIRE_AXE.get(),ModItems.ICE_PICK.get()})for(boolean downed:new boolean[]{false,true})try(var f=new Fixture(h)){
            f.equip(item);var cold=f.player.getCapability(PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold data"));
            if(downed)cold.setKnockedDown(true);else f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            float hp=f.target.getHealth();f.player.attack(f.target);
            check(f.target.getHealth()==hp&&f.player.getMainHandItem().getDamageValue()==0&&f.target.getActiveEffects().isEmpty()&&f.target.getTicksFrozen()==0,"incapacitated real melee attack had side effects");
        }pass(h,"incapacitatedRealMeleeAttackCannotDamageSpendOrFreeze");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void realMeleeAttackHasSingleWearAndOnlyIcePickChills(GameTestHelper h){
        for(var item:new Item[]{ModItems.CROWBAR.get(),ModItems.FIRE_AXE.get(),ModItems.ICE_PICK.get()})try(var f=new Fixture(h)){
            f.equip(item);float hp=f.target.getHealth();f.player.attack(f.target);
            check(f.target.getHealth()<hp&&f.player.getMainHandItem().getDamageValue()==1,"accepted melee did not damage target or spend exactly one durability");
            var slow=f.target.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
            if(item==ModItems.ICE_PICK.get())check(slow!=null&&slow.getDuration()==55&&slow.getAmplifier()==1&&f.target.getTicksFrozen()==70,"ice pick chill policy changed");
            else check(slow==null&&f.target.getTicksFrozen()==0,"ordinary melee gained frost effect");
        }pass(h,"realMeleeAttackHasSingleWearAndOnlyIcePickChills");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void rejectedMeleeHitCannotSpendDurabilityOrApplyIcePickChill(GameTestHelper h){
        for(var item:new Item[]{ModItems.CROWBAR.get(),ModItems.FIRE_AXE.get(),ModItems.ICE_PICK.get()})try(var f=new Fixture(h)){
            f.equip(item);f.target.setInvulnerable(true);float hp=f.target.getHealth();f.player.attack(f.target);
            check(f.target.getHealth()==hp&&f.player.getMainHandItem().getDamageValue()==0&&f.target.getActiveEffects().isEmpty()&&f.target.getTicksFrozen()==0,"rejected hurt still spent durability or applied frost");
        }pass(h,"rejectedMeleeHitCannotSpendDurabilityOrApplyIcePickChill");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void creativeRealMeleeRetainsDurabilityWithoutLosingIceEffect(GameTestHelper h){
        for(var item:new Item[]{ModItems.CROWBAR.get(),ModItems.FIRE_AXE.get(),ModItems.ICE_PICK.get()})try(var f=new Fixture(h)){
            f.player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);f.equip(item);float hp=f.target.getHealth();f.player.attack(f.target);
            check(f.target.getHealth()<hp&&f.player.getMainHandItem().getDamageValue()==0,"creative melee lost damage or spent durability");
            check((f.target.getTicksFrozen()==70)==(item==ModItems.ICE_PICK.get()),"creative ice pick effect differs from survival policy");
        }pass(h,"creativeRealMeleeRetainsDurabilityWithoutLosingIceEffect");
    }

}
