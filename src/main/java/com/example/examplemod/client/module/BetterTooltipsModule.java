package com.example.examplemod.client.module;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.glfw.GLFW;

import com.example.examplemod.client.StudioUi;

public final class BetterTooltipsModule extends Module implements VisualOptions {
    private final Option contents = Option.choice("better_tooltip_boxes", "Container preview", 1, "Off", "Grid", "Compact");
    private final Option identifiers = Option.choice("better_tooltip_ids", "Item ID", 0, "Off", "On");
    private final Option durability = Option.choice("better_tooltip_durability", "Remaining uses", 1, "Off", "On");
    private final List<Option> options = List.of(contents, identifiers, durability);

    private ItemContainerContents lastBox;
    private boolean lastCompact;
    private final NonNullList<ItemStack> slots = NonNullList.withSize(27, ItemStack.EMPTY);
    private int occupied;
    private int total;

    public BetterTooltipsModule() { super("BETTER TOOLTIPS", -1, Category.MISC); }
    @Override public List<Option> visualOptions() { return options; }
    @Override public String panelNote() { return "Hover a filled box. Hold Shift for its normal tooltip."; }

    public void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (!isEnabled() || flag.isAdvanced()) return;
            if (durability.index() == 1 && stack.isDamageableItem()) {
                int max = stack.getMaxDamage();
                int uses = max - stack.getDamageValue();
                lines.add(Component.literal("Durability " + uses + " / " + max)
                    .withStyle(uses <= max / 8 ? ChatFormatting.RED : ChatFormatting.AQUA));
            }
            if (identifiers.index() == 1) {
                lines.add(Component.literal(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
                    .withStyle(ChatFormatting.DARK_GRAY));
            }
        });
    }

    public boolean preview(GuiGraphicsExtractor graphics, ItemStack stack, int mouseX, int mouseY) {
        if (!isEnabled() || contents.index() == 0 || stack.isEmpty()) return false;
        ItemContainerContents data = stack.get(DataComponents.CONTAINER);
        if (data == null || data == ItemContainerContents.EMPTY) return false;
        Minecraft client = Minecraft.getInstance();
        long window = client.getWindow().handle();
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
            || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS) return false;
        boolean compact = contents.index() == 2;
        if (data != lastBox || compact != lastCompact) refresh(data, compact);
        if (occupied == 0) return false;
        int cols = compact ? Math.min(9, Math.max(7, occupied)) : 9;
        int rows = compact ? (occupied + cols - 1) / cols : 3;
        int width = cols * 18 + 12, height = rows * 18 + 36;
        if (graphics.guiWidth() < width + 6 || graphics.guiHeight() < height + 6) return false;
        int x = mouseX + width + 12 < graphics.guiWidth() ? mouseX + 10 : mouseX - width - 10;
        x = Math.clamp(x, 3, graphics.guiWidth() - width - 3);
        int y = Math.clamp(mouseY - 9, 3, graphics.guiHeight() - height - 3);
        StudioUi.round(graphics, x, y, width, height, 6, 0xFF6487B9);
        StudioUi.round(graphics, x + 1, y + 1, width - 2, height - 2, 5, 0xFF111827);
        String name = client.font.plainSubstrByWidth(stack.getHoverName().getString(), width - 12);
        graphics.text(client.font, name, x + 6, y + 5, 0xFFE0F2FF, false);
        for (int i = 0; i < cols * rows; i++) {
            int sx = x + 7 + i % cols * 18;
            int sy = y + 18 + i / cols * 18;
            StudioUi.round(graphics, sx, sy, 17, 17, 3, 0xFF24314A);
            ItemStack item = slots.get(i);
            if (item.isEmpty()) continue;
            graphics.item(item, sx, sy);
            graphics.itemDecorations(client.font, item, sx, sy);
        }
        String counts = occupied + " slots · " + total + " items";
        graphics.text(client.font, counts, x + 6, y + height - 13, 0xFFA8CDEF, false);
        return true;
    }

    // Immutable container components can be hovered for many frames.
    private void refresh(ItemContainerContents data, boolean compact) {
        slots.clear();
        data.copyInto(slots);
        total = occupied = 0;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack item = slots.get(i);
            if (item.isEmpty()) continue;
            total += item.getCount();
            if (compact && i != occupied) {
                slots.set(occupied, item);
                slots.set(i, ItemStack.EMPTY);
            }
            occupied++;
        }
        lastBox = data;
        lastCompact = compact;
    }
}
