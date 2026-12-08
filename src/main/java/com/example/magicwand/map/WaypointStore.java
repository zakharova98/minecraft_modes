package com.example.magicwand.map;

import com.example.magicwand.building.Building;
import com.example.magicwand.building.BuildingSites;
import com.example.magicwand.building.Buildings;
import com.example.magicwand.network.WaypointSyncPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Общие метки мира: их видят все игроки. Хранятся в magicwand_waypoints.txt в папке мира
 * (id|dim|x|y|z|color|owner|name). К меткам игроков при рассылке добавляются постройки из каталога.
 */
public final class WaypointStore {
    public static final int COLORS = 8;
    private static final int MAX_NAME = 24;
    private static final int MAX_WAYPOINTS = 300;

    private static final List<Waypoint> USER = new ArrayList<>();
    private static final Set<UUID> KNOWN_ONLINE = new HashSet<>();
    private static MinecraftServer server;
    private static Path file;
    private static int nextId = 1;

    private WaypointStore() {}

    public static void initialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(WaypointStore::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            server = null;
            KNOWN_ONLINE.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(WaypointStore::tick);
    }

    private static void load(MinecraftServer s) {
        server = s;
        USER.clear();
        KNOWN_ONLINE.clear();
        nextId = 1;
        file = s.getWorldPath(LevelResource.ROOT).resolve("magicwand_waypoints.txt");
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] p = line.split("\\|", 8);
                if (p.length != 8) continue;
                try {
                    int id = Integer.parseInt(p[0]);
                    USER.add(new Waypoint(id, 0, p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]),
                            Integer.parseInt(p[4]), Integer.parseInt(p[5]), p[6], p[7]));
                    nextId = Math.max(nextId, id + 1);
                } catch (NumberFormatException ignored) {
                    // битую строку пропускаем
                }
            }
        } catch (IOException exception) {
            System.err.println("[magicwand] Не удалось загрузить метки: " + exception.getMessage());
        }
    }

    private static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Waypoint w : USER) {
            lines.add(w.id() + "|" + w.dimension() + "|" + w.x() + "|" + w.y() + "|" + w.z() + "|" + w.color()
                    + "|" + w.owner() + "|" + w.name());
        }
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            System.err.println("[magicwand] Не удалось сохранить метки: " + exception.getMessage());
        }
    }

    private static String clean(String text) {
        String result = text.replace('|', ' ').replace('\n', ' ').replace('\r', ' ').trim();
        return result.length() > MAX_NAME ? result.substring(0, MAX_NAME).trim() : result;
    }

    public static List<Waypoint> userWaypoints() {
        return List.copyOf(USER);
    }

    /** Добавляет метку. Возвращает её или null, если название пустое или меток слишком много. */
    public static Waypoint add(String dimension, BlockPos pos, int color, String owner, String name) {
        String cleaned = clean(name);
        if (cleaned.isEmpty() || USER.size() >= MAX_WAYPOINTS) return null;
        int safeColor = Math.floorMod(color, COLORS);
        Waypoint waypoint = new Waypoint(nextId++, 0, dimension, pos.getX(), pos.getY(), pos.getZ(), safeColor, clean(owner), cleaned);
        USER.add(waypoint);
        save();
        broadcast();
        return waypoint;
    }

    public static Waypoint remove(int id) {
        for (Waypoint w : USER) {
            if (w.id() == id) {
                USER.remove(w);
                save();
                broadcast();
                return w;
            }
        }
        return null;
    }

    private static String encode() {
        StringBuilder sb = new StringBuilder();
        for (Waypoint w : USER) append(sb, w);
        int index = 0;
        for (BuildingSites.Site site : BuildingSites.all()) {
            Building building = Buildings.byId(site.buildingId());
            if (building == null) continue;
            index++;
            BlockPos center = BuildingSites.centerOf(site);
            String name = building.name() + (site.stage() < building.stages()
                    ? " (" + site.stage() + "/" + building.stages() + ")" : "");
            append(sb, new Waypoint(-index, 1, site.dimension(), center.getX(), center.getY(), center.getZ(), 7, "", clean(name)));
        }
        return sb.toString();
    }

    private static void append(StringBuilder sb, Waypoint w) {
        sb.append(w.id()).append('|').append(w.kind()).append('|').append(w.dimension()).append('|')
                .append(w.x()).append('|').append(w.y()).append('|').append(w.z()).append('|')
                .append(w.color()).append('|').append(w.owner()).append('|').append(w.name()).append('\n');
    }

    /** Отправляет актуальный список всем игрокам. */
    public static void broadcast() {
        if (server == null) return;
        WaypointSyncPayload payload = new WaypointSyncPayload(encode());
        for (ServerPlayer player : PlayerLookup.all(server)) send(player, payload);
    }

    private static void send(ServerPlayer player, WaypointSyncPayload payload) {
        try {
            ServerPlayNetworking.send(player, payload);
        } catch (Exception exception) {
            System.err.println("[magicwand] Не удалось отправить метки игроку " + player.getUUID() + ": " + exception);
        }
    }

    private static void tick(MinecraftServer s) {
        Collection<ServerPlayer> players = PlayerLookup.all(s);
        Set<UUID> now = new HashSet<>();
        WaypointSyncPayload payload = null;
        for (ServerPlayer player : players) {
            now.add(player.getUUID());
            if (KNOWN_ONLINE.add(player.getUUID())) {
                if (payload == null) payload = new WaypointSyncPayload(encode());
                send(player, payload);
            }
        }
        KNOWN_ONLINE.retainAll(now);
    }
}
