package com.example.examplemod.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric 26.2 draws atlas contents during the first resource reload, before
 * GameRenderer has uploaded the Globals uniform buffer. That draw throws
 * "Missing uniform Globals" and Minecraft then drops every selected resource pack.
 */
@Mixin(TextureAtlas.class)
public abstract class AtlasStartupGuardMixin {
    private static GlobalSettingsUniform lon$startupGlobals;

    @Inject(method = "uploadInitialContents", at = @At("HEAD"))
    private void lon$primeGlobals(CallbackInfo callback) {
        if (RenderSystem.getGlobalSettingsUniform() != null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (lon$startupGlobals == null) {
            lon$startupGlobals = new GlobalSettingsUniform();
        }
        int width = 1;
        int height = 1;
        if (client.getWindow() != null) {
            width = Math.max(1, client.getWindow().getWidth());
            height = Math.max(1, client.getWindow().getHeight());
        }
        lon$startupGlobals.update(width, height, 1.0, 0L, client.getDeltaTracker(), 0, Vec3.ZERO, false);
    }

    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"), cancellable = true)
    private void lon$skipUntilGlobalsReady(CallbackInfo callback) {
        if (RenderSystem.getGlobalSettingsUniform() == null) {
            callback.cancel();
        }
    }
}
