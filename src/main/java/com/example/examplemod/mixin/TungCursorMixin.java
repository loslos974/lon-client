package com.example.examplemod.mixin;

import com.example.examplemod.client.TungCursors;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps Minecraft's arrow for the Tung Tung Sahur cursor. */
@Mixin(CursorType.class)
public abstract class TungCursorMixin {

    @Inject(method = "select", at = @At("HEAD"), cancellable = true)
    private void lonClient$useTungCursor(Window window, CallbackInfo callback) {
        if (TungCursors.replace((CursorType) (Object) this, window)) {
            callback.cancel();
        }
    }
}
