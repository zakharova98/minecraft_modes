package com.example.magicwand.command;

import com.example.magicwand.skin.SkinServer;
import com.example.magicwand.skin.SkinStore;
import com.example.magicwand.skin.SkinStore.Entry;
import com.example.magicwand.skin.SkinStore.ModelPref;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /skin model auto|slim|wide, /skin info, /skin reset */
public class SkinCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("skin")
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "§e[Скин] §f/skin model auto|slim|wide§7, §f/skin info§7, §f/skin reset\n"
                                            + "§7Файл скина: config/magicwand/player_skin.png (64x64)"), false);
                            return 1;
                        })
                        .then(Commands.literal("model")
                                .then(Commands.literal("auto").executes(ctx -> setModel(ctx.getSource().getPlayerOrException(), ModelPref.AUTO, "по файлу скина")))
                                .then(Commands.literal("slim").executes(ctx -> setModel(ctx.getSource().getPlayerOrException(), ModelPref.SLIM, "тонкие (Алекс)")))
                                .then(Commands.literal("wide").executes(ctx -> setModel(ctx.getSource().getPlayerOrException(), ModelPref.WIDE, "обычные (Стив)"))))
                        .then(Commands.literal("info").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            Entry e = SkinStore.get(p.getUUID());
                            String text;
                            if (e == null || !e.hasSkin()) {
                                text = "§e[Скин] §fНа сервере нет вашего скина.";
                            } else {
                                text = "§e[Скин] §fСкин сохранён, руки: " + (e.slim() ? "тонкие" : "обычные")
                                        + " (режим: " + e.pref().name().toLowerCase() + ")";
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal(text), false);
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            SkinServer.reset(ctx.getSource().getServer(), p.getUUID());
                            ctx.getSource().sendSuccess(() -> Component.literal("§a[Скин] Ваш скин убран."), false);
                            return 1;
                        }))
                ));
    }

    private static int setModel(ServerPlayer player, ModelPref pref, String label) {
        SkinServer.setPref(player.level().getServer(), player.getUUID(), pref);
        player.sendSystemMessage(Component.literal("§a[Скин] Руки: " + label));
        return 1;
    }
}
