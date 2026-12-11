package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SnowyRailsMod.MOD_ID);

    public static final RegistryObject<SoundEvent> LAMP_FLICKER = register("lamp_flicker");
    public static final RegistryObject<SoundEvent> RADIO_STATIC = register("radio_static");
    public static final RegistryObject<SoundEvent> RADIO_WALTZ = register("radio_waltz");
    public static final RegistryObject<SoundEvent> RADIO_ESTRADA = register("radio_estrada");
    public static final RegistryObject<SoundEvent> RADIO_EXPRESS = register("radio_express");
    public static final RegistryObject<SoundEvent> RADIO_CUSTOM = register("radio_custom");
    public static final RegistryObject<SoundEvent> TV_STATIC = register("tv_static");
    public static final RegistryObject<SoundEvent> TV_CUSTOM = register("tv_custom");
    public static final RegistryObject<SoundEvent> TV_SWITCH_ON = register("tv_switch_on");
    public static final RegistryObject<SoundEvent> TV_SWITCH_OFF = register("tv_switch_off");
    public static final RegistryObject<SoundEvent> TV_CHANNEL_SWITCH = register("tv_channel_switch");
    public static final RegistryObject<SoundEvent> SAMOVAR_POUR = register("samovar_pour");
    public static final RegistryObject<SoundEvent> STATION_BELL = register("station_bell");
    public static final RegistryObject<SoundEvent> TRAIN_CLACK_MUFFLED = register("train_clack_muffled");
    public static final RegistryObject<SoundEvent> TRAIN_CLACK_LOUD = register("train_clack_loud");
    public static final RegistryObject<SoundEvent> TRAIN_ROLL_MUFFLED = register("train_roll_muffled");
    public static final RegistryObject<SoundEvent> TRAIN_ROLL_LOUD = register("train_roll_loud");
    public static final RegistryObject<SoundEvent> TRAIN_CHUG = register("train_chug");
    public static final RegistryObject<SoundEvent> WINTER_WIND = register("winter_wind");

    public static final RegistryObject<SoundEvent> DEPOT_ANNOUNCEMENT = register("depot_announcement");

    public static final RegistryObject<SoundEvent> DEPOT_PUBLIC_ADDRESS = SOUND_EVENTS.register("depot_public_address",
            ()->SoundEvent.createFixedRangeEvent(new ResourceLocation(SnowyRailsMod.MOD_ID,"depot_public_address"),192));

    public static final RegistryObject<SoundEvent> WEAPON_SHOT=register("weapon_shot");
    public static final RegistryObject<SoundEvent> WEAPON_DRY=register("weapon_dry");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(
                name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(SnowyRailsMod.MOD_ID, name))
        );
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
