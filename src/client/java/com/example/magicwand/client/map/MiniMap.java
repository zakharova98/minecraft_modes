package com.example.magicwand.client.map;

import com.example.magicwand.MagicWandMod;
import com.example.magicwand.map.Waypoint;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Мини-карта в левом верхнем углу: вид сверху на загруженные чанки (север сверху),
 * общие метки и постройки с подписями, стрелка направления игрока.
 */
public final class MiniMap {
    // Размер квадрата и охват (сколько блоков видно) берутся из MapSettings и меняются в меню карты.
    private static final int MARGIN = 6;
    private static final int REFRESH_TICKS = 10;
    private static final int MOVE_THRESHOLD = 6;

    private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, "minimap");

    private static DynamicTexture texture;
    private static int textureCells;
    /** Сколько блоков было охвачено при последнем обновлении картинки (для расчёта положения меток). */
    private static int shownCells = 96;
    private static boolean force;
    private static boolean ready;
    private static boolean noMap;
    private static int originX;
    private static int originZ;
    private static int lastCenterX = Integer.MIN_VALUE;
    private static int lastCenterZ = Integer.MIN_VALUE;
    private static int ticks;
    private static String lastDimension = "";

    private MiniMap() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(MiniMap::tick);
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, "minimap"),
                MiniMap::render);
    }

    /** Просит перерисовать картинку карты как можно скорее (после смены охвата или показа). */
    public static void invalidate() {
        force = true;
    }

    // ---------- обновление картинки ----------

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            ready = false;
            lastCenterX = Integer.MIN_VALUE;
            return;
        }
        if (!MapSettings.isVisible()) return; // карта скрыта - ничего не считаем
        ticks++;
        int px = mc.player.getBlockX();
        int pz = mc.player.getBlockZ();
        String dimension = mc.level.dimension().toString();
        boolean dimensionChanged = !dimension.equals(lastDimension);
        boolean moved = lastCenterX == Integer.MIN_VALUE
                || Math.abs(px - lastCenterX) >= MOVE_THRESHOLD || Math.abs(pz - lastCenterZ) >= MOVE_THRESHOLD;
        if (!dimensionChanged && !moved && !force && ticks % REFRESH_TICKS != 0) return;
        force = false;
        lastDimension = dimension;
        refresh(mc, mc.level, px, pz);
    }

    private static void ensureTexture(Minecraft mc, int cells) {
        if (texture != null && textureCells == cells) return;
        // Другой охват - другая сторона картинки. Повторная регистрация под тем же id заменяет старую текстуру.
        texture = new DynamicTexture("magicwand_minimap", cells, cells, true);
        textureCells = cells;
        mc.getTextureManager().register(TEXTURE_ID, texture);
    }

    private static void refresh(Minecraft mc, ClientLevel level, int px, int pz) {
        // В Незере и подобных мирах с потолком сверху видна только крыша - карту не рисуем.
        noMap = level.dimensionType().hasCeiling();
        if (noMap) {
            ready = false;
            return;
        }
        final int cells = MapSettings.cells();
        ensureTexture(mc, cells);
        NativeImage image = texture.getPixels();
        if (image == null) return;

        shownCells = cells;
        originX = px - cells / 2;
        originZ = pz - cells / 2;
        lastCenterX = px;
        lastCenterZ = pz;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] prevRow = new int[cells];
        for (int tz = 0; tz < cells; tz++) {
            for (int tx = 0; tx < cells; tx++) {
                int wx = originX + tx;
                int wz = originZ + tz;
                if (!level.hasChunkAt(wx, wz)) {
                    image.setPixelABGR(tx, tz, 0xFF202020);
                    prevRow[tx] = Integer.MIN_VALUE;
                    continue;
                }
                int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz);
                pos.set(wx, height - 1, wz);
                BlockState state = level.getBlockState(pos);
                MapColor mapColor = state.getMapColor(level, pos);
                int rgb = mapColor.col;
                if (rgb == 0) rgb = 0x303030;

                // Освещение с северо-запада: склон вверх светлее, вниз темнее.
                double shade = 0.94;
                int north = prevRow[tx];
                if (north != Integer.MIN_VALUE) {
                    if (height > north) shade = 1.12;
                    else if (height < north) shade = 0.80;
                }
                prevRow[tx] = height;

                int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * shade));
                int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * shade));
                int b = Math.min(255, (int) ((rgb & 0xFF) * shade));
                image.setPixelABGR(tx, tz, 0xFF000000 | (b << 16) | (g << 8) | r);
            }
        }
        texture.upload();
        ready = true;
    }

    // ---------- отрисовка ----------

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
        if (!MapSettings.isVisible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        int size = MapSettings.size();
        MapSettings.Corner corner = MapSettings.corner();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int x = corner.right ? screenWidth - MARGIN - size : MARGIN;
        int y = corner.bottom ? screenHeight - MARGIN - size : MARGIN;

        graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF000000);
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF5A5A5A);

        if (ready && texture != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE_ID, x, y, 0f, 0f, size, size,
                    textureCells, textureCells, textureCells, textureCells);
        } else {
            graphics.fill(x, y, x + size, y + size, 0xFF202020);
            String message = noMap ? "Нет карты" : "Загрузка...";
            graphics.text(mc.font, message, x + (size - mc.font.width(message)) / 2, y + size / 2 - 4, 0xFFAAAAAA, true);
        }

        graphics.enableScissor(x, y, x + size, y + size);
        drawMarkers(graphics, mc, x, y, size);
        drawPlayer(graphics, mc, x, y, size);
        graphics.disableScissor();

        graphics.text(mc.font, "N", x + size / 2 - 2, y + 2, 0xFFFFFFFF, true);
        if (MapSettings.showCoordinates()) {
            String coordinates = mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            int textY = corner.bottom ? y - 12 : y + size + 5;
            int textX = corner.right ? x + size - mc.font.width(coordinates) : x;
            graphics.text(mc.font, coordinates, textX, textY, 0xFFFFFFFF, true);
        }
    }

    private static void drawMarkers(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y, int size) {
        String dimension = mc.level.dimension().toString();
        double scale = (double) size / shownCells;
        for (Waypoint wp : ClientWaypoints.all()) {
            if (!wp.dimension().equals(dimension)) continue;
            int sx = x + (int) Math.round((wp.x() - originX + 0.5) * scale);
            int sy = y + (int) Math.round((wp.z() - originZ + 0.5) * scale);
            boolean inside = sx >= x && sx < x + size && sy >= y && sy < y + size;
            int color = wp.kind() == 1 ? MapColors.STRUCTURE : MapColors.color(wp.color());
            if (!inside) {
                // За краем карты: точка на границе в нужную сторону.
                int ex = Math.max(x + 2, Math.min(x + size - 3, sx));
                int ey = Math.max(y + 2, Math.min(y + size - 3, sy));
                graphics.fill(ex - 2, ey - 2, ex + 2, ey + 2, 0xFF000000);
                graphics.fill(ex - 1, ey - 1, ex + 1, ey + 1, color);
                continue;
            }
            int half = wp.kind() == 1 ? 4 : 3;
            graphics.fill(sx - half, sy - half, sx + half, sy + half, 0xFF000000);
            graphics.fill(sx - half + 1, sy - half + 1, sx + half - 1, sy + half - 1, color);
            if (!MapSettings.showLabels()) continue;
            int width = mc.font.width(wp.name());
            int textX = sx + half + 2;
            if (textX + width > x + size) textX = sx - half - 2 - width;
            graphics.text(mc.font, wp.name(), textX, sy - 4, 0xFFFFFFFF, true);
        }
    }

    private static void drawPlayer(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y, int size) {
        double scale = (double) size / shownCells;
        int px = x + (int) Math.round((mc.player.getX() - originX) * scale);
        int py = y + (int) Math.round((mc.player.getZ() - originZ) * scale);
        graphics.fill(px - 2, py - 2, px + 2, py + 2, 0xFF000000);
        graphics.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);
        double yaw = Math.toRadians(mc.player.getYRot());
        int tipX = px + (int) Math.round(-Math.sin(yaw) * 6);
        int tipY = py + (int) Math.round(Math.cos(yaw) * 6);
        graphics.fill(tipX - 1, tipY - 1, tipX + 1, tipY + 1, 0xFFFF4040);
    }
}
