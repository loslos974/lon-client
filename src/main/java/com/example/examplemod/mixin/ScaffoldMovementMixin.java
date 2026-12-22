package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ScaffoldModule;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** While scaffold looks down to place, walking still follows the camera yaw. */
@Mixin(Entity.class)
public abstract class ScaffoldMovementMixin {
    @ModifyArg(
        method = "moveRelative",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;"
        ),
        index = 2
    )
    private float lonClient$scaffoldMovementYaw(float vanillaYaw) {
        return ScaffoldModule.correctedMovementYaw((Entity) (Object) this, vanillaYaw);
    }
}
