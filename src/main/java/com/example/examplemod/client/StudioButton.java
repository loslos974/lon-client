package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * A native Minecraft button with the Studio skin when the default theme is active.
 *
 * <p>{@link #themed} buttons (used by the client's own menu screens) also follow the other click-GUI
 * styles; plain ones fall back to vanilla buttons so vanilla screens keep their look.
 */
public final class StudioButton extends Button.Plain {
    private final boolean primary;
    private final boolean themed;
    private float hover;
    private float lit;
    private long lastFrame;
    private boolean on;
    private int tone;
    private String label = "";

    public StudioButton(int x, int y, int width, int height, String label, boolean primary, Button.OnPress onPress) {
        this(x, y, width, height, label, primary, false, onPress);
    }

    private StudioButton(int x, int y, int width, int height, String label, boolean primary, boolean themed,
                         Button.OnPress onPress) {
        super(x, y, width, height, Component.literal(label), onPress, DEFAULT_NARRATION);
        this.primary = primary;
        this.themed = themed;
        this.label = label;
    }

    /** Standard 20px menu button that follows the selected click-GUI style. */
    public static StudioButton themed(int x, int y, int width, int height, String label, boolean primary,
                                      Button.OnPress onPress) {
        return new StudioButton(x, y, width, height, label, primary, true, onPress);
    }

    /** Lights the button like a selected tab or an enabled toggle. */
    public StudioButton setLit(boolean lit) {
        this.on = lit;
        return this;
    }

    public boolean isLit() {
        return this.on;
    }

    /** Overrides the label color (for example {@link StudioUi#DANGER}); 0 restores the default. */
    public StudioButton setTone(int color) {
        this.tone = color;
        return this;
    }

    public StudioButton setLabel(String text) {
        this.label = text == null ? "" : text;
        super.setMessage(Component.literal(this.label));
        return this;
    }

    @Override
    public void setMessage(Component message) {
        super.setMessage(message);
        this.label = message == null ? "" : message.getString();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        boolean studio = StudioUi.studio();
        if (!studio && !this.themed) {
            super.extractContents(graphics, mouseX, mouseY, delta);
            return;
        }
        long now = System.nanoTime();
        float dt = this.lastFrame == 0L ? 1.0F / 60.0F : Math.min(0.05F, (now - this.lastFrame) / 1_000_000_000.0F);
        this.lastFrame = now;
        this.hover = GuiMotion.hover(this.hover, this.active && this.isHoveredOrFocused(), dt);
        boolean lit = this.active && (this.primary || this.on);
        this.lit = GuiMotion.blend(this.lit, lit, dt);
        Font font = Minecraft.getInstance().font;
        int width = this.getWidth();
        int height = this.getHeight();
        if (!studio) {
            ClickGuiScreen.drawMenuButton(graphics, font, this.getX(), this.getY(), width, height,
                StudioUi.fit(font, this.label, width - 8), lit);
            return;
        }
        StudioUi.control(graphics, this.getX(), this.getY(), width, height, this.lit, this.hover,
            this.isFocused(), this.alpha);
        String text = StudioUi.fit(font, this.label, width - 8);
        int color = !this.active ? StudioUi.DIM : this.tone != 0 ? this.tone : StudioUi.TEXT;
        graphics.text(font, text, this.getX() + (width - StudioUi.width(font, text)) / 2,
            this.getY() + (height - 8) / 2, StudioUi.fade(color, this.alpha), false);
    }
}
