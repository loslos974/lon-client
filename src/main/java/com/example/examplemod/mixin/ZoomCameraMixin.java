package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class ZoomCameraMixin {

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void lonClient$applyZoom(float tickDelta, CallbackInfoReturnable<Float> callback) {
        float zoomScale = ModuleManager.ZOOM.getCurrentScale();
        callback.setReturnValue(callback.getReturnValue() / Math.max(1.0F, zoomScale));
    }
}
