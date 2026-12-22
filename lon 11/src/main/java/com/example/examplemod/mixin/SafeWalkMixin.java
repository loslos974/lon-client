package com.example.examplemod.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.example.examplemod.client.module.ModuleManager.SAFE_WALK;

@Mixin(Player.class)
abstract class SafeWalkMixin {
    @Inject(method = "isStayingOnGroundSurface", at = @At("RETURN"), cancellable = true)
    private void lon11$edge(CallbackInfoReturnable<Boolean> ci) {
        if ((Object) this instanceof LocalPlayer p && SAFE_WALK.isEnabled() && p.onGround()
                && (!SAFE_WALK.on("Blocks in hand") || p.getMainHandItem().getItem() instanceof BlockItem))
            ci.setReturnValue(true);
    }
}
