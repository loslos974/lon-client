package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the vanilla crosshair while the HUD module is drawing its own. */
@Mixin(Hud.class)
public abstract class CrosshairMixin {

    @Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void tripleT$hideBossBars(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.BOSS_BARS)) callback.cancel();
    }

    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true, require = 0)
    private void tripleT$hideScoreboard(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.SCOREBOARD)) callback.cancel();
    }

    @Inject(method = "extractSpyglassOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void tripleT$hideSpyglass(GuiGraphicsExtractor graphics, float scale, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.SPYGLASS_OVERLAY)) callback.cancel();
    }

    @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true, require = 0)
    private void tripleT$hideVignette(GuiGraphicsExtractor graphics, net.minecraft.world.entity.Entity entity, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.VIGNETTE)) callback.cancel();
    }

    @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void tripleT$hidePortalOverlay(GuiGraphicsExtractor graphics, float alpha, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.PORTAL_OVERLAY)) callback.cancel();
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void tripleT$hideVanillaCrosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.HUD.isEnabled() && ModuleManager.HUD.isCrosshairEnabled()) {
            callback.cancel();
            return;
        }
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.CROSSHAIR)) {
            callback.cancel();
        }
    }
}
