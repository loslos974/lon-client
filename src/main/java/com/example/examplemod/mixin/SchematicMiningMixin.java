package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class SchematicMiningMixin {
    // Vanilla cancels progressive mining each tick with the attack key up. Preserve ONLY
    // the explicit builder-owned dig; the builder rechecks aim and footing every tick.
    @Inject(method = "continueAttack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;stopDestroyBlock()V"), cancellable = true)
    private void lonClient$keepLeafDig(boolean held, CallbackInfo ci) {
        if (held) return;
        Minecraft client = (Minecraft) (Object) this;
        if (client.gameMode != null && client.gameMode.isDestroying()
            && ModuleManager.SCHEMATIC_BUILDER.ownsLeafDig(client,
                ((BlockOverlayGameModeAccessor) client.gameMode).lonClient$destroyBlockPos())) ci.cancel();
    }
}
