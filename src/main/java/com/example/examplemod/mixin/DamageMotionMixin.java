package com.example.examplemod.mixin;

import com.example.examplemod.client.ActionMotion;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DamageMotionMixin {
    @Inject(method = "handleDamageEvent", at = @At("RETURN"))
    private void lonClient$damage(ClientboundDamageEventPacket damage, CallbackInfo callback) {
        ActionMotion.damage(damage);
        com.example.examplemod.client.CombatTools.damage(damage);
    }
}
