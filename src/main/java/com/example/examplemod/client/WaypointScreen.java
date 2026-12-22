package com.example.examplemod.client;

import com.example.examplemod.client.module.WaypointModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** Edits waypoint name, color, coordinates, visibility, and teleport. */
public final class WaypointScreen extends Screen {
    private final Screen parent;
    private EditBox nameBox;
    private int selected = -1;
    private int scroll;

    public WaypointScreen(Screen parent) {
        super(Component.literal("Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int right = this.right();
        this.nameBox = new EditBox(this.font, right + 16, 78, 220, 18, Component.literal("Name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setResponder(this::applyName);
        this.addRenderableWidget(this.nameBox);
        if (!WaypointModule.markers().isEmpty()) {
            this.selected = 0;
            this.nameBox.setValue(WaypointModule.markers().get(0).name);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        StudioUi.scrim(graphics, this.width, this.height, 1.0F);
        int left = 16;
        int listWidth = Math.max(220, this.width / 2 - 24);
        int panelH = this.height - 32;
        StudioUi.window(graphics, left, 16, listWidth, panelH, 1.0F);
        StudioUi.title(graphics, this.font, "WAYPOINTS", left + 12, 26, listWidth - 100);
        StudioUi.rule(graphics, left + StudioUi.PAD, left + listWidth - StudioUi.PAD, 40);
        StudioUi.button(graphics, this.font, left + listWidth - 78, 22, 64, StudioUi.CONTROL_H, "ADD", 1.0F, 0.0F, true);
        List<WaypointModule.Marker> markers = WaypointModule.markers();
        int listTop = 52;
        int listBottom = this.height - 40;
        StudioUi.clip(graphics, left + 8, listTop, listWidth - 16, Math.max(0, listBottom - listTop));
        int rowY = listTop;
        for (int index = this.scroll; index < markers.size(); index++) {
            if (rowY > listBottom) {
                break;
            }
            WaypointModule.Marker marker = markers.get(index);
            StudioUi.row(graphics, left + 8, rowY, listWidth - 16, StudioUi.CONTROL_H, index == this.selected, 0.0F);
            String line = marker.initials + "  " + marker.name + "  " + marker.x + " " + marker.y + " " + marker.z;
            StudioUi.label(graphics, this.font, line, left + 14, rowY + 6, listWidth - 28, marker.color);
            rowY += StudioUi.CONTROL_H + StudioUi.GAP;
        }
        StudioUi.unclip(graphics);
        if (markers.isEmpty()) {
            StudioUi.label(graphics, this.font, "ADD drops one where you are standing.", left + 14, 60, listWidth - 28, StudioUi.muted());
        }

        int right = this.right();
        int editorWidth = this.width - right - 16;
        StudioUi.window(graphics, right, 16, editorWidth, panelH, 1.0F);
        StudioUi.title(graphics, this.font, "EDIT", right + 14, 26, editorWidth - 28);
        StudioUi.rule(graphics, right + StudioUi.PAD, right + editorWidth - StudioUi.PAD, 40);
        WaypointModule.Marker marker = this.selected();
        if (marker == null) {
            StudioUi.label(graphics, this.font, "Select a waypoint.", right + 14, 90, editorWidth - 28, StudioUi.muted());
        } else {
            StudioUi.section(graphics, this.font, "NAME", right + 14, 62, editorWidth - 28);
            StudioUi.label(graphics, this.font, marker.x + "  " + marker.y + "  " + marker.z, right + 14, 108, editorWidth - 28, marker.color);
            StudioUi.label(graphics, this.font, marker.global ? "GLOBAL" : "LOCAL", right + 14, 124, editorWidth - 28, StudioUi.muted());
            StudioUi.label(graphics, this.font, marker.visible ? "SHOWN" : "HIDDEN", right + 14, 138, editorWidth - 28, StudioUi.muted());
            this.editorButton(graphics, right + 14, 160, 48, StudioUi.CONTROL_H, "X-");
            this.editorButton(graphics, right + 66, 160, 48, StudioUi.CONTROL_H, "X+");
            this.editorButton(graphics, right + 118, 160, 48, StudioUi.CONTROL_H, "Y-");
            this.editorButton(graphics, right + 170, 160, 48, StudioUi.CONTROL_H, "Y+");
            this.editorButton(graphics, right + 14, 182, 48, StudioUi.CONTROL_H, "Z-");
            this.editorButton(graphics, right + 66, 182, 48, StudioUi.CONTROL_H, "Z+");
            this.editorButton(graphics, right + 118, 182, 100, StudioUi.CONTROL_H, "COLOR");
            this.editorButton(graphics, right + 14, 210, 100, StudioUi.CONTROL_H, marker.global ? "MAKE LOCAL" : "MAKE GLOBAL");
            this.editorButton(graphics, right + 118, 210, 100, StudioUi.CONTROL_H, marker.visible ? "HIDE" : "SHOW");
            this.editorButton(graphics, right + 14, 238, 100, StudioUi.CONTROL_H, "TELEPORT");
            this.editorButton(graphics, right + 118, 238, 100, StudioUi.CONTROL_H, "DELETE");
        }
        StudioUi.button(graphics, this.font, this.width - 86, 22, 60, StudioUi.CONTROL_H, "CLOSE", 0.0F, 0.0F, true);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void editorButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height, String label) {
        StudioUi.button(graphics, this.font, x, y, width, height, label, 0.0F, 0.0F, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        int left = 16;
        int listWidth = Math.max(220, this.width / 2 - 24);
        if (inside(event.x(), event.y(), this.width - 86, 22, 60, StudioUi.CONTROL_H)) {
            this.onClose();
            return true;
        }
        if (inside(event.x(), event.y(), left + listWidth - 78, 22, 64, StudioUi.CONTROL_H)) {
            WaypointModule.openCreator(this);
            return true;
        }
        int rowY = 52;
        for (int index = this.scroll; index < WaypointModule.markers().size(); index++) {
            if (rowY > this.height - 40) {
                break;
            }
            if (inside(event.x(), event.y(), left + 8, rowY, listWidth - 16, StudioUi.CONTROL_H)) {
                this.selected = index;
                this.syncName();
                return true;
            }
            rowY += StudioUi.CONTROL_H + StudioUi.GAP;
        }
        WaypointModule.Marker marker = this.selected();
        if (marker == null) {
            return super.mouseClicked(event, doubleClick);
        }
        int right = this.right();
        if (this.hit(event, right + 14, 160, 48, StudioUi.CONTROL_H)) {
            marker.x--;
        } else if (this.hit(event, right + 66, 160, 48, StudioUi.CONTROL_H)) {
            marker.x++;
        } else if (this.hit(event, right + 118, 160, 48, StudioUi.CONTROL_H)) {
            marker.y--;
        } else if (this.hit(event, right + 170, 160, 48, StudioUi.CONTROL_H)) {
            marker.y++;
        } else if (this.hit(event, right + 14, 182, 48, StudioUi.CONTROL_H)) {
            marker.z--;
        } else if (this.hit(event, right + 66, 182, 48, StudioUi.CONTROL_H)) {
            marker.z++;
        } else if (this.hit(event, right + 118, 182, 100, StudioUi.CONTROL_H)) {
            int[] colors = WaypointModule.colors();
            int next = 0;
            for (int index = 0; index < colors.length; index++) {
                if (colors[index] == marker.color) {
                    next = (index + 1) % colors.length;
                }
            }
            marker.color = colors[next];
        } else if (this.hit(event, right + 14, 210, 100, StudioUi.CONTROL_H)) {
            marker.global = !marker.global;
        } else if (this.hit(event, right + 118, 210, 100, StudioUi.CONTROL_H)) {
            marker.visible = !marker.visible;
        } else if (this.hit(event, right + 14, 238, 100, StudioUi.CONTROL_H)) {
            WaypointModule.teleport(marker);
            this.minecraft.gui.setScreen(null);
            return true;
        } else if (this.hit(event, right + 118, 238, 100, StudioUi.CONTROL_H)) {
            WaypointModule.markers().remove(marker);
            this.selected = Math.min(this.selected, WaypointModule.markers().size() - 1);
            this.syncName();
            WaypointModule.save();
            return true;
        } else {
            return super.mouseClicked(event, doubleClick);
        }
        WaypointModule.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        this.scroll = Math.max(0, this.scroll + (vertical < 0 ? 1 : -1));
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    private void applyName(String value) {
        WaypointModule.Marker marker = this.selected();
        if (marker == null || value.isBlank()) {
            return;
        }
        marker.name = value;
        String letters = value.replace(" ", "");
        marker.initials = letters.isEmpty() ? "W" : letters.substring(0, Math.min(2, letters.length())).toUpperCase(Locale.ROOT);
        WaypointModule.save();
    }

    private void syncName() {
        WaypointModule.Marker marker = this.selected();
        if (this.nameBox != null) {
            this.nameBox.setValue(marker == null ? "" : marker.name);
        }
    }

    private WaypointModule.Marker selected() {
        List<WaypointModule.Marker> markers = WaypointModule.markers();
        if (this.selected < 0 || this.selected >= markers.size()) {
            return null;
        }
        return markers.get(this.selected);
    }

    private int right() {
        return Math.max(240, this.width / 2);
    }

    private boolean hit(MouseButtonEvent event, int x, int y, int width, int height) {
        return inside(event.x(), event.y(), x, y, width, height);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return StudioUi.inside(x, y, left, top, width, height);
    }
}
