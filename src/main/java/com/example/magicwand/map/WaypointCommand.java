package com.example.magicwand.map;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /waypoint add <цвет 0-7> <название>, /waypoint remove <id>, /waypoint list.
 * Метки общие: их видят все игроки на мини-карте.
 */
public final class WaypointCommand {
    private WaypointCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("waypoint")
                        .then(Commands.literal("add")
                                .then(Commands.argument("color", IntegerArgumentType.integer(0, WaypointStore.COLORS - 1))
                                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    Waypoint added = WaypointStore.add(
                                                            player.level().dimension().toString(),
                                                            player.blockPosition(),
                                                            IntegerArgumentType.getInteger(ctx, "color"),
                                                            player.getName().getString(),
                                                            StringArgumentType.getString(ctx, "name"));
                                                    if (added == null) {
                                                        player.sendSystemMessage(Component.literal("§c[Карта] Нужно непустое название (и не больше 300 меток)."));
                                                        return 0;
                                                    }
                                                    player.sendSystemMessage(Component.literal("§a[Карта] Метка «" + added.name() + "» добавлена (id " + added.id() + ")."));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("id", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            Waypoint removed = WaypointStore.remove(IntegerArgumentType.getInteger(ctx, "id"));
                                            if (removed == null) {
                                                player.sendSystemMessage(Component.literal("§c[Карта] Метки с таким id нет."));
                                                return 0;
                                            }
                                            player.sendSystemMessage(Component.literal("§a[Карта] Метка «" + removed.name() + "» удалена."));
                                            return 1;
                                        })))
                        .then(Commands.literal("list")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var all = WaypointStore.userWaypoints();
                                    player.sendSystemMessage(Component.literal("§6[Карта] Меток: " + all.size()));
                                    for (Waypoint w : all) {
                                        player.sendSystemMessage(Component.literal("§e#" + w.id() + " §f" + w.name()
                                                + " §7(" + w.x() + ", " + w.y() + ", " + w.z() + "), " + w.owner()));
                                    }
                                    return all.size();
                                }))));
    }
}
