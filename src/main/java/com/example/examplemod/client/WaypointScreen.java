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
        graphics.fill(0, 0, this.width, this.height, 0xE0101418);
        int left = 16;
        int listWidth = Math.max(220, this.width / 2 - 24);
        ClickGuiScreen.paintMenuPlate(graphics, left, 16, listWidth, this.height - 32, true);
        graphics.text(this.font, "WAYPOINTS", left + 12, 26, ClickGuiScreen.menuInk(true), true);
        ClickGuiScreen.drawMenuButton(graphics, this.font, left + listWidth - 78, 22, 64, 18, "ADD", true);
        List<WaypointModule.Marker> markers = WaypointModule.markers();
        int rowY = 52;
        for (int index = this.scroll; index < markers.size(); index++) {
            if (rowY > this.height - 40) {
                break;
            }
            WaypointModule.Marker marker = markers.get(index);
            ClickGuiScreen.paintMenuPlate(graphics, left + 8, rowY, listWidth - 16, 22, index == this.selected);
            String line = marker.initials + "  " + marker.name + "  " + marker.x + " " + marker.y + " " + marker.z;
            graphics.text(this.font, this.trim(line, listWidth - 28), left + 14, rowY + 7, marker.color, false);
            rowY += 26;
        }
        if (markers.isEmpty()) {
            graphics.text(this.font, "ADD drops one where you are standing.", left + 14, 60, 0xFF9FB1C2, false);
        }

        int right = this.right();
        int editorWidth = this.width - right - 16;
        ClickGuiScreen.paintMenuPlate(graphics, right, 16, editorWidth, this.height - 32, true);
        graphics.text(this.font, "EDIT", right + 14, 26, ClickGuiScreen.menuInk(true), true);
        WaypointModule.Marker marker = this.selected();
        if (marker == null) {
            graphics.text(this.font, "Select a waypoint.", right + 14, 90, 0xFF9FB1C2, false);
        } else {
            graphics.text(this.font, "NAME", right + 14, 62, 0xFF9FB1C2, false);
            graphics.text(this.font, marker.x + "  " + marker.y + "  " + marker.z, right + 14, 108, marker.color, false);
            graphics.text(this.font, marker.global ? "GLOBAL" : "LOCAL", right + 14, 124, 0xFF9FB1C2, false);
            graphics.text(this.font, marker.visible ? "SHOWN" : "HIDDEN", right + 14, 138, 0xFF9FB1C2, false);
            this.editorButton(graphics, right + 14, 160, 48, 18, "X-");
            this.editorButton(graphics, right + 66, 160, 48, 18, "X+");
            this.editorButton(graphics, right + 118, 160, 48, 18, "Y-");
            this.editorButton(graphics, right + 170, 160, 48, 18, "Y+");
            this.editorButton(graphics, right + 14, 182, 48, 18, "Z-");
            this.editorButton(graphics, right + 66, 182, 48, 18, "Z+");
            this.editorButton(graphics, right + 118, 182, 100, 18, "COLOR");
            this.editorButton(graphics, right + 14, 210, 100, 18, marker.global ? "MAKE LOCAL" : "MAKE GLOBAL");
            this.editorButton(graphics, right + 118, 210, 100, 18, marker.visible ? "HIDE" : "SHOW");
            this.editorButton(graphics, right + 14, 238, 100, 18, "TELEPORT");
            this.editorButton(graphics, right + 118, 238, 100, 18, "DELETE");
        }
        ClickGuiScreen.drawMenuButton(graphics, this.font, this.width - 86, 22, 60, 18, "CLOSE", false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void editorButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height, String label) {
        ClickGuiScreen.drawMenuButton(graphics, this.font, x, y, width, height, label, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        int left = 16;
        int listWidth = Math.max(220, this.width / 2 - 24);
        if (inside(event.x(), event.y(), this.width - 86, 22, 60, 18)) {
            this.onClose();
            return true;
        }
        if (inside(event.x(), event.y(), left + listWidth - 78, 22, 64, 18)) {
            WaypointModule.openCreator(this);
            return true;
        }
        int rowY = 52;
        for (int index = this.scroll; index < WaypointModule.markers().size(); index++) {
            if (rowY > this.height - 40) {
                break;
            }
            if (inside(event.x(), event.y(), left + 8, rowY, listWidth - 16, 22)) {
                this.selected = index;
                this.syncName();
                return true;
            }
            rowY += 26;
        }
        WaypointModule.Marker marker = this.selected();
        if (marker == null) {
            return super.mouseClicked(event, doubleClick);
        }
        int right = this.right();
        if (this.hit(event, right + 14, 160, 48, 18)) {
            marker.x--;
        } else if (this.hit(event, right + 66, 160, 48, 18)) {
            marker.x++;
        } else if (this.hit(event, right + 118, 160, 48, 18)) {
            marker.y--;
        } else if (this.hit(event, right + 170, 160, 48, 18)) {
            marker.y++;
        } else if (this.hit(event, right + 14, 182, 48, 18)) {
            marker.z--;
        } else if (this.hit(event, right + 66, 182, 48, 18)) {
            marker.z++;
        } else if (this.hit(event, right + 118, 182, 100, 18)) {
            int[] colors = WaypointModule.colors();
            int next = 0;
            for (int index = 0; index < colors.length; index++) {
                if (colors[index] == marker.color) {
                    next = (index + 1) % colors.length;
                }
            }
            marker.color = colors[next];
        } else if (this.hit(event, right + 14, 210, 100, 18)) {
            marker.global = !marker.global;
        } else if (this.hit(event, right + 118, 210, 100, 18)) {
            marker.visible = !marker.visible;
        } else if (this.hit(event, right + 14, 238, 100, 18)) {
            WaypointModule.teleport(marker);
            this.minecraft.gui.setScreen(null);
            return true;
        } else if (this.hit(event, right + 118, 238, 100, 18)) {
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

    private String trim(String text, int width) {
        if (this.font.width(text) <= width) {
            return text;
        }
        while (text.length() > 4 && this.font.width(text + "...") > width) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
