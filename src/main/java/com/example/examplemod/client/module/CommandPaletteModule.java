package com.example.examplemod.client.module;

import com.example.examplemod.client.BlockDisplayStudioScreen;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/**
 * Visual Create-style tool for authoring block_display summons without hand-writing NBT.
 */
public final class CommandPaletteModule extends ToolModule {

    public CommandPaletteModule() {
        super("DISPLAY STUDIO", GLFW.GLFW_KEY_PERIOD, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Place block displays on a grid, tweak scale and offsets, then copy the summon commands.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN DISPLAY STUDIO";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new BlockDisplayStudioScreen(parent);
    }
}
