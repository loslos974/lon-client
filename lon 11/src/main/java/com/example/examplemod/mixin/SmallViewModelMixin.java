package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(ItemInHandRenderer.class)
abstract class SmallViewModelMixin {
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void lon11$scale(LivingEntity entity, ItemStack stack, ItemDisplayContext view, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        poses.pushPose();
        if (view != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && view != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) return;
        float scale = 1;
        if (SMALL_SHIELD.isEnabled() && stack.has(DataComponents.BLOCKS_ATTACKS)
                && !(entity.isBlocking() && SMALL_SHIELD.on("Keep blocking size"))) scale = SMALL_SHIELD.value("Size") / 100f;
        if (SMALL_TOTEM.isEnabled() && stack.is(Items.TOTEM_OF_UNDYING)) scale = SMALL_TOTEM.value("Size") / 100f;
        if (VIEWMODEL.isEnabled()) {
            String hand = view == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND ? "Right " : "Left ";
            poses.translate(VIEWMODEL.value(hand+"X")*.01f, VIEWMODEL.value(hand+"Y")*.01f, VIEWMODEL.value(hand+"Z")*.01f);
            poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(VIEWMODEL.value(hand+"roll")));
            scale *= VIEWMODEL.value(hand+"size")*.01f;
        }
        if (scale != 1) poses.scale(scale, scale, scale);
    }
    @Inject(method = "renderItem", at = @At("RETURN"))
    private void lon11$restore(LivingEntity entity, ItemStack stack, ItemDisplayContext view, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        poses.popPose();
    }
}
