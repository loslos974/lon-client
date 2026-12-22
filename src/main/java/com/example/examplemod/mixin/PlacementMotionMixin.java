package com.example.examplemod.mixin;

import com.example.examplemod.client.ActionMotion;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class PlacementMotionMixin {
    @Inject(method = "placeBlock", at = @At("RETURN"))
    private void lonClient$placed(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> result) {
        if (context.getLevel().isClientSide() && result.getReturnValueZ()) ActionMotion.placed(context,state);
    }
}
