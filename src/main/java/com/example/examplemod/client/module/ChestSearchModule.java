package com.example.examplemod.client.module;

import com.example.examplemod.client.InventoryToolkitScreen;
import net.minecraft.client.gui.screens.Screen;

public final class ChestSearchModule extends ToolModule {
    public ChestSearchModule() {
        super("CHEST SEARCH", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Search items across Storage Memory containers with last-seen age.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN CHEST SEARCH";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new InventoryToolkitScreen(parent, InventoryToolkitScreen.Tab.CHEST_SEARCH);
    }
}
