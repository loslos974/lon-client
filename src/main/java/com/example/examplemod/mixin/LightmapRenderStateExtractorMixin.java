package com.example.examplemod.mixin;

import com.example.examplemod.client.module.AtmosphereModule;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {

    @Inject(method = "extract", at = @At("TAIL"))
    private void lonClient$applyFullbright(LightmapRenderState state, float tickDelta, CallbackInfo callbackInfo) {
        if (ModuleManager.FULLBRIGHT.isEnabled()) {
            state.brightness = ModuleManager.FULLBRIGHT.getBrightnessPercent() / 100.0F;
        } else {
            double gamma = Minecraft.getInstance().options.gamma().get();
            state.brightness = Math.max(0.0F, (float) gamma - state.darknessEffectScale);
        }
        if (ModuleManager.ATMOSPHERE.isEnabled()) {
            AtmosphereModule atmosphere = ModuleManager.ATMOSPHERE;
            state.skyLightColor = atmosphere.tintSky(state.skyLightColor);
            state.blockLightTint = atmosphere.tintBlock(state.blockLightTint);
            state.ambientColor = atmosphere.tintSky(state.ambientColor);
            state.brightness *= atmosphere.brightnessScale();
        }
        ModuleManager.AMBIENCE_GLOOM.applyLight(state);
        ModuleManager.LANTERN_GLOW.applyLight(state);
        ModuleManager.LIGHTING.apply(state);
        if (ModuleManager.HACKER_SHADERS.isEnabled()) {
            var hacker = ModuleManager.HACKER_SHADERS;
            state.skyLightColor = hacker.tint(state.skyLightColor);
            state.blockLightTint = hacker.tint(state.blockLightTint);
            state.ambientColor = hacker.tint(state.ambientColor);
            state.brightness *= hacker.brightnessScale();
        }
    }
}
