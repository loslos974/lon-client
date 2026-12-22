package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class CinematicCameraMixin {
    @ModifyArgs(method = "setupPerspective", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"))
    private void lonClient$worldAspect(Args args) {
        Camera camera = (Camera) (Object) this;
        if (!camera.isPanoramicMode() && Minecraft.getInstance().level != null) {
            args.set(3, ModuleManager.CINEMATIC_CAMERA.width(args.get(3), args.get(4)));
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void lonClient$visualRoll(CameraRenderState state, float partialTick, CallbackInfo callback) {
        float roll = ModuleManager.CINEMATIC_CAMERA.roll((Camera) (Object) this);
        if (state.initialized) {
            float offset = com.example.examplemod.client.ActionMotion.bob((Camera)(Object)this, partialTick);
            if (offset != 0) state.viewRotationMatrix.translateLocal(0, offset, 0);
        }
        if (state.initialized && roll != 0.0F) {
            state.viewRotationMatrix.rotateLocalZ(roll);
        }
    }
}
