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
                    .displayItems((parameters, output) -> output.accept(ModItems.TEST_TICKET.get()))
                    .build()
    );

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
