package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Paged reports and saved item lists share the same Studio controls and scaling. */
final class MarketScreen extends StudioScreen {
    private final String title, empty, key;
    private final List<String> rows;
    private final boolean pins;
    private int page, capacity, top;
    private static final int ROW = 22;

    static void report(Minecraft mc, String title, List<String> rows, String empty) {
        mc.gui.setScreen(new MarketScreen(mc.gui.screen(), title, rows, empty, null));
    }

    static void manage(Minecraft mc, boolean locks) {
        String key = locks ? SellMacros.LOCKED : MarketTools.PINS;
        mc.gui.setScreen(new MarketScreen(mc.gui.screen(), locks ? "SALE LOCK" : "MARKET PINS",
            new ArrayList<>(new TreeSet<>(SellMacros.saved(key))),
            locks ? "No locked item types." : "Pin items to search the market from here.", key));
    }

    private MarketScreen(Screen parent, String title, List<String> rows, String empty, String key) {
        super(Component.literal(title), parent);
        this.title = title;
        this.rows = rows;
        this.empty = empty;
        this.key = key;
        this.pins = MarketTools.PINS.equals(key);
    }

    @Override protected void init() {
        layoutWindow(450, 286);
        buildHeader(title, null, 0, null);
        top = bodyY + (key == null ? 0 : 26);
        capacity = Math.max(1, (bodyY + bodyH - top - 26) / ROW);
        page = Math.clamp(page, 0, pages() - 1);
        if (key != null) {
            addRenderableWidget(StudioButton.themed(bodyX, bodyY, bodyW, 20,
                pins ? "PIN HELD TYPE" : "LOCK HELD TYPE", true, b -> addHeld()));
            for (int i = 0; i < capacity && page * capacity + i < rows.size(); i++) {
                String id = rows.get(page * capacity + i);
                int y = top + i * ROW;
                int right = bodyX + bodyW;
                if (pins) {
                    button(right - 158, y, 32, "AH", () -> search("ah", id));
                    button(right - 124, y, 46, "Orders", () -> search("order", id));
                    button(right - 76, y, 44, "Worth", () -> search("worth", id));
                    button(right - 30, y, 30, "X", () -> remove(id));
                } else button(right - 66, y, 66, "Unlock", () -> remove(id));
            }
            say(pins ? "X removes a pin. Searches open server menus." : "Locks apply to Lon sale actions, including AH Sell.");
        } else say(rows.size() + " entries");
        int y = bodyY + bodyH - 20;
        button(bodyX, y, 64, "Previous", () -> turn(-1)).active = page > 0;
        button(bodyX + bodyW - 64, y, 64, "Next", () -> turn(1)).active = page + 1 < pages();
    }

    private StudioButton button(int x, int y, int width, String label, Runnable action) {
        return addRenderableWidget(StudioButton.themed(x, y, width, 20, label, false, b -> action.run()));
    }

    private int pages() { return Math.max(1, Math.ceilDiv(rows.size(), capacity)); }

    private void turn(int offset) {
        page += offset;
        rebuildWidgets();
    }

    private void addHeld() {
        if (!DonutModules.ready(minecraft) || minecraft.player.getMainHandItem().isEmpty()) {
            warn("Hold an item to add its type.");
            return;
        }
        var id = DonutModules.id(minecraft.player.getMainHandItem());
        if (!rows.contains(id)) {
            rows.add(id);
            rows.sort(String::compareTo);
            SellMacros.save(key, Set.copyOf(rows));
        }
        page = rows.indexOf(id) / capacity;
        rebuildWidgets();
        good((pins ? "Pinned " : "Locked ") + id.replace('_', ' '));
    }

    private void remove(String id) {
        rows.remove(id);
        SellMacros.save(key, Set.copyOf(rows));
        rebuildWidgets();
        good((pins ? "Removed " : "Unlocked ") + id.replace('_', ' '));
    }

    private void search(String cmd, String id) {
        if (!DonutModules.search(minecraft, cmd, id)) warn("Join DonutSMP and wait a second between searches.");
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        beginFrame(g);
        if (rows.isEmpty()) StudioUi.label(g, font, empty, bodyX, top + 6, bodyW, StudioUi.MUTED);
        int labelWidth = bodyW - (key == null ? 0 : pins ? 164 : 72);
        for (int i = 0; i < capacity && page * capacity + i < rows.size(); i++) {
            String row = rows.get(page * capacity + i);
            StudioUi.label(g, font, key == null ? row : row.replace('_', ' '),
                bodyX, top + i * ROW + 6, labelWidth, StudioUi.TEXT);
        }
        String count = (page + 1) + " / " + pages();
        StudioUi.label(g, font, count, bodyX + (bodyW - font.width(count)) / 2,
            bodyY + bodyH - 14, bodyW / 2, StudioUi.MUTED);
        super.extractRenderState(g, mx, my, partial);
        endFrame(g);
    }
}
