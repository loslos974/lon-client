package com.example.examplemod.mixin;

import com.example.examplemod.client.CaptureFrame;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the frame is drawn, Medal is left with the world and you keep the full picture. */
@Mixin(GameRenderer.class)
public abstract class MedalFrameMixin {

    @Inject(method = "render", at = @At("RETURN"))
    private void lonClient$splitCaptureFrame(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callback) {
        com.example.examplemod.client.media.GameRecorder.capture();
        CaptureFrame.finishFrame();
    }
}
