package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.TrainCatEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<EntityType<TrainCatEntity>> TRAIN_CAT = ENTITIES.register(
            "train_cat",
            () -> EntityType.Builder.of(TrainCatEntity::new, MobCategory.CREATURE)
                    .sized(0.65F, 0.38F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(new ResourceLocation(SnowyRailsMod.MOD_ID, "train_cat").toString())
    );

    private ModEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
    }

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(TRAIN_CAT.get(), TrainCatEntity.createAttributes().build());
    }
}
