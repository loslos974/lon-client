package com.example.examplemod.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(LevelRenderer.class)
abstract class AnubisOverlayMixin {
    @Inject(method="renderBlockOutline",at=@At("HEAD"),cancellable=true)
    private void lon11$outline(CallbackInfo ci) {
        if (BLOCK_OVERLAY.isEnabled() && HUD_STYLE.isEnabled() && BLOCK_OVERLAY.value("Renderer")==0) ci.cancel();
    }
}
