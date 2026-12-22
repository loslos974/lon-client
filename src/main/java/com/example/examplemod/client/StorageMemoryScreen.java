package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Local view of a container this client already opened. Closing it sends nothing. */
public final class StorageMemoryScreen extends Screen {
    private final List<ItemStack> stacks;
    private int left;
    private int top;
    private int columns;
    private int rows;

    public StorageMemoryScreen(String title, List<ItemStack> stacks) {
        super(Component.literal(title));
        this.stacks = stacks;
    }

    @Override
    protected void init() {
        this.columns = this.stacks.size() >= 9 ? 9 : Math.max(1, this.stacks.size());
        this.rows = Math.max(1, (this.stacks.size() + this.columns - 1) / this.columns);
        int width = this.columns * 20 + 16;
        int height = this.rows * 20 + 36;
        this.left = (this.width - width) / 2;
        this.top = (this.height - height) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        StudioUi.scrim(graphics, this.width, this.height, 0.7F);
        int panelWidth = this.columns * 20 + 16;
        int panelHeight = this.rows * 20 + 36;
        StudioUi.window(graphics, this.left, this.top, panelWidth, panelHeight, 1.0F);
        StudioUi.title(graphics, this.font, this.getTitle().getString(), this.left + 8, this.top + 8, panelWidth - 52);
        StudioUi.label(graphics, this.font, "LOCAL", this.left + panelWidth - 40, this.top + 8, 36, StudioUi.ACCENT);
        ItemStack hovered = ItemStack.EMPTY;
        for (int index = 0; index < this.stacks.size(); index++) {
            int column = index % this.columns;
            int row = index / this.columns;
            int x = this.left + 8 + column * 20;
            int y = this.top + 24 + row * 20;
            StudioUi.round(graphics, x, y, 18, 18, 2, 0x70414E5A);
            ItemStack stack = this.stacks.get(index);
            if (!stack.isEmpty()) {
                graphics.item(stack, x + 1, y + 1);
                graphics.itemDecorations(this.font, stack, x + 1, y + 1);
            }
            if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
                hovered = stack;
            }
        }
        if (!hovered.isEmpty()) {
            StudioUi.tooltip(graphics, this.font, mouseX, mouseY, this.width, this.height, hovered.getHoverName().getString());
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
