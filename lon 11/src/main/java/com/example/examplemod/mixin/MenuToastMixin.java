package com.example.examplemod.mixin;

import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.HudEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only hide rendering while editing. Never clear the game's queue or history. */
@Mixin(ToastManager.class)
abstract class MenuToastMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lon11$uncoverControls(CallbackInfo ci) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof ClickGuiScreen || screen instanceof HudEditorScreen || screen instanceof com.example.examplemod.client.NotebookScreen) ci.cancel();
    }
}
