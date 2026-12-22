package com.example.examplemod.client.module;

import com.example.examplemod.client.SessionToolsScreen;
import net.minecraft.client.gui.screens.Screen;

public final class SessionReplayModule extends ToolModule {
    public SessionReplayModule() {
        super("SESSION REPLAY", -1, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "Keep the last 30 seconds of movement as an inspectable scrubbable clip.";
    }

    @Override
    public String openButtonLabel() {
        return "OPEN REPLAY";
    }

    @Override
    public Screen createScreen(Screen parent) {
        return new SessionToolsScreen(parent, SessionToolsScreen.Tab.REPLAY);
    }
}
