package com.example.examplemod.mixin;

import com.example.examplemod.client.MovementAssist;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class MovementInputMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void tripleT$afterMovementKeys(CallbackInfo callback) {
        MovementAssist.afterKeys((KeyboardInput) (Object) this);
    }
}
