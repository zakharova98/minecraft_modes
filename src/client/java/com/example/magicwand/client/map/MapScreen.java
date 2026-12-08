package com.example.magicwand.client.map;

import com.example.magicwand.map.Waypoint;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Меню карты (клавиша M): добавить общую метку с названием, посмотреть и удалить метки. */
public class MapScreen extends Screen {
    private static final int PER_PAGE = 6;

    private int page = 0;
    private int colorIndex = 0;
    private String nameValue = "";
    private int shownVersion = -1;
    private EditBox nameBox;

    public MapScreen() {
        super(Component.literal("Карта и метки"));
    }

    @Override
    protected void init() {
        shownVersion = ClientWaypoints.version();
        int cx = this.width / 2;
        int top = this.height / 2 - 105;

        Component heading = Component.literal("Карта и общие метки");
        this.addRenderableOnly(new StringWidget(cx - this.font.width(heading) / 2, top - 4, heading, this.font));

        nameBox = new EditBox(this.font, cx - 150, top + 14, 300, 20, Component.literal("Название метки"));
        nameBox.setMaxLength(24);
        nameBox.setHint(Component.literal("Название метки (где ты стоишь)"));
        nameBox.setValue(nameValue);
        this.addRenderableWidget(nameBox);

        this.addRenderableWidget(Button.builder(
                Component.literal("Цвет: " + MapColors.NAMES[colorIndex]),
                button -> {
                    nameValue = nameBox.getValue();
                    colorIndex = (colorIndex + 1) % MapColors.NAMES.length;
                    this.rebuildWidgets();
                }).bounds(cx - 150, top + 38, 140, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Добавить метку здесь"),
                button -> addWaypoint()).bounds(cx - 6, top + 38, 156, 20).build());

        List<Waypoint> all = ClientWaypoints.all();
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;

        if (all.isEmpty()) {
            Component hint = Component.literal("Меток пока нет. Введи название и нажми «Добавить».");
            this.addRenderableOnly(new StringWidget(cx - this.font.width(hint) / 2, top + 90, hint, this.font));
        }

        int rowTop = top + 66;
        int from = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < all.size(); i++) {
            Waypoint wp = all.get(from + i);
            int rowY = rowTop + i * 22;
            String prefix = wp.kind() == 1 ? "[постройка] " : "";
            String label = prefix + wp.name() + "  (" + wp.x() + ", " + wp.y() + ", " + wp.z() + ")";
            if (label.length() > 44) label = label.substring(0, 43) + "…";
            this.addRenderableOnly(new StringWidget(cx - 150, rowY + 6, Component.literal(label), this.font));
            if (wp.kind() == 0) {
                int id = wp.id();
                this.addRenderableWidget(Button.builder(Component.literal("Удалить"), button -> removeWaypoint(id))
                        .bounds(cx + 90, rowY, 60, 20).build());
            }
        }

        int navY = rowTop + PER_PAGE * 22 + 4;
        if (pages > 1) {
            Button prev = Button.builder(Component.literal("<"), button -> {
                nameValue = nameBox.getValue();
                page--;
                this.rebuildWidgets();
            }).bounds(cx - 150, navY, 20, 20).build();
            prev.active = page > 0;
            this.addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), button -> {
                nameValue = nameBox.getValue();
                page++;
                this.rebuildWidgets();
            }).bounds(cx + 130, navY, 20, 20).build();
            next.active = page < pages - 1;
            this.addRenderableWidget(next);

            Component pageText = Component.literal((page + 1) + " / " + pages);
            this.addRenderableOnly(new StringWidget(cx - this.font.width(pageText) / 2, navY + 6, pageText, this.font));
        }

        this.addRenderableWidget(Button.builder(Component.literal("Настройки карты"), button -> {
            if (this.minecraft != null) this.minecraft.setScreenAndShow(new MapSettingsScreen(this));
        }).bounds(cx - 150, navY + 26, 146, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> this.onClose())
                .bounds(cx + 4, navY + 26, 146, 20).build());
    }

    private void addWaypoint() {
        String name = nameBox.getValue().trim();
        if (name.isEmpty() || this.minecraft == null || this.minecraft.player == null) return;
        this.minecraft.player.connection.sendCommand("waypoint add " + colorIndex + " " + name);
        nameValue = "";
        nameBox.setValue("");
    }

    private void removeWaypoint(int id) {
        if (this.minecraft == null || this.minecraft.player == null) return;
        nameValue = nameBox.getValue();
        this.minecraft.player.connection.sendCommand("waypoint remove " + id);
    }

    @Override
    public void tick() {
        super.tick();
        // Пришёл новый список от сервера (метку добавили или удалили) - перестроить меню.
        if (shownVersion != ClientWaypoints.version()) {
            nameValue = nameBox != null ? nameBox.getValue() : nameValue;
            this.rebuildWidgets();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
