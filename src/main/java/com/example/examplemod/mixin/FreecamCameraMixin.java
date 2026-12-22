package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class FreecamCameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"))
    private void lonClient$detachFreecam(float tickDelta, CallbackInfo ci) {
        var replay=com.example.examplemod.client.SessionToolsScreen.cameraView();
        if (replay!=null) {
            this.detached=true;
            this.setPosition(replay.x(),replay.y(),replay.z());
            this.setRotation(replay.yaw(),replay.pitch());
            return;
        }
        var freecam = ModuleManager.FREECAM;
        if (freecam.isFreecamActive()) {
            this.detached = true;
            this.setPosition(freecam.getX(tickDelta), freecam.getY(tickDelta), freecam.getZ(tickDelta));
            this.setRotation(freecam.getYaw(tickDelta), freecam.getPitch(tickDelta));
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/renderer/state/level/CameraRenderState;F)V", at = @At("TAIL"))
    private void lonClient$disableFreecamSmartCulling(CameraRenderState state, float partialTick, CallbackInfo ci) {
        if (ModuleManager.FREECAM.isFreecamActive()) {
            state.smartCull = false;
        }
    }
}
