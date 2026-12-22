package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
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
    private String statText;
    private int statWidth;
    private int statFps = -1;
    private boolean statOptimized;

    public PerformanceModule() {
        super("PERFORMANCE", -1, Category.MISC);
        this.optimize = !"false".equals(getSavedSetting("perf_optimize"));
        // On by default so distant mobs are skipped without the user having to find this module.
        // The FPS plate stays opt-in unless it was saved on.
        this.setEnabled(true);
        this.showStats = "true".equals(getSavedSetting("perf_stats"));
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
        boolean optimized = optimizationsEnabled();
        int fps = client.getFps();
        if (this.statText == null || fps != this.statFps || optimized != this.statOptimized) {
            this.statFps = fps;
            this.statOptimized = optimized;
            this.statText = (optimized ? "Optimized" : "Standard") + "  ·  " + fps + " FPS";
            this.statWidth = client.font.width(this.statText);
        }
        int width = HudLayout.panelWidth(this.statWidth);
        int height = HudLayout.singleHeight(client.font);
        if (!HudLayout.claim(HudLayout.PERFORMANCE, width, height)) {
            return;
        }
        HudLayout.singleLine(graphics, client.font, this.statText, HudLayout.x(HudLayout.PERFORMANCE),
            HudLayout.y(HudLayout.PERFORMANCE), width, 0xFFB7A0FF);
    }
}
