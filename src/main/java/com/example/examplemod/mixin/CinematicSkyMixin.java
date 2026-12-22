package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class CinematicSkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void lonClient$gradeSky(ClientLevel level, float partialTick, Camera camera,
                                 SkyRenderState state, CallbackInfo callback) {
        if (state.skybox == DimensionType.Skybox.OVERWORLD) {
            ModuleManager.TIME_CHANGER.apply(state);
            ModuleManager.SKY_STUDIO.apply(state, level.getGameTime(), partialTick);
            ModuleManager.WEATHER_CHANGER.apply(state);
        }
    }
}
