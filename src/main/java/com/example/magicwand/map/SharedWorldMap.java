package com.example.magicwand.map;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Общая карта исследования мира.
 *
 * Все игроки одного сервера открывают общие чанки.
 * Открытия сохраняются в shared_explored_chunks.txt в папке сохранения мира.
 *
 * Сейчас это серверное хранилище открытия территорий; отображение карты в GUI
 * и отрисовка значков структур/игроков должны быть отдельным клиентским этапом.
 */
public final class SharedWorldMap {
    public static final int RADIUS_CHUNKS = 32;
    private static final long SCAN_INTERVAL_TICKS = 20L;
    private static final long SAVE_INTERVAL_TICKS = 200L;

    private static final Set<String> EXPLORED = ConcurrentHashMap.newKeySet();

    private static Path saveFile;
    private static boolean dirty;
    private static long ticksSinceScan;
    private static long ticksSinceSave;

    private SharedWorldMap() {}

    public static void initialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(SharedWorldMap::load);
        ServerTickEvents.END_SERVER_TICK.register(SharedWorldMap::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(SharedWorldMap::save);
    }

    private static void load(MinecraftServer server) {
        EXPLORED.clear();
        saveFile = server.getWorldPath(LevelResource.ROOT).resolve("shared_explored_chunks.txt");
        dirty = false;
        ticksSinceScan = 0;
        ticksSinceSave = 0;

        if (!Files.exists(saveFile)) return;

        try {
            for (String line : Files.readAllLines(saveFile, StandardCharsets.UTF_8)) {
                String value = line.trim();
                if (!value.isEmpty() && !value.startsWith("#")) {
                    EXPLORED.add(value);
                }
            }
        } catch (IOException exception) {
            System.err.println("[magicwand] Не удалось загрузить общую карту: " + exception.getMessage());
        }
    }

    private static void tick(MinecraftServer server) {
        ticksSinceScan++;
        ticksSinceSave++;

        if (ticksSinceScan >= SCAN_INTERVAL_TICKS) {
            ticksSinceScan = 0;
            for (ServerLevel level : server.getAllLevels()) {
                String dimension = level.dimension().toString();
                for (ServerPlayer player : level.players()) {
                    int centerX = player.chunkPosition().x();
                    int centerZ = player.chunkPosition().z();

                    // Квадрат 65x65 чанков: 32 чанка в каждую сторону.
                    for (int dx = -RADIUS_CHUNKS; dx <= RADIUS_CHUNKS; dx++) {
                        for (int dz = -RADIUS_CHUNKS; dz <= RADIUS_CHUNKS; dz++) {
                            String key = key(dimension, centerX + dx, centerZ + dz);
                            if (EXPLORED.add(key)) dirty = true;
                        }
                    }
                }
            }
        }

        if (dirty && ticksSinceSave >= SAVE_INTERVAL_TICKS) {
            ticksSinceSave = 0;
            save(server);
        }
    }

    private static String key(String dimension, int chunkX, int chunkZ) {
        return dimension + "|" + chunkX + "|" + chunkZ;
    }

    /** Проверяет, открыт ли указанный чанк на общей карте. */
    public static boolean isExplored(String dimension, int chunkX, int chunkZ) {
        return EXPLORED.contains(key(dimension, chunkX, chunkZ));
    }

    /** Количество открытых чанков во всех измерениях. */
    public static int exploredChunkCount() {
        return EXPLORED.size();
    }

    private static void save(MinecraftServer server) {
        if (saveFile == null || !dirty) return;
        try {
            Path parent = saveFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.write(saveFile, EXPLORED.stream().sorted().toList(), StandardCharsets.UTF_8);
            dirty = false;
        } catch (IOException exception) {
            System.err.println("[magicwand] Не удалось сохранить общую карту: " + exception.getMessage());
        }
    }
}
