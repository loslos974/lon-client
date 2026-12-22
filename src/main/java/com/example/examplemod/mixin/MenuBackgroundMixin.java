package com.example.examplemod.mixin;

import com.example.examplemod.client.MenuBackground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Light-blue atom art for the title screen and the menus opened from it.
 * Chat, inventories, and every other screen opened inside a world keep the normal background.
 */
@Mixin(Screen.class)
public abstract class MenuBackgroundMixin {
    @Shadow
    protected Minecraft minecraft;

    @Redirect(
        method = "extractRenderStateWithTooltipAndSubtitles",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
        )
    )
    private void lonClient$drawMenuBackground(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (screen instanceof LevelLoadingScreen || this.minecraft == null || this.minecraft.level == null) {
            MenuBackground.draw(graphics, screen.width, screen.height);
            return;
        }
        screen.extractBackground(graphics, mouseX, mouseY, delta);
    }

    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void lonClient$skipPanorama(GuiGraphicsExtractor graphics, float delta, CallbackInfo callback) {
        if (this.minecraft == null || this.minecraft.level == null) {
            callback.cancel();
        }
    }
}
