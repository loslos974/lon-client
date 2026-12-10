package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Short status popup. Client feedback stays off the chat. */
public final class Notice {
    private static final List<Item> ITEMS = new ArrayList<>();
    private static final List<Banner> BANNERS = new ArrayList<>();

    private Notice() {
    }

    public static void show(String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        synchronized (ITEMS) {
            ITEMS.add(new Item(text, System.nanoTime()));
            while (ITEMS.size() > 4) {
                ITEMS.remove(0);
            }
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(GuiSounds::ding);
        }
    }

    public static void render(GuiGraphicsExtractor graphics) {
        long now = System.nanoTime();
        Minecraft client = Minecraft.getInstance();
        if (client.font == null) {
            return;
        }
        Item[] view;
        synchronized (ITEMS) {
            ITEMS.removeIf(item -> (now - item.born) > 3_200_000_000L);
            view = ITEMS.toArray(Item[]::new);
        }
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int row = client.font.lineHeight + 12;
        int y = 12;
        boolean motion = ClientPreferences.anim("fade");
        for (Item item : view) {
            float age = (now - item.born) / 1_000_000_000.0F;
            float enter = motion ? GuiMotion.easeOut(age / 0.22F) : 1.0F;
            float leave = motion ? GuiMotion.cream((age - 2.84F) / 0.36F) : 0.0F;
            float shown = enter * (1.0F - leave);
            String label = client.font.plainSubstrByWidth(item.text, Math.max(0, screenWidth - 44));
            int width = client.font.width(label) + 22;
            int restX = screenWidth - 12 - width;
            int x = restX + Math.round((1.0F - shown) * 14.0F);
            int alpha = Math.round(shown * 255.0F);
            if (alpha > 0) {
                StudioUi.hud(graphics, x, y, width, row, ClickGuiScreen.styleAccent(), shown);
                if (alpha >= 8) {
                    graphics.text(client.font, label, x + 11, y + 6,
                        (alpha << 24) | (StudioUi.TEXT & 0xFFFFFF), false);
                }
            }
            y += row + 6;
        }
    }

    /** HUD-style card over the other HUD pieces. Plays the apple ding and stays on top. */
    public static void banner(String title, String body) {
        if (title == null || title.isBlank()) {
            return;
        }
        synchronized (BANNERS) {
            BANNERS.add(new Banner(title, body == null ? "" : body, System.nanoTime()));
            while (BANNERS.size() > 3) {
                BANNERS.remove(0);
            }
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(GuiSounds::ding);
        }
    }

    public static void renderBanners(GuiGraphicsExtractor graphics) {
        long now = System.nanoTime();
        Minecraft client = Minecraft.getInstance();
        if (client.font == null) {
            return;
        }
        Banner[] view;
        synchronized (BANNERS) {
            BANNERS.removeIf(item -> (now - item.born) > 3_400_000_000L);
            view = BANNERS.toArray(Banner[]::new);
        }
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int width = Math.min(300, screenWidth - 24);
        int height = 52;
        int y = 10;
        for (Banner banner : view) {
            float age = (now - banner.born) / 1_000_000_000.0F;
            float enter = GuiMotion.cream(age / 0.32F);
            float leave = age > 2.7F ? GuiMotion.cream((age - 2.7F) / 0.4F) : 0.0F;
            float shown = enter * (1.0F - leave);
            int drop = Math.round((1.0F - shown) * -(height + 18));
            int x = (screenWidth - width) / 2;
            int top = y + drop;
            ClickGuiScreen.drawStyledPlate(graphics, x, top, width, height, ClickGuiScreen.styleAccent());
            graphics.text(client.font, banner.title, x + 12, top + 10, ClickGuiScreen.hudTextColor(), true);
            graphics.text(client.font, banner.body, x + 12, top + 28, ClickGuiScreen.hudTextColor(), false);
            y += height + 8;
        }
    }

    private static final class Item {
        private final String text;
        private final long born;

        private Item(String text, long born) {
            this.text = text;
            this.born = born;
        }
    }

    private static final class Banner {
        private final String title;
        private final String body;
        private final long born;

        private Banner(String title, String body, long born) {
            this.title = title;
            this.body = body;
            this.born = born;
        }
    }
}
