package com.snowyrails.world.gen;

import com.snowyrails.cold.PlayerColdData;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Advances the real protected item-use countdown, NOT FakePlayer.tick (which is a no-op). */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class ConsumableLifecycleGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class User extends net.minecraftforge.common.util.FakePlayer {
        User(net.minecraft.server.level.ServerLevel level){super(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_use_countdown"));}
        void tickUse(){if(isUsingItem())updateUsingItem(getUseItem());}
    }
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final User player;final PlayerColdData cold;
        Fixture(GameTestHelper h){
            level=h.getLevel();var pos=h.absolutePos(new BlockPos(1,3,1));player=new User(level);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);player.setHealth(5);
            cold=player.getCapability(PlayerColdProvider.PLAYER_COLD).orElseThrow(()->new IllegalStateException("missing cold data"));cold.setMaxColdTicks(10000);cold.setColdTimerTicks(100);cold.clearWarmthSource();
        }
        ItemStack start(Item item,InteractionHand hand,int count){
            var stack=new ItemStack(item,count);player.setItemInHand(hand,stack);item.use(level,player,hand);
            check(player.isUsingItem()&&player.getUseItem()==stack,"real item.use did not start expected held stack");return stack;
        }
        void almostFinish(ItemStack stack){
            int duration=stack.getUseDuration();for(int i=0;i<duration-1;i++)player.tickUse();
            check(player.isUsingItem()&&player.getUseItemRemainingTicks()==1,"use completed before final countdown tick");
        }
        void finish(ItemStack stack){almostFinish(stack);player.tickUse();check(!player.isUsingItem(),"real countdown completion failed to stop use");}
        CompoundTag snapshot(){
            var tag=new CompoundTag();tag.put("Items",player.getInventory().save(new net.minecraft.nbt.ListTag()));tag.putFloat("Health",player.getHealth());
            tag.putInt("Cold",cold.getColdTimerTicks());tag.putInt("WarmTicks",cold.getWarmthSourceTicks());tag.putInt("WarmRate",cold.getWarmthSourceRate());
            var effects=new net.minecraft.nbt.ListTag();for(var e:player.getActiveEffects())effects.add(e.save(new CompoundTag()));tag.put("Effects",effects);return tag;
        }
        @Override public void close(){player.stopUsingItem();player.discard();}
    }
    private static Item[] medicines(){return new Item[]{ModItems.BANDAGE.get(),ModItems.MEDKIT.get(),ModItems.ARMY_MEDKIT.get()};}
    @GameTest(template="empty",timeoutTicks=100)
    public static void timedMedicineCompletesOnceWithExactSurvivalCostAndEffects(GameTestHelper h){
        float[] health={9,15,20};int[] warmth={100,400,1000};int[] regeneration={0,80,100};
        for(int n=0;n<3;n++)for(var hand:InteractionHand.values())try(var f=new Fixture(h)){
            var item=medicines()[n];var stack=f.start(item,hand,3);var before=f.snapshot();f.almostFinish(stack);
            check(before.equals(f.snapshot())&&!f.player.getCooldowns().isOnCooldown(item),"medicine cost/effect occurred before final use tick");
            f.player.tickUse();check(!f.player.isUsingItem()&&stack.getCount()==2&&f.player.getHealth()==health[n]&&f.cold.getColdTimerTicks()==warmth[n],"medicine final tick changed heal/warmth/cost policy");
            var regen=f.player.getEffect(MobEffects.REGENERATION);check(n==0?regen==null:regen!=null&&regen.getDuration()==regeneration[n]&&regen.getAmplifier()==n-1,"medicine regeneration policy changed");
            var absorption=f.player.getEffect(MobEffects.ABSORPTION);check(n<2?absorption==null:absorption!=null&&absorption.getDuration()==300,"army medicine absorption policy changed");
            var after=f.snapshot();item.finishUsingItem(stack,f.level,f.player);check(after.equals(f.snapshot())&&f.player.getCooldowns().isOnCooldown(item),"completed medicine callback replay granted benefit/cost");
        }pass(h,"timedMedicineCompletesOnceWithExactSurvivalCostAndEffects");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void medicineCooldownExpiresAtExistingExactBoundary(GameTestHelper h){
        int[] durations={40,100,160};
        for(int n=0;n<3;n++)try(var f=new Fixture(h)){
            var item=medicines()[n];var stack=f.start(item,InteractionHand.MAIN_HAND,3);f.finish(stack);f.player.setHealth(5);
            item.use(f.level,f.player,InteractionHand.MAIN_HAND);check(!f.player.isUsingItem()&&stack.getCount()==2,"cooldown permitted early medicine use");
            for(int i=0;i<durations[n]-1;i++)f.player.getCooldowns().tick();check(f.player.getCooldowns().isOnCooldown(item),"medicine cooldown expired one tick early");
            f.player.getCooldowns().tick();check(!f.player.getCooldowns().isOnCooldown(item),"medicine cooldown did not expire at boundary");
            item.use(f.level,f.player,InteractionHand.MAIN_HAND);check(f.player.isUsingItem()&&stack.getCount()==2,"medicine could not restart after cooldown");
        }pass(h,"medicineCooldownExpiresAtExistingExactBoundary");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void creativeMedicinePreservesStackButStillAppliesCooldown(GameTestHelper h){
        for(var item:medicines())for(var hand:InteractionHand.values())try(var f=new Fixture(h)){
            f.player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);var stack=f.start(item,hand,3);f.finish(stack);
            check(stack.getCount()==3&&f.player.getHealth()>5&&f.player.getCooldowns().isOnCooldown(item),"creative medicine cost/effect/cooldown policy changed");
        }pass(h,"creativeMedicinePreservesStackButStillAppliesCooldown");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void timedEnergyDrinkKeepsExactBuffWarmthAndSingleCost(GameTestHelper h){
        for(var hand:InteractionHand.values())try(var f=new Fixture(h)){
            var item=ModItems.ENERGY_DRINK.get();var stack=f.start(item,hand,2);var before=f.snapshot();f.almostFinish(stack);check(before.equals(f.snapshot()),"drink warmed or spent item before completion");
            f.player.tickUse();check(!f.player.isUsingItem()&&stack.getCount()==1&&f.cold.getColdTimerTicks()==600&&f.cold.getWarmthSourceTicks()==200&&f.cold.getWarmthSourceRate()==120,"energy drink warmth/cost policy changed");
            var speed=f.player.getEffect(MobEffects.MOVEMENT_SPEED);var haste=f.player.getEffect(MobEffects.DIG_SPEED);
            check(speed!=null&&speed.getAmplifier()==1&&speed.getDuration()==160&&haste!=null&&haste.getAmplifier()==0&&haste.getDuration()==120,"drink buffs changed");
            var after=f.snapshot();item.finishUsingItem(stack,f.level,f.player);check(after.equals(f.snapshot()),"completed drink replay granted extra effects/cost");
            for(int i=0;i<199;i++)f.player.getCooldowns().tick();check(f.player.getCooldowns().isOnCooldown(item),"energy cooldown expired early");f.player.getCooldowns().tick();check(!f.player.getCooldowns().isOnCooldown(item),"energy cooldown boundary changed");
        }pass(h,"timedEnergyDrinkKeepsExactBuffWarmthAndSingleCost");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void interruptedMedicineAndDrinkNeverSpendOrApplyBenefit(GameTestHelper h){
        for(var item:new Item[]{ModItems.BANDAGE.get(),ModItems.MEDKIT.get(),ModItems.ARMY_MEDKIT.get(),ModItems.ENERGY_DRINK.get()})for(var hand:InteractionHand.values())try(var f=new Fixture(h)){
            var stack=f.start(item,hand,3);var before=f.snapshot();f.almostFinish(stack);f.player.releaseUsingItem();
            check(!f.player.isUsingItem()&&before.equals(f.snapshot())&&!f.player.getCooldowns().isOnCooldown(item),"release before completion changed inventory/benefits");
            item.finishUsingItem(stack,f.level,f.player);check(before.equals(f.snapshot()),"interrupted completion callback granted benefit");
        }pass(h,"interruptedMedicineAndDrinkNeverSpendOrApplyBenefit");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void incapacitatedAtFinalUseTickCannotConsumeMedicineOrDrink(GameTestHelper h){
        for(var item:new Item[]{ModItems.MEDKIT.get(),ModItems.ENERGY_DRINK.get()})for(boolean downed:new boolean[]{false,true})try(var f=new Fixture(h)){
            var stack=f.start(item,InteractionHand.OFF_HAND,3);f.almostFinish(stack);
            if(downed)f.cold.setKnockedDown(true);else f.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.snowyrails.registry.ModEffects.YETI_FREEZE.get(),100));
            var before=f.snapshot();f.player.tickUse();check(before.equals(f.snapshot())&&!f.player.getCooldowns().isOnCooldown(item)&&stack.getCount()==3,"incapacitated final tick consumed/applied benefit");
        }pass(h,"incapacitatedAtFinalUseTickCannotConsumeMedicineOrDrink");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fullInventoryOffhandDrinkUsesOnlyItsOwnStack(GameTestHelper h){
        try(var f=new Fixture(h)){
            for(int i=0;i<36;i++)f.player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
            var before=new java.util.ArrayList<ItemStack>();for(var s:f.player.getInventory().items)before.add(s.copy());
            var stack=f.start(ModItems.ENERGY_DRINK.get(),InteractionHand.OFF_HAND,1);f.finish(stack);
            check(f.player.getOffhandItem().isEmpty()&&f.cold.hasWarmthSource(),"last offhand drink failed to consume/apply warmth");
            for(int i=0;i<36;i++)check(ItemStack.matches(before.get(i),f.player.getInventory().getItem(i)),"offhand drink changed unrelated full inventory");
        }pass(h,"fullInventoryOffhandDrinkUsesOnlyItsOwnStack");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void creativeEnergyDrinkKeepsCountAndExistingBenefits(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);var stack=f.start(ModItems.ENERGY_DRINK.get(),InteractionHand.OFF_HAND,3);f.finish(stack);
            check(stack.getCount()==3&&f.cold.getColdTimerTicks()==600&&f.cold.hasWarmthSource()&&f.player.getCooldowns().isOnCooldown(ModItems.ENERGY_DRINK.get()),"creative energy drink cost/benefit/cooldown policy changed");
        }pass(h,"creativeEnergyDrinkKeepsCountAndExistingBenefits");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void healthyFullWarmMedicineStartPreservesExistingPolicy(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.player.setHealth(f.player.getMaxHealth());f.cold.setColdTimerTicks(f.cold.getMaxColdTicks());
            for(var item:new Item[]{ModItems.BANDAGE.get(),ModItems.MEDKIT.get()}){
                var stack=new ItemStack(item,2);f.player.setItemInHand(InteractionHand.MAIN_HAND,stack);item.use(f.level,f.player,InteractionHand.MAIN_HAND);
                check(!f.player.isUsingItem()&&stack.getCount()==2&&!f.player.getCooldowns().isOnCooldown(item),"unneeded ordinary medicine started/spent");
            }
            var army=f.start(ModItems.ARMY_MEDKIT.get(),InteractionHand.MAIN_HAND,2);f.finish(army);check(army.getCount()==1&&f.player.hasEffect(MobEffects.ABSORPTION),"army absorption at full health was removed");
        }pass(h,"healthyFullWarmMedicineStartPreservesExistingPolicy");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void villageDrinksUseFoodCountdownWithoutEnergyEffectsOrNewContainers(GameTestHelper h){
        for(var entry:ModItems.VILLAGE_DRINKS.values())for(var hand:InteractionHand.values())try(var f=new Fixture(h)){
            var item=entry.get();f.player.getFoodData().setFoodLevel(10);f.player.getFoodData().setSaturation(0);
            var stack=f.start(item,hand,2);f.finish(stack);
            check(stack.getCount()==1&&f.player.getFoodData().getFoodLevel()==12&&Math.abs(f.player.getFoodData().getSaturationLevel()-1.2F)<.001,"ordinary village beverage nutrition/cost changed");
            check(f.player.getActiveEffects().isEmpty()&&!f.cold.hasWarmthSource()&&f.cold.getColdTimerTicks()==100&&!f.player.getCooldowns().isOnCooldown(item),"village beverage gained energy/medical benefits");
            for(var s:f.player.getInventory().items)check(!s.is(Items.GLASS_BOTTLE)&&!s.is(Items.BUCKET),"ordinary beverage unexpectedly created a return container");
        }pass(h,"villageDrinksUseFoodCountdownWithoutEnergyEffectsOrNewContainers");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void canceledForgeUseStartCannotApplyDelayedConsumableBenefits(GameTestHelper h){
        try(var f=new Fixture(h)){
            java.util.function.Consumer<net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Start> cancel=e->{if(e.getEntity()==f.player)e.setCanceled(true);};
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST,false,net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Start.class,cancel);
            try{
                for(var item:new Item[]{ModItems.MEDKIT.get(),ModItems.ENERGY_DRINK.get()}){
                    var stack=new ItemStack(item,2);f.player.setItemInHand(InteractionHand.MAIN_HAND,stack);var before=f.snapshot();item.use(f.level,f.player,InteractionHand.MAIN_HAND);
                    check(!f.player.isUsingItem(),"canceled Forge start activated item use");item.finishUsingItem(stack,f.level,f.player);check(before.equals(f.snapshot())&&!f.player.getCooldowns().isOnCooldown(item),"canceled start granted delayed benefit/cost");
                }
            }finally{net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(cancel);}
        }pass(h,"canceledForgeUseStartCannotApplyDelayedConsumableBenefits");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void fullInventoryLastMedicineChangesOnlyUsedHand(GameTestHelper h){
        for(var item:medicines())for(var hand:InteractionHand.values())try(var f=new Fixture(h)){
            for(int n=0;n<36;n++)f.player.getInventory().setItem(n,new ItemStack(Items.COBBLESTONE,64));
            var stack=f.start(item,hand,1);var before=new java.util.ArrayList<ItemStack>();for(var entry:f.player.getInventory().items)before.add(entry.copy());f.finish(stack);
            check(f.player.getItemInHand(hand).isEmpty()&&f.player.getHealth()>5,"last medicine failed at full inventory");
            for(int n=0;n<36;n++)if(hand!=InteractionHand.MAIN_HAND||n!=f.player.getInventory().selected)
                check(ItemStack.matches(before.get(n),f.player.getInventory().getItem(n)),"last medicine overwrote unrelated inventory slot");
        }pass(h,"fullInventoryLastMedicineChangesOnlyUsedHand");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void secondHandCannotCompleteOrReplaceActiveConsumable(GameTestHelper h){
        try(var f=new Fixture(h)){
            var medicine=ModItems.MEDKIT.get();var drink=ModItems.ENERGY_DRINK.get();var active=f.start(medicine,InteractionHand.MAIN_HAND,3);var other=new ItemStack(drink,3);f.player.setItemInHand(InteractionHand.OFF_HAND,other);
            var before=f.snapshot();drink.use(f.level,f.player,InteractionHand.OFF_HAND);drink.finishUsingItem(other,f.level,f.player);
            check(before.equals(f.snapshot())&&f.player.getUseItem()==active&&f.player.getUsedItemHand()==InteractionHand.MAIN_HAND,"second hand replaced/completed active consumable");
            f.finish(active);check(active.getCount()==2&&other.getCount()==3&&f.player.getHealth()==15&&f.cold.getColdTimerTicks()==400&&!f.cold.hasWarmthSource()&&!f.player.hasEffect(MobEffects.MOVEMENT_SPEED),"first completion spent second hand or mixed benefits");
            drink.use(f.level,f.player,InteractionHand.OFF_HAND);check(f.player.getUseItem()==other,"distinct drink blocked by medicine cooldown");f.finish(other);
            check(other.getCount()==2&&active.getCount()==2&&f.cold.getColdTimerTicks()==900&&f.cold.hasWarmthSource(),"later legitimate offhand drink changed costs or warmth");
        }pass(h,"secondHandCannotCompleteOrReplaceActiveConsumable");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void timedWarmConsumablesSaturateWithoutChangingHealthOnlyStartPolicy(GameTestHelper h){
        for(var item:new Item[]{ModItems.MEDKIT.get(),ModItems.ARMY_MEDKIT.get(),ModItems.ENERGY_DRINK.get()})try(var f=new Fixture(h)){
            f.player.setHealth(f.player.getMaxHealth());f.cold.setMaxColdTicks(200);f.cold.setColdTimerTicks(199);
            var stack=f.start(item,InteractionHand.OFF_HAND,2);f.finish(stack);
            check(stack.getCount()==1&&f.player.getHealth()==f.player.getMaxHealth()&&f.cold.getColdTimerTicks()==200,"warmth-only completion wrapped/overfilled gauge or changed item cost");
        }pass(h,"timedWarmConsumablesSaturateWithoutChangingHealthOnlyStartPolicy");
    }

}
