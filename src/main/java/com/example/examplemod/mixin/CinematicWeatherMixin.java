package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WeatherEffectRenderer.class)
public abstract class CinematicWeatherMixin {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="extractRenderState", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"))
    private net.minecraft.world.level.biome.Biome.Precipitation lon$weather(net.minecraft.client.multiplayer.ClientLevel level,
        net.minecraft.core.BlockPos pos, com.llamalad7.mixinextras.injector.wrapoperation.Operation<net.minecraft.world.level.biome.Biome.Precipitation> original) {
        return ModuleManager.WEATHER_CHANGER.type(original.call(level,pos),pos);
    }
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float lonClient$visualPrecipitation(float vanilla) {
        return ModuleManager.WEATHER_CHANGER.rain(vanilla);
    }
}
