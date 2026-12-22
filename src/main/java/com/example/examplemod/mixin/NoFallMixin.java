package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks the player on ground in the movement packet when the floor is just below. */
@Mixin(LocalPlayer.class)
public abstract class NoFallMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void lonClient$spoofGround(CallbackInfo callback) {
        if (!ModuleManager.NO_FALL.isEnabled()) {
            return;
        }
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (player.onGround() || player.isFallFlying() || player.isInWater() || player.getAbilities().flying) {
            return;
        }
        if (player.fallDistance < 2.5F || player.getDeltaMovement().y >= -0.08) {
            return;
        }
        BlockPos feet = player.blockPosition().below();
        for (int drop = 0; drop < 3; drop++) {
            BlockState state = player.level().getBlockState(feet.below(drop));
            if (!state.isAir() && state.blocksMotion()) {
                player.setOnGround(true);
                player.resetFallDistance();
                return;
            }
        }
    }
}
