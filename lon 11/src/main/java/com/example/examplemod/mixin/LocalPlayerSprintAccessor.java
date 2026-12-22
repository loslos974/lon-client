package com.example.examplemod.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sprint flag from the last movement packet, so a hit is not sent on the toggle tick. */
@Mixin(LocalPlayer.class)
public interface LocalPlayerSprintAccessor {
    @Accessor("wasSprinting")
    boolean lonClient$wasSprinting();
}