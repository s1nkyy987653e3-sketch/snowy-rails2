package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> SNOWY_RAILS_TAB = CREATIVE_MODE_TABS.register(
            "snowy_rails_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.snowyrails.main"))
                    .icon(() -> new ItemStack(ModItems.TEST_TICKET.get()))
                    .displayItems((parameters, output) -> {
                        // Train tools & interactive blocks (Stage 4)
                        output.accept(ModItems.TRAIN_DEPLOYER.get());
                        output.accept(ModItems.THROTTLE_LEVER.get());
                        output.accept(ModItems.BRAKE_LEVER.get());
                        output.accept(ModItems.SPEEDOMETER.get());
                        output.accept(ModItems.COAL_GAUGE.get());
                        output.accept(ModItems.TRAIN_FIREBOX.get());
                        output.accept(ModItems.COFFEE_MUG.get());
                        output.accept(ModItems.TRAIN_CHAIR.get());
                        output.accept(ModItems.TRAIN_SOFA.get());
                        output.accept(ModItems.TRAIN_TABLE.get());
                        output.accept(ModItems.TRAIN_WORKBENCH.get());
                        output.accept(ModItems.TAILOR_STATION.get());
                        output.accept(ModItems.TRAIN_CAT_SPAWN_EGG.get());

                        // Tier 1 (30s)
                        output.accept(ModItems.STARTER_HAT.get());
                        output.accept(ModItems.STARTER_COAT.get());
                        output.accept(ModItems.STARTER_PANTS.get());
                        output.accept(ModItems.STARTER_BOOTS.get());
                        // Tier 2 (1:00)
                        output.accept(ModItems.INSULATED_HAT.get());
                        output.accept(ModItems.INSULATED_COAT.get());
                        output.accept(ModItems.INSULATED_PANTS.get());
                        output.accept(ModItems.INSULATED_BOOTS.get());
                        // Tier 3 (2:30)
                        output.accept(ModItems.ARCTIC_HOOD.get());
                        output.accept(ModItems.ARCTIC_PARKA.get());
                        output.accept(ModItems.ARCTIC_PANTS.get());
                        output.accept(ModItems.ARCTIC_BOOTS.get());
                        // Tier 4 (5:00)
                        output.accept(ModItems.EXPEDITION_HELMET.get());
                        output.accept(ModItems.EXPEDITION_SUIT.get());
                        output.accept(ModItems.EXPEDITION_PANTS.get());
                        output.accept(ModItems.EXPEDITION_BOOTS.get());

                        // Test item
                        output.accept(ModItems.TEST_TICKET.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
