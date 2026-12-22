package com.example.examplemod.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the key a binding is actually set to, including a rebound mouse button. */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("key")
    InputConstants.Key lonClient$boundKey();

    @Accessor("isDown")
    void lonClient$setHeld(boolean down);
}
