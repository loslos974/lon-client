package com.example.examplemod.mixin;

import com.example.examplemod.client.module.NameMaskModule;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nametags and the scoreboard name for the local player. */
@Mixin(Player.class)
public abstract class NameMaskPlayerMixin {
    @Inject(method = "getScoreboardName", at = @At("HEAD"), cancellable = true)
    private void lonClient$maskScoreboardName(CallbackInfoReturnable<String> callback) {
        if (NameMaskModule.masks((Player) (Object) this)) {
            callback.setReturnValue(NameMaskModule.MASKED_NAME);
        }
    }
}
