package com.example.examplemod.client.module;

import com.example.examplemod.client.RouteJournalScreen;
import net.minecraft.client.gui.screens.Screen;

public final class WorldJournalModule extends ToolModule {
    public WorldJournalModule() {
        super("WORLD JOURNAL", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Attach searchable notes to coordinates, worlds, servers, and tags.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN JOURNAL";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new RouteJournalScreen(parent, RouteJournalScreen.Tab.JOURNAL);
    }
}
