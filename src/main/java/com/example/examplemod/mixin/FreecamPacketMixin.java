package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While freecam is on, the frozen player does not send movement packets. */
@Mixin(LocalPlayer.class)
public abstract class FreecamPacketMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void lonClient$freezePosition(CallbackInfo callback) {
        if (ModuleManager.FREECAM.isFreecamActive()) {
            callback.cancel();
        }
    }
}
