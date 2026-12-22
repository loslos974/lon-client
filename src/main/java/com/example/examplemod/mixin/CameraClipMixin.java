package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
public abstract class CameraClipMixin {
    @ModifyVariable(method = "getMaxZoom(F)F", at = @At("STORE"), ordinal = 0)
    private float lonClient$skipCameraCollision(float distance) {
        return ModuleManager.CAMERA_CLIP.isEnabled() ? 0.0F : distance;
    }
}
