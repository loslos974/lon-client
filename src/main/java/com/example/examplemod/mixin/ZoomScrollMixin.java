package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freecam and zoom consume the wheel for their own settings instead of scrolling the hotbar. */
@Mixin(MouseHandler.class)
public abstract class ZoomScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lonClient$zoomScroll(long window, double horizontal, double vertical, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() != null || Math.abs(vertical) < 0.01) {
            return;
        }
        if (ModuleManager.FREECAM.isFreecamActive()) {
            ModuleManager.FREECAM.scrollSpeed(vertical, client);
            callback.cancel();
            return;
        }
        if (!ModuleManager.ZOOM.isEnabled()) {
            return;
        }
        ModuleManager.ZOOM.scroll(vertical > 0.0 ? 1 : -1);
        callback.cancel();
    }
}
