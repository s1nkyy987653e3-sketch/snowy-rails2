package com.snowyrails.world.gen;

import com.snowyrails.progression.*;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Read-only shopping-list contracts, not screen rendering or campaign completion. */
@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class CampaignPreparationGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static net.minecraft.world.entity.player.Inventory inventory(GameTestHelper h){return h.makeMockPlayer().getInventory();}
    private static java.util.List<TrainRecipeRegistry.TrainRecipe> recipes(int stage){return TrainRecipeRegistry.all().stream().filter(r->r.armorTier()==stage+2).toList();}
    private static java.util.Map<Item,Integer> costs(int stage,int excluded){
        var result=new java.util.LinkedHashMap<Item,Integer>();
        for(var r:recipes(stage))if((excluded&(1<<r.armorSlotBit()))==0)for(var c:r.costs())result.merge(c.item().get(),c.count(),Integer::sum);
        return result;
    }
    private static java.util.Map<Item,Integer> required(CampaignPreparation.Plan plan){
        var result=new java.util.LinkedHashMap<Item,Integer>();for(var m:plan.materials()){check(result.put(m.item(),m.required())==null,"shopping list repeated a material");check(m.required()>0&&m.held()>=0&&m.missing()==Math.max(0,m.required()-m.held()),"invalid material arithmetic");}return result;
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationExhaustsEverySharedAndCarriedSlotCombination(GameTestHelper h){
        var inv=inventory(h);
        for(int stage=0;stage<3;stage++)for(int credit=0;credit<16;credit++)for(int carried=0;carried<16;carried++){
            inv.clearContent();for(var r:recipes(stage))if((carried&(1<<r.armorSlotBit()))!=0)inv.add(r.createResult());
            var before=inv.save(new net.minecraft.nbt.ListTag());var p=CampaignPreparation.plan(stage,credit,inv);
            check(p.tier()==stage+2&&p.creditedMask()==credit&&p.carriedMask()==(carried&~credit),"shared/carried slot masks overlap or omit uncredited piece");
            check(required(p).equals(costs(stage,credit|carried)),"remaining costs differ from uncredited/unheld recipe slots");
            String action=credit==15?"sync":(credit|carried)==15?"equip_only":"gather";
            check(p.actionKey().endsWith("."+action),"next action conflicts with actual shared/carried masks");
            check(before.equals(inv.save(new net.minecraft.nbt.ListTag())),"shopping plan mutated carried armor");
        }pass(h,"preparationExhaustsEverySharedAndCarriedSlotCombination");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationMaterialCountsTrackOffhandAndRemovalWithoutBankingSnapshot(GameTestHelper h){
        var inv=inventory(h);var item=costs(0,0).keySet().iterator().next();inv.setItem(8,new ItemStack(item,3));inv.setItem(40,new ItemStack(item,2));
        var old=CampaignPreparation.plan(0,0,inv);check(old.materials().stream().filter(m->m.item()==item).findFirst().orElseThrow().held()==5,"planner ignored split main/offhand materials");
        inv.removeItem(40,2);var next=CampaignPreparation.plan(0,0,inv);
        check(next.materials().stream().filter(m->m.item()==item).findFirst().orElseThrow().held()==3,"planner banked removed materials");
        check(old.materials().stream().filter(m->m.item()==item).findFirst().orElseThrow().held()==5,"previous plan changed retroactively");
        pass(h,"preparationMaterialCountsTrackOffhandAndRemovalWithoutBankingSnapshot");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationDamagedNamedFoundArmorSkipsOnlyItsRecipe(GameTestHelper h){
        var inv=inventory(h);
        for(int stage=0;stage<3;stage++)for(var r:recipes(stage)){
            inv.clearContent();var stack=r.createResult();stack.setDamageValue(stack.getMaxDamage()-1);stack.setHoverName(net.minecraft.network.chat.Component.literal("shared found suit"));
            inv.setItem(40,ItemStack.of(stack.save(new net.minecraft.nbt.CompoundTag())));var before=inv.save(new net.minecraft.nbt.ListTag());var p=CampaignPreparation.plan(stage,0,inv);
            check(p.carriedMask()==(1<<r.armorSlotBit())&&required(p).equals(costs(stage,1<<r.armorSlotBit())),"damaged named armor did not replace exactly its own recipe");
            check(before.equals(inv.save(new net.minecraft.nbt.ListTag())),"planning repaired, renamed or consumed found armor");
        }pass(h,"preparationDamagedNamedFoundArmorSkipsOnlyItsRecipe");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationWrongTierAndDuplicatePiecesCannotCoverOtherSlots(GameTestHelper h){
        var inv=inventory(h);
        for(int stage=0;stage<3;stage++){
            inv.clearContent();var wanted=recipes(stage).get(0);inv.setItem(0,wanted.createResult());inv.setItem(1,wanted.createResult());
            for(var other:recipes((stage+1)%3))inv.add(other.createResult());inv.setItem(20,new ItemStack(Items.DIRT,64));
            var p=CampaignPreparation.plan(stage,0,inv);int bit=1<<wanted.armorSlotBit();
            check(p.carriedMask()==bit&&required(p).equals(costs(stage,bit)),"duplicate/wrong-tier armor substituted another target slot");
        }pass(h,"preparationWrongTierAndDuplicatePiecesCannotCoverOtherSlots");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationAffordableBoundaryRequiresEveryRemainingMaterial(GameTestHelper h){
        var inv=inventory(h);
        for(int stage=0;stage<3;stage++){
            inv.clearContent();for(var cost:costs(stage,0).entrySet())check(inv.add(new ItemStack(cost.getKey(),cost.getValue())),"recipe materials did not fit fixture");
            var before=inv.save(new net.minecraft.nbt.ListTag());check(CampaignPreparation.plan(stage,0,inv).affordable(),"exact remaining materials not affordable");
            for(var cost:costs(stage,0).entrySet()){
                int slot=0;while(!inv.getItem(slot).is(cost.getKey()))slot++;inv.getItem(slot).shrink(1);
                check(!CampaignPreparation.plan(stage,0,inv).affordable(),"one missing material still reported affordable");inv.getItem(slot).grow(1);
            }
            check(before.equals(inv.save(new net.minecraft.nbt.ListTag())),"affordability read consumed or changed materials");
        }pass(h,"preparationAffordableBoundaryRequiresEveryRemainingMaterial");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationTeamCreditSurvivesReloadWithoutInventingLocalItems(GameTestHelper h){
        var inv=inventory(h);var saved=new ProgressionSavedData();saved.markArmorPiece(2,0);saved.markArmorPiece(2,2);
        var p=CampaignPreparation.plan(0,saved.getTierMask(2),inv);var loaded=ProgressionSavedData.load(saved.save(new net.minecraft.nbt.CompoundTag()));
        check(p.equals(CampaignPreparation.plan(loaded.getStageLevel(),loaded.getTierMask(2),inv)),"partial team credit reload changed shopping list");
        check(inv.isEmpty()&&p.carriedMask()==0&&p.creditedMask()==5&&required(p).equals(costs(0,5)),"shared credit invented local armor or requested credited pieces");
        pass(h,"preparationTeamCreditSurvivesReloadWithoutInventingLocalItems");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationMovesToNextTierAfterActualEquippedTeamCredit(GameTestHelper h){
        var player=h.makeMockPlayer();var inv=player.getInventory();var data=new ProgressionSavedData();
        for(int stage=0;stage<3;stage++){
            for(var r:recipes(stage)){
                var item=(com.snowyrails.item.WinterArmorItem)r.output().get();player.setItemSlot(item.getEquipmentSlot(),r.createResult());
            }
            var before=inv.save(new net.minecraft.nbt.ListTag());var uncredited=CampaignPreparation.plan(stage,0,inv);
            check(uncredited.carriedMask()==15&&uncredited.materials().isEmpty(),"equipped found set still requested crafting before team credit");
            check(ProgressionManager.collectEquipped(data,player)&&data.getTierMask(stage+2)==15,"actual equipped collection missed found set");
            check(data.recomputeStageUnlock()&&data.getStageLevel()==stage+1,"full team set did not advance stage");
            check(!ProgressionManager.collectEquipped(data,player),"same equipped set credited twice");
            var loaded=ProgressionSavedData.load(data.save(new net.minecraft.nbt.CompoundTag()));var next=CampaignPreparation.plan(loaded.getStageLevel(),loaded.getTierMask(stage+3),inv);
            if(stage<2)check(next.tier()==stage+3&&next.carriedMask()==0&&required(next).equals(costs(stage+1,0)),"next-stage shopping plan still requests old tier or treats old armor as next tier");
            else check(next.tier()==0&&next.materials().isEmpty(),"unlocked finale still requests another suit");
            check(before.equals(inv.save(new net.minecraft.nbt.ListTag())),"credit, recompute or planning changed player's equipped armor");
        }pass(h,"preparationMovesToNextTierAfterActualEquippedTeamCredit");
    }

}
