package com.example.examplemod.client.module;

/** Shows the picture of a filled map in its tooltip. */
public final class MapTooltipModule extends Module {
    public MapTooltipModule() {
        super("MAP TOOLTIP", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
        this.setEnabled(true);
    }

    @Override
    public String panelNote() {
        return "Hover a filled map and the tooltip draws the map.";
    }
}
