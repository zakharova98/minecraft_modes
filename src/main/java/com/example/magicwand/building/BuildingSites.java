package com.example.magicwand.building;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Список строек мира: где какая постройка начата, куда она смотрит и сколько этапов готово.
 * Хранится в magicwand_buildings.txt в папке мира: dim|x|y|z|facing|id|stage.
 */
public final class BuildingSites {
    public record Site(String dimension, BlockPos origin, Direction facing, String buildingId, int stage) {}

    private static final List<Site> SITES = new ArrayList<>();
    private static Path file;

    private BuildingSites() {}

    public static void initialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(BuildingSites::load);
    }

    private static String facingName(Direction direction) {
        return switch (direction) {
            case NORTH -> "north";
            case EAST -> "east";
            case WEST -> "west";
            default -> "south";
        };
    }

    private static Direction parseDirection(String name) {
        return switch (name) {
            case "north" -> Direction.NORTH;
            case "east" -> Direction.EAST;
            case "west" -> Direction.WEST;
            default -> Direction.SOUTH;
        };
    }

    private static void load(MinecraftServer server) {
        SITES.clear();
        file = server.getWorldPath(LevelResource.ROOT).resolve("magicwand_buildings.txt");
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] p = line.trim().split("\\|");
                if (p.length != 7) continue;
                try {
                    SITES.add(new Site(p[0],
                            new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])),
                            parseDirection(p[4]), p[5], Integer.parseInt(p[6])));
                } catch (NumberFormatException ignored) {
                    // битую строку пропускаем
                }
            }
        } catch (IOException exception) {
            System.err.println("[magicwand] Не удалось загрузить список построек: " + exception.getMessage());
        }
    }

    private static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Site s : SITES) {
            lines.add(s.dimension() + "|" + s.origin().getX() + "|" + s.origin().getY() + "|" + s.origin().getZ()
                    + "|" + facingName(s.facing()) + "|" + s.buildingId() + "|" + s.stage());
        }
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[magicwand] Не удалось сохранить список построек: " + exception.getMessage());
        }
    }

    /** Габариты в мире: {minX, minY, minZ, maxX, maxY, maxZ}. Низ на 1 блок ниже нулевой точки (земля). */
    private static int[] box(Building building, BlockPos origin, Direction facing) {
        BlockPos a = BuildingPlacer.toWorld(origin, facing, 0, 0, 0);
        BlockPos b = BuildingPlacer.toWorld(origin, facing, building.width() - 1, 0, building.length() - 1);
        return new int[]{
                Math.min(a.getX(), b.getX()), origin.getY() - 1, Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), origin.getY() + building.height() - 1, Math.max(a.getZ(), b.getZ())};
    }

    /** Начатая постройка, внутри габаритов которой находится блок. */
    public static Site findContaining(String dimension, BlockPos pos) {
        for (Site s : SITES) {
            if (!s.dimension().equals(dimension)) continue;
            Building building = Buildings.byId(s.buildingId());
            if (building == null) continue;
            int[] bx = box(building, s.origin(), s.facing());
            if (pos.getX() >= bx[0] && pos.getX() <= bx[3] && pos.getY() >= bx[1] && pos.getY() <= bx[4]
                    && pos.getZ() >= bx[2] && pos.getZ() <= bx[5]) {
                return s;
            }
        }
        return null;
    }

    /** Пересекается ли новая постройка с уже начатыми. */
    public static boolean overlaps(String dimension, Building building, BlockPos origin, Direction facing) {
        int[] n = box(building, origin, facing);
        for (Site s : SITES) {
            if (!s.dimension().equals(dimension)) continue;
            Building other = Buildings.byId(s.buildingId());
            if (other == null) continue;
            int[] o = box(other, s.origin(), s.facing());
            if (n[0] <= o[3] && n[3] >= o[0] && n[1] <= o[4] && n[4] >= o[1] && n[2] <= o[5] && n[5] >= o[2]) {
                return true;
            }
        }
        return false;
    }

    public static List<Site> all() {
        return List.copyOf(SITES);
    }

    /** Центр постройки в мире (на уровне земли). */
    public static BlockPos centerOf(Site site) {
        Building building = Buildings.byId(site.buildingId());
        if (building == null) return site.origin();
        return BuildingPlacer.toWorld(site.origin(), site.facing(), building.width() / 2, 0, building.length() / 2);
    }

    /** Записывает: постройка в этой точке дошла до этапа stage. */
    public static void record(String dimension, BlockPos origin, Direction facing, String buildingId, int stage) {
        SITES.removeIf(s -> s.dimension().equals(dimension) && s.origin().equals(origin));
        SITES.add(new Site(dimension, origin, facing, buildingId, stage));
        save();
        com.example.magicwand.map.WaypointStore.broadcast();
    }
}
