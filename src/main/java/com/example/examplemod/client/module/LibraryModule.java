package com.example.examplemod.client.module;

import com.example.examplemod.client.MediaLibraryScreen;
import net.minecraft.client.Minecraft;

/** Opens the screenshot and recording library. */
public final class LibraryModule extends Module {
    public LibraryModule() {
        super("LIBRARY", -1, Category.STREAMING);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() == null) {
            client.gui.setScreen(new MediaLibraryScreen(null));
        }
    }
}
