package com.example.magicwand;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;

/**
 * Драники (сырые и жареные) и напитки (квас, чай).
 * У каждой начинки и каждого напитка свои питательность и эффект.
 */
public final class DranikItems {
    private DranikItems() {}

    private static ResourceKey<Item> key(String path) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, path));
    }

    /** Несъедобный полуфабрикат. */
    private static Item raw(String path) {
        ResourceKey<Item> k = key(path);
        return Registry.register(BuiltInRegistries.ITEM, k, new Item(new Item.Properties().setId(k).stacksTo(64)));
    }

    /** Готовое блюдо со своими характеристиками и эффектом. */
    private static Item dish(String path, int nutrition, float saturation,
                             Holder<MobEffect> effect, int seconds, int amplifier) {
        ResourceKey<Item> k = key(path);
        Item.Properties p = new Item.Properties().setId(k).stacksTo(64)
                .food(new FoodProperties(nutrition, saturation, false));
        return Registry.register(BuiltInRegistries.ITEM, k, new EffectFoodItem(p, effect, seconds * 20, amplifier));
    }

    /** Напиток: анимация питья, пьётся даже с полным голодом, стакан возвращать не нужно. */
    private static Item drink(String path, int nutrition, float saturation,
                              Holder<MobEffect> effect, int seconds, int amplifier) {
        ResourceKey<Item> k = key(path);
        Item.Properties p = new Item.Properties().setId(k).stacksTo(16)
                .food(new FoodProperties(nutrition, saturation, true), Consumables.DEFAULT_DRINK);
        return Registry.register(BuiltInRegistries.ITEM, k, new EffectFoodItem(p, effect, seconds * 20, amplifier));
    }

    public static final Item RAW_MEAT = raw("raw_dranik_meat");
    public static final Item RAW_FISH = raw("raw_dranik_fish");
    public static final Item RAW_MUSHROOM = raw("raw_dranik_mushroom");

    // мясной - самый сытный, даёт поглощение (золотые сердца)
    public static final Item MEAT = dish("dranik_meat", 10, 1.2F, MobEffects.ABSORPTION, 120, 0);
    // рыбный - полегче, можно дышать под водой
    public static final Item FISH = dish("dranik_fish", 8, 0.9F, MobEffects.WATER_BREATHING, 90, 0);
    // грибной - самый лёгкий, ночное зрение
    public static final Item MUSHROOM = dish("dranik_mushroom", 7, 0.8F, MobEffects.NIGHT_VISION, 120, 0);

    // квас - почти не кормит, но восстанавливает здоровье
    public static final Item KVASS = drink("kvass", 2, 0.4F, MobEffects.REGENERATION, 8, 0);
    // чай - согревает: защита от огня
    public static final Item TEA = drink("tea", 2, 0.4F, MobEffects.FIRE_RESISTANCE, 60, 0);

    // кофе - бодрит: скорость
    public static final Item COFFEE = drink("coffee", 2, 0.4F, MobEffects.SPEED, 90, 0);

    public static void initialize() {
        // Загрузка класса регистрирует все предметы.
    }
}
