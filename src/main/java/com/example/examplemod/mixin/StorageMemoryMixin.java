package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Learning records the block. Memory mode shows the saved screen and skips the server open. */
@Mixin(MultiPlayerGameMode.class)
public abstract class StorageMemoryMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true, require = 1)
    private void lonClient$storageMemory(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                       CallbackInfoReturnable<InteractionResult> callback) {
        ModuleManager.STORAGE_MEMORY.noteInteraction(hit.getBlockPos());
        if (ModuleManager.STORAGE_MEMORY.openRemembered(hit.getBlockPos())) {
            callback.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
