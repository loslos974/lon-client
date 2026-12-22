package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ChestStealModule;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dump and Steal sit just above a chest, barrel, or shulker. */
@Mixin(AbstractContainerScreen.class)
public abstract class ChestUtilMixin {
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void lonClient$chestButtons(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo callback) {
        if (!this.lonClient$showButtons()) {
            return;
        }
        int y = this.topPos - 22;
        this.lonClient$button(graphics, this.leftPos, y, "DUMP");
        this.lonClient$button(graphics, this.leftPos + 58, y, "STEAL");
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void lonClient$chestClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callback) {
        if (!this.lonClient$showButtons() || event.button() != 0) {
            return;
        }
        int y = this.topPos - 22;
        if (this.lonClient$hit(event.x(), event.y(), this.leftPos, y)) {
            ModuleManager.CHEST_STEAL.dump();
            callback.setReturnValue(true);
            return;
        }
        if (this.lonClient$hit(event.x(), event.y(), this.leftPos + 58, y)) {
            ModuleManager.CHEST_STEAL.steal();
            callback.setReturnValue(true);
        }
    }

    private boolean lonClient$showButtons() {
        return ModuleManager.CHEST_STEAL.isEnabled()
            && ChestStealModule.isStorageScreen((AbstractContainerScreen<?>) (Object) this);
    }

    private void lonClient$button(GuiGraphicsExtractor graphics, int x, int y, String label) {
        graphics.fill(x, y, x + 54, y + 18, 0xE0141C28);
        graphics.outline(x, y, 54, 18, 0xFF8FE2E7);
        graphics.text(net.minecraft.client.Minecraft.getInstance().font, label, x + 8, y + 5, 0xFFEAF5FC, false);
    }

    private boolean lonClient$hit(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 54 && mouseY >= y && mouseY < y + 18;
    }
}
