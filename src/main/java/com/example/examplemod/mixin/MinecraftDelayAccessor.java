package com.example.examplemod.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftDelayAccessor {
    @Accessor("rightClickDelay")
    int tripleT$rightClickDelay();

    @Accessor("rightClickDelay")
    void tripleT$setRightClickDelay(int delay);

    @Accessor("missTime")
    int tripleT$missTime();

    @Accessor("missTime")
    void tripleT$setMissTime(int missTime);
}
