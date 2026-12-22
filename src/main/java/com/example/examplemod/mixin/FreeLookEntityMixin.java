package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class FreeLookEntityMixin {
    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void lonClient$turnFreeLook(double mouseX, double mouseY, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer
            && ModuleManager.FREE_LOOK.isCameraOverrideActive()) {
            ModuleManager.FREE_LOOK.turn(mouseX, mouseY);
            ci.cancel();
        }
    }
}
