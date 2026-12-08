package com.example.magicwand.client.map;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Точка входа карты: мини-карта в углу, приём меток и клавиша M для меню. */
public final class MiniMapClient {
    private MiniMapClient() {}

    public static void init() {
        MapSettings.load();
        ClientWaypoints.init();
        MiniMap.init();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("magicwand", "map"));
        KeyMapping mapKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.magicwand.map_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, category));

        KeyMapping toggleKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.magicwand.map_toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                MapSettings.toggleVisible();
            }
            while (mapKey.consumeClick()) {
                if (client.player != null && client.gui.screen() == null) {
                    client.setScreenAndShow(new MapScreen());
                }
            }
        });
    }
}
