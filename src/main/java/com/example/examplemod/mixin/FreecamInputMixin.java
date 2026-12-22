package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class FreecamInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void lonClient$freezePlayerInput(CallbackInfo ci) {
        if (ModuleManager.FREECAM.isFreecamActive()) {
            ClientInputAccessor accessor = (ClientInputAccessor) (Object) this;
            accessor.examplemod$setKeyPresses(ModuleManager.FREECAM.getFrozenPlayerInput());
            accessor.examplemod$setMoveVector(Vec2.ZERO);
            return;
        }
        net.minecraft.client.player.ClientInput clientInput = (net.minecraft.client.player.ClientInput) (Object) this;
        ModuleManager.GOLDEN_3.applyInput(clientInput);
        ModuleManager.SCAFFOLD.applyInput(clientInput);
        ModuleManager.AUTO_TOTEM.applyInput(clientInput);
    }
}
