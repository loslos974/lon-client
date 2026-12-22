package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.LOW_FIRE;

@Mixin(ScreenEffectRenderer.class)
abstract class LowFireMixin {
    @Inject(method = "renderFire", at = @At("HEAD"))
    private static void lon11$lower(PoseStack poses, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
        poses.pushPose();
        if (LOW_FIRE.isEnabled()) poses.translate(0, -LOW_FIRE.value("Lower by") * .005f, 0);
    }
    @Inject(method = "renderFire", at = @At("RETURN"))
    private static void lon11$restore(PoseStack poses, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
        poses.popPose();
    }
}
