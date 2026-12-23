package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractClientPlayer.class)
abstract class LocalSkinMixin {
    @ModifyReturnValue(method="getSkin",at=@At("RETURN"))
    private PlayerSkin lon11$local(PlayerSkin skin) {
        var lon=ExampleModClient.instance;
        return lon!=null && (Object)this==Minecraft.getInstance().player ? lon.effects.skin(skin) : skin;
    }
}
