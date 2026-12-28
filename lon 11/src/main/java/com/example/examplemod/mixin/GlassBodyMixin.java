package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.renderer.entity.LivingEntityRenderer.class)
abstract class GlassBodyMixin {
    @org.spongepowered.asm.mixin.Shadow public abstract net.minecraft.resources.Identifier getTextureLocation(LivingEntityRenderState state);

    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void lon11$extras(LivingEntityRenderState state,PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector out,
            net.minecraft.client.renderer.state.CameraRenderState camera,CallbackInfo ci) {
        if(!(state instanceof AvatarRenderState avatar) || state.isInvisible || !WINGS.isEnabled() && !MODELS.isEnabled())return;
        var p=Minecraft.getInstance().player;
        if(p!=null)com.example.examplemod.client.AvatarExtras.submit(avatar,pose,out,getTextureLocation(state),avatar.id==p.getId());
    }

    @org.spongepowered.asm.mixin.Unique
    private static boolean lon11$glass(LivingEntityRenderState state) {
        return GLASS_BODY.isEnabled() && !state.isInvisibleToPlayer && GLASS_BODY.on(state instanceof AvatarRenderState?"Players":"Mobs");
    }
    @Inject(method="getRenderType",at=@At("RETURN"),cancellable=true)
    private void lon11$material(LivingEntityRenderState state,boolean visible,boolean translucent,boolean outline,CallbackInfoReturnable<RenderType> ci) {
        if(visible && ci.getReturnValue()!=null && lon11$glass(state))ci.setReturnValue(RenderTypes.entityTranslucent(getTextureLocation(state)));
    }
    @Inject(method="getModelTint",at=@At("RETURN"),cancellable=true)
    private void lon11$tint(LivingEntityRenderState state,CallbackInfoReturnable<Integer> ci) {
        if(!lon11$glass(state))return;
        float phase=GLASS_BODY.on("Sweep")?(float)(.5+.5*Math.sin(state.ageInTicks*.12)):0;
        int color=net.minecraft.util.ARGB.srgbLerp(phase,0xff60bcff,0xffefffff);
        ci.setReturnValue((GLASS_BODY.value("Opacity")*255/100<<24)|(color&0xffffff));
    }
}
