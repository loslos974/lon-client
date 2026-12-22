package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class InventoryToolsMixin {
    @Shadow protected Slot hoveredSlot;

    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void lon$previewBox(GuiGraphicsExtractor graphics, int x, int y, CallbackInfo callback) {
        if (!ModuleManager.BETTER_TOOLTIPS.isEnabled() || hoveredSlot == null || !hoveredSlot.hasItem()) return;
        var menu = ((AbstractContainerScreen<?>) (Object) this).getMenu();
        if (menu.getCarried().isEmpty() && ModuleManager.BETTER_TOOLTIPS.preview(graphics, hoveredSlot.getItem(), x, y)) {
            callback.cancel();
        }
    }

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void lon$protectInventoryThrow(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo callback) {
        if (!ModuleManager.DROP_GUARD.isEnabled()) return;
        if (slotId == -999 && (input == ContainerInput.PICKUP || input == ContainerInput.THROW)) {
            var carried = ((AbstractContainerScreen<?>) (Object) this).getMenu().getCarried();
            if (ModuleManager.DROP_GUARD.blockThrow(carried)) callback.cancel();
        } else if (input == ContainerInput.THROW && slot != null && ModuleManager.DROP_GUARD.blockThrow(slot.getItem())) {
            callback.cancel();
        }
    }
}
