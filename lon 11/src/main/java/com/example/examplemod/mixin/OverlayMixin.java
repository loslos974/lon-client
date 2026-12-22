package com.example.examplemod.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.NO_RENDER;

@Mixin(Gui.class)
abstract class OverlayMixin {
    @Inject(method="renderBossOverlay",at=@At("HEAD"),cancellable=true)
    private void lon11$renderBossOverlay(CallbackInfo ci) {
        if (NO_RENDER.isEnabled() && NO_RENDER.on("Boss bars")) ci.cancel();
    }
    @Inject(method="renderEffects",at=@At("HEAD"),cancellable=true)
    private void lon11$renderEffects(CallbackInfo ci) {
        if (NO_RENDER.isEnabled() && NO_RENDER.on("Effects")) ci.cancel();
    }
    @Inject(method="renderScoreboardSidebar",at=@At("HEAD"),cancellable=true)
    private void lon11$renderScoreboardSidebar(CallbackInfo ci) {
        if (NO_RENDER.isEnabled() && NO_RENDER.on("Scoreboard")) ci.cancel();
    }
    @Inject(method="renderTitle",at=@At("HEAD"),cancellable=true)
    private void lon11$renderTitle(CallbackInfo ci) {
        if (NO_RENDER.isEnabled() && NO_RENDER.on("Titles")) ci.cancel();
    }
    @Inject(method="renderCameraOverlays",at=@At("HEAD"),cancellable=true)
    private void lon11$renderCameraOverlays(CallbackInfo ci) {
        if (NO_RENDER.isEnabled() && NO_RENDER.on("Camera overlays")) ci.cancel();
    }
    @Inject(method="renderSubtitleOverlay",at=@At("HEAD"),cancellable=true)
    private void lon11$renderSubtitleOverlay(CallbackInfo ci) {
        if (NO_RENDER.isEnabled() && NO_RENDER.on("Subtitles")) ci.cancel();
    }
}
