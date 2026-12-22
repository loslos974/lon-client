package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shrinks the shield and totem in first person while those combat modules are on. */
@Mixin(ItemInHandRenderer.class)
public abstract class SmallViewModelMixin {

    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;submitArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"), index = 4)
    private float lonClient$remapVisualSwing(float progress) {
        return ModuleManager.VIEWMODEL_FOV.remapSwing(progress);
    }

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void lonClient$shrinkHeldModel(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                         PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                                         CallbackInfo callback) {
        if (context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            return;
        }
        float scale = 1.0F;
        if (ModuleManager.SMALL_SHIELD.isEnabled() && stack.has(DataComponents.BLOCKS_ATTACKS)) {
            scale = 0.55F;
        } else if (ModuleManager.SMALL_TOTEM.isEnabled() && stack.is(Items.TOTEM_OF_UNDYING)) {
            scale = 0.35F;
        }
        if (scale < 1.0F) {
            poseStack.scale(scale, scale, scale);
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void lonClient$viewmodelArm(net.minecraft.client.player.AbstractClientPlayer player, float partialTick, float pitch,
                                      InteractionHand hand, float swingProgress, ItemStack stack, float equip,
                                      PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                                      CallbackInfo callback) {
        poseStack.pushPose();
        HumanoidArm side = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        ModuleManager.VIEWMODEL_FOV.apply(poseStack, side == HumanoidArm.LEFT, swingProgress);
        com.example.examplemod.client.ActionMotion.recoil(poseStack, hand, stack, side == HumanoidArm.LEFT, swingProgress);
        if (ModuleManager.CS_KNIVES.submit(stack, side == HumanoidArm.LEFT, player.tickCount + partialTick,
                swingProgress, equip, poseStack, collector, packedLight)) {
            poseStack.popPose();
            callback.cancel();
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void lonClient$viewmodelArmPop(net.minecraft.client.player.AbstractClientPlayer player, float swing, float equip,
                                         InteractionHand hand, float swingProgress, ItemStack stack, float pitch,
                                         PoseStack poseStack, SubmitNodeCollector collector, int packedLight,
                                         CallbackInfo callback) {
        poseStack.popPose();
    }
}
