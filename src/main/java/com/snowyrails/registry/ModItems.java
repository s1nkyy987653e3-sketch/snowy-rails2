package com.snowyrails.registry;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.item.WinterArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SnowyRailsMod.MOD_ID);

    // Stage 1 test item
    public static final RegistryObject<Item> TEST_TICKET = ITEMS.register(
            "test_ticket",
            () -> new Item(new Item.Properties().stacksTo(1))
    );

    // Tier 1: Starter Winter Clothing (Full set: 30s)
    public static final RegistryObject<Item> STARTER_HAT = registerArmor("starter_hat", ModArmorMaterials.STARTER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> STARTER_COAT = registerArmor("starter_coat", ModArmorMaterials.STARTER, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> STARTER_PANTS = registerArmor("starter_pants", ModArmorMaterials.STARTER, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> STARTER_BOOTS = registerArmor("starter_boots", ModArmorMaterials.STARTER, ArmorItem.Type.BOOTS);

    // Tier 2: Insulated Clothing (Full set: 1:00 / 60s)
    public static final RegistryObject<Item> INSULATED_HAT = registerArmor("insulated_hat", ModArmorMaterials.INSULATED, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> INSULATED_COAT = registerArmor("insulated_coat", ModArmorMaterials.INSULATED, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> INSULATED_PANTS = registerArmor("insulated_pants", ModArmorMaterials.INSULATED, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> INSULATED_BOOTS = registerArmor("insulated_boots", ModArmorMaterials.INSULATED, ArmorItem.Type.BOOTS);

    // Tier 3: Arctic Suit (Full set: 2:30 / 150s)
    public static final RegistryObject<Item> ARCTIC_HOOD = registerArmor("arctic_hood", ModArmorMaterials.ARCTIC, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ARCTIC_PARKA = registerArmor("arctic_parka", ModArmorMaterials.ARCTIC, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ARCTIC_PANTS = registerArmor("arctic_pants", ModArmorMaterials.ARCTIC, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ARCTIC_BOOTS = registerArmor("arctic_boots", ModArmorMaterials.ARCTIC, ArmorItem.Type.BOOTS);

    // Tier 4: Polar Expedition Suit (Full set: 5:00 / 300s - max protection)
    public static final RegistryObject<Item> EXPEDITION_HELMET = registerArmor("expedition_helmet", ModArmorMaterials.EXPEDITION, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> EXPEDITION_SUIT = registerArmor("expedition_suit", ModArmorMaterials.EXPEDITION, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> EXPEDITION_PANTS = registerArmor("expedition_pants", ModArmorMaterials.EXPEDITION, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> EXPEDITION_BOOTS = registerArmor("expedition_boots", ModArmorMaterials.EXPEDITION, ArmorItem.Type.BOOTS);

    private ModItems() {
    }

    private static RegistryObject<Item> registerArmor(String id, ModArmorMaterials material, ArmorItem.Type type) {
        return ITEMS.register(id, () -> new WinterArmorItem(material, type, new Item.Properties()));
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
