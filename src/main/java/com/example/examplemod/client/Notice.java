package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import com.example.examplemod.client.cosmetic.NoticeIcons;

import java.util.ArrayList;
import java.util.List;

/**
 * Short status popups. Client feedback stays off the chat.
 *
 * <p>Popups stack in the shared top-right column, banners in the shared top-center column (see {@link HudLayout}),
 * so they never sit on top of the staff list, the effect icons or the boss bars.
 */
public final class Notice {
    private static final long ITEM_LIFETIME = 3_200_000_000L;
    private static final long BANNER_LIFETIME = 3_400_000_000L;
    private static final int MAX_ITEMS = 4;
    private static final int MAX_BANNERS = 3;
    private static final float SLOT_SMOOTH = 0.07F;

    private static final List<Item> ITEMS = new ArrayList<>();
    private static final List<Banner> BANNERS = new ArrayList<>();
    private static final Item[] ITEM_VIEW = new Item[MAX_ITEMS + 2];
    private static final Banner[] BANNER_VIEW = new Banner[MAX_BANNERS + 2];
    private static int itemSlotFrame = -1;
    private static int bannerSlotFrame = -1;

    private Notice() {
    }

    public static void show(String text) {
        show(text, true);
    }

    public static void show(String text, boolean sound) {
        show(text,sound,ItemStack.EMPTY);
    }

    public static void show(String text, boolean sound, ItemStack preview) {
        if (text == null || text.isBlank()) {
            return;
        }
        synchronized (ITEMS) {
            ClientStudio.record(text);
            Item item = new Item(text, System.nanoTime(), preview.copy());
            ITEMS.add(item);
            latestItem = item;
            while (ITEMS.size() > MAX_ITEMS) {
                ITEMS.remove(0);
            }
        }
        Minecraft client = Minecraft.getInstance();
        if (sound && client != null) {
            client.execute(GuiSounds::ding);
        }
    }

    public static void render(GuiGraphicsExtractor graphics) {
        if (MotionHud.island(graphics)) return;
        Minecraft client = Minecraft.getInstance();
        Font font = client.font;
        if (font == null) {
            return;
        }
        long now = System.nanoTime();
        int count;
        synchronized (ITEMS) {
            for (int index = ITEMS.size() - 1; index >= 0; index--) {
                if (now - ITEMS.get(index).born > ITEM_LIFETIME) {
                    ITEMS.remove(index);
                }
            }
            count = ITEMS.size();
            if (count == 0) {
                return;
            }
            ITEMS.toArray(ITEM_VIEW);
        }

        int screenWidth = graphics.guiWidth();
        int rowHeight = HudLayout.singleHeight(font);
        int panelWidth = 0;
        for (int index = 0; index < count; index++) {
            Item item = ITEM_VIEW[index];
            item.measure(font, screenWidth);
            panelWidth = Math.max(panelWidth, item.width);
        }
        int panelHeight = count * rowHeight + (count - 1) * HudLayout.GAP;
        if (!HudLayout.claim(HudLayout.NOTICES, panelWidth, panelHeight)) {
            return;
        }

        boolean advance = itemSlotFrame != HudLayout.frame();
        itemSlotFrame = HudLayout.frame();
        boolean motion = ClientPreferences.anim("fade");
        boolean glide = ClientPreferences.anim("blend");
        int originX = HudLayout.x(HudLayout.NOTICES);
        int originY = HudLayout.y(HudLayout.NOTICES);
        for (int index = 0; index < count; index++) {
            Item item = ITEM_VIEW[index];
            int slotTarget = index * (rowHeight + HudLayout.GAP);
            if (item.slot < 0.0F) {
                item.slot = slotTarget;
            } else if (advance) {
                item.slot = glide
                    ? GuiMotion.damp(item.slot, slotTarget, HudLayout.deltaSeconds(), SLOT_SMOOTH) : slotTarget;
                if (Math.abs(item.slot - slotTarget) < 0.2F) {
                    item.slot = slotTarget;
                }
            }
            float age = (now - item.born) / 1_000_000_000.0F;
            float enter = motion ? spring(age) : 1.0F;
            float leave = motion ? GuiMotion.cream((age - 2.84F) / 0.36F) : 0.0F;
            float shown = enter * (1.0F - leave);
            if (shown <= 0.0F) {
                continue;
            }
            int slide = Math.round((1.0F - shown) * (item.width + HudLayout.MARGIN + 2));
            int x = originX + panelWidth - item.width + slide;
            int y = originY + Math.round(item.slot);
            HudLayout.plate(graphics, x, y, item.width, rowHeight, HudLayout.accentColor());
            if (item.icon) item.drawIcon(graphics,x+HudLayout.PAD,y+(rowHeight-14)/2);
            graphics.text(font, item.label, x + HudLayout.PAD + (item.icon ? 17 : 0), y + HudLayout.SINGLE_Y, HudLayout.textColor(), false);
        }
        java.util.Arrays.fill(ITEM_VIEW, null);
    }

    /** HUD-style card over the other HUD pieces. Plays the apple ding and stays on top. */
    public static void banner(String title, String body) {
        if (title == null || title.isBlank()) {
            return;
        }
        synchronized (BANNERS) {
            ClientStudio.record(title + (body == null ? "" : " · " + body));
            BANNERS.add(new Banner(title, body == null ? "" : body, System.nanoTime()));
            while (BANNERS.size() > MAX_BANNERS) {
                BANNERS.remove(0);
            }
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(GuiSounds::ding);
        }
    }

