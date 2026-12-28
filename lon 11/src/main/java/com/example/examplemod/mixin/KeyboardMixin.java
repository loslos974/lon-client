package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void lon11$key(long window, int action, KeyEvent event, CallbackInfo ci) {
        com.example.examplemod.client.Studio.sound("Keyboard",action);
        var lon = ExampleModClient.instance;
        if (lon != null && action == GLFW.GLFW_PRESS && window == Minecraft.getInstance().getWindow().handle()) lon.key(event.key());
    }
}
