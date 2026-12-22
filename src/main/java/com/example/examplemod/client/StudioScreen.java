package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.function.IntConsumer;

/**
 * Base for the client's menu windows. Gives every screen the same window frame, title bar, tab row,
 * close button, status line, frame clock and fade/slide intro, so layout code only has to place content
 * inside {@code body*}.
 *
 * <pre>
 * init():   layoutWindow(maxW, maxH); buildHeader("TITLE", tabs, active, onTab); ...content widgets...
 * render:   beginFrame(g); ...content...; super.extractRenderState(...); endFrame(g);
 * </pre>
 */
abstract class StudioScreen extends Screen {
    /** Pixels reserved under the body for the status line. */
    private static final int STATUS_SPACE = 20;
    private static final float OPEN_SECONDS = 0.22F;

    protected final Screen parent;
    private final GuiMotion.Clock clock = new GuiMotion.Clock();
    /** Seconds since the previous frame, frame-rate independent. */
    protected float dt = 1.0F / 60.0F;
    /** 0..1 eased intro progress. */
    protected float shown;
    private float reveal;
    private boolean slid;

    protected int winX;
    protected int winY;
    protected int winW;
    protected int winH;
    protected int bodyX;
    protected int bodyY;
    protected int bodyW;
    protected int bodyH;

    protected String status = "";
    protected int statusColor = StudioUi.MUTED;

    private String heading = "";
    private int headingWidth;
    private StudioButton[] tabButtons = new StudioButton[0];

