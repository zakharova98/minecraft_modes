package com.example.magicwand;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Кофейный куст (блок и предмет), зёрна и жареные зёрна. */
public final class CoffeeBushes {
    private CoffeeBushes() {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, path);
    }

    private static final ResourceKey<Block> BUSH_KEY = ResourceKey.create(Registries.BLOCK, id("coffee_bush"));
    private static final ResourceKey<Item> BUSH_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("coffee_bush"));
    private static final ResourceKey<Item> BEANS_KEY = ResourceKey.create(Registries.ITEM, id("coffee_beans"));
    private static final ResourceKey<Item> ROASTED_KEY = ResourceKey.create(Registries.ITEM, id("roasted_coffee_beans"));

    public static final Block COFFEE_BUSH = Registry.register(BuiltInRegistries.BLOCK, BUSH_KEY,
            new CoffeeBushBlock(BlockBehaviour.Properties.of()
                    .setId(BUSH_KEY)
                    .mapColor(MapColor.PLANT)
                    .noCollision()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.SWEET_BERRY_BUSH)
                    .pushReaction(PushReaction.POPPED)));

    public static final Item COFFEE_BUSH_ITEM = Registry.register(BuiltInRegistries.ITEM, BUSH_ITEM_KEY,
            new BlockItem(COFFEE_BUSH, new Item.Properties().setId(BUSH_ITEM_KEY).useBlockDescriptionPrefix()));

    public static final Item COFFEE_BEANS = Registry.register(BuiltInRegistries.ITEM, BEANS_KEY,
            new Item(new Item.Properties().setId(BEANS_KEY).stacksTo(64)));

    public static final Item ROASTED_COFFEE_BEANS = Registry.register(BuiltInRegistries.ITEM, ROASTED_KEY,
            new Item(new Item.Properties().setId(ROASTED_KEY).stacksTo(64)));

    public static void initialize() {
        // Загрузка класса регистрирует блок и предметы.
    }
}
