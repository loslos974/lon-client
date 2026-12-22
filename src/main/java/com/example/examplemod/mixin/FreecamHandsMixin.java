package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class FreecamHandsMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void lonClient$hideFreecamHands(CameraRenderState cameraState, float tickDelta, Matrix4fc projection,
                                         CallbackInfo ci) {
        if (!ModuleManager.FREECAM.rendersHands()) ci.cancel();
    }
}
