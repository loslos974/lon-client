package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Thanks for the projects this client builds on. */
public final class CreditsScreen extends StudioScreen {
    private static final String[] LINES = {
        "OpSec",
        "ViaFabricPlus",
        "Shulker Box Tooltip"
    };

    public CreditsScreen(Screen parent) {
        super(Component.literal("Credits"), parent);
    }

    @Override
    protected void init() {
        this.layoutWindow(360, 240);
        this.buildHeader("THANKS", null, 0, index -> {
        });
        this.addRenderableWidget(StudioButton.themed(this.winX + (this.winW - 80) / 2,
            this.winY + this.winH - StudioUi.PAD - StudioUi.CONTROL_H, 80, StudioUi.CONTROL_H, "BACK", true,
            button -> this.onClose()));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.beginFrame(graphics);
        int y = this.bodyY + 8;
        for (String line : LINES) {
            StudioUi.labelCentered(graphics, this.font, line, this.winX + this.winW / 2, y, this.bodyW, StudioUi.ACCENT);
            y += 22;
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.endFrame(graphics);
    }
}
