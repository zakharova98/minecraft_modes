package com.example.magicwand.building;

/** Отдельный торговый зал на 8 жителей: вход спереди, ячейки по центральной линии. */
public final class TradingHall extends Building {
    private static final int W = 13;
    private static final int L = 32;
    private static final int CX = 6;
    private static final String[] STAGES = {"Каркас", "Рабочие места и ячейки"};

    @Override public String id() { return "trading_hall"; }
    @Override public String name() { return "Торговый зал на 8 жителей"; }
    @Override public String description() { return "Крытый зал: 8 ячеек жителей с рабочими блоками, торговля с обеих сторон через заборы."; }
    @Override public int width() { return W; }
    @Override public int length() { return L; }
    @Override public int height() { return 6; }
    @Override public String[] stageNames() { return STAGES; }

    @Override
    protected void build(int stage, Canvas c) {
        if (stage == 1) shell(c);
        else if (stage == 2) pods(c);
    }

    private void shell(Canvas c) {
        c.fill(0, 0, 0, W - 1, 0, L - 1, "stone_bricks");
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x < W; x++) {
                c.set(x, y, 0, "spruce_planks");
                c.set(x, y, L - 1, "spruce_planks");
            }
            for (int z = 0; z < L; z++) {
                c.set(0, y, z, "spruce_planks");
                c.set(W - 1, y, z, "spruce_planks");
            }
        }
        for (int y = 1; y <= 4; y++) {
            for (int x : new int[]{0, W - 1}) {
                for (int z : new int[]{0, L - 1}) c.set(x, y, z, "spruce_log");
            }
        }
        c.fill(0, 5, 0, W - 1, 5, L - 1, "spruce_planks");
        // Окна на боковых стенах.
        for (int z = 3; z <= L - 4; z += 3) {
            c.set(0, 3, z, "glass_pane");
            c.set(W - 1, 3, z, "glass_pane");
        }
        // Свет в потолке.
        for (int z = 4; z <= L - 4; z += 4) c.set(CX, 5, z, "sea_lantern");
        // Вход: проём 3x2 в передней стенке.
        for (int x = CX - 1; x <= CX + 1; x++) {
            c.set(x, 1, 0, "air");
            c.set(x, 2, 0, "air");
        }
    }

    private void pods(Canvas c) {
        c.set(CX, 1, 5, "smooth_quartz");
        c.set(CX, 2, 5, "smooth_quartz");
        for (int k = 0; k < 8; k++) {
            int cell = 6 + 3 * k;
            c.set(CX - 1, 1, cell, "oak_fence");
            c.set(CX + 1, 1, cell, "oak_fence");
            c.set(CX, 1, cell + 1, PassengerPlane.WORKSTATIONS[k]);
            c.set(CX, 1, cell + 2, "smooth_quartz");
            c.set(CX, 2, cell + 2, "smooth_quartz");
        }
    }
}
