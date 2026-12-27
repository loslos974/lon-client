package com.example.examplemod.mixin;
import autismclient.modules.ScaffoldModule;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ScaffoldAckMixin {
    @Inject(method = "handleBlockChangedAck", at = @At("RETURN"))
    private void lonClient$scaffoldAck(ClientboundBlockChangedAckPacket packet, CallbackInfo callback) {
        if (!com.example.examplemod.client.Bridge.active()) {
            return;
        }
        ScaffoldModule.onBlockChangedAckHandled(packet.sequence());
    }

    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void lonClient$scaffoldCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo callback) {
        if (com.example.examplemod.client.Bridge.active()) {
            ScaffoldModule.onServerPositionCorrection();
        }
    }

}
