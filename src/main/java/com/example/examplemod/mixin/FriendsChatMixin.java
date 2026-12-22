package com.example.examplemod.mixin;

import com.example.examplemod.client.friends.Friends;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps friend commands off the Minecraft server. */
@Mixin(ClientPacketListener.class)
public abstract class FriendsChatMixin {

    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void lonClient$friendsCommands(String message, CallbackInfo callback) {
        if (Friends.handleCommand(message)) {
            callback.cancel();
        }
    }
}
