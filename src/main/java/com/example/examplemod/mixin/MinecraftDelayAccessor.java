package com.example.examplemod.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftDelayAccessor {
    @Accessor("rightClickDelay")
    int lonClient$rightClickDelay();

    @Accessor("rightClickDelay")
    void lonClient$setRightClickDelay(int delay);

    @Accessor("missTime")
    int lonClient$missTime();

    @Accessor("missTime")
    void lonClient$setMissTime(int missTime);
}
