package com.example.examplemod.mixin;

import com.example.examplemod.client.MenuLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Drag editing for the title-screen buttons. Clicks pass through until EDIT UI is on. */
@Mixin(TitleScreen.class)
public abstract class MenuEditMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void lonClient$menuDragClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof TitleScreen && MenuLayout.onClick((Screen) (Object) this, event)) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void lonClient$menuApply(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo callback) {
        if ((Object) this instanceof TitleScreen) {
            MenuLayout.apply((Screen) (Object) this);
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void lonClient$menuOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo callback) {
        if ((Object) this instanceof TitleScreen) {
            MenuLayout.draw(graphics, (Screen) (Object) this, Minecraft.getInstance().font);
        }
    }
}
