package com.example.examplemod.client;

import com.example.examplemod.client.donut.DonutGoliaths;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Pick one or more goliaths. Drag paints them in or out. Enter starts the RTP. */
public final class GoliathPickerScreen extends Screen {

    private final Set<DonutGoliaths.Goliath> picked;
    private final Consumer<Set<DonutGoliaths.Goliath>> onPick;
    private boolean confirmed;
    private boolean delivered;
    private boolean dragging;
    private boolean dragAdds;
    private DonutGoliaths.Goliath dragLast;
    private int gridX;
    private int gridY;
    private int cell;
    private int goX;
    private int goY;
    private int cancelX;

    public GoliathPickerScreen(Set<DonutGoliaths.Goliath> preselected, Consumer<Set<DonutGoliaths.Goliath>> onPick) {
        super(Component.literal("Goliath RTP"));
        this.picked = new LinkedHashSet<>();
        if (preselected != null) {
            this.picked.addAll(preselected);
        }
        this.onPick = onPick;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.layout();
        graphics.fill(0, 0, this.width, this.height, 0xC0081018);
        int side = this.cell * DonutGoliaths.GRID;
        graphics.fill(this.gridX - 14, this.gridY - 28, this.gridX + side + 14, this.gridY + side + 46, 0xF0141C24);
        graphics.outline(this.gridX - 14, this.gridY - 28, side + 28, side + 74, 0x66E7C07A);
        graphics.text(this.font, "GOLIATH RTP", this.gridX, this.gridY - 20, 0xFFF4FBFF, true);
        graphics.fill(this.gridX, this.gridY, this.gridX + side, this.gridY + side, 0xFF10161A);
        for (int region = 0; region < DonutGoliaths.CELLS.length; region++) {
            for (int[] tile : DonutGoliaths.CELLS[region]) {
                graphics.fill(this.gridX + tile[0] * this.cell, this.gridY + tile[1] * this.cell,
                    this.gridX + tile[2] * this.cell, this.gridY + tile[3] * this.cell, DonutGoliaths.COLORS[region]);
            }
        }
        for (DonutGoliaths.Goliath goliath : this.picked) {
            int[] tile = DonutGoliaths.CELLS[goliath.region()][goliath.index()];
            int x = this.gridX + tile[0] * this.cell;
            int y = this.gridY + tile[1] * this.cell;
            int w = (tile[2] - tile[0]) * this.cell;
            int h = (tile[3] - tile[1]) * this.cell;
            graphics.outline(x, y, w, h, 0xFFFFFFFF);
        }
        this.drawYou(graphics);
        String count = this.picked.isEmpty() ? "Drag goliaths, then GO" : this.picked.size() + " selected";
        graphics.text(this.font, count, this.gridX, this.gridY + side + 8, 0xFFD7E4EE, false);
        this.button(graphics, this.goX, this.goY, "GO", !this.picked.isEmpty());
        this.button(graphics, this.cancelX, this.goY, "CANCEL", false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.layout();
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }
        if (inside(event.x(), event.y(), this.goX, this.goY, 72, 18)) {
            this.confirm();
            return true;
        }
        if (inside(event.x(), event.y(), this.cancelX, this.goY, 72, 18)) {
            this.onClose();
            return true;
        }
        DonutGoliaths.Goliath hit = this.hit(event.x(), event.y());
        if (hit != null) {
            this.dragging = true;
            this.dragAdds = !this.picked.contains(hit);
            this.dragLast = null;
            this.paint(hit);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            this.paint(this.hit(event.x(), event.y()));
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        this.dragLast = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            this.confirm();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (!this.delivered) {
            this.delivered = true;
            this.onPick.accept(this.confirmed ? Set.copyOf(this.picked) : null);
        }
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(null);
        }
    }

    private void confirm() {
        if (this.picked.isEmpty() || this.confirmed) {
            return;
        }
        this.confirmed = true;
        this.onClose();
    }

    private void paint(DonutGoliaths.Goliath goliath) {
        if (goliath == null || goliath.equals(this.dragLast)) {
            return;
        }
        this.dragLast = goliath;
        if (this.dragAdds) {
            this.picked.add(goliath);
        } else {
            this.picked.remove(goliath);
        }
    }

    private DonutGoliaths.Goliath hit(double mouseX, double mouseY) {
        int u = (int) ((mouseX - this.gridX) / this.cell);
        int v = (int) ((mouseY - this.gridY) / this.cell);
        return DonutGoliaths.atCell(u, v);
    }

    private void layout() {
        int room = Math.min(this.width - 40, this.height - 90);
        this.cell = Math.max(4, Math.min(8, room / DonutGoliaths.GRID));
        int side = this.cell * DonutGoliaths.GRID;
        this.gridX = (this.width - side) / 2;
        this.gridY = (this.height - side) / 2 - 8;
        this.goX = this.gridX + side - 152;
        this.cancelX = this.gridX + side - 74;
        this.goY = this.gridY + side + 22;
    }

    private void drawYou(GuiGraphicsExtractor graphics) {
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.level == null
            || this.minecraft.level.dimension() != Level.OVERWORLD) {
            return;
        }
        double span = DonutGoliaths.HALF * 2.0D;
        double fx = (this.minecraft.player.getX() + DonutGoliaths.HALF) / span;
        double fz = (this.minecraft.player.getZ() + DonutGoliaths.HALF) / span;
        if (fx < 0.0D || fx >= 1.0D || fz < 0.0D || fz >= 1.0D) {
            return;
        }
        int side = this.cell * DonutGoliaths.GRID;
        int x = this.gridX + (int) (fx * side);
        int y = this.gridY + (int) (fz * side);
        graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFFFFF4EA);
    }

    private void button(GuiGraphicsExtractor graphics, int x, int y, String label, boolean lit) {
        graphics.fill(x, y, x + 72, y + 18, lit ? 0xCC3E9E6A : 0xCC2A3948);
        graphics.centeredText(this.font, label, x + 36, y + 5, 0xFFF4FBFF);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
