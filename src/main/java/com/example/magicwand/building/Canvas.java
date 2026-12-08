package com.example.magicwand.building;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Холст для одной стадии постройки: позднее значение той же клетки заменяет раннее. */
public final class Canvas {
    private final Map<Long, Cell> cells = new LinkedHashMap<>();

    private static long key(int x, int y, int z) {
        return ((long) (x + 4096) << 40) | ((long) (y + 4096) << 20) | (long) (z + 4096);
    }

    public void set(int x, int y, int z, String block) {
        set(x, y, z, block, "");
    }

    public void set(int x, int y, int z, String block, String mod) {
        cells.put(key(x, y, z), new Cell(x, y, z, block, mod));
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    set(x, y, z, block);
    }

    public Cell get(int x, int y, int z) {
        return cells.get(key(x, y, z));
    }

    public List<Cell> toList() {
        return new ArrayList<>(cells.values());
    }
}
