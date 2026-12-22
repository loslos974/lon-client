package com.example.examplemod.mixin;

import com.example.examplemod.client.map.MapTooltip;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.mixin.HoveredSlotAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws a filled map next to the cursor. It is not a tooltip component, so hovering cannot crash. */
@Mixin(AbstractContainerScreen.class)
public abstract class MapHoverMixin {
    @Inject(method = "extractTooltip", at = @At("RETURN"))
    private void lonClient$mapBesideTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo callback) {
        if (!ModuleManager.MAP_TOOLTIP.isEnabled()) {
            return;
        }
        Slot slot = ((HoveredSlotAccessor) (Object) this).lonClient$hoveredSlot();
        if (slot == null) {
            return;
        }
        ItemStack stack = slot.getItem();
        if (!stack.is(Items.FILLED_MAP)) {
            return;
        }
        MapId mapId = stack.get(DataComponents.MAP_ID);
        if (mapId == null) {
            return;
        }
        MapTooltip.render(mapId.id(), mouseX + 16, mouseY - 72, graphics);
    }
}
