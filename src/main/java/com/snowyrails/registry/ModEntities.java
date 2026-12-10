package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.entity.BanditEntity;
import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.entity.TrainCatEntity;
import com.snowyrails.entity.YetiBossEntity;
import com.snowyrails.entity.YetiSnowball;
import com.snowyrails.entity.TrainSeatEntity;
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

    public static final RegistryObject<EntityType<TrainSeatEntity>> TRAIN_SEAT = ENTITIES.register(
            "train_seat",
            () -> EntityType.Builder.<TrainSeatEntity>of(TrainSeatEntity::new, MobCategory.MISC)
                    .sized(0.01F, 0.01F)
                    .clientTrackingRange(10)
                    .updateInterval(4)
                    .noSummon()
                    .fireImmune()
                    .build(new ResourceLocation(SnowyRailsMod.MOD_ID, "train_seat").toString())
    );

    public static final RegistryObject<EntityType<BanditEntity>> BANDIT = ENTITIES.register(
            "bandit",
            () -> EntityType.Builder.of(BanditEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(new ResourceLocation(SnowyRailsMod.MOD_ID, "bandit").toString())
    );

    public static final RegistryObject<EntityType<SurvivorEntity>> SURVIVOR = ENTITIES.register(
            "survivor",
            () -> EntityType.Builder.of(SurvivorEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .updateInterval(3)
                    .build(new ResourceLocation(SnowyRailsMod.MOD_ID, "survivor").toString())
    );

    /** The four-block-tall scoliotic yeti: hitbox 3 x 4 blocks, matching its custom model scale. */
    public static final RegistryObject<EntityType<YetiBossEntity>> YETI = ENTITIES.register(
            "yeti",
            () -> EntityType.Builder.of(YetiBossEntity::new, MobCategory.MONSTER)
                    .sized(2.0F, 4.0F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .fireImmune()
                    .build(new ResourceLocation(SnowyRailsMod.MOD_ID, "yeti").toString())
    );

    public static final RegistryObject<EntityType<YetiSnowball>> YETI_SNOWBALL = ENTITIES.register(
            "yeti_snowball",
            () -> EntityType.Builder.<YetiSnowball>of(YetiSnowball::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(new ResourceLocation(SnowyRailsMod.MOD_ID, "yeti_snowball").toString())
    );

    private ModEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
    }

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(TRAIN_CAT.get(), TrainCatEntity.createAttributes().build());
        event.put(BANDIT.get(), BanditEntity.createAttributes().build());
        event.put(SURVIVOR.get(), SurvivorEntity.createAttributes().build());
        event.put(YETI.get(), YetiBossEntity.createAttributes().build());
    }
}
