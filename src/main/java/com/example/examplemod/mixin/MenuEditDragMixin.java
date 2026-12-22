package com.example.examplemod.mixin;

import com.example.examplemod.client.MenuLayout;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Drag and release for the title screen. Those methods stay on the click handler interface. */
@Mixin(ContainerEventHandler.class)
public interface MenuEditDragMixin {
    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void lonClient$menuDrag(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof TitleScreen title && MenuLayout.onDrag(title, event.x(), event.y())) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void lonClient$menuDragRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof TitleScreen) {
            MenuLayout.onRelease();
        }
    }
}
