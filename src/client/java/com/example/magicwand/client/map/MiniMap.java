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
    /** Сколько блоков по стороне охватывает карта. */
    private static final int CELLS = 96;
    /** Размер карты на экране в пикселях GUI. */
    private static final int SIZE = 96;
    private static final int MARGIN = 6;
    private static final int REFRESH_TICKS = 10;
    private static final int MOVE_THRESHOLD = 6;

    private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath(MagicWandMod.MOD_ID, "minimap");

    private static DynamicTexture texture;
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

    // ---------- обновление картинки ----------

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            ready = false;
            lastCenterX = Integer.MIN_VALUE;
            return;
        }
        ticks++;
        int px = mc.player.getBlockX();
        int pz = mc.player.getBlockZ();
        String dimension = mc.level.dimension().toString();
        boolean dimensionChanged = !dimension.equals(lastDimension);
        boolean moved = Math.abs(px - lastCenterX) >= MOVE_THRESHOLD || Math.abs(pz - lastCenterZ) >= MOVE_THRESHOLD;
        if (!dimensionChanged && !moved && ticks % REFRESH_TICKS != 0) return;
        lastDimension = dimension;
        refresh(mc, mc.level, px, pz);
    }

    private static void ensureTexture(Minecraft mc) {
        if (texture != null) return;
        texture = new DynamicTexture("magicwand_minimap", CELLS, CELLS, true);
        mc.getTextureManager().register(TEXTURE_ID, texture);
    }

    private static void refresh(Minecraft mc, ClientLevel level, int px, int pz) {
        // В Незере и подобных мирах с потолком сверху видна только крыша - карту не рисуем.
        noMap = level.dimensionType().hasCeiling();
        if (noMap) {
            ready = false;
            return;
        }
        ensureTexture(mc);
        NativeImage image = texture.getPixels();
        if (image == null) return;

        originX = px - CELLS / 2;
        originZ = pz - CELLS / 2;
        lastCenterX = px;
        lastCenterZ = pz;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] prevRow = new int[CELLS];
        for (int tz = 0; tz < CELLS; tz++) {
            for (int tx = 0; tx < CELLS; tx++) {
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
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        int x = MARGIN;
        int y = MARGIN;
        graphics.fill(x - 2, y - 2, x + SIZE + 2, y + SIZE + 2, 0xFF000000);
        graphics.fill(x - 1, y - 1, x + SIZE + 1, y + SIZE + 1, 0xFF5A5A5A);

        if (ready && texture != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE_ID, x, y, 0f, 0f, SIZE, SIZE, CELLS, CELLS, CELLS, CELLS);
        } else {
            graphics.fill(x, y, x + SIZE, y + SIZE, 0xFF202020);
            String message = noMap ? "Нет карты" : "Загрузка...";
            graphics.text(mc.font, message, x + (SIZE - mc.font.width(message)) / 2, y + SIZE / 2 - 4, 0xFFAAAAAA, true);
        }

        graphics.enableScissor(x, y, x + SIZE, y + SIZE);
        drawMarkers(graphics, mc, x, y);
        drawPlayer(graphics, mc, x, y);
        graphics.disableScissor();

        graphics.text(mc.font, "N", x + SIZE / 2 - 2, y + 2, 0xFFFFFFFF, true);
        String coordinates = mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
        graphics.text(mc.font, coordinates, x, y + SIZE + 5, 0xFFFFFFFF, true);
    }

    private static void drawMarkers(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y) {
        String dimension = mc.level.dimension().toString();
        double scale = (double) SIZE / CELLS;
        for (Waypoint wp : ClientWaypoints.all()) {
            if (!wp.dimension().equals(dimension)) continue;
            int sx = x + (int) Math.round((wp.x() - originX + 0.5) * scale);
            int sy = y + (int) Math.round((wp.z() - originZ + 0.5) * scale);
            boolean inside = sx >= x && sx < x + SIZE && sy >= y && sy < y + SIZE;
            int color = wp.kind() == 1 ? MapColors.STRUCTURE : MapColors.color(wp.color());
            if (!inside) {
                // За краем карты: точка на границе в нужную сторону.
                int ex = Math.max(x + 2, Math.min(x + SIZE - 3, sx));
                int ey = Math.max(y + 2, Math.min(y + SIZE - 3, sy));
                graphics.fill(ex - 2, ey - 2, ex + 2, ey + 2, 0xFF000000);
                graphics.fill(ex - 1, ey - 1, ex + 1, ey + 1, color);
                continue;
            }
            int half = wp.kind() == 1 ? 4 : 3;
            graphics.fill(sx - half, sy - half, sx + half, sy + half, 0xFF000000);
            graphics.fill(sx - half + 1, sy - half + 1, sx + half - 1, sy + half - 1, color);
            int width = mc.font.width(wp.name());
            int textX = sx + half + 2;
            if (textX + width > x + SIZE) textX = sx - half - 2 - width;
            graphics.text(mc.font, wp.name(), textX, sy - 4, 0xFFFFFFFF, true);
        }
    }

    private static void drawPlayer(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y) {
        double scale = (double) SIZE / CELLS;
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
