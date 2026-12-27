package com.example.examplemod.mixin;
import autismclient.modules.ScaffoldModule;

import autismclient.modules.Module;
import autismclient.modules.ModuleRegistry;
import autismclient.util.AutismServerRotationView;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ScaffoldPacketMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
        at = @At("HEAD"))
    private void lonClient$scaffoldQueued(Packet<?> packet, ChannelFutureListener listener, boolean flush,
                                        CallbackInfo callback) {
        if (!com.example.examplemod.client.Bridge.active()) {
            return;
        }
        ScaffoldModule.onPacketQueued(packet);
        Module engine = ModuleRegistry.get("scaffold");
        if (engine != null) {
            engine.onPacketSend(packet);
        }
    }

    @Inject(method = "doSendPacket", at = @At("HEAD"))
    private void lonClient$scaffoldWritten(Packet<?> packet, ChannelFutureListener listener, boolean flush,
                                         CallbackInfo callback) {
        if (!com.example.examplemod.client.Bridge.active()) {
            return;
        }
        AutismServerRotationView.onPacketWritten(packet);
        ScaffoldModule.onFinalPacketWritten(packet);
    }

}