    protected StudioScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
        float start = ClientPreferences.anim("open") ? 0.0F : 1.0F;
        this.reveal = start;
        this.shown = start;
    }

    @Override
    public void added() {
        super.added();
        this.clock.reset();
        if (ClientPreferences.anim("open")) {
            this.reveal = 0.0F;
            this.shown = 0.0F;
        }
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
        // The window already sits on a dark scrim; skipping the blur pass is a free frame-rate win.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- layout ----------------------------------------------------------------------------------

    /**
     * Centers a window no larger than the given size, clamped to the screen so it fits at any GUI
     * scale, and resets the body rectangle below a single-row title bar.
     */
    protected final void layoutWindow(int maxWidth, int maxHeight) {
        int margin = this.width < 300 || this.height < 190 ? 4 : 12;
        this.winW = Math.max(1, Math.min(maxWidth, this.width - margin * 2));
        this.winH = Math.max(1, Math.min(maxHeight, this.height - margin * 2));
        this.winX = (this.width - this.winW) / 2;
        this.winY = (this.height - this.winH) / 2;
        this.bodyX = this.winX + StudioUi.PAD;
        this.bodyW = Math.max(1, this.winW - StudioUi.PAD * 2);
        this.bodyY = this.winY + StudioUi.TITLE_H + StudioUi.PAD;
        this.bodyH = Math.max(1, this.winH - StudioUi.TITLE_H - StudioUi.PAD - STATUS_SPACE);
    }

    /** Window that fills the screen with an even margin. */
    protected final void layoutFullWindow() {
        this.layoutWindow(Integer.MAX_VALUE / 4, Integer.MAX_VALUE / 4);
    }

    /**
     * Adds the CLOSE button and an optional tab row. Tabs sit in the title bar when they fit,
     * otherwise on their own row and the body moves down accordingly.
     */
    protected final void buildHeader(String title, String[] tabs, int active, IntConsumer onTab) {
        this.heading = title;
        int closeW = 52;
        int closeX = this.winX + this.winW - StudioUi.PAD - closeW;
        this.addRenderableWidget(StudioButton.themed(closeX, this.winY + 4, closeW, StudioUi.CONTROL_H, "CLOSE",
            false, button -> this.onClose()));
        int titleW = StudioUi.width(this.font, title);
        this.headingWidth = Math.max(16, Math.min(titleW, closeX - this.winX - StudioUi.PAD * 2 - 4));
        this.tabButtons = new StudioButton[tabs == null ? 0 : tabs.length];
        if (tabs == null || tabs.length == 0) {
            return;
        }
        int[] widths = new int[tabs.length];
        int total = StudioUi.GAP * (tabs.length - 1);
        for (int index = 0; index < tabs.length; index++) {
            widths[index] = Math.max(48, StudioUi.width(this.font, tabs[index]) + 16);
            total += widths[index];
        }
        int tabX = this.winX + StudioUi.PAD + 4 + titleW + 16;
        int tabY = this.winY + 4;
        boolean ownRow = tabX + total > closeX - StudioUi.PAD;
        if (ownRow) {
            tabX = this.winX + StudioUi.PAD;
            tabY = this.winY + StudioUi.TITLE_H + StudioUi.GAP;
            int room = this.winW - StudioUi.PAD * 2;
            if (total > room) {
                int each = Math.max(32, (room - StudioUi.GAP * (tabs.length - 1)) / tabs.length);
                java.util.Arrays.fill(widths, each);
            }
            int shift = StudioUi.CONTROL_H + StudioUi.GAP;
            this.bodyY += shift;
            this.bodyH = Math.max(1, this.bodyH - shift);
        }
        for (int index = 0; index < tabs.length; index++) {
            final int tab = index;
            StudioButton button = StudioButton.themed(tabX, tabY, widths[index], StudioUi.CONTROL_H, tabs[index],
                false, pressed -> {
                    this.selectTab(tab);
                    onTab.accept(tab);
                });
            button.setLit(index == active);
            this.tabButtons[index] = this.addRenderableWidget(button);
            tabX += widths[index] + StudioUi.GAP;
        }
    }

    private void selectTab(int active) {
        for (int index = 0; index < this.tabButtons.length; index++) {
            if (this.tabButtons[index] != null) {
                this.tabButtons[index].setLit(index == active);
            }
        }
    }

    // ---- frame -----------------------------------------------------------------------------------

    /** Steps the clock and intro, draws scrim, window and title, and starts the slide-in offset. */
    protected final void beginFrame(GuiGraphicsExtractor graphics) {
        this.dt = this.clock.tick();
        if (this.reveal < 1.0F) {
            this.reveal = ClientPreferences.anim("open") ? Math.min(1.0F, this.reveal + this.dt / OPEN_SECONDS) : 1.0F;
            this.shown = this.reveal >= 1.0F ? 1.0F : GuiMotion.easeOut(this.reveal);
        }
        StudioUi.scrim(graphics, this.width, this.height, this.shown);
        int slide = Math.round((1.0F - this.shown) * 10.0F);
        this.slid = slide != 0;
        if (this.slid) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, (float) slide);
        }
        this.drawWindow(graphics, this.winX, this.winY, this.winW, this.winH, true);
    }

    /** Window plate, plus the title and rule when {@code titled}. Extra panels pass false. */
    protected final void drawWindow(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean titled) {
        StudioUi.window(graphics, x, y, width, height, 1.0F);
        if (titled) {
            StudioUi.title(graphics, this.font, this.heading, x + StudioUi.PAD + 4,
                y + (StudioUi.TITLE_H - 8) / 2, this.headingWidth);
            StudioUi.rule(graphics, x + StudioUi.PAD, x + width - StudioUi.PAD, y + StudioUi.TITLE_H);
        }
    }

    /** Draws the status line and the fade veil, then ends the slide. Call after the widgets. */
    protected final void endFrame(GuiGraphicsExtractor graphics) {
        this.endFrame(graphics, this.winX, this.winY, this.winW, this.winH);
    }

    /** As {@link #endFrame(GuiGraphicsExtractor)} for a window whose veil covers the given rectangle. */
    protected final void endFrame(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (!this.status.isEmpty()) {
            StudioUi.label(graphics, this.font, this.status, this.bodyX, this.winY + this.winH - StudioUi.PAD - 8,
                this.bodyW, this.statusColor);
        }
        this.veil(graphics, x, y, width, height);
        if (this.slid) {
            graphics.pose().popMatrix();
            this.slid = false;
        }
    }

    /** Fades a panel in by covering it with a shrinking dark layer. */
    protected final void veil(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (this.shown >= 0.995F) {
            return;
        }
        int alpha = Math.round((1.0F - this.shown) * 0xE0);
        if (alpha > 0) {
            StudioUi.round(graphics, x, y, width, height, StudioUi.RADIUS_WINDOW, (alpha << 24) | 0x131A24);
        }
    }

    // ---- status ----------------------------------------------------------------------------------

    protected final void say(String text) {
        this.status = text == null ? "" : text;
        this.statusColor = StudioUi.muted();
    }

    protected final void good(String text) {
        this.status = text == null ? "" : text;
        this.statusColor = StudioUi.OK;
    }

    protected final void warn(String text) {
        this.status = text == null ? "" : text;
        this.statusColor = StudioUi.WARN;
    }

    // ---- input -----------------------------------------------------------------------------------

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE && this.shouldCloseOnEsc() && !this.escapeHandledByChild()) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    /** Hook for screens that let ESC clear a focused text field first. */
    protected boolean escapeHandledByChild() {
        return false;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
