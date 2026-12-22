package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the Medal flash after the open screen so a menu cannot cover it. */
@Mixin(Screen.class)
public abstract class MedalJoltMixin {

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
    private void lonClient$medalJoltOnTop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
                                        CallbackInfo callback) {
        ModuleManager.MEDAL_WARN.renderJolt(graphics);
    }
}
