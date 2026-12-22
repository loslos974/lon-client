package com.example.examplemod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;
import static com.example.examplemod.client.module.ModuleManager.FULLBRIGHT;

@Mixin(LightTexture.class)
abstract class FullbrightMixin {
    @ModifyExpressionValue(method = "updateLightTexture",
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;")),
        at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 0, remap = false))
    private float lon11$brightness(float gamma) {
        return FULLBRIGHT.isEnabled() ? 16f : gamma;
    }
}
