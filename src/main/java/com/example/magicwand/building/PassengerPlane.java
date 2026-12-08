package com.example.magicwand.building;

/**
 * Пассажирский самолёт-база: жилая зона с кроватями и торговый зал на 8 жителей.
 * Нос направлен вперёд (+z), хвост у стартового угла.
 */
public final class PassengerPlane extends Building {
    private static final int CX = 18;      // ось фюзеляжа по x
    private static final int W = 37;
    private static final int L = 57;
    private static final int CY = 6;       // центр сечения по y
    private static final double R_OUT = 6.0;
    private static final int FLOOR_Y = 2;  // верхний блок пола, ходить по y = 3

    private static final String[] STAGES = {
            "Фюзеляж", "Крылья и хвост", "Двигатели и трап", "Жилая зона", "Торговый зал на 8 жителей"
    };

    @Override public String id() { return "passenger_plane"; }
    @Override public String name() { return "Пассажирский самолёт-база"; }
    @Override public String description() { return "Жилая зона с кроватями и торговый зал на 8 жителей. Нос вперёд, 5 этапов."; }
    @Override public int width() { return W; }
    @Override public int length() { return L; }
    @Override public int height() { return 21; }
    @Override public String[] stageNames() { return STAGES; }

    /** Радиус сечения на данной длине: сужается к носу и хвосту. */
    static double radius(int z) {
        double t = Math.min(1.0, Math.min((z + 1) / 10.0, (L - z) / 10.0));
        return Math.max(1.6, R_OUT * t);
    }

    @Override
    protected void build(int stage, Canvas c) {
        switch (stage) {
            case 1 -> fuselage(c);
            case 2 -> wingsAndTail(c);
            case 3 -> enginesAndRamp(c);
            case 4 -> livingZone(c);
            case 5 -> tradingHall(c);
            default -> { }
        }
    }

