package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Thanks for the projects this client builds on. */
public final class CreditsScreen extends Screen {
    private static final String[] LINES = {
        "OpSec",
        "ViaFabricPlus",
        "Shulker Box Tooltip"
    };

    private final Screen parent;

    public CreditsScreen(Screen parent) {
        super(Component.literal("Credits"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.addRenderableWidget(Button.builder(Component.literal("Back"), button -> this.onClose())
            .bounds(this.width / 2 - 40, this.height / 2 + 72, 80, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101824);
        graphics.centeredText(this.font, "THANKS", this.width / 2, this.height / 2 - 70, 0xFFF4FBFF);
        int y = this.height / 2 - 36;
        for (String line : LINES) {
            graphics.centeredText(this.font, line, this.width / 2, y, 0xFF9ED4E4);
            y += 22;
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
