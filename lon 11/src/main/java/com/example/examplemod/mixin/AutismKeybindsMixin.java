package com.example.examplemod.mixin;
import autismclient.modules.ScaffoldModule;

import autismclient.util.AutismInputClicker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scaffold runs only while the Building module owns the controls, on the same tick as the use key. */
@Mixin(Minecraft.class)
public abstract class AutismKeybindsMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void lonClient$beforeKeybinds(CallbackInfo ci) {
        if (!com.example.examplemod.client.Bridge.active()) {
            return;
        }
        ScaffoldModule.beforeHandleKeybinds();
        AutismInputClicker.beforeHandleKeybinds();
    }

    @Inject(method = "handleKeybinds", at = @At("RETURN"))
    private void lonClient$afterKeybinds(CallbackInfo ci) {
        AutismInputClicker.afterHandleKeybinds();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void lonClient$scaffoldUse(CallbackInfo ci) {
        if (!com.example.examplemod.client.Bridge.active()) {
            return;
        }
        if (ScaffoldModule.ownsGrimUseInput() && !ScaffoldModule.beginGrimUseInput()) {
            ci.cancel();
        }
    }
}
