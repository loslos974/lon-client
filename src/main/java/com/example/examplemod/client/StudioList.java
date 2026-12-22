package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Scrolling list model shared by the menu screens: eased pixel scrolling, visible-range math,
 * hit testing that respects the clip rectangle, per-row hover blend and a scrollbar.
 *
 * <p>Usage per frame: {@link #tick}, {@link #begin}, draw rows {@link #first()}..{@link #last()} at
 * {@link #rowY(int)}, {@link #end}, {@link #scrollbar}. Rows are fixed height so nothing is measured
 * or allocated while drawing.
 */
final class StudioList {
    private int x;
    private int y;
    private int width;
    private int height;
    private int rowHeight = StudioUi.CONTROL_H;
    private int gap = StudioUi.GAP;
    private int count;
    private float scroll;
    private float target;
    private float[] hover = new float[0];
    private int hot = -1;

    /** Sets the clip rectangle. */
    void bounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.clamp();
    }

    /** Sets the row model; keeps the scroll position when it is still valid. */
    void rows(int count, int rowHeight, int gap) {
        this.count = Math.max(0, count);
        this.rowHeight = Math.max(1, rowHeight);
        this.gap = Math.max(0, gap);
        if (this.hover.length < this.count) {
            float[] grown = new float[Math.max(this.count, this.hover.length * 2)];
            System.arraycopy(this.hover, 0, grown, 0, this.hover.length);
            this.hover = grown;
        }
        this.clamp();
    }

    void count(int count) {
        this.rows(count, this.rowHeight, this.gap);
    }

    int count() {
        return this.count;
    }

    int x() {
        return this.x;
    }

    int y() {
        return this.y;
    }

    int width() {
        return this.width;
    }

    int height() {
        return this.height;
    }

    /** Width available to rows (leaves room for the scrollbar when one is needed). */
    int rowWidth() {
        return this.width - (this.maxScroll() > 0 ? 6 : 0);
    }

    int rowHeight() {
        return this.rowHeight;
    }

    private int step() {
        return this.rowHeight + this.gap;
    }

    int contentHeight() {
        return this.count == 0 ? 0 : this.count * this.step() - this.gap;
    }

    int maxScroll() {
        return Math.max(0, this.contentHeight() - this.height);
    }

    private void clamp() {
        this.target = Math.max(0.0F, Math.min(this.target, this.maxScroll()));
        this.scroll = Math.max(0.0F, Math.min(this.scroll, this.maxScroll()));
    }

    void reset() {
        this.scroll = 0.0F;
        this.target = 0.0F;
        this.hot = -1;
        java.util.Arrays.fill(this.hover, 0.0F);
    }

    /** True while the glide has not reached its target (callers may skip work when false). */
    boolean moving() {
        return this.scroll != this.target;
    }

    /** Advances the glide and the hot row. Call once per frame before drawing. */
    void tick(float dt, double mouseX, double mouseY) {
        if (this.scroll != this.target) {
            this.scroll = ClientPreferences.anim("scroll")
                ? GuiMotion.chase(this.scroll, this.target, dt, 0.07F) : this.target;
            if (Math.abs(this.scroll - this.target) < 0.25F) {
                this.scroll = this.target;
            }
        }
        this.hot = this.rowAt(mouseX, mouseY);
    }

    int first() {
        return Math.max(0, Math.round(this.scroll) / this.step());
    }

    /** Last row that is at least partly visible (inclusive); {@code first() > last()} when empty. */
    int last() {
        return Math.min(this.count - 1, (Math.round(this.scroll) + this.height - 1) / this.step());
    }

    int rowY(int index) {
        return this.y + index * this.step() - Math.round(this.scroll);
    }

    boolean contains(double mouseX, double mouseY) {
        return StudioUi.inside(mouseX, mouseY, this.x, this.y, this.width, this.height);
    }

    /** Row under the pointer, or -1 (also -1 over the gap between rows or outside the clip). */
    int rowAt(double mouseX, double mouseY) {
        if (this.count == 0 || !this.contains(mouseX, mouseY)) {
            return -1;
        }
        int local = (int) Math.floor(mouseY) - this.y + Math.round(this.scroll);
        int index = local / this.step();
        if (index < 0 || index >= this.count || local % this.step() >= this.rowHeight) {
            return -1;
        }
        return index;
    }

    /** Eased hover blend for a visible row. */
    float hover(int index, float dt) {
        if (index < 0 || index >= this.hover.length) {
            return 0.0F;
        }
        this.hover[index] = GuiMotion.hover(this.hover[index], index == this.hot, dt);
        return this.hover[index];
    }

    int hot() {
        return this.hot;
    }

    /** Mouse wheel: one row per notch. Returns true when the list consumed it. */
    boolean wheel(double amount) {
        if (this.maxScroll() <= 0 || amount == 0.0D) {
            return false;
        }
        this.target = Math.max(0.0F, Math.min(this.maxScroll(), this.target - (float) Math.signum(amount) * this.step()));
        return true;
    }

    /** Scrolls the smallest amount that brings a row fully into view. */
    void reveal(int index) {
        if (index < 0 || index >= this.count) {
            return;
        }
        int top = index * this.step();
        int bottom = top + this.rowHeight;
        if (top < this.target) {
            this.target = top;
        } else if (bottom > this.target + this.height) {
            this.target = bottom - this.height;
        }
        this.clamp();
    }

    void begin(GuiGraphicsExtractor graphics) {
        StudioUi.clip(graphics, this.x, this.y, this.width, this.height);
    }

    void end(GuiGraphicsExtractor graphics) {
        StudioUi.unclip(graphics);
    }

    void scrollbar(GuiGraphicsExtractor graphics) {
        StudioUi.scrollbar(graphics, this.x + this.width - 3, this.y, this.height, this.contentHeight(),
            this.height, this.scroll);
    }
}
