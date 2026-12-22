package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import com.example.examplemod.client.InventoryTools;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class DropGuardMixin {
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void lon11$drop(boolean all, CallbackInfoReturnable<Boolean> ci) {
        if (InventoryTools.preventDrop((LocalPlayer) (Object) this)) {
            ExampleModClient.instance.notice("Drop Guard · item protected");
            ci.setReturnValue(false);
        }
    }
}
