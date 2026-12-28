package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(GameRenderer.class)
abstract class VisualMixin {
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float lon11$zoom(float fov, Camera camera, float partial, boolean world) {
        var lon = ExampleModClient.instance;
        var lock=com.example.examplemod.client.module.ModuleManager.LOCK_FOV;
        if(world && BETTER_MC.isEnabled() && BETTER_MC.on("Steady FOV"))
            fov=net.minecraft.client.Minecraft.getInstance().options.fov().get();
        if(world && lock.isEnabled())fov=lock.value("FOV");
        return world && lon != null ? fov / lon.combat.zoom() : fov;
    }
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void lon11$hurt(PoseStack pose, float partial, CallbackInfo ci) {
        if (HURT_CAM.isEnabled() || BETTER_MC.isEnabled() && BETTER_MC.on("No hurt tilt")) ci.cancel();
    }
    @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
    private void lon11$totem(ItemStack item, CallbackInfo ci) {
        if (NO_POP.isEnabled() && item.is(Items.TOTEM_OF_UNDYING)) ci.cancel();
    }
}
