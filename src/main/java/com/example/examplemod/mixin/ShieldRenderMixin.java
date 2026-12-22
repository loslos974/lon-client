package com.example.examplemod.mixin;

import com.example.examplemod.client.cosmetic.CosmeticManager;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uses the locally supplied shield image for held and inventory-rendered shields. */
@Mixin(ShieldSpecialRenderer.class)
public abstract class ShieldRenderMixin {

    @Shadow @Final private ShieldModel model;

    @ModifyVariable(
        method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
        at = @At("HEAD"),
        argsOnly = true
    )
    private boolean lonClient$disableShieldGlint(boolean hasGlint) {
        return false;
    }

    @Inject(method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
        at = @At("HEAD"), cancellable = true)
    private void lonClient$useLocalShield(DataComponentMap components, PoseStack poseStack,
                                        SubmitNodeCollector collector, int packedLight, int packedOverlay,
                                        boolean hasGlint, int seed, CallbackInfo callback) {
        Identifier texture = CosmeticManager.getShieldTexture();
        if (texture == null) {
            return;
        }
        collector.submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.entityCutout(texture),
            packedLight, packedOverlay, -1, null);
        callback.cancel();
    }
}
