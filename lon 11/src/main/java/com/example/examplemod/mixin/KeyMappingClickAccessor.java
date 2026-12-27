package com.example.examplemod.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads a binding's unconsumed click without eating it. */
@Mixin(KeyMapping.class)
public interface KeyMappingClickAccessor {
    @Accessor("clickCount")
    int lonClient$clickCount();
    @Accessor("clickCount")
    void lonClient$setClicks(int count);
}
