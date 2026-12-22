package com.example.examplemod.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Sends the selected hotbar slot after a real click has already gone out. */
@Mixin(MultiPlayerGameMode.class)
public interface GameModeCarriedInvoker {
    @Invoker("ensureHasSentCarriedItem")
    void lonClient$sendCarriedSlot();
}
