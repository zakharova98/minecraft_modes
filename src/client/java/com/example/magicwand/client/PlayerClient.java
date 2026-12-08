package com.example.magicwand.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.example.magicwand.client.map.MiniMapClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class PlayerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SkinManager.init();
        MiniMapClient.init();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("magicwand", "skins"));

        // Клавиша K - меню выбора скина
        KeyMapping skinMenuKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.magicwand.skin_menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (skinMenuKey.consumeClick()) {
                if (client.player != null) {
                    client.setScreenAndShow(new SkinSelectScreen());
                }
            }
        });
    }
}
