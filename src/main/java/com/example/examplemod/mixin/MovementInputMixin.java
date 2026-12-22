package com.example.examplemod.mixin;

import com.example.examplemod.client.MovementAssist;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class MovementInputMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void lonClient$beforeMovementKeys(CallbackInfo callback) {
        ModuleManager.SCHEMATIC_BUILDER.beginMovementKeys(Minecraft.getInstance());
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void lonClient$afterMovementKeys(CallbackInfo callback) {
        boolean builderSneak = ModuleManager.SCHEMATIC_BUILDER.endMovementKeys();
        MovementAssist.afterKeys((KeyboardInput) (Object) this, builderSneak);
    }
}
