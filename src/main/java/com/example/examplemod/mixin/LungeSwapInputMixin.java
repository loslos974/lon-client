package com.example.examplemod.mixin;

import com.example.examplemod.client.ClickQueue;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After this tick's real left click, Lunge Swap changes hotbar slots. */
@Mixin(Minecraft.class)
public abstract class LungeSwapInputMixin {
    @Unique
    private boolean lonClient$crystalUseSwallowed;

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void lonClient$swallowCrystalUse(CallbackInfo callback) {
        Minecraft client = (Minecraft) (Object) this;
        ModuleManager.MACE_SWAP.beforeKeybinds(client);
        ModuleManager.FAST_USE.apply(client);
        this.lonClient$crystalUseSwallowed = false;
        if (ModuleManager.CRYSTAL_AURA.swallowUse(client)) {
            KeyMapping use = client.options.keyUse;
            use.setDown(false);
            while (use.consumeClick()) {
                // Drop the physical right click so vanilla does not place or use the crystal.
            }
            this.lonClient$crystalUseSwallowed = true;
        }
        ClickQueue.flush(client);
    }

    @Inject(method = "handleKeybinds", at = @At("RETURN"))
    private void lonClient$swapAfterLeftClick(CallbackInfo callback) {
        Minecraft client = (Minecraft) (Object) this;
        if (this.lonClient$crystalUseSwallowed) {
            this.lonClient$crystalUseSwallowed = false;
            if (ModuleManager.CRYSTAL_AURA.useHeld(client)) {
                client.options.keyUse.setDown(true);
            }
        }
        ModuleManager.LUNGE_SWAP.afterLeftClick();
    }
}
