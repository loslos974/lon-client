package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class CameraClipMixin {
    @org.spongepowered.asm.mixin.Shadow protected abstract void setRotation(float yaw,float pitch);
    @org.spongepowered.asm.mixin.Shadow protected abstract void setPosition(net.minecraft.world.phys.Vec3 pos);
    @org.spongepowered.asm.mixin.Shadow protected abstract void move(float forward,float up,float left);
    @org.spongepowered.asm.mixin.Shadow protected abstract float getMaxZoom(float distance);
    @Inject(method="setup",at=@At("RETURN"))
    private void lon11$setup(net.minecraft.world.level.Level level,net.minecraft.world.entity.Entity entity,
            boolean detached,boolean reverse,float partial,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var lon=com.example.examplemod.client.ExampleModClient.instance;
        if(lon==null || !lon.view.detached || entity!=net.minecraft.client.Minecraft.getInstance().player)return;
        var view=lon.view;
        setRotation(view.yaw,view.pitch);
        setPosition(view.flying?view.position(partial):entity.getEyePosition(partial));
        if(!view.flying)move(-getMaxZoom(ModuleManager.FREE_LOOK.value("Distance")),0,0);
    }

    @Inject(method="getMaxZoom", at=@At("HEAD"), cancellable=true)
    private void lon11$distance(float distance, CallbackInfoReturnable<Float> ci) {
        if (ModuleManager.CAMERA_CLIP.isEnabled()) ci.setReturnValue(distance);
    }
}
