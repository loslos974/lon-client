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
        graphics.fill(0, 0, this.width, this.height, 0x88080C12);
        int panelWidth = this.columns * 20 + 16;
        int panelHeight = this.rows * 20 + 36;
        graphics.fill(this.left, this.top, this.left + panelWidth, this.top + panelHeight, 0xF0141C28);
        graphics.outline(this.left, this.top, panelWidth, panelHeight, 0xFF8FE2E7);
        graphics.text(this.font, this.getTitle().getString(), this.left + 8, this.top + 8, 0xFFF4FBFF, true);
        graphics.text(this.font, "LOCAL", this.left + panelWidth - 36, this.top + 8, 0xFF9ED4E4, false);
        ItemStack hovered = ItemStack.EMPTY;
        for (int index = 0; index < this.stacks.size(); index++) {
            int column = index % this.columns;
            int row = index / this.columns;
            int x = this.left + 8 + column * 20;
            int y = this.top + 24 + row * 20;
            graphics.fill(x, y, x + 18, y + 18, 0x70414E5A);
            graphics.outline(x, y, 18, 18, 0x66596B79);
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
            String name = hovered.getHoverName().getString();
            int textWidth = this.font.width(name);
            int tipX = Math.min(mouseX + 8, this.width - textWidth - 12);
            int tipY = Math.max(4, mouseY - 16);
            graphics.fill(tipX - 3, tipY - 2, tipX + textWidth + 4, tipY + 10, 0xF0101010);
            graphics.text(this.font, name, tipX, tipY, 0xFFF4FBFF, true);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
