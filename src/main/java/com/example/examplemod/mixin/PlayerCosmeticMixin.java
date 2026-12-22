package com.example.examplemod.mixin;

import com.example.examplemod.client.cosmetic.WornCosmetics;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.render.DamageVisualState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the local player's hat and aura with real models while the player is submitted. */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerCosmeticMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"))
    private void lonClient$captureDamageColor(LivingEntity entity, LivingEntityRenderState state, float partialTick,
                                           CallbackInfo callback) {
        float weight = 0;
        if (ModuleManager.HIT_COLOR.isEnabled() && entity.hurtTime > 0) {
            weight = Math.max(0, entity.hurtTime - partialTick) / 10.0F;
            state.hasRedOverlay = false;
        }
        ((DamageVisualState) state).lonClient$damageWeight(weight);
    }

    @ModifyExpressionValue(
        method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I"))
    private int lonClient$gradeModel(int original, LivingEntityRenderState state) {
        int tint = original;
        if (ModuleManager.SELF_SHADER.isEnabled() && state instanceof AvatarRenderState avatar && !state.isInvisible) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && !client.options.getCameraType().isFirstPerson()
                && avatar.id == client.player.getId()) {
                tint = ModuleManager.SELF_SHADER.tint(tint, state.ageInTicks);
            }
        }
        float weight = ((DamageVisualState) state).lonClient$damageWeight();
        return weight > 0 ? ModuleManager.HIT_COLOR.tint(tint, weight) : tint;
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Ljava/lang/Object;)V",
            shift = At.Shift.AFTER))
    private void lonClient$wornCosmetics(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                       CameraRenderState camera, CallbackInfo callback) {
        if (state instanceof AvatarRenderState avatar
            && ((LivingEntityRenderer<?, ?, ?>) (Object) this).getModel() instanceof PlayerModel model) {
            WornCosmetics.submit(avatar, model, pose, collector);
        }
    }
}
