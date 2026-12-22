package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class SelectionOutlineMixin {
    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    private void lonClient$replaceVanillaOutline(PoseStack pose, SubmitNodeCollector collector,
                                              LevelRenderState state, CallbackInfo callback) {
        if (ModuleManager.BLOCK_OVERLAY.replacesVanillaOutline(Minecraft.getInstance())) callback.cancel();
    }
}
