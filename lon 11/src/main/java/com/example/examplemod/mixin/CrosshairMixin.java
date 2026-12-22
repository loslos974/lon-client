package com.example.examplemod.mixin;

import net.minecraft.client.Minecraft;
import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.HudEditorScreen;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(Gui.class)
abstract class CrosshairMixin {
    @Inject(method = "renderChat", at = @At("HEAD"), cancellable = true)
    private void lon11$menuChat(CallbackInfo ci) {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof ClickGuiScreen || screen instanceof HudEditorScreen) ci.cancel();
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void lon11$effects(CallbackInfo ci) {
        if (hud(EFFECTS)) ci.cancel();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void lon11$crosshair(CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        if (mc.screen instanceof ClickGuiScreen || hud(CROSSHAIR) && mc.player != null && !mc.player.isSpectator()) ci.cancel();
    }
}
