package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Module tile that opens a dedicated tool screen from ClickGUI or its keybind.
 */
public abstract class ToolModule extends Module {

    protected ToolModule(String name, int defaultKeyCode, Category category) {
        super(name, defaultKeyCode, category);
        this.setEnabled(true);
    }

    public abstract Screen createScreen(Screen parent);

    public String openButtonLabel() {
        return "OPEN";
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() == null) {
            client.gui.setScreen(this.createScreen(null));
        }
    }

    public void openFromGui(Screen parent) {
        Minecraft client = Minecraft.getInstance();
        client.gui.setScreen(this.createScreen(parent));
    }
}
