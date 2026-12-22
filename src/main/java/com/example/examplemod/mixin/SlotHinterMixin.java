package com.example.examplemod.mixin;

import com.example.examplemod.client.HudEditorScreen;
import com.example.examplemod.client.Notice;
import com.example.examplemod.client.module.HudModule;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the slot hinter on screen while a GUI is open. */
@Mixin(Screen.class)
public abstract class SlotHinterMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void lonClient$slotHinter(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        Screen screen = client.gui.screen();
        if (screen instanceof AbstractContainerScreen<?>
            && !(screen instanceof HudEditorScreen)
            && ModuleManager.HUD.isElementEnabled(HudModule.SLOT)) {
            ModuleManager.HUD.drawElement(graphics, client, HudModule.SLOT, false);
        }
        Notice.render(graphics);
    }
}
