package com.example.examplemod.client.module;

import com.example.examplemod.client.InventoryToolkitScreen;
import net.minecraft.client.gui.screens.Screen;

public final class LoadoutCompareModule extends ToolModule {
    public LoadoutCompareModule() {
        super("LOADOUT", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Snapshot armor and held items with durability for side-by-side compare.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN LOADOUTS";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new InventoryToolkitScreen(parent, InventoryToolkitScreen.Tab.LOADOUT);
    }
}
