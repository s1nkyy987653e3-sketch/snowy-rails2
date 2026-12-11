package com.snowyrails;

import com.mojang.logging.LogUtils;
import com.snowyrails.cold.CozyZoneRegistry;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.registry.ModBlockEntities;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModCreativeTabs;
import com.snowyrails.registry.ModEffects;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import com.snowyrails.registry.ModMenus;
import com.snowyrails.registry.ModSounds;
import com.snowyrails.registry.ModWorldGen;
import com.snowyrails.train.TrainManager;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(SnowyRailsMod.MOD_ID)
public class SnowyRailsMod {
    public static final String MOD_ID = "snowyrails";
    public static final Logger LOGGER = LogUtils.getLogger();

    @SuppressWarnings("removal")
    public SnowyRailsMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEntities.register(modEventBus);
        ModMenus.register(modEventBus);
        ModItems.register(modEventBus);
        ModEffects.register(modEventBus);
        ModSounds.register(modEventBus);
        com.snowyrails.registry.ModWeaponParticles.TYPES.register(modEventBus);
        ModWorldGen.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            ValkyrienSkiesBridge.init();
            ValkyrienSkiesBridge.registerShipyardEntityHandler(ModEntities.TRAIN_SEAT.get());
            CozyZoneRegistry.register(TrainManager::isPlayerInsideTrain);
        });
        LOGGER.info("Snowy Rails initialized (mod_id={})", MOD_ID);
    }
}
