package com.example.magicwand.building;

/** Уютный жилой дом с двускатной крышей: две кровати, печь, сундук, верстак. */
public final class Cottage extends Building {
    private static final int W = 9;
    private static final int L = 11;
    private static final String[] STAGES = {"Стены и крыша", "Интерьер"};

    @Override public String id() { return "cottage"; }
    @Override public String name() { return "Жилой дом"; }
    @Override public String description() { return "Небольшой дом на двоих: кровати, печь, сундук, верстак."; }
    @Override public int width() { return W; }
    @Override public int length() { return L; }
    @Override public int height() { return 10; }
    @Override public String[] stageNames() { return STAGES; }

    @Override
    protected void build(int stage, Canvas c) {
        if (stage == 1) shell(c);
        else if (stage == 2) interior(c);
    }

    private void shell(Canvas c) {
        c.fill(0, 0, 0, W - 1, 0, L - 1, "cobblestone");
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x < W; x++) {
                c.set(x, y, 0, "oak_planks");
                c.set(x, y, L - 1, "oak_planks");
            }
            for (int z = 0; z < L; z++) {
                c.set(0, y, z, "oak_planks");
                c.set(W - 1, y, z, "oak_planks");
            }
        }
        for (int y = 1; y <= 4; y++)
            for (int x : new int[]{0, W - 1})
                for (int z : new int[]{0, L - 1}) c.set(x, y, z, "oak_log");
        // Окна.
        for (int z : new int[]{3, 7}) {
            c.set(0, 2, z, "glass_pane");
            c.set(0, 3, z, "glass_pane");
            c.set(W - 1, 2, z, "glass_pane");
            c.set(W - 1, 3, z, "glass_pane");
        }
        c.set(2, 2, L - 1, "glass_pane");
        c.set(W - 3, 2, L - 1, "glass_pane");
        // Двускатная крыша (скаты по бокам, конёк вдоль z), чердак закрыт.
        for (int i = 0; i <= 3; i++) {
            for (int z = 0; z < L; z++) {
                c.set(i, 5 + i, z, "oak_stairs", "face_right");
                c.set(W - 1 - i, 5 + i, z, "oak_stairs", "face_left");
                for (int x = i + 1; x <= W - 2 - i; x++) c.set(x, 5 + i, z, "oak_planks");
            }
        }
        for (int z = 0; z < L; z++) c.set(4, 9, z, "oak_planks");
        // Дверной проём 1x2.
        c.set(4, 1, 0, "air");
        c.set(4, 2, 0, "air");
    }

    private void interior(Canvas c) {
        for (int x = 3; x <= 5; x++)
            for (int z = 1; z <= 3; z++) c.set(x, 1, z, "red_carpet");
        c.set(1, 1, L - 3, "red_bed", "bed_foot");
        c.set(1, 1, L - 2, "red_bed", "bed_head");
        c.set(W - 2, 1, L - 3, "red_bed", "bed_foot");
        c.set(W - 2, 1, L - 2, "red_bed", "bed_head");
        c.set(1, 1, 1, "crafting_table");
        c.set(2, 1, 1, "furnace", "face_fwd");
        c.set(W - 2, 1, 1, "chest", "face_left");
        c.set(4, 4, 5, "sea_lantern");
    }
}
