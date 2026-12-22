package com.example.examplemod.client.module;

import com.example.examplemod.client.SessionToolsScreen;
import net.minecraft.client.gui.screens.Screen;

public final class ConnectionTimelineModule extends ToolModule {
    public ConnectionTimelineModule() {
        super("NET TIMELINE", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Graph measured ping and FPS so network lag and client stutter are easier to tell apart.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN TIMELINE";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new SessionToolsScreen(parent, SessionToolsScreen.Tab.CONNECTION);
    }
}
