package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the local player walk up a ledge instead of stopping at it. */
@Mixin(LivingEntity.class)
public abstract class StepMixin {
    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void lonClient$stepHeight(CallbackInfoReturnable<Float> callback) {
        if ((Object) this instanceof LocalPlayer && ModuleManager.STEP.isEnabled()) {
            callback.setReturnValue(Math.max(callback.getReturnValue(), ModuleManager.STEP.value("Height") / 10f));
        }
    }
}
