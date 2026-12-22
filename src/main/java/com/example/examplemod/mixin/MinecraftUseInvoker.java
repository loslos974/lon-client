package com.example.examplemod.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The real right-click path: raycast, then block interact or item use. */
@Mixin(Minecraft.class)
public interface MinecraftUseInvoker {
    @Invoker("pick")
    void lonClient$pick(float partialTick);

    @Invoker("startUseItem")
    void lonClient$startUseItem();
}
