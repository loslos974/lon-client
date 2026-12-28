package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(net.minecraft.client.renderer.entity.player.AvatarRenderer.class)
abstract class AvatarStyleMixin {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method="renderHand",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int lon11$pulse(int light) {return com.example.examplemod.client.Studio.light(light);}

    @Inject(method="scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",at=@At("TAIL"))
    private void lon11$model(AvatarRenderState state,PoseStack pose,CallbackInfo ci) {
        var p=Minecraft.getInstance().player;
        if(!MODELS.isEnabled() || p==null || !MODELS.on("Other players") && p.getId()!=state.id)return;
        switch(MODELS.value("Shape")) {
            case 0 -> pose.scale(.65f,.55f,.65f);
            case 1 -> pose.scale(.85f,1.25f,.85f);
            case 2 -> pose.scale(1.45f,.87f,1.3f);
            case 3 -> pose.translate(0,-.18-.10*Math.sin(state.ageInTicks*.16),0);
        }
    }
    @Inject(method="renderHand",at=@At("TAIL"))
    private void lon11$shine(PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector out,int light,
            net.minecraft.resources.Identifier skin,net.minecraft.client.model.geom.ModelPart arm,boolean sleeve,CallbackInfo ci) {
        if (!HAND_SHADER.isEnabled())return;
        out.submitModelPart(arm,pose,net.minecraft.client.renderer.rendertype.RenderTypes.entityGlint(),
                light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,null);
    }
}
