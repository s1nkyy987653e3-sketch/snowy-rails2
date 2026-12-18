package com.snowyrails.world.gen;

import com.snowyrails.train.DepartureReadiness;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.client.ClientTrainState;
import com.snowyrails.network.SyncTrainDataS2CPacket;
import com.snowyrails.progression.CampaignPreparation;
import com.snowyrails.progression.TrainRecipeRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class DepartureGuideGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    @GameTest(template="empty",timeoutTicks=100)
    public static void departureGuideExhaustsAvailabilityFuelBrakeAndThrottlePriority(GameTestHelper h){
        for(boolean received:new boolean[]{false,true})for(boolean train:new boolean[]{false,true})for(boolean physics:new boolean[]{false,true})
            for(int coal:new int[]{0,100})for(boolean brake:new boolean[]{false,true})for(int throttle:new int[]{-1,0,1,4}){
                var p=DepartureReadiness.plan(received,train,physics,coal,24000,throttle,brake,2.5F);
                var expected=!received?DepartureReadiness.Action.WAITING:!train?DepartureReadiness.Action.NO_TRAIN:!physics?DepartureReadiness.Action.PHYSICS_UNCONFIRMED
                        :coal==0?DepartureReadiness.Action.REFUEL:brake?DepartureReadiness.Action.RELEASE_BRAKE:throttle==0?DepartureReadiness.Action.SELECT_THROTTLE:DepartureReadiness.Action.CHECK_KEY;
                check(p.action()==expected&&p.commandedSpeed()==2.5F&&p.brake()==brake,"departure guide priority changed or command disguised as actual physical state");
            }
        pass(h,"departureGuideExhaustsAvailabilityFuelBrakeAndThrottlePriority");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void departureGuideSanitizesTelemetryWithoutInventingEngineConfirmation(GameTestHelper h){
        for(float speed:new float[]{Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY}){
            var p=DepartureReadiness.plan(true,true,true,Integer.MAX_VALUE,-1,Byte.MAX_VALUE,false,speed);
            check(p.coalTicks()==1&&p.maxCoalTicks()==1&&p.throttle()==TrainConstants.MAX_THROTTLE&&p.commandedSpeed()==0&&p.action()==DepartureReadiness.Action.CHECK_KEY,"invalid telemetry escaped bounded read-only plan");
        }
        var p=DepartureReadiness.plan(true,true,true,-1,24000,Byte.MIN_VALUE,true,-3);
        check(p.coalTicks()==0&&p.throttle()==TrainConstants.MIN_THROTTLE&&p.commandedSpeed()==-3&&p.action()==DepartureReadiness.Action.REFUEL,"negative direction/fuel sanitization changed");
        pass(h,"departureGuideSanitizesTelemetryWithoutInventingEngineConfirmation");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void departureGuideDistinguishesWaitingFromConfirmedAbsentTrainAndClearsOnLogout(GameTestHelper h){
        try{
            ClientTrainState.clear();check(!ClientTrainState.hasSnapshot(),"clear fabricated received telemetry");
            ClientTrainState.update(new SyncTrainDataS2CPacket(false,false,0,14,0,24000,(byte)0,true,0,0,false,0,true));
            check(ClientTrainState.hasSnapshot()&&!ClientTrainState.hasTrain(),"confirmed absent train indistinguishable from initial waiting");
            ClientTrainState.update(new SyncTrainDataS2CPacket(true,true,2,14,500,24000,(byte)2,false,1234,99,true,111,true));
            check(ClientTrainState.hasSnapshot()&&ClientTrainState.hasTrain()&&ClientTrainState.getCoalTicks()==500,"normal existing telemetry did not update");
            ClientTrainState.clear();check(!ClientTrainState.hasSnapshot()&&!ClientTrainState.hasTrain()&&ClientTrainState.getCoalTicks()==0,"logout inherited former train/telemetry");
        }finally{ClientTrainState.clear();}
        pass(h,"departureGuideDistinguishesWaitingFromConfirmedAbsentTrainAndClearsOnLogout");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationActionSeparatesFoundSuitFromCraftAndPendingStageSync(GameTestHelper h){
        var inv=h.makeMockPlayer().getInventory();
        for(int stage=0;stage<3;stage++){
            inv.clearContent();check(CampaignPreparation.plan(stage,0,inv).actionKey().endsWith("gather"),"empty inventory told player to craft immediately");
            for(var r:TrainRecipeRegistry.all())if(r.armorTier()==stage+2)inv.add(r.createResult());
            var before=inv.save(new net.minecraft.nbt.ListTag());
            check(CampaignPreparation.plan(stage,0,inv).actionKey().endsWith("equip_only"),"full found suit still tells player to craft");
            check(CampaignPreparation.plan(stage,15,inv).actionKey().endsWith("sync"),"all credited slots still tell player to equip/craft");
            check(before.equals(inv.save(new net.minecraft.nbt.ListTag())),"next action mutated found armor");
        }
        check(CampaignPreparation.plan(3,0,inv).actionKey().endsWith("finale"),"unlocked finale asked for another set");
        pass(h,"preparationActionSeparatesFoundSuitFromCraftAndPendingStageSync");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void preparationActionUsesCraftOnlyWhenOutstandingRecipeMaterialsAreReady(GameTestHelper h){
        var inv=h.makeMockPlayer().getInventory();
        for(int stage=0;stage<3;stage++){
            inv.clearContent();var plan=CampaignPreparation.plan(stage,0,inv);
            for(var m:plan.materials())inv.add(new ItemStack(m.item(),m.required()));
            check(CampaignPreparation.plan(stage,0,inv).actionKey().endsWith("ready"),"exact materials do not show craft step");
            inv.clearContent();var first=TrainRecipeRegistry.all().stream().filter(r->r.armorTier()>0).findFirst().orElseThrow();
            // Use a piece of this stage, then provide the exact remaining materials.
            for(var r:TrainRecipeRegistry.all())if(r.armorTier()==stage+2){first=r;break;}
            inv.add(first.createResult());plan=CampaignPreparation.plan(stage,0,inv);for(var m:plan.materials())inv.add(new ItemStack(m.item(),m.required()));
            check(CampaignPreparation.plan(stage,0,inv).actionKey().endsWith("ready")&&CampaignPreparation.plan(stage,0,inv).carriedMask()!=0,"mixed found/craftable set lost outstanding craft action");
        }pass(h,"preparationActionUsesCraftOnlyWhenOutstandingRecipeMaterialsAreReady");
    }
}
