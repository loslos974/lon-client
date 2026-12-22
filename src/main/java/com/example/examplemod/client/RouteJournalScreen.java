package com.example.examplemod.client;

import com.example.examplemod.client.module.WaypointModule;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Waypoint routes and searchable world journal notes. */
public final class RouteJournalScreen extends StudioScreen {
    public enum Tab { ROUTES, JOURNAL }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] TAB_NAMES = {"ROUTES", "JOURNAL"};
    private static Store STORE = Store.load();

    private Tab tab;
    private StudioField nameBox;
    private StudioField noteBox;
    private StudioField tagBox;
    private StudioField searchBox;
    private StudioButton primary;
    private StudioButton secondary;
    private final StudioList list = new StudioList();
    private int selected;
    private String searchQuery = "";
    private final List<Integer> noteIndex = new ArrayList<>();

    public RouteJournalScreen(Screen parent, Tab tab) {
        super(Component.literal("Routes & Journal"), parent);
        this.tab = tab == null ? Tab.ROUTES : tab;
    }

    @Override
    protected void init() {
        this.layoutWindow(720, 420);
        this.buildHeader("ROUTES & JOURNAL", TAB_NAMES, this.tab.ordinal(), this::switchTab);
        int toolY = this.bodyY;
        this.nameBox = this.addRenderableWidget(new StudioField(this.font, this.bodyX, toolY, 180, "Name"));
        this.nameBox.setMaxLength(48);
        this.noteBox = this.addRenderableWidget(new StudioField(this.font, this.bodyX, toolY + 24, 320, "Note"));
        this.noteBox.setMaxLength(160);
        this.tagBox = this.addRenderableWidget(new StudioField(this.font, this.bodyX + 328, toolY + 24, 120, "Tag"));
        this.tagBox.setMaxLength(24);
        this.searchBox = this.addRenderableWidget(new StudioField(this.font, this.bodyX, toolY, 220, "Search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setHint(Component.literal("search\u2026"));
        this.searchBox.setResponder(value -> {
            this.searchQuery = value == null ? "" : value;
            this.list.reset();
            this.refreshFilters();
        });
        this.primary = this.addRenderableWidget(StudioButton.themed(this.bodyX + 188, toolY, 120, StudioUi.CONTROL_H,
            "NEW FROM WPs", false, button -> this.primaryAction()));
        this.secondary = this.addRenderableWidget(StudioButton.themed(this.bodyX + 316, toolY, 88, StudioUi.CONTROL_H,
            "DELETE", false, button -> this.deleteSelected()).setTone(StudioUi.DANGER));
        this.applyTabChrome();
        this.refreshFields();
        this.refreshFilters();
        this.layoutList();
    }

    private void switchTab(int index) {
        this.tab = index == 0 ? Tab.ROUTES : Tab.JOURNAL;
        this.selected = 0;
        this.list.reset();
        this.applyTabChrome();
        this.refreshFields();
        this.refreshFilters();
        this.layoutList();
    }

    private void applyTabChrome() {
        boolean journal = this.tab == Tab.JOURNAL;
        this.searchBox.setVisible(journal);
        this.searchBox.visible = journal;
        this.nameBox.setVisible(true);
        this.nameBox.visible = true;
        this.noteBox.setVisible(journal);
        this.noteBox.visible = journal;
        this.tagBox.setVisible(journal);
        this.tagBox.visible = journal;
        this.primary.setLabel(journal ? "ADD HERE" : "NEW FROM WPs");
        int toolY = this.bodyY;
        this.nameBox.place(this.bodyX, toolY, 180);
        this.searchBox.place(this.bodyX + 188, toolY, 160);
        this.noteBox.place(this.bodyX, toolY + 24, Math.min(320, this.bodyW - 140));
        this.tagBox.place(this.bodyX + Math.min(328, this.bodyW - 128), toolY + 24, 120);
        int actionX = journal ? this.bodyX + this.bodyW - 208 : this.bodyX + 188;
        this.primary.setX(Math.max(this.bodyX, actionX));
        this.primary.setY(toolY);
        this.primary.setSize(journal ? 100 : 120, StudioUi.CONTROL_H);
        this.secondary.setX(this.primary.getX() + this.primary.getWidth() + StudioUi.GAP);
        this.secondary.setY(toolY);
    }

    private void layoutList() {
        int extra = this.tab == Tab.JOURNAL ? StudioUi.CONTROL_H + StudioUi.GAP : 0;
        int listTop = this.bodyY + StudioUi.CONTROL_H + StudioUi.PAD + extra;
        int listW = this.tab == Tab.ROUTES ? Math.min(300, this.bodyW / 2) : this.bodyW;
        this.list.bounds(this.bodyX, listTop, listW, Math.max(40, this.bodyH - StudioUi.CONTROL_H - StudioUi.PAD - extra));
        this.list.rows(this.rowCount(), this.tab == Tab.ROUTES ? 40 : 36, StudioUi.GAP);
    }

    private int rowCount() {
        return this.tab == Tab.ROUTES ? STORE.routes.size() : this.noteIndex.size();
    }

    private void refreshFilters() {
        this.noteIndex.clear();
        if (this.tab == Tab.JOURNAL) {
            String query = this.searchQuery.toLowerCase(Locale.ROOT);
            for (int index = 0; index < STORE.notes.size(); index++) {
                if (query.isBlank() || STORE.notes.get(index).matches(query)) {
                    this.noteIndex.add(index);
                }
            }
        }
        this.list.count(this.rowCount());
    }

    private void refreshFields() {
        if (this.tab == Tab.ROUTES && this.selected >= 0 && this.selected < STORE.routes.size()) {
            this.nameBox.setValue(STORE.routes.get(this.selected).name);
            this.noteBox.setValue("");
            this.tagBox.setValue("");
        } else if (this.tab == Tab.JOURNAL && this.selected >= 0 && this.selected < STORE.notes.size()) {
            JournalNote note = STORE.notes.get(this.selected);
            this.nameBox.setValue(note.title);
            this.noteBox.setValue(note.body);
            this.tagBox.setValue(note.tag);
        } else {
            this.nameBox.setValue("");
            this.noteBox.setValue("");
            this.tagBox.setValue("");
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.beginFrame(graphics);
        this.layoutList();
        this.list.tick(this.dt, mouseX, mouseY);
        this.list.begin(graphics);
        for (int index = this.list.first(); index <= this.list.last(); index++) {
            this.drawRow(graphics, index, this.list.rowY(index), this.list.hover(index, this.dt));
        }
        this.list.end(graphics);
        this.list.scrollbar(graphics);
        if (this.tab == Tab.ROUTES) {
            this.drawRouteDetail(graphics);
        } else if (STORE.notes.isEmpty()) {
            StudioUi.label(graphics, this.font, "Drop a note at your feet with optional tags for later search.",
                this.bodyX, this.list.y() + 8, this.bodyW, StudioUi.muted());
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.endFrame(graphics);
    }

    private void drawRow(GuiGraphicsExtractor graphics, int index, int y, float hover) {
        int width = this.list.rowWidth();
        int height = this.list.rowHeight();
        boolean selected = this.isSelected(index);
        StudioUi.row(graphics, this.list.x(), y, width, height, selected, hover);
        int ink = selected ? StudioUi.titleInk() : StudioUi.bodyInk();
        if (this.tab == Tab.ROUTES) {
            Route route = STORE.routes.get(index);
            StudioUi.label(graphics, this.font, route.name, this.list.x() + StudioUi.PAD, y + 6, width - 16, ink);
            StudioUi.label(graphics, this.font, route.stops.size() + " stops  \u00b7  " + formatDistance(route.totalDistance()),
                this.list.x() + StudioUi.PAD, y + 22, width - 16, StudioUi.muted());
        } else {
            JournalNote note = STORE.notes.get(this.noteIndex.get(index));
            StudioUi.label(graphics, this.font, note.title + (note.tag.isBlank() ? "" : "  #" + note.tag),
                this.list.x() + StudioUi.PAD, y + 6, width - 16, ink);
            StudioUi.label(graphics, this.font, note.x + " " + note.y + " " + note.z + "  \u00b7  " + note.body,
                this.list.x() + StudioUi.PAD, y + 20, width - 16, StudioUi.muted());
        }
    }

    private boolean isSelected(int index) {
        if (this.tab == Tab.ROUTES) {
            return index == this.selected;
        }
        return index < this.noteIndex.size() && this.noteIndex.get(index) == this.selected;
    }

    private void drawRouteDetail(GuiGraphicsExtractor graphics) {
        int detailX = this.list.x() + this.list.width() + StudioUi.PAD;
        int detailW = this.winX + this.winW - StudioUi.PAD - detailX;
        if (detailW < 80) {
            return;
        }
        if (STORE.routes.isEmpty()) {
            StudioUi.label(graphics, this.font, "Creates an ordered trip from your current waypoint list.",
                detailX, this.list.y(), detailW, StudioUi.muted());
            return;
        }
        if (this.selected < 0 || this.selected >= STORE.routes.size()) {
            return;
        }
        Route route = STORE.routes.get(this.selected);
        StudioUi.section(graphics, this.font, "STOPS", detailX, this.list.y(), detailW);
        Minecraft client = this.minecraft;
        double px = client != null && client.player != null ? client.player.getX() : Double.NaN;
        double pz = client != null && client.player != null ? client.player.getZ() : Double.NaN;
        int row = this.list.y() + 16;
        for (int i = 0; i < route.stops.size(); i++) {
            RouteStop stop = route.stops.get(i);
            String nether = "n " + (stop.x / 8) + " " + stop.y + " " + (stop.z / 8);
            String dist = Double.isNaN(px) ? "" : "  " + formatDistance(Math.hypot(stop.x - px, stop.z - pz));
            StudioUi.label(graphics, this.font, (i + 1) + ". " + stop.name + "  " + stop.x + " " + stop.y + " " + stop.z + dist,
                detailX, row, detailW, StudioUi.bodyInk());
            StudioUi.label(graphics, this.font, nether, detailX + 8, row + 12, detailW - 8, StudioUi.muted());
            row += 28;
            if (row > this.winY + this.winH - 40) {
                break;
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int hit = this.list.rowAt(event.x(), event.y());
            if (hit >= 0) {
                if (this.tab == Tab.ROUTES) {
                    this.selected = hit;
                } else if (hit < this.noteIndex.size()) {
                    this.selected = this.noteIndex.get(hit);
                }
                this.refreshFields();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.list.contains(mouseX, mouseY) && this.list.wheel(scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void primaryAction() {
        if (this.tab == Tab.ROUTES) {
            this.createRouteFromWaypoints();
        } else {
            this.addNoteHere();
        }
        this.refreshFilters();
        this.layoutList();
    }

    private void deleteSelected() {
        if (this.tab == Tab.ROUTES && this.selected >= 0 && this.selected < STORE.routes.size()) {
            STORE.routes.remove(this.selected);
            this.selected = Math.min(this.selected, STORE.routes.size() - 1);
            Store.save(STORE);
            this.refreshFields();
            this.say("Route deleted");
        } else if (this.tab == Tab.JOURNAL && this.selected >= 0 && this.selected < STORE.notes.size()) {
            STORE.notes.remove(this.selected);
            this.selected = Math.min(this.selected, STORE.notes.size() - 1);
            Store.save(STORE);
            this.refreshFields();
            this.say("Note deleted");
        }
        this.refreshFilters();
        this.layoutList();
    }

    private void createRouteFromWaypoints() {
        List<WaypointModule.Marker> markers = WaypointModule.markers();
        if (markers.isEmpty()) {
            this.warn("No waypoints to build from");
            return;
        }
        Route route = new Route();
        route.name = blankTo(this.nameBox.getValue(), "Route " + (STORE.routes.size() + 1));
        for (WaypointModule.Marker marker : markers) {
            RouteStop stop = new RouteStop();
            stop.name = marker.name;
            stop.x = marker.x;
            stop.y = marker.y;
            stop.z = marker.z;
            stop.dimension = marker.dimension == null ? "" : marker.dimension;
            route.stops.add(stop);
        }
        STORE.routes.add(route);
        this.selected = STORE.routes.size() - 1;
        Store.save(STORE);
        this.refreshFields();
        this.good("Route created from " + route.stops.size() + " waypoints");
        Notice.show("Waypoint route saved");
    }

    private void addNoteHere() {
        Minecraft client = this.minecraft;
        if (client == null || client.player == null) {
            this.warn("Join a world first");
            return;
        }
        JournalNote note = new JournalNote();
        note.title = blankTo(this.nameBox.getValue(), "Note " + (STORE.notes.size() + 1));
        note.body = this.noteBox.getValue() == null ? "" : this.noteBox.getValue().trim();
        note.tag = this.tagBox.getValue() == null ? "" : this.tagBox.getValue().trim();
        note.x = client.player.getBlockX();
        note.y = client.player.getBlockY();
        note.z = client.player.getBlockZ();
        note.world = client.level == null ? "" : client.level.dimension().identifier().toString();
        note.server = client.getCurrentServer() == null ? "singleplayer" : client.getCurrentServer().ip;
        note.created = System.currentTimeMillis();
        STORE.notes.add(0, note);
        this.selected = 0;
        Store.save(STORE);
        this.refreshFields();
        this.good("Journal note saved");
        Notice.show("World journal note saved");
    }

    private static String formatDistance(double blocks) {
        if (blocks >= 1000.0) {
            return String.format(Locale.ROOT, "%.1fkm", blocks / 1000.0);
        }
        return String.format(Locale.ROOT, "%.0fm", blocks);
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static final class Route {
        private String name = "Route";
        private List<RouteStop> stops = new ArrayList<>();

        private double totalDistance() {
            double total = 0.0;
            for (int i = 1; i < this.stops.size(); i++) {
                RouteStop a = this.stops.get(i - 1);
                RouteStop b = this.stops.get(i);
                total += Math.hypot(b.x - a.x, b.z - a.z);
            }
            return total;
        }
    }

    private static final class RouteStop {
        private String name = "Stop";
        private int x;
        private int y;
        private int z;
        private String dimension = "";
    }

    private static final class JournalNote {
        private String title = "Note";
        private String body = "";
        private String tag = "";
        private int x;
        private int y;
        private int z;
        private String world = "";
        private String server = "";
        private long created;

        private boolean matches(String query) {
            return this.title.toLowerCase(Locale.ROOT).contains(query)
                || this.body.toLowerCase(Locale.ROOT).contains(query)
                || this.tag.toLowerCase(Locale.ROOT).contains(query)
                || this.world.toLowerCase(Locale.ROOT).contains(query)
                || this.server.toLowerCase(Locale.ROOT).contains(query)
                || (this.x + " " + this.y + " " + this.z).contains(query);
        }
    }

    private static final class Store {
        private List<Route> routes = new ArrayList<>();
        private List<JournalNote> notes = new ArrayList<>();

        private static Store load() {
            Path path = path();
            if (!Files.isRegularFile(path)) {
                return new Store();
            }
            try {
                Store store = GSON.fromJson(Files.readString(path), Store.class);
                if (store == null) {
                    return new Store();
                }
                if (store.routes == null) {
                    store.routes = new ArrayList<>();
                }
                if (store.notes == null) {
                    store.notes = new ArrayList<>();
                }
                return store;
            } catch (RuntimeException | IOException ignored) {
                return new Store();
            }
        }

        private static void save(Store store) {
            try {
                Path path = path();
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(store));
            } catch (IOException ignored) {
            }
        }

        private static Path path() {
            return FabricLoader.getInstance().getConfigDir().resolve("lon-route-journal.json");
        }
    }
}
