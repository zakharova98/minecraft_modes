package com.example.magicwand.client.map;

import com.example.magicwand.map.Waypoint;
import com.example.magicwand.network.WaypointSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.List;

/** Клиентская копия общих меток и построек, пришедшая от сервера. */
public final class ClientWaypoints {
    private static volatile List<Waypoint> list = List.of();
    private static volatile int version = 0;

    private ClientWaypoints() {}

    public static List<Waypoint> all() {
        return list;
    }

    /** Растёт при каждом обновлении списка: экран меню по нему узнаёт, что пора перерисоваться. */
    public static int version() {
        return version;
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(WaypointSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> set(parse(payload.text()))));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> set(List.of()));
    }

    private static void set(List<Waypoint> value) {
        list = value;
        version++;
    }

    private static List<Waypoint> parse(String text) {
        List<Waypoint> result = new ArrayList<>();
        for (String line : text.split("\n")) {
            String[] p = line.split("\\|", 9);
            if (p.length != 9) continue;
            try {
                result.add(new Waypoint(Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2],
                        Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]),
                        Integer.parseInt(p[6]), p[7], p[8]));
            } catch (NumberFormatException ignored) {
                // битую строку пропускаем
            }
        }
        return List.copyOf(result);
    }
}
