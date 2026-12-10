package com.example.examplemod.mixin;

import com.example.examplemod.client.module.NameMaskModule;
import com.example.examplemod.client.cosmetic.CosmeticManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces the local player's cape only; remote player appearances are left alone. */
@Mixin(AbstractClientPlayer.class)
public abstract class PlayerCapeMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void tripleT$useLocalCape(CallbackInfoReturnable<PlayerSkin> callback) {
        AbstractClientPlayer renderedPlayer = (AbstractClientPlayer) (Object) this;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !renderedPlayer.getUUID().equals(client.player.getUUID())) {
            return;
        }

        PlayerSkin current = callback.getReturnValue();
        if (current == null) {
            return;
        }
        ClientAsset.Texture body = current.body();
        var skin = NameMaskModule.skinTexture();
        if (skin != null) {
            body = new ClientAsset.ResourceTexture(skin, skin);
        }
        var cape = CosmeticManager.getCapeTexture(renderedPlayer.getGameProfile().name());
        ClientAsset.Texture capeTexture = cape != null ? new ClientAsset.ResourceTexture(cape, cape) : current.cape();
        if (skin != null || cape != null) {
            callback.setReturnValue(new PlayerSkin(body, capeTexture, current.elytra(), current.model(), current.secure()));
        }
    }
}
