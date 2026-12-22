package com.example.examplemod.mixin;

import autismclient.modules.ScaffoldModule;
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

@Mixin(MultiPlayerGameMode.class)
public abstract class ScaffoldPlaceMixin {
    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void lonClient$scaffoldUseResult(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                           CallbackInfoReturnable<InteractionResult> callback) {
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
            return;
        }
        ScaffoldModule.onVanillaUseItemOnResult(hand, hit, callback.getReturnValue());
    }
}
