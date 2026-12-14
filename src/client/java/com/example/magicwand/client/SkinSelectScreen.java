package com.example.magicwand.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Меню выбора скина: все PNG из config/magicwand/. */
public class SkinSelectScreen extends Screen {

    private static final int PER_PAGE = 6;

    private int page = 0;

    public SkinSelectScreen() {
        super(Component.literal("Выбор скина"));
    }

    @Override
    protected void init() {
        List<String> skins = SkinManager.listSkins();
        int pages = Math.max(1, (skins.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;

        int cx = this.width / 2;
        int top = this.height / 2 - 80;

        Component heading = Component.literal("Выбор скина");
        this.addRenderableOnly(new StringWidget(cx - this.font.width(heading) / 2, top - 20, heading, this.font));

        if (skins.isEmpty()) {
            Component hint = Component.literal("Положите PNG 64x64 в config/magicwand/");
            this.addRenderableOnly(new StringWidget(cx - this.font.width(hint) / 2, top + 20, hint, this.font));
        }

        String current = SkinManager.selected();
        int from = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < skins.size(); i++) {
            String fileName = skins.get(from + i);
            String shown = fileName.substring(0, fileName.length() - 4);
            if (shown.length() > 22) shown = shown.substring(0, 21) + "…";
            Boolean slim = SkinImageProcessor.detectSlim(SkinManager.skinPath(fileName));
            if (slim != null) shown += slim ? " [Алекс]" : " [Стив]";
            Component label = Component.literal(fileName.equals(current) ? "> " + shown + " <" : shown);

            this.addRenderableWidget(Button.builder(label, button -> {
                SkinManager.select(fileName);
                this.rebuildWidgets();
            }).bounds(cx - 100, top + i * 24, 200, 20).build());
        }

        int navY = top + PER_PAGE * 24 + 4;
        if (pages > 1) {
            Button prev = Button.builder(Component.literal("<"), button -> {
                page--;
                this.rebuildWidgets();
            }).bounds(cx - 100, navY, 20, 20).build();
            prev.active = page > 0;
            this.addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), button -> {
                page++;
                this.rebuildWidgets();
            }).bounds(cx + 80, navY, 20, 20).build();
            next.active = page < pages - 1;
            this.addRenderableWidget(next);

            Component pageText = Component.literal((page + 1) + " / " + pages);
            this.addRenderableOnly(new StringWidget(cx - this.font.width(pageText) / 2, navY + 6, pageText, this.font));
        }

        this.addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> this.onClose())
                .bounds(cx - 50, navY + 28, 100, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
