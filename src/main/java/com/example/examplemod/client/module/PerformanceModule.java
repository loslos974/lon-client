package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Replaces FPS Boost. While Optimize is on, world scans wait longer and distant mobs are not drawn.
 * Turning the module off puts both back.
 */
public final class PerformanceModule extends Module {

    private boolean optimize = true;
    private boolean showStats = true;
    private boolean distanceCull = true;
    private float scanBudgetMs = 2.0F;

    public PerformanceModule() {
        super("PERFORMANCE", -1, Category.MISC);
        this.optimize = !"false".equals(getSavedSetting("perf_optimize"));
        this.showStats = !"false".equals(getSavedSetting("perf_stats"));
        this.distanceCull = !"false".equals(getSavedSetting("perf_cull"));
        try {
            String saved = getSavedSetting("perf_budget");
            if (saved != null) {
                this.scanBudgetMs = Math.max(0.5F, Math.min(8.0F, Float.parseFloat(saved)));
            }
        } catch (NumberFormatException ignored) {
            this.scanBudgetMs = 2.0F;
        }
    }

    public boolean optimize() {
        return this.optimize;
    }

    public boolean showStats() {
        return this.showStats;
    }

    public boolean distanceCull() {
        return this.distanceCull;
    }

    public float scanBudgetMs() {
        return this.scanBudgetMs;
    }

    public void toggleOptimize() {
        this.optimize = !this.optimize;
        saveSetting("perf_optimize", Boolean.toString(this.optimize));
    }

    public void toggleStats() {
        this.showStats = !this.showStats;
        saveSetting("perf_stats", Boolean.toString(this.showStats));
    }

    public void toggleCull() {
        this.distanceCull = !this.distanceCull;
        saveSetting("perf_cull", Boolean.toString(this.distanceCull));
    }

    public void cycleBudget() {
        float next = this.scanBudgetMs + 0.5F;
        if (next > 8.0F) {
            next = 0.5F;
        }
        this.scanBudgetMs = next;
        saveSetting("perf_budget", Float.toString(this.scanBudgetMs));
    }

    public static boolean optimizationsEnabled() {
        PerformanceModule module = ModuleManager.PERFORMANCE;
        return module.isEnabled() && module.optimize;
    }

    public static boolean cullDistant() {
        PerformanceModule module = ModuleManager.PERFORMANCE;
        return module.isEnabled() && module.distanceCull;
    }

    public static int blockScanGap() {
        if (!optimizationsEnabled()) {
            return 10;
        }
        return Math.max(2, Math.min(40, Math.round(20.0F / ModuleManager.PERFORMANCE.scanBudgetMs)));
    }

    public static long scanIntervalNanos(long base) {
        if (!optimizationsEnabled()) {
            return base;
        }
        return (long) (base * (2.0F / ModuleManager.PERFORMANCE.scanBudgetMs));
    }

    public void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || !this.showStats || client.gui.screen() != null || client.font == null) {
            return;
        }
        String text = (optimizationsEnabled() ? "Optimized" : "Standard")
            + "  ·  " + client.getFps() + " FPS";
        int width = client.font.width(text) + 12;
        int x = Math.max(4, client.getWindow().getGuiScaledWidth() - width - 6);
        int y = Math.max(4, client.getWindow().getGuiScaledHeight() - 18);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        ClickGuiScreen.drawStyledPlate(graphics, 0, 0, width, client.font.lineHeight + 6, 0xFFB7A0FF);
        graphics.text(client.font, text, 6, 3, ClickGuiScreen.hudTextColor(), false);
        graphics.pose().popMatrix();
    }
}
