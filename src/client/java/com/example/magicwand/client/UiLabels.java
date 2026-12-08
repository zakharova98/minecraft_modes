package com.example.magicwand.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;

/**
 * Подпись на экране в нужной точке.
 * Конструктор StringWidget принимает ширину и высоту, а не координаты, поэтому без setPosition
 * подпись оказывается в левом верхнем углу экрана и обрезается.
 */
public final class UiLabels {
    private UiLabels() {}

    public static StringWidget label(Font font, int x, int y, Component text) {
        StringWidget widget = new StringWidget(font.width(text) + 2, 9, text, font);
        widget.setPosition(x, y);
        return widget;
    }
}
