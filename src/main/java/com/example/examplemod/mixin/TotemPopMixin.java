package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public abstract class TotemPopMixin {
    @Shadow
    private ItemStack itemActivationItem;

    @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true, require = 0)
    private void lonClient$hideTotemPop(ItemStack stack, RandomSource random, CallbackInfo callback) {
        if (ModuleManager.AUTO_TOTEM.hidesTotemAnimation()
            || ModuleManager.NO_RENDER.hides(com.example.examplemod.client.module.NoRenderModule.Feature.TOTEM_ANIMATION)) {
            callback.cancel();
        } else if (stack.is(Items.TOTEM_OF_UNDYING)) {
            com.example.examplemod.client.ActionMotion.totem();
        }
    }

    @Inject(method = "renderItemActivationAnimation", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0, shift = At.Shift.AFTER), require = 0)
    private void lonClient$shrinkTotemPop(PoseStack poseStack, float partialTick, SubmitNodeCollector collector,
                                        CallbackInfo callback) {
        if (this.itemActivationItem != null && this.itemActivationItem.is(Items.TOTEM_OF_UNDYING)) {
            poseStack.scale(0.5F, 0.5F, 0.5F);
        }
    }
}
