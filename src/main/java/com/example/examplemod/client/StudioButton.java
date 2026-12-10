package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A native Minecraft button with the Studio skin when the default theme is active. */
public final class StudioButton extends Button.Plain {
    private final boolean primary;
    private float hover;
    private long lastFrame;

    public StudioButton(int x, int y, int width, int height, String label, boolean primary, Button.OnPress onPress) {
        super(x, y, width, height, Component.literal(label), onPress, DEFAULT_NARRATION);
        this.primary = primary;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (ClickGuiScreen.styleIndex() != 0) {
            super.extractContents(graphics, mouseX, mouseY, delta);
            return;
        }
        float target = this.active && this.isHoveredOrFocused() ? 1.0F : 0.0F;
        long now = System.nanoTime();
        float dt = this.lastFrame == 0L ? 1.0F / 60.0F : Math.min(0.05F, (now - this.lastFrame) / 1_000_000_000.0F);
        this.lastFrame = now;
        this.hover = ClientPreferences.anim("hover") ? GuiMotion.damp(this.hover, target, dt, 0.075F) : target;
        StudioUi.control(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
            this.primary && this.active ? 1.0F : 0.0F, this.hover, this.isFocused());
        Font font = Minecraft.getInstance().font;
        String text = font.plainSubstrByWidth(this.getMessage().getString(), Math.max(0, this.getWidth() - 10));
        graphics.text(font, text, this.getX() + (this.getWidth() - font.width(text)) / 2,
            this.getY() + (this.getHeight() - 8) / 2, this.active ? StudioUi.TEXT : StudioUi.MUTED, false);
    }
}
