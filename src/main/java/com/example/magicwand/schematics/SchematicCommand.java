package com.example.magicwand.schematics;

import com.example.magicwand.building.Building;
import com.example.magicwand.building.BuildingPlacer;
import com.example.magicwand.building.Buildings;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Команды каталога: /schematics, /schematics select <id>, /schematics info [id]. */
public final class SchematicCommand {
    private SchematicCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("schematics")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            player.sendSystemMessage(Component.literal("§6[Каталог построек]"));
                            for (Building b : Buildings.all()) {
                                String marker = b.id().equals(SchematicCatalog.selectedId(player)) ? " §a(выбрана)" : "";
                                player.sendSystemMessage(Component.literal("§e- " + b.id() + " §7— " + b.name()
                                        + " (" + b.width() + "x" + b.length() + "x" + b.height() + ", этапов: " + b.stages() + ")" + marker));
                            }
                            player.sendSystemMessage(Component.literal("§7Выбрать: /schematics select <id>, материалы: /schematics info [id]"));
                            player.sendSystemMessage(Component.literal("§7Или листай каталог правым кликом по воздуху с чертежом (Shift — назад)."));
                            return Buildings.all().size();
                        })
                        .then(Commands.literal("select")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            String id = StringArgumentType.getString(ctx, "id");
                                            if (!SchematicCatalog.select(player, id)) {
                                                player.sendSystemMessage(Component.literal("§c[Каталог] Нет постройки " + id + ". Список: /schematics"));
                                                return 0;
                                            }
                                            player.sendSystemMessage(Component.literal("§a[Каталог] Выбрана: " + SchematicCatalog.displayName(id)));
                                            return 1;
                                        })))
                        .then(Commands.literal("info")
                                .executes(ctx -> info(ctx.getSource().getPlayerOrException(), null))
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> info(ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "id")))))
                ));
    }

    private static int info(ServerPlayer player, String id) {
        Building building = id == null ? SchematicCatalog.selected(player) : Buildings.byId(id);
        if (building == null) {
            player.sendSystemMessage(Component.literal("§c[Каталог] Нет постройки " + id + ". Список: /schematics"));
            return 0;
        }
        player.sendSystemMessage(Component.literal("§6" + building.name() + " §7— " + building.description()));
        for (int stage = 1; stage <= building.stages(); stage++) {
            player.sendSystemMessage(Component.literal("§eЭтап " + stage + "/" + building.stages() + ": " + building.stageNames()[stage - 1]));
            for (String line : BuildingPlacer.costLines(building, stage)) {
                player.sendSystemMessage(Component.literal("§7" + line));
            }
        }
        return 1;
    }
}
