package com.example.examplemod.mixin;

import com.example.examplemod.client.module.NameMaskModule;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tab list reads the profile name. Swap only the local player's displayed name. */
@Mixin(PlayerInfo.class)
public abstract class NameMaskTabMixin {
    @Inject(method = "getProfile", at = @At("RETURN"), cancellable = true)
    private void lonClient$maskTabName(CallbackInfoReturnable<GameProfile> callback) {
        if (!NameMaskModule.isActive()) {
            return;
        }
        GameProfile profile = callback.getReturnValue();
        Minecraft client = Minecraft.getInstance();
        if (profile == null || client.player == null || !profile.id().equals(client.player.getUUID())) {
            return;
        }
        if (NameMaskModule.MASKED_NAME.equals(profile.name())) {
            return;
        }
        callback.setReturnValue(new GameProfile(profile.id(), NameMaskModule.MASKED_NAME));
    }
}