    private void fuselage(Canvas c) {
        for (int z = 0; z < L; z++) {
            double r = radius(z);
            double inner = r - 1.0;
            int reach = (int) Math.ceil(r);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int y = (int) Math.floor(CY - r); y <= (int) Math.ceil(CY + r); y++) {
                    double d2 = dx * dx + (y - CY) * (y - CY);
                    if (d2 > r * r) continue;
                    if (d2 >= inner * inner) {
                        String block = "white_concrete";
                        if (y == CY && Math.abs(dx) >= 5 && z >= 6 && z <= 50) block = "blue_concrete";
                        if (y == FLOOR_Y && Math.abs(dx) <= 4) block = "smooth_quartz";
                        if (z >= 49 && z <= 54 && y >= 6 && y <= 9) block = "glass";
                        c.set(CX + dx, y, z, block);
                    } else if (y <= FLOOR_Y) {
                        c.set(CX + dx, y, z, "smooth_quartz");
                    }
                }
            }
        }
        // Окна по бортам (2 блока высотой).
        for (int z = 11; z <= 45; z += 3) {
            for (int side : new int[]{-1, 1}) {
                c.set(CX + side * 5, 7, z, "glass");
                c.set(CX + side * 5, 8, z, "glass");
            }
        }
        // Свет в потолке.
        for (int z = 12; z <= 44; z += 4) c.set(CX, 11, z, "sea_lantern");
        for (int z = 14; z <= 46; z += 4) {
            c.set(CX - 3, 10, z, "sea_lantern");
            c.set(CX + 3, 10, z, "sea_lantern");
        }
        // Проёмы входа с обоих бортов (z = 21..22).
        for (int z = 21; z <= 22; z++) {
            for (int side : new int[]{-1, 1}) {
                c.set(CX + side * 4, 3, z, "air");
                c.set(CX + side * 5, 3, z, "air");
                c.set(CX + side * 5, 4, z, "air");
                c.set(CX + side * 5, 5, z, "air");
            }
        }
    }

    private void wingsAndTail(Canvas c) {
        for (int side : new int[]{-1, 1}) {
            for (int adx = 5; adx <= 18; adx++) {
                double t = (adx - 5) / 13.0;
                int zBack = (int) Math.round(27 + 8 * t);
                int zFront = (int) Math.round(45 - 4 * t);
                for (int z = zBack; z <= zFront; z++) {
                    boolean edge = adx >= 16 || z == zBack || z == zFront;
                    c.set(CX + side * adx, 2, z, edge ? "blue_concrete" : "white_concrete");
                }
            }
            // Законцовка крыла.
            for (int y = 3; y <= 5; y++) c.set(CX + side * 18, y, 35, "blue_concrete");
        }
        // Киль.
        for (int y = 9; y <= 20; y++) {
            int zLead = (int) Math.round(9 - (y - 9) * 0.5);
            for (int z = 1; z <= zLead; z++) {
                if (y - CY < radius(z) - 1.0) continue;
                c.set(CX, y, z, y >= 15 ? "blue_concrete" : "white_concrete");
            }
        }
        // Горизонтальный стабилизатор.
        for (int side : new int[]{-1, 1}) {
            for (int adx = 3; adx <= 9; adx++) {
                int zTop = (int) Math.round(6 - (adx - 3) * 0.5);
                for (int z = 1; z <= zTop; z++) {
                    if (adx <= radius(z)) continue;
                    c.set(CX + side * adx, CY, z, adx >= 8 ? "blue_concrete" : "white_concrete");
                }
            }
        }
    }

    private void enginesAndRamp(Canvas c) {
        for (int side : new int[]{-1, 1}) {
            int ex = CX + side * 11;
            for (int z = 30; z <= 38; z++)
                for (int dx = -1; dx <= 1; dx++)
                    for (int y = 0; y <= 2; y++)
                        c.set(ex + dx, y, z, "light_gray_concrete");
            c.set(ex, 1, 39, "black_concrete");
            // Трап: ступени идут вверх к самолёту.
            String toward = side < 0 ? "face_right" : "face_left";
            for (int z = 21; z <= 22; z++) {
                c.set(CX + side * 8, 0, z, "smooth_quartz_stairs", toward);
                c.set(CX + side * 7, 0, z, "smooth_quartz");
                c.set(CX + side * 7, 1, z, "smooth_quartz_stairs", toward);
                c.set(CX + side * 6, 0, z, "smooth_quartz");
                c.set(CX + side * 6, 1, z, "smooth_quartz");
                c.set(CX + side * 6, 2, z, "smooth_quartz_stairs", toward);
                c.set(CX + side * 5, 0, z, "smooth_quartz");
                c.set(CX + side * 5, 1, z, "smooth_quartz");
                c.set(CX + side * 5, 2, z, "smooth_quartz");
            }
        }
    }

    private void livingZone(Canvas c) {
        // Кухня у хвостовой стенки зоны (z = 9).
        c.set(CX - 2, 3, 9, "crafting_table");
        c.set(CX - 1, 3, 9, "furnace", "face_fwd");
        c.set(CX, 3, 9, "smoker", "face_fwd");
        c.set(CX + 1, 3, 9, "barrel", "face_fwd");
        c.set(CX + 2, 3, 9, "chest", "face_fwd");
        // Ковровая дорожка.
        for (int z = 10; z <= 20; z++)
            for (int dx = -1; dx <= 1; dx++)
                c.set(CX + dx, 3, z, "blue_carpet");
        // Кровати (по 4 с борта) и сундуки между ними.
        int[] bedZ = {10, 13, 16, 19};
        for (int side : new int[]{-1, 1}) {
            for (int z : bedZ) {
                c.set(CX + side * 3, 3, z, "red_bed", "bed_foot");
                c.set(CX + side * 3, 3, z + 1, "red_bed", "bed_head");
            }
            for (int z : new int[]{12, 15, 18})
                c.set(CX + side * 3, 3, z, "chest", side < 0 ? "face_right" : "face_left");
        }
    }

    static final String[] WORKSTATIONS = {
            "lectern", "composter", "blast_furnace", "smithing_table",
            "brewing_stand", "fletching_table", "cartography_table", "stonecutter"
    };

    private void tradingHall(Canvas c) {
        c.set(CX, 3, 23, "smooth_quartz");
        c.set(CX, 4, 23, "smooth_quartz");
        for (int k = 0; k < 8; k++) {
            int cell = 24 + 3 * k;
            c.set(CX - 1, 3, cell, "oak_fence");
            c.set(CX + 1, 3, cell, "oak_fence");
            c.set(CX, 3, cell + 1, WORKSTATIONS[k]);
            c.set(CX, 3, cell + 2, "smooth_quartz");
            c.set(CX, 4, cell + 2, "smooth_quartz");
        }
    }
}
