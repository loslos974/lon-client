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
    @org.spongepowered.asm.mixin.Shadow private int noJumpDelay;
    @Inject(method="aiStep",at=@At("HEAD"))
    private void lon11$readyJump(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        if ((Object)this instanceof LocalPlayer p && p.onGround() && ModuleManager.NO_JUMP_DELAY.isEnabled()) noJumpDelay=0;
    }
    @Inject(method = "maxUpStep", at = @At("RETURN"), cancellable = true)
    private void lonClient$stepHeight(CallbackInfoReturnable<Float> callback) {
        if ((Object) this instanceof LocalPlayer && ModuleManager.STEP.isEnabled()) {
            callback.setReturnValue(Math.max(callback.getReturnValue(), ModuleManager.STEP.value("Height") / 10f));
        }
    }
}
