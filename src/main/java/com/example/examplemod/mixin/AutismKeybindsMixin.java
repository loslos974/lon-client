package com.example.examplemod.mixin;

import autismclient.modules.ScaffoldModule;
import autismclient.util.AutismInputClicker;
import autismclient.util.AutismSharedState;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scaffold runs only while its Beta module is on, on the same tick as the use key. */
@Mixin(Minecraft.class)
public abstract class AutismKeybindsMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void lonClient$scaffoldTick(CallbackInfo ci) {
        AutismSharedState.get().onClientTickStart();
        ModuleManager.SCAFFOLD.tick((Minecraft) (Object) this);
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void lonClient$beforeKeybinds(CallbackInfo ci) {
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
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
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
            return;
        }
        if (ScaffoldModule.ownsGrimUseInput() && !ScaffoldModule.beginGrimUseInput()) {
            ci.cancel();
        }
    }
}
