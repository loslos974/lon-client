package com.example.examplemod.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Text field with the Studio skin: 20px tall, rounded graphite plate, accent border while focused.
 * Behaves exactly like {@link EditBox}; other click-GUI styles keep the vanilla bordered look.
 */
public final class StudioField extends EditBox {
    private static final int INSET = 5;

    private final boolean skinned;
    private float focus;
    private long lastFrame;
    private int savedX;
    private int savedY;
    private int savedWidth;

    public StudioField(Font font, int x, int y, int width, int height, String name) {
        super(font, x, y, width, height, Component.literal(name));
        this.skinned = StudioUi.studio();
        if (this.skinned) {
            this.setBordered(false);
            this.setTextColor(StudioUi.TEXT);
        }
    }

    public StudioField(Font font, int x, int y, int width, String name) {
        this(font, x, y, width, StudioUi.CONTROL_H, name);
    }

    /** Moves and resizes in one call. */
    public StudioField place(int x, int y, int width) {
        this.setX(x);
        this.setY(y);
        this.setWidth(width);
        return this;
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (!this.skinned) {
            super.extractWidgetRenderState(graphics, mouseX, mouseY, delta);
            return;
        }
        long now = System.nanoTime();
        float dt = this.lastFrame == 0L ? 1.0F / 60.0F : Math.min(0.05F, (now - this.lastFrame) / 1_000_000_000.0F);
        this.lastFrame = now;
        this.focus = GuiMotion.hover(this.focus, this.isFocused(), dt);
        StudioUi.textField(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.focus);
        this.enter();
        super.extractWidgetRenderState(graphics, mouseX, mouseY, delta);
        this.leave();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (!this.skinned) {
            super.onClick(event, doubleClick);
            return;
        }
        this.enter();
        super.onClick(event, doubleClick);
        this.leave();
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (!this.skinned) {
            super.onDrag(event, dragX, dragY);
            return;
        }
        this.enter();
        super.onDrag(event, dragX, dragY);
        this.leave();
    }

    /** The unbordered vanilla box draws text at its own origin, so inset it into the plate. */
    private void enter() {
        this.savedX = this.getX();
        this.savedY = this.getY();
        this.savedWidth = this.getWidth();
        this.setX(this.savedX + INSET);
        this.setY(this.savedY + (this.getHeight() - 8) / 2);
        this.setWidth(Math.max(8, this.savedWidth - INSET * 2));
    }

    private void leave() {
        this.setWidth(this.savedWidth);
        this.setX(this.savedX);
        this.setY(this.savedY);
    }
}
