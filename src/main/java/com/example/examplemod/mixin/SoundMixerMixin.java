package com.example.examplemod.mixin;

import com.example.examplemod.client.DeskScreen;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
public abstract class SoundMixerMixin {
    @ModifyReturnValue(method="calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at=@At("RETURN"))
    private float lon$mix(float volume, SoundInstance sound) {
        return DeskScreen.mix(volume,sound.getIdentifier().toString());
    }
}
