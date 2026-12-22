package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops the first-person fire overlay so it does not cover the middle of the screen. */
@Mixin(ScreenEffectRenderer.class)
public abstract class LowFireMixin {

    @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
    private static void lonClient$lowerFire(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite,
                                           CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.FIRE_OVERLAY)) {
            callback.cancel();
            return;
        }
        if (ModuleManager.LOW_FIRE.isEnabled()) {
            poseStack.translate(0.0F, -0.25F, 0.0F);
        }
    }
}
