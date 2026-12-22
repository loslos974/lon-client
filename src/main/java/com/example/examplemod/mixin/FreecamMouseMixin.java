package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class FreecamMouseMixin {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"), cancellable = true)
    private void lonClient$turnFreecam(CallbackInfo ci) {
        var freecam = ModuleManager.FREECAM;
        Minecraft client = Minecraft.getInstance();
        if (!freecam.isFreecamActive()) {
            ModuleManager.AIM_ASSIST_V2.noteMouseInput(this.accumulatedDX, this.accumulatedDY);
            var aim = com.example.examplemod.client.module.AimAssistMouse.consume();
            if (!aim.isZero()) {
                this.accumulatedDX += com.example.examplemod.client.module.AimAssistMouse.additive(this.accumulatedDX, aim.x());
                this.accumulatedDY += com.example.examplemod.client.module.AimAssistMouse.additive(this.accumulatedDY, aim.y());
            }
        }
        if (client.gui.screen() != null) return;
        double sensitivity = client.options.sensitivity().get() * 0.6 + 0.2;
        double scale = sensitivity * sensitivity * sensitivity * 8.0;
        if (freecam.isFreecamActive()) {
            freecam.turn(this.accumulatedDX * scale, this.accumulatedDY * scale);
        } else {
            return;
        }
        this.accumulatedDX = 0.0;
        this.accumulatedDY = 0.0;
        ci.cancel();
    }
}
