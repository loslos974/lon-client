package com.example.examplemod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(MultiPlayerGameMode.class)
abstract class ConstructionMixin {
    @Shadow private int destroyDelay;

    @Inject(method={"startDestroyBlock","continueDestroyBlock"},at=@At("HEAD"),cancellable=true)
    private void lon11$mine(BlockPos pos,Direction face,CallbackInfoReturnable<Boolean> ci){
        LocalPlayer p=Minecraft.getInstance().player;
        if(p==null)return;
        if(BREAK_DELAY.isEnabled() && !p.getAbilities().instabuild)
            destroyDelay=Math.min(destroyDelay,BREAK_DELAY.value("Delay"));
        if(SAFE_MINE.isEnabled() && !p.isShiftKeyDown() && pos.equals(p.blockPosition().below())){
            ci.setReturnValue(false);
        }
    }

    @ModifyVariable(method="useItemOn",at=@At("HEAD"),argsOnly=true)
    private BlockHitResult lon11$ceiling(BlockHitResult hit){
        var p=Minecraft.getInstance().player;
        if(BUILD_HEIGHT.isEnabled() && p!=null && hit.getDirection()==Direction.UP
                && hit.getBlockPos().getY()==p.level().getMaxY() && p.getMainHandItem().getItem() instanceof BlockItem)
            return hit.withDirection(p.getDirection().getOpposite());
        return hit;
    }
}
