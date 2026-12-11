package com.snowyrails.client;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Direct baked model selection: no JSON predicate/property registration dependency. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class WeaponFlashModels {
    private static final String[] GUNS={"scrap_pistol","hunting_rifle","automatic_rifle"};
    private static ResourceLocation flash(String name){return new ResourceLocation(SnowyRailsMod.MOD_ID,"item/"+name+"_firing");}
    @SubscribeEvent public static void additional(ModelEvent.RegisterAdditional e){
        for(String gun:GUNS){e.register(flash(gun));e.register(new ResourceLocation(SnowyRailsMod.MOD_ID,"item/"+gun+"_smoking"));}
    }
    @SubscribeEvent public static void bake(ModelEvent.ModifyBakingResult e){
        for(String gun:GUNS){
            var key=new ModelResourceLocation(SnowyRailsMod.MOD_ID,gun,"inventory");
            var base=e.getModels().get(key);
            var firing=e.getModels().get(flash(gun));
            var smoking=e.getModels().get(new ResourceLocation(SnowyRailsMod.MOD_ID,"item/"+gun+"_smoking"));
            if(base==null||firing==null||smoking==null)throw new IllegalStateException("Missing muzzle model: "+gun);
            e.getModels().put(key,new Selector(base,firing,smoking));
        }
    }
    private static final class Selector extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides selection;
        Selector(BakedModel base,BakedModel firing,BakedModel smoking){
            super(base);
            selection=new ItemOverrides(){
                @Override public BakedModel resolve(BakedModel model,ItemStack stack,ClientLevel level,LivingEntity entity,int seed){
                    int phase=ClientMuzzleFlash.phase(stack,entity);
                    return phase==2?firing:phase==1?smoking:base;
                }
            };
        }
        @Override public ItemOverrides getOverrides(){return selection;}
    }
}
