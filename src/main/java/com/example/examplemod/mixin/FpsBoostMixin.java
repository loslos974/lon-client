package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skips drawing living things that are far away while Performance distance cull is on. */
@Mixin(LivingEntityRenderer.class)
public abstract class FpsBoostMixin {

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At("HEAD"), cancellable = true)
    private void lonClient$skipDistant(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                     CameraRenderState camera, CallbackInfo callback) {
        if (!com.example.examplemod.client.module.PerformanceModule.cullDistant()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (state instanceof AvatarRenderState avatar && client.player != null && avatar.id == client.player.getId()) {
            return;
        }
        double limit = state instanceof AvatarRenderState ? 64.0D : 36.0D;
        if (state.distanceToCameraSq > limit * limit) {
            callback.cancel();
        }
    }
}
