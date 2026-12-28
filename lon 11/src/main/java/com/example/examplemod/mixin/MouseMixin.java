package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.ZOOM;

@Mixin(MouseHandler.class)
abstract class MouseMixin {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="turnPlayer",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void lon11$turn(net.minecraft.client.player.LocalPlayer player,double dx,double dy,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        var lon=ExampleModClient.instance;
        if(lon!=null && lon.silent.camera()) lon.silent.applyRotationDelta(dx,dy);
        else original.call(player,dx,dy);
    }
    @org.spongepowered.asm.mixin.Shadow private double accumulatedDX;
    @org.spongepowered.asm.mixin.Shadow private double accumulatedDY;
    @Inject(method="handleAccumulatedMovement", at=@At("HEAD"))
    private void lon11$input(CallbackInfo ci) {
        var lon=ExampleModClient.instance;
        if (lon!=null && lon.view.detached && ExampleModClient.playing(Minecraft.getInstance())) {
            lon.view.mouse(accumulatedDX,accumulatedDY);
            accumulatedDX=accumulatedDY=0;
        }
        if(lon!=null)lon.combat.follow.noteMouseInput(accumulatedDX,accumulatedDY);
        if(lon!=null)lon.combat.followV3.noteMouseInput(accumulatedDX,accumulatedDY);
    }
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void lon11$button(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        com.example.examplemod.client.Studio.sound("Mouse",action);
        var lon = ExampleModClient.instance;
        if (action == GLFW.GLFW_PRESS && lon != null && window == Minecraft.getInstance().getWindow().handle()
                && lon.mouse(info.button())) ci.cancel();
    }
    @Inject(method = "handleAccumulatedMovement", at = @At("TAIL"))
    private void lon11$frame(CallbackInfo ci) {
        var lon = ExampleModClient.instance;
        if (lon != null) lon.frame(Minecraft.getInstance());
    }
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void lon11$scroll(long window, double x, double y, CallbackInfo ci) {
        if (y!=0) com.example.examplemod.client.Studio.sound("Scroll",1);
        var lon = ExampleModClient.instance;
        var mc = Minecraft.getInstance();
        if (lon == null || mc.screen != null || mc.player == null || y == 0) return;
        if (!ZOOM.isActive()) lon.crystal.manual();
        if (ZOOM.isActive()) {
            ZOOM.setting("Magnification").advance(y > 0 ? 1 : -1);
            lon.config.changed();
            ci.cancel();
        } else if (lon.hands.busy()) lon.hands.abort(mc, false);
    }
}
