package com.example.examplemod.client.map;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Draws a filled map inside its item tooltip. */
public final class MapTooltip {
    private static final Identifier MAP_BACKGROUND = Identifier.withDefaultNamespace("textures/map/map_background.png");

    private MapTooltip() {
    }

    public static void render(Integer id, int x, int y, GuiGraphicsExtractor graphics) {
        if (!ModuleManager.MAP_TOOLTIP.isEnabled() || id == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        MapItemSavedData data = client.level.getMapData(new MapId(id));
        if (data == null) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, MAP_BACKGROUND, x, y - 2, 0.0F, 0.0F, 66, 66, 66, 66);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 4.0F, y + 2.0F);
        graphics.pose().scale(0.45F, 0.45F);
        MapRenderState state = new MapRenderState();
        client.getMapRenderer().extractRenderState(new MapId(id), data, state);
        graphics.map(state);
        graphics.pose().popMatrix();
    }
}
