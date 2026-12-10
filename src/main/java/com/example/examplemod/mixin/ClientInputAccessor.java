package com.example.examplemod.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientInput.class)
public interface ClientInputAccessor {
    @Accessor("keyPresses")
    void examplemod$setKeyPresses(net.minecraft.world.entity.player.Input input);

    @Accessor("keyPresses")
    net.minecraft.world.entity.player.Input examplemod$getKeyPresses();

    @Accessor("moveVector")
    void examplemod$setMoveVector(net.minecraft.world.phys.Vec2 vector);
}
