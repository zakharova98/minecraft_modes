package com.example.magicwand.client.map;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Настройки мини-карты. Игра не ставится на паузу, поэтому изменения сразу видны на самой карте за окном.
 */
public class MapSettingsScreen extends Screen {

    private final Screen parent;

    public MapSettingsScreen(Screen parent) {
        super(Component.literal("Настройки карты"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = this.height / 2 - 100;

        Component heading = Component.literal("Настройки карты");
        this.addRenderableOnly(new StringWidget(cx - this.font.width(heading) / 2, top - 4, heading, this.font));

        // Показать / скрыть
        this.addRenderableWidget(Button.builder(
                Component.literal("Карта: " + (MapSettings.isVisible() ? "показана" : "скрыта")),
                button -> {
                    MapSettings.toggleVisible();
                    this.rebuildWidgets();
                }).bounds(cx - 100, top + 14, 200, 20).build());

        // Размер квадрата
        addStepper(cx, top + 42, "Размер: " + MapSettings.size(),
                MapSettings.canShrink(), MapSettings.canGrow(),
                () -> MapSettings.changeSize(-1), () -> MapSettings.changeSize(1));

        // Охват (сколько блоков видно): минус = ближе, плюс = дальше
        addStepper(cx, top + 68, "Охват: " + MapSettings.cells() + " блоков",
                MapSettings.canZoomIn(), MapSettings.canZoomOut(),
                () -> MapSettings.changeZoom(-1), () -> MapSettings.changeZoom(1));

        // Угол экрана
        this.addRenderableWidget(Button.builder(
                Component.literal("Положение: " + MapSettings.corner().title),
                button -> {
                    MapSettings.nextCorner();
                    this.rebuildWidgets();
                }).bounds(cx - 100, top + 96, 200, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Координаты: " + (MapSettings.showCoordinates() ? "вкл" : "выкл")),
                button -> {
                    MapSettings.toggleCoordinates();
                    this.rebuildWidgets();
                }).bounds(cx - 100, top + 122, 200, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Подписи меток: " + (MapSettings.showLabels() ? "вкл" : "выкл")),
                button -> {
                    MapSettings.toggleLabels();
                    this.rebuildWidgets();
                }).bounds(cx - 100, top + 148, 200, 20).build());

        Component hint = Component.literal("Охват: «−» ближе, «+» дальше. Клавиша скрытия - в настройках управления.");
        this.addRenderableOnly(new StringWidget(cx - this.font.width(hint) / 2, top + 176, hint, this.font));

        this.addRenderableWidget(Button.builder(Component.literal("Сбросить"), button -> {
            MapSettings.reset();
            this.rebuildWidgets();
        }).bounds(cx - 100, top + 192, 98, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Готово"), button -> this.onClose())
                .bounds(cx + 2, top + 192, 98, 20).build());
    }

    /** Ряд "[−] текст [+]". */
    private void addStepper(int cx, int y, String text, boolean canMinus, boolean canPlus, Runnable minus, Runnable plus) {
        Button minusButton = Button.builder(Component.literal("-"), button -> {
            minus.run();
            this.rebuildWidgets();
        }).bounds(cx - 100, y, 30, 20).build();
        minusButton.active = canMinus;
        this.addRenderableWidget(minusButton);

        Button plusButton = Button.builder(Component.literal("+"), button -> {
            plus.run();
            this.rebuildWidgets();
        }).bounds(cx + 70, y, 30, 20).build();
        plusButton.active = canPlus;
        this.addRenderableWidget(plusButton);

        Component label = Component.literal(text);
        this.addRenderableOnly(new StringWidget(cx - this.font.width(label) / 2, y + 6, label, this.font));
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
