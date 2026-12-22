package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class FreeLookCameraMixin {
    @Shadow private Entity entity;
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 1, shift = At.Shift.AFTER))
    private void lonClient$keepCameraRotation(float tickDelta, CallbackInfo ci) {
        if (this.entity instanceof LocalPlayer && !ModuleManager.FREECAM.isFreecamActive()
            && ModuleManager.FREE_LOOK.isCameraOverrideActive()) {
            this.setRotation(ModuleManager.FREE_LOOK.getYaw(), ModuleManager.FREE_LOOK.getPitch());
        }
    }
}
