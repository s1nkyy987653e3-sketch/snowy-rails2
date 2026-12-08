package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.menu.TrainWorkbenchMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<MenuType<TrainWorkbenchMenu>> TRAIN_WORKBENCH = MENUS.register(
            "train_workbench",
            () -> IForgeMenuType.create(TrainWorkbenchMenu::fromNetwork)
    );

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}
