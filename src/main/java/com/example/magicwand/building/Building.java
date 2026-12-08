package com.example.magicwand.building;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Описание постройки. Не зависит от Minecraft: только список блоков по стадиям.
 * Нулевая точка (0,0,0) - левый задний нижний угол постройки: именно сюда ставится
 * блок, по которому кликнул игрок. Постройка идёт вперёд (по взгляду) и вправо.
 */
public abstract class Building {
    public abstract String id();
    public abstract String name();
    public abstract String description();
    public abstract int width();
    public abstract int length();
    public abstract int height();
    public abstract String[] stageNames();
    protected abstract void build(int stage, Canvas canvas);

    public final int stages() {
        return stageNames().length;
    }

    /** stage начинается с 1. */
    public final List<Cell> cells(int stage) {
        Canvas canvas = new Canvas();
        build(stage, canvas);
        return canvas.toList();
    }

    /** Сколько каких блоков нужно на стадию (id блока -> штук). */
    public final Map<String, Integer> cost(int stage) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Cell cell : cells(stage)) {
            if (cell.block().equals("air") || cell.mod().equals("bed_head")) continue;
            result.merge(cell.block(), 1, Integer::sum);
        }
        return result;
    }
}
