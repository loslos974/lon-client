package com.example.examplemod.mixin;

import com.example.examplemod.client.render.BlurManager;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Set;

/** Routes the game's requested UI blur through the mod's two-pass Kawase chain. */
@Mixin(GameRenderer.class)
public abstract class KawaseBlurMixin {
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private com.mojang.blaze3d.resource.CrossFrameResourcePool resourcePool;

    @org.spongepowered.asm.mixin.injection.Inject(method="renderLevel",at=@At("TAIL"))
    private void lon$studio(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.example.examplemod.client.StudioPost.render((GameRenderer)(Object)this, resourcePool);
    }

    @Redirect(
        method = "processBlurEffect",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"
        )
    )
    private PostChain lonClient$useKawaseUiBlur(ShaderManager shaderManager, Identifier original,
                                               Set<Identifier> targets) {
        if (!BlurManager.isKawaseRequested()) {
            return shaderManager.getPostChain(original, targets);
        }
        try {
            PostChain kawase = shaderManager.getPostChain(BlurManager.postChainId(), targets);
            if (kawase != null) {
                return kawase;
            }
        } catch (Exception ignored) {
            BlurManager.clearRequest();
        }
        return shaderManager.getPostChain(original, targets);
    }
}