    public static void renderBanners(GuiGraphicsExtractor graphics) {
        if (ClientStudio.FX.active(ClientStudio.FX.island)) return;
        Minecraft client = Minecraft.getInstance();
        Font font = client.font;
        if (font == null) {
            return;
        }
        long now = System.nanoTime();
        int count;
        synchronized (BANNERS) {
            for (int index = BANNERS.size() - 1; index >= 0; index--) {
                if (now - BANNERS.get(index).born > BANNER_LIFETIME) {
                    BANNERS.remove(index);
                }
            }
            count = BANNERS.size();
            if (count == 0) {
                return;
            }
            BANNERS.toArray(BANNER_VIEW);
        }

        int screenWidth = graphics.guiWidth();
        int cardHeight = HudLayout.titledHeight(1);
        int panelWidth = 0;
        for (int index = 0; index < count; index++) {
            Banner banner = BANNER_VIEW[index];
            banner.measure(font, screenWidth);
            panelWidth = Math.max(panelWidth, banner.width);
        }
        int panelHeight = count * cardHeight + (count - 1) * HudLayout.GAP;
        if (!HudLayout.claim(HudLayout.BANNERS, panelWidth, panelHeight)) {
            return;
        }

        boolean advance = bannerSlotFrame != HudLayout.frame();
        bannerSlotFrame = HudLayout.frame();
        boolean motion = ClientPreferences.anim("fade");
        boolean glide = ClientPreferences.anim("blend");
        int originX = HudLayout.x(HudLayout.BANNERS);
        int originY = HudLayout.y(HudLayout.BANNERS);
        // Cards drop in from underneath whatever sits above them, never across it.
        graphics.enableScissor(0, originY, graphics.guiWidth(), graphics.guiHeight());
        for (int index = 0; index < count; index++) {
            Banner banner = BANNER_VIEW[index];
            int slotTarget = index * (cardHeight + HudLayout.GAP);
            if (banner.slot < 0.0F) {
                banner.slot = slotTarget;
            } else if (advance) {
                banner.slot = glide
                    ? GuiMotion.damp(banner.slot, slotTarget, HudLayout.deltaSeconds(), SLOT_SMOOTH) : slotTarget;
                if (Math.abs(banner.slot - slotTarget) < 0.2F) {
                    banner.slot = slotTarget;
                }
            }
            float age = (now - banner.born) / 1_000_000_000.0F;
            float enter = motion ? GuiMotion.cream(age / 0.32F) : 1.0F;
            float leave = motion && age > 2.7F ? GuiMotion.cream((age - 2.7F) / 0.4F) : 0.0F;
            float shown = enter * (1.0F - leave);
            if (shown <= 0.0F) {
                continue;
            }
            int drop = Math.round((1.0F - shown) * -(cardHeight + 8));
            int x = originX + (panelWidth - banner.width) / 2;
            int y = originY + Math.round(banner.slot) + drop;
            HudLayout.titledPlate(graphics, font, x, y, banner.width, cardHeight, banner.titleShown,
                HudLayout.accentColor());
            HudLayout.line(graphics, font, banner.bodyShown, x, y, 0, HudLayout.textColor());
        }
        graphics.disableScissor();
        java.util.Arrays.fill(BANNER_VIEW, null);
    }

    private static volatile Item latestItem;

    static float spring(float seconds) {
        return (float)(1-Math.exp(-15*seconds)*(Math.cos(17*seconds)+15.0/17*Math.sin(17*seconds)));
    }

    static void islandIcon(GuiGraphicsExtractor g,int x,int y) {
        Item item = latestItem;
        if (item!=null && item.text.equals(ClientStudio.latest)) item.drawIcon(g,x,y);
        else NoticeIcons.draw(g,x,y,true,ClientStudio.noticeAt);
    }

    private static final class Item {
        private boolean icon;
        private final ItemStack preview;
        private final String text;
        private final long born;
        private String label = "";
        private int width;
        private int measuredFor = -1;
        private float slot = -1.0F;

        private Item(String text, long born, ItemStack preview) {
            this.text = text;
            this.born = born;
            this.preview = preview;
        }

        private void drawIcon(GuiGraphicsExtractor g,int x,int y) {
            if (preview.isEmpty()) {
                NoticeIcons.draw(g,x,y,text.contains("saved") || text.contains("complete"),born);
            } else {
                g.pose().pushMatrix();
                g.pose().translate(x,y);
                g.pose().scale(.875f);
                g.item(preview,0,0);
                g.pose().popMatrix();
            }
        }

        private void measure(Font font, int screenWidth) {
            boolean enabled = ClientStudio.FX.active(ClientStudio.FX.icons);
            if (this.measuredFor == screenWidth && icon==enabled) {
                return;
            }
            icon = enabled;
            this.measuredFor = screenWidth;
            int space = icon ? 17 : 0;
            this.label = font.plainSubstrByWidth(this.text, Math.max(0, screenWidth - 44 - space));
            this.width = font.width(this.label) + HudLayout.PAD * 2 + space;
        }
    }

    private static final class Banner {
        private final String title;
        private final String body;
        private final long born;
        private String titleShown = "";
        private String bodyShown = "";
        private int width;
        private int measuredFor = -1;
        private float slot = -1.0F;

        private Banner(String title, String body, long born) {
            this.title = title;
            this.body = body;
            this.born = born;
        }

        private void measure(Font font, int screenWidth) {
            if (this.measuredFor == screenWidth) {
                return;
            }
            this.measuredFor = screenWidth;
            int limit = Math.max(80, Math.min(300, screenWidth - 24));
            int textLimit = limit - HudLayout.PAD * 2;
            this.titleShown = font.plainSubstrByWidth(this.title, textLimit);
            this.bodyShown = font.plainSubstrByWidth(this.body, textLimit);
            int content = Math.max(font.width(this.titleShown), font.width(this.bodyShown));
            this.width = Math.max(Math.min(160, limit), Math.min(limit, content + HudLayout.PAD * 2));
        }
    }
}
