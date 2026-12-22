package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.DeltaTracker;
import com.example.examplemod.client.MotionHud;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the vanilla crosshair while the HUD module is drawing its own. */
@Mixin(Hud.class)
public abstract class CrosshairMixin {
    @ModifyArg(method="extractItemHotbar", at=@At(value="INVOKE", ordinal=1,
        target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"), index=2)
    private int lon$slide(int x) { return MotionHud.hotbar(x); }

    @Inject(method="extractSlot", at=@At("HEAD"))
    private void lon$bounce(GuiGraphicsExtractor g, int x, int y, DeltaTracker dt, net.minecraft.world.entity.player.Player p,
                            net.minecraft.world.item.ItemStack stack, int seed, CallbackInfo ci) {
        g.pose().pushMatrix();
        g.pose().translate(0, MotionHud.bounce(x,g.guiWidth()/2));
    }

    @Inject(method="extractSlot", at=@At("RETURN"))
    private void lon$restore(GuiGraphicsExtractor g, int x, int y, DeltaTracker dt, net.minecraft.world.entity.player.Player p,
                             net.minecraft.world.item.ItemStack stack, int seed, CallbackInfo ci) {
        g.pose().popMatrix();
    }

    @Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void lonClient$hideBossBars(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.BOSS_BARS)) callback.cancel();
    }

    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true, require = 0)
    private void lonClient$hideScoreboard(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.SCOREBOARD)) callback.cancel();
    }

    @Inject(method = "extractSpyglassOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void lonClient$hideSpyglass(GuiGraphicsExtractor graphics, float scale, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.SPYGLASS_OVERLAY)) callback.cancel();
    }

    @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true, require = 0)
    private void lonClient$hideVignette(GuiGraphicsExtractor graphics, net.minecraft.world.entity.Entity entity, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.VIGNETTE)) callback.cancel();
    }

    @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void lonClient$hidePortalOverlay(GuiGraphicsExtractor graphics, float alpha, CallbackInfo callback) {
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.PORTAL_OVERLAY)) callback.cancel();
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void lonClient$hideVanillaCrosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.HUD.isEnabled() && ModuleManager.HUD.isCrosshairEnabled()) {
            callback.cancel();
            return;
        }
        if (ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.CROSSHAIR)) {
            callback.cancel();
        }
    }
}
