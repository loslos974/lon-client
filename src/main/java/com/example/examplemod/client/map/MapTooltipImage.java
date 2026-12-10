package com.example.examplemod.client.map;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;

/** Tooltip image for one filled map. */
public final class MapTooltipImage implements ClientTooltipComponent, TooltipComponent {
    private final Integer id;

    public MapTooltipImage(ItemStack stack) {
        MapId mapId = stack.get(DataComponents.MAP_ID);
        this.id = mapId == null ? null : mapId.id();
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        MapTooltip.render(this.id, x, y, graphics);
    }

    @Override
    public int getHeight(Font font) {
        return this.id == null ? 0 : 66;
    }

    @Override
    public int getWidth(Font font) {
        return this.id == null ? 0 : 66;
    }
}
