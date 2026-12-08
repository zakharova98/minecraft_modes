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

/** Чайный куст (блок и предмет) и чайные листья. */
public final class TeaBushes {
    private TeaBushes() {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, path);
    }

    private static final ResourceKey<Block> BUSH_KEY = ResourceKey.create(Registries.BLOCK, id("tea_bush"));
    private static final ResourceKey<Item> BUSH_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("tea_bush"));
    private static final ResourceKey<Item> LEAVES_KEY = ResourceKey.create(Registries.ITEM, id("tea_leaves"));

    public static final Block TEA_BUSH = Registry.register(BuiltInRegistries.BLOCK, BUSH_KEY,
            new TeaBushBlock(BlockBehaviour.Properties.of()
                    .setId(BUSH_KEY)
                    .mapColor(MapColor.PLANT)
                    .noCollision()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.SWEET_BERRY_BUSH)
                    .pushReaction(PushReaction.POPPED)));

    public static final Item TEA_BUSH_ITEM = Registry.register(BuiltInRegistries.ITEM, BUSH_ITEM_KEY,
            new BlockItem(TEA_BUSH, new Item.Properties().setId(BUSH_ITEM_KEY).useBlockDescriptionPrefix()));

    public static final Item TEA_LEAVES = Registry.register(BuiltInRegistries.ITEM, LEAVES_KEY,
            new Item(new Item.Properties().setId(LEAVES_KEY).stacksTo(64)));

    public static void initialize() {
        // Загрузка класса регистрирует блок и предметы.
    }
}
