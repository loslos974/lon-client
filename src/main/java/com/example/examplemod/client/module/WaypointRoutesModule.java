package com.example.examplemod.client.module;

import com.example.examplemod.client.RouteJournalScreen;
import net.minecraft.client.gui.screens.Screen;

public final class WaypointRoutesModule extends ToolModule {
    public WaypointRoutesModule() {
        super("WP ROUTES", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Link waypoints into a trip with distance and Nether conversions.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN ROUTES";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new RouteJournalScreen(parent, RouteJournalScreen.Tab.ROUTES);
    }
}
