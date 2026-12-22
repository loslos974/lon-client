package com.example.examplemod.mixin;

import com.example.examplemod.client.module.NameMaskModule;
import com.example.examplemod.client.cosmetic.CosmeticManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces the local player's cape only; remote player appearances are left alone. */
@Mixin(AbstractClientPlayer.class)
public abstract class PlayerCapeMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void lonClient$useLocalCape(CallbackInfoReturnable<PlayerSkin> callback) {
        AbstractClientPlayer renderedPlayer = (AbstractClientPlayer) (Object) this;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !renderedPlayer.getUUID().equals(client.player.getUUID())) {
            return;
        }

        PlayerSkin current = callback.getReturnValue();
        if (current == null) {
            return;
        }
        var skin = NameMaskModule.skinTexture();
        var cape = CosmeticManager.getCapeTexture(renderedPlayer.getGameProfile().name());
        if (skin == null && cape == null) {
            return;
        }
        // getSkin runs several times per frame; reuse the last result while nothing it depends on changed.
        PlayerSkin cached = lonClient$lastResult;
        if (cached != null && skin == lonClient$lastSkin && cape == lonClient$lastCape && current.equals(lonClient$lastBase)) {
            callback.setReturnValue(cached);
            return;
        }
        ClientAsset.Texture body = current.body();
        if (skin != null) {
            body = new ClientAsset.ResourceTexture(skin, skin);
        }
        ClientAsset.Texture capeTexture = cape != null ? new ClientAsset.ResourceTexture(cape, cape) : current.cape();
        PlayerSkin result = new PlayerSkin(body, capeTexture, current.elytra(), current.model(), current.secure());
        lonClient$lastBase = current;
        lonClient$lastSkin = skin;
        lonClient$lastCape = cape;
        lonClient$lastResult = result;
        callback.setReturnValue(result);
    }

    @Unique
    private static PlayerSkin lonClient$lastBase;
    @Unique
    private static net.minecraft.resources.Identifier lonClient$lastSkin;
    @Unique
    private static net.minecraft.resources.Identifier lonClient$lastCape;
    @Unique
    private static PlayerSkin lonClient$lastResult;
}
