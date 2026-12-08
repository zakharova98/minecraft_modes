package com.example.magicwand.client.map;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Личные настройки мини-карты (у каждого игрока свои, хранятся в config/magicwand/minimap.properties):
 * показать/скрыть, размер квадрата, охват (сколько блоков видно), угол экрана, координаты и подписи меток.
 */
public final class MapSettings {

    public enum Corner {
        TOP_LEFT("Слева сверху", false, false),
        TOP_RIGHT("Справа сверху", true, false),
        BOTTOM_LEFT("Слева снизу", false, true),
        BOTTOM_RIGHT("Справа снизу", true, true);

        public final String title;
        public final boolean right;
        public final boolean bottom;

        Corner(String title, boolean right, boolean bottom) {
            this.title = title;
            this.right = right;
            this.bottom = bottom;
        }

        public Corner next() {
            Corner[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    public static final int SIZE_MIN = 64;
    public static final int SIZE_MAX = 192;
    public static final int SIZE_STEP = 16;
    public static final int SIZE_DEFAULT = 96;

    /** Сколько блоков по стороне охватывает карта. Меньше = ближе, больше = дальше. */
    public static final int[] ZOOM_LEVELS = {32, 48, 64, 96, 128, 160};
    private static final int ZOOM_DEFAULT_INDEX = 3;

    private static boolean visible = true;
    private static int size = SIZE_DEFAULT;
    private static int zoomIndex = ZOOM_DEFAULT_INDEX;
    private static Corner corner = Corner.TOP_LEFT;
    private static boolean coordinates = true;
    private static boolean labels = true;

    private MapSettings() {}

    // ---------- чтение ----------

    public static boolean isVisible() { return visible; }
    public static int size() { return size; }
    public static int cells() { return ZOOM_LEVELS[zoomIndex]; }
    public static Corner corner() { return corner; }
    public static boolean showCoordinates() { return coordinates; }
    public static boolean showLabels() { return labels; }

    // ---------- изменение (каждое сразу сохраняется) ----------

    public static void toggleVisible() {
        visible = !visible;
        MiniMap.invalidate();
        save();
    }

    public static void changeSize(int steps) {
        size = Math.max(SIZE_MIN, Math.min(SIZE_MAX, size + steps * SIZE_STEP));
        save();
    }

    /** steps &lt; 0 - ближе (меньше блоков), steps &gt; 0 - дальше. */
    public static void changeZoom(int steps) {
        zoomIndex = Math.max(0, Math.min(ZOOM_LEVELS.length - 1, zoomIndex + steps));
        MiniMap.invalidate();
        save();
    }

    public static boolean canGrow() { return size < SIZE_MAX; }
    public static boolean canShrink() { return size > SIZE_MIN; }
    public static boolean canZoomIn() { return zoomIndex > 0; }
    public static boolean canZoomOut() { return zoomIndex < ZOOM_LEVELS.length - 1; }

    public static void nextCorner() {
        corner = corner.next();
        save();
    }

    public static void toggleCoordinates() {
        coordinates = !coordinates;
        save();
    }

    public static void toggleLabels() {
        labels = !labels;
        save();
    }

    public static void reset() {
        visible = true;
        size = SIZE_DEFAULT;
        zoomIndex = ZOOM_DEFAULT_INDEX;
        corner = Corner.TOP_LEFT;
        coordinates = true;
        labels = true;
        MiniMap.invalidate();
        save();
    }

    // ---------- файл ----------

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("magicwand").resolve("minimap.properties");
    }

    public static void load() {
        Path file = file();
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[magicwand] Не удалось прочитать " + file + ": " + e);
            return;
        }
        visible = Boolean.parseBoolean(p.getProperty("visible", "true"));
        coordinates = Boolean.parseBoolean(p.getProperty("coordinates", "true"));
        labels = Boolean.parseBoolean(p.getProperty("labels", "true"));
        try {
            int s = Integer.parseInt(p.getProperty("size", Integer.toString(SIZE_DEFAULT)).trim());
            size = Math.max(SIZE_MIN, Math.min(SIZE_MAX, s));
        } catch (NumberFormatException ignored) {
            size = SIZE_DEFAULT;
        }
        try {
            int cells = Integer.parseInt(p.getProperty("zoom_blocks", Integer.toString(ZOOM_LEVELS[ZOOM_DEFAULT_INDEX])).trim());
            zoomIndex = nearestZoomIndex(cells);
        } catch (NumberFormatException ignored) {
            zoomIndex = ZOOM_DEFAULT_INDEX;
        }
        try {
            corner = Corner.valueOf(p.getProperty("corner", "TOP_LEFT").trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            corner = Corner.TOP_LEFT;
        }
    }

    private static int nearestZoomIndex(int cells) {
        int best = 0;
        for (int i = 1; i < ZOOM_LEVELS.length; i++) {
            if (Math.abs(ZOOM_LEVELS[i] - cells) < Math.abs(ZOOM_LEVELS[best] - cells)) best = i;
        }
        return best;
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("visible", Boolean.toString(visible));
        p.setProperty("size", Integer.toString(size));
        p.setProperty("zoom_blocks", Integer.toString(cells()));
        p.setProperty("corner", corner.name());
        p.setProperty("coordinates", Boolean.toString(coordinates));
        p.setProperty("labels", Boolean.toString(labels));
        try {
            Path file = file();
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                p.store(out, "magicwand minimap settings");
            }
        } catch (IOException e) {
            System.err.println("[magicwand] Не удалось сохранить настройки карты: " + e);
        }
    }
}
