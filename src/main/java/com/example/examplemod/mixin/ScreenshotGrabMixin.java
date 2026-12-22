package com.example.examplemod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Copies each screenshot to the clipboard and tells you in chat. */
@Mixin(Screenshot.class)
public abstract class ScreenshotGrabMixin {
    @Inject(method = "grab(Lnet/minecraft/client/Minecraft;Z)V", at = @At("HEAD"))
    private static void lonClient$copyScreenshot(Minecraft client, boolean downscale, CallbackInfo callback) {
        com.example.examplemod.client.media.MediaLibrary.watchForNewShot();
    }
}
