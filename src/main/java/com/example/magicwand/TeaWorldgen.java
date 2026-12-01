package com.example.magicwand;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Чайные кусты растут в лесах, тайге и джунглях, кофейные - в джунглях и саваннах.
 * Сама генерация описана в data/magicwand/worldgen/.
 */
public final class TeaWorldgen {
    private TeaWorldgen() {}

    private static ResourceKey<PlacedFeature> placed(String path) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, path));
    }

    public static void init() {
        BiomeModifications.addFeature(
                BiomeSelectors.tag(BiomeTags.IS_FOREST)
                        .or(BiomeSelectors.tag(BiomeTags.IS_TAIGA))
                        .or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE)),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                placed("tea_bush_patch"));

        BiomeModifications.addFeature(
                BiomeSelectors.tag(BiomeTags.IS_JUNGLE)
                        .or(BiomeSelectors.tag(BiomeTags.IS_SAVANNA)),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                placed("coffee_bush_patch"));
    }
}
