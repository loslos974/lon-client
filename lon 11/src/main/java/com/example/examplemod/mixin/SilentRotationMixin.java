package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class SilentRotationMixin {
    @ModifyExpressionValue(method="sendPosition",at=@At(value="INVOKE",
            target="Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
    private float lon11$yaw(float original) {
        if (com.example.examplemod.client.Bridge.active())
            return autismclient.modules.ScaffoldModule.outgoingMovementYaw((LocalPlayer)(Object)this,original);
        var lon=ExampleModClient.instance;
        return lon==null ? original : lon.silent.sendYaw(original);
    }

    @ModifyExpressionValue(method="sendPosition",at=@At(value="INVOKE",
            target="Lnet/minecraft/client/player/LocalPlayer;getXRot()F"))
    private float lon11$pitch(float original) {
        if (com.example.examplemod.client.Bridge.active())
            return autismclient.modules.ScaffoldModule.outgoingMovementPitch((LocalPlayer)(Object)this,original);
        var lon=ExampleModClient.instance;
        return lon==null ? original : lon.silent.sendPitch(original);
    }
}
