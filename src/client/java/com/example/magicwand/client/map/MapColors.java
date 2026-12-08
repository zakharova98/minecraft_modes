package com.example.magicwand.client.map;

/** Цвета меток (индекс 0..7 хранится в метке) и цвет построек. */
public final class MapColors {
    public static final int[] ARGB = {
            0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5, 0xFF8E24AA, 0xFFFFFFFF
    };
    public static final String[] NAMES = {
            "Красный", "Оранжевый", "Жёлтый", "Зелёный", "Бирюзовый", "Синий", "Фиолетовый", "Белый"
    };
    public static final int STRUCTURE = 0xFFFFD54F;

    private MapColors() {}

    public static int color(int index) {
        return ARGB[Math.floorMod(index, ARGB.length)];
    }
}
