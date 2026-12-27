package com.example.examplemod.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(MultiPlayerGameMode.class)
public interface MiningProgress {
    @Accessor("destroyBlockPos") BlockPos lon11$pos();
    @Accessor("destroyProgress") float lon11$progress();
}
