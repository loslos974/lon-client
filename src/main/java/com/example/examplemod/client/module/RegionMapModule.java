package com.example.examplemod.client.module;

/** Donut menu entry for the saved Region Map HUD element. */
public final class RegionMapModule extends Module {
    private boolean numbers;
    private boolean legend;

    RegionMapModule() {
        super("REGION MAP", -1, Category.DONUT);
        this.reloadOptions();
    }

    @Override
    public String panelNote() {
        return "DonutSMP regions, goliaths and a directional position marker.";
    }

    @Override
    public boolean isEnabled() {
        return ModuleManager.HUD.isElementEnabled(HudModule.REGION);
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (enabled != this.isEnabled()) {
            ModuleManager.HUD.toggleElement(HudModule.REGION);
            ModuleManager.HUD.saveSettings();
        }
    }

    @Override
    public void toggle() {
        this.setEnabled(!this.isEnabled());
        this.announceToggle();
    }

    public boolean showsNumbers() {
        return this.numbers;
    }

    public boolean showsLegend() {
        return this.legend;
    }

    public void toggleNumbers() {
        this.numbers = !this.numbers;
        saveSetting("region_map_numbers", Boolean.toString(this.numbers));
    }

    public void toggleLegend() {
        this.legend = !this.legend;
        saveSetting("region_map_legend", Boolean.toString(this.legend));
    }

    public void reloadOptions() {
        this.numbers = read("region_map_numbers");
        this.legend = read("region_map_legend");
    }

    private static boolean read(String key) {
        return !"false".equalsIgnoreCase(getSavedSetting(key));
    }
}
