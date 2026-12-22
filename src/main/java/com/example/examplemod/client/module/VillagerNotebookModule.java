package com.example.examplemod.client.module;

import com.example.examplemod.client.InventoryToolkitScreen;
import net.minecraft.client.gui.screens.Screen;

public final class VillagerNotebookModule extends ToolModule {
    public VillagerNotebookModule() {
        super("VILLAGER NOTES", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Bookmarks trades from merchant screens you open and lets you search them.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN NOTEBOOK";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new InventoryToolkitScreen(parent, InventoryToolkitScreen.Tab.VILLAGERS);
    }
}
