package com.example.magicwand.client;

import com.example.magicwand.network.SkinSyncPayload;
import com.example.magicwand.network.SkinUploadPayload;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Клиент: принимает скины от сервера и отправляет на сервер выбранный скин.
 *
 * Скины - любые PNG 64x64 в папке config/magicwand/. Выбрать один можно прямо
 * в игре (клавиша K). Выбранный файл можно перерисовывать и заменять в любой момент:
 * изменения подхватываются примерно за секунду.
 */
public class SkinManager {

    public record Skin(Identifier id, boolean slim) {}

    private static final String DEFAULT_SKIN = "player_skin.png";

    private static final Map<UUID, Skin> SKINS = new ConcurrentHashMap<>();

    private static Path skinDir;
    private static Path selectionFile;
    private static String selected = DEFAULT_SKIN;

    private static String lastSeen = null;   // "размер:время изменения" последней отправленной версии
    private static boolean inWorld = false;
    private static int tickCounter = 0;

    public static void init() {
        skinDir = FabricLoader.getInstance().getConfigDir().resolve("magicwand");
        selectionFile = skinDir.resolve("selected_skin.txt");
        try {
            Files.createDirectories(skinDir);
            if (Files.exists(selectionFile)) {
                String name = Files.readString(selectionFile, StandardCharsets.UTF_8).trim();
                if (isValidName(name)) selected = name;
            }
        } catch (IOException ignored) {
            // не критично - останется скин по умолчанию
        }

        ClientPlayNetworking.registerGlobalReceiver(SkinSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> apply(context.client(), payload)));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            SKINS.clear();
            lastSeen = null;
            inWorld = false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(SkinManager::tick);
    }

    /** Скин игрока или null, если рисовать надо стандартный. */
    public static Skin get(UUID uuid) {
        return SKINS.get(uuid);
    }

    // ---------- выбор скина ----------

    /** Имена всех PNG-файлов в config/magicwand/. */
    public static List<String> listSkins() {
        try (Stream<Path> files = Files.list(skinDir)) {
            return files.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase().endsWith(".png"))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public static Path skinPath(String fileName) {
        return skinDir.resolve(fileName);
    }

    public static String selected() {
        return selected;
    }

    /** Выбирает скин из списка; он отправится на сервер в течение секунды. */
    public static void select(String fileName) {
        if (!isValidName(fileName)) return;
        selected = fileName;
        lastSeen = null;
        try {
            Files.writeString(selectionFile, fileName, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // выбор всё равно действует до закрытия игры
        }
    }

    private static boolean isValidName(String name) {
        return name != null && !name.isEmpty()
                && name.toLowerCase().endsWith(".png")
                && Path.of(name).getFileName().toString().equals(name);
    }

    // ---------- приём ----------

    private static void apply(Minecraft client, SkinSyncPayload payload) {
        UUID uuid = payload.playerUuid();
        if (payload.png().length == 0) {
            SKINS.remove(uuid);
            return;
        }
        try {
            NativeImage image = NativeImage.read(new ByteArrayInputStream(payload.png()));
            Identifier textureId = Identifier.fromNamespaceAndPath("magicwand", "skins/" + uuid);
            DynamicTexture texture = new DynamicTexture(() -> "skin_" + uuid, image);
            client.getTextureManager().register(textureId, texture);
            SKINS.put(uuid, new Skin(textureId, payload.slim()));
        } catch (IOException e) {
            System.err.println("[magicwand] Не удалось прочитать скин " + uuid + ": " + e);
        }
    }

    // ---------- отправка выбранного файла ----------

    private static void tick(Minecraft client) {
        if (client.player == null) {
            inWorld = false;
            return;
        }
        if (!inWorld) {          // только что зашли в мир - отправим скин заново
            inWorld = true;
            lastSeen = null;
            tickCounter = 0;
        }
        if (++tickCounter % 20 != 0) return;   // раз в секунду
        if (!ClientPlayNetworking.canSend(SkinUploadPayload.TYPE)) return;   // сервер без мода

        try {
            Path skinFile = skinDir.resolve(selected);
            if (!Files.exists(skinFile)) return;
            String stamp = selected + ":" + Files.size(skinFile) + ":" + Files.getLastModifiedTime(skinFile).toMillis();
            if (stamp.equals(lastSeen)) return;
            lastSeen = stamp;   // запоминаем сразу, чтобы битый файл не ругался каждую секунду

            SkinImageProcessor.Result result = SkinImageProcessor.process(skinFile);
            ClientPlayNetworking.send(new SkinUploadPayload(result.detectedSlim(), result.png()));
            client.player.sendSystemMessage(Component.literal("§a[Скин] " + selected
                    + (result.detectedSlim() ? " §7(тонкие руки, Алекс)" : " §7(обычные руки, Стив)")));
        } catch (IOException e) {
            client.player.sendSystemMessage(Component.literal("§c[Скин] " + e.getMessage()));
        }
    }
}
