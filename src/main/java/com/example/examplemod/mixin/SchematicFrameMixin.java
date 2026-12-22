package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class SchematicFrameMixin {
    // update() samples the player into the camera before extract() and render() consume it.
    @Inject(method = "update", at = @At("HEAD"))
    private void lonClient$animateSchematicLook(DeltaTracker tracker, CallbackInfo ci) {
        ModuleManager.SCHEMATIC_BUILDER.animate(Minecraft.getInstance());
    }
}
