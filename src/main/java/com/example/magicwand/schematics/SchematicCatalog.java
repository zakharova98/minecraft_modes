package com.example.magicwand.schematics;

import com.example.magicwand.building.Building;
import com.example.magicwand.building.Buildings;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Каталог построек: выбор хранится отдельно для каждого игрока. Сами постройки - в Buildings. */
public final class SchematicCatalog {
    private static final Map<UUID, String> SELECTIONS = new ConcurrentHashMap<>();

    private SchematicCatalog() {}

    /** Оставлено для совместимости: файлы больше не нужны, список строится из кода. */
    public static void initialize() {}

    public static String selectedId(ServerPlayer player) {
        return SELECTIONS.getOrDefault(player.getUUID(), Buildings.first().id());
    }

    public static Building selected(ServerPlayer player) {
        Building building = Buildings.byId(selectedId(player));
        return building != null ? building : Buildings.first();
    }

    public static boolean select(ServerPlayer player, String id) {
        if (Buildings.byId(id) == null) return false;
        SELECTIONS.put(player.getUUID(), id);
        return true;
    }

    /** Листает каталог вперёд (delta = 1) или назад (delta = -1) и возвращает выбранную постройку. */
    public static Building cycle(ServerPlayer player, int delta) {
        List<Building> all = Buildings.all();
        int index = all.indexOf(selected(player));
        int next = Math.floorMod(index + delta, all.size());
        Building building = all.get(next);
        SELECTIONS.put(player.getUUID(), building.id());
        return building;
    }

    public static List<String> listIds() {
        return Buildings.all().stream().map(Building::id).toList();
    }

    public static String displayName(String id) {
        Building building = Buildings.byId(id);
        return building != null ? building.name() : id;
    }
}
