package com.example.magicwand;

import com.example.golem.GolemEntities;
import com.example.golem.GolemItems;
import com.example.golem.menu.GolemMenus;
import com.example.unicorn.UnicornEntities;
import com.example.unicorn.network.UnicornSprintNetworking;
import com.example.magicwand.command.SkinCommand;
import com.example.magicwand.airliner.AirlinerBlueprintItem;
import com.example.magicwand.schematics.SchematicCommand;
import com.example.magicwand.dynlight.DynamicLightCommand;
import com.example.magicwand.dynlight.DynamicLights;
import com.example.magicwand.network.SkinSyncPayload;
import com.example.magicwand.network.SkinUploadPayload;
import com.example.magicwand.skin.SkinServer;
import com.example.magicwand.map.SharedWorldMap;
import com.example.magicwand.building.BuildingSites;
import com.example.magicwand.map.WaypointCommand;
import com.example.magicwand.map.WaypointStore;
import com.example.magicwand.network.WaypointSyncPayload;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class MagicWandMod implements ModInitializer {
    public static final String MOD_ID = "magicwand";

    // --- КОМПОНЕНТЫ ДАННЫХ ---
    public static final DataComponentType<TeleportData> TELEPORT_DATA =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    Identifier.fromNamespaceAndPath(MOD_ID, "teleport_data"),
                    DataComponentType.<TeleportData>builder()
                            .persistent(TeleportData.CODEC)
                            .networkSynchronized(TeleportData.STREAM_CODEC)
                            .build()
            );

    // --- ПРЕДМЕТЫ ---
    public static final ResourceKey<Item> MAGIC_WAND_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "magic_wand"));
    public static final Item MAGIC_WAND = Registry.register(BuiltInRegistries.ITEM, MAGIC_WAND_KEY, new MagicWandItem(new Item.Properties().setId(MAGIC_WAND_KEY)));

    public static final ResourceKey<Item> TELEPORT_ITEM_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "teleport_item"));
    public static final Item TELEPORT_ITEM = Registry.register(BuiltInRegistries.ITEM, TELEPORT_ITEM_KEY, new TeleportItem(new Item.Properties().setId(TELEPORT_ITEM_KEY).stacksTo(1)));

    public static final ResourceKey<Item> FLASHLIGHT_OFF_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "flashlight_off"));
    public static final ResourceKey<Item> FLASHLIGHT_ON_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "flashlight_on"));
    public static final Item FLASHLIGHT_OFF = Registry.register(BuiltInRegistries.ITEM, FLASHLIGHT_OFF_KEY, new FlashlightItem(new Item.Properties().setId(FLASHLIGHT_OFF_KEY).stacksTo(1), () -> MagicWandMod.FLASHLIGHT_ON, true));
    public static final Item FLASHLIGHT_ON = Registry.register(BuiltInRegistries.ITEM, FLASHLIGHT_ON_KEY, new FlashlightItem(new Item.Properties().setId(FLASHLIGHT_ON_KEY).stacksTo(1), () -> MagicWandMod.FLASHLIGHT_OFF, false));

    public static final ResourceKey<Item> SNIPER_RIFLE_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "sniper_rifle"));
    public static final Item SNIPER_RIFLE = Registry.register(BuiltInRegistries.ITEM, SNIPER_RIFLE_KEY, new SniperRifleItem(new Item.Properties().setId(SNIPER_RIFLE_KEY).stacksTo(1)));

    public static final ResourceKey<Item> SNIPER_AMMO_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "sniper_ammo"));
    public static final Item SNIPER_AMMO = Registry.register(BuiltInRegistries.ITEM, SNIPER_AMMO_KEY, new Item(new Item.Properties().setId(SNIPER_AMMO_KEY).stacksTo(64)));

    public static final ResourceKey<Item> AIRLINER_BLUEPRINT_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "airliner_blueprint"));
    public static final Item AIRLINER_BLUEPRINT = Registry.register(BuiltInRegistries.ITEM, AIRLINER_BLUEPRINT_KEY, new AirlinerBlueprintItem(new Item.Properties().setId(AIRLINER_BLUEPRINT_KEY).stacksTo(1)));

    @Override
    public void onInitialize() {
        SharedWorldMap.initialize();
        DranikItems.initialize();
        TeaBushes.initialize();
        CoffeeBushes.initialize();
        TeaWorldgen.init();
        ModSounds.initialize();
        ServerTickEvents.END_SERVER_TICK.register(SniperBolt::tick);

        // === РЕГИСТРАЦИЯ GRABBER ===
        GrabberItems.initialize();
        Grabber.init();

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(tab -> {
            tab.accept(new ItemStack(DranikItems.RAW_MEAT));
            tab.accept(new ItemStack(DranikItems.RAW_FISH));
            tab.accept(new ItemStack(DranikItems.RAW_MUSHROOM));
            tab.accept(new ItemStack(DranikItems.MEAT));
            tab.accept(new ItemStack(DranikItems.FISH));
            tab.accept(new ItemStack(DranikItems.MUSHROOM));
            tab.accept(new ItemStack(DranikItems.KVASS));
            tab.accept(new ItemStack(DranikItems.TEA));
            tab.accept(new ItemStack(TeaBushes.TEA_LEAVES));
            tab.accept(new ItemStack(TeaBushes.TEA_BUSH_ITEM));
            tab.accept(new ItemStack(DranikItems.COFFEE));
            tab.accept(new ItemStack(CoffeeBushes.COFFEE_BEANS));
            tab.accept(new ItemStack(CoffeeBushes.ROASTED_COFFEE_BEANS));
            tab.accept(new ItemStack(CoffeeBushes.COFFEE_BUSH_ITEM));
        });

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> {
            tab.accept(new ItemStack(AIRLINER_BLUEPRINT));
            tab.accept(new ItemStack(MAGIC_WAND));
            tab.accept(new ItemStack(FLASHLIGHT_OFF));
            tab.accept(new ItemStack(TELEPORT_ITEM));
        });

        UnicornEntities.initialize();
        UnicornSprintNetworking.initialize();

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(tab -> {
            tab.accept(new ItemStack(SNIPER_RIFLE));
            tab.accept(new ItemStack(SNIPER_AMMO));
        });

        GolemItems.initialize();
        GolemEntities.initialize();
        GolemMenus.initialize();

        // Скины: пакеты, сервер (хранение + рассылка), команда /skin
        SkinSyncPayload.register();
        SkinUploadPayload.register();
        WaypointSyncPayload.register();
        SkinServer.init();
        SkinCommand.register();
        SchematicCommand.register();
        BuildingSites.initialize();
        WaypointStore.initialize();
        WaypointCommand.register();

        // Динамический свет (фонарик, факелы и т.д.)
        DynamicLights.init();
        DynamicLightCommand.register();
    }
}