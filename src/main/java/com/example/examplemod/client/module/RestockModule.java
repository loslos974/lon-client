package com.example.examplemod.client.module;

import com.example.examplemod.client.InventoryToolkitScreen;
import net.minecraft.client.gui.screens.Screen;

public final class RestockModule extends ToolModule {
    public RestockModule() {
        super("RESTOCK", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Save hotbar kits and see what you are missing before leaving base.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN RESTOCK";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new InventoryToolkitScreen(parent, InventoryToolkitScreen.Tab.RESTOCK);
    }
}
