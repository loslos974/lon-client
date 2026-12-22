package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class WorldMoodFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void lonClient$gradeWorldFog(Camera camera, int renderDistance, DeltaTracker deltaTracker,
                                       float darkenWorld, ClientLevel level, CallbackInfoReturnable<FogData> callback) {
        if (camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        if (camera.entity() instanceof LivingEntity living
            && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        var fog = callback.getReturnValue();
        if (Level.OVERWORLD.equals(level.dimension())) {
            ModuleManager.TIME_CHANGER.applyHorizon(fog);
            ModuleManager.AMBIENCE_GLOOM.applyFog(fog);
        }
        ModuleManager.CUSTOM_FOG.apply(fog);
    }
}
