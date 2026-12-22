package com.example.examplemod.mixin;

import autismclient.modules.ScaffoldModule;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Movement packets use the scaffold look only while the Beta module is enabled. */
@Mixin(LocalPlayer.class)
public abstract class ScaffoldSendMixin {
    @Unique
    private float lonClient$scaffoldYaw;
    @Unique
    private float lonClient$scaffoldPitch;
    @Unique
    private boolean lonClient$scaffoldSent;

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void lonClient$beforeScaffoldSend(CallbackInfo callback) {
        this.lonClient$scaffoldSent = false;
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
            return;
        }
        LocalPlayer player = (LocalPlayer) (Object) this;
        this.lonClient$scaffoldYaw = player.getYRot();
        this.lonClient$scaffoldPitch = player.getXRot();
        player.setYRot(ScaffoldModule.outgoingMovementYaw(player, this.lonClient$scaffoldYaw));
        player.setXRot(ScaffoldModule.outgoingMovementPitch(player, this.lonClient$scaffoldPitch));
        this.lonClient$scaffoldSent = true;
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void lonClient$afterScaffoldSend(CallbackInfo callback) {
        if (!this.lonClient$scaffoldSent) {
            return;
        }
        LocalPlayer player = (LocalPlayer) (Object) this;
        player.setYRot(this.lonClient$scaffoldYaw);
        player.setXRot(this.lonClient$scaffoldPitch);
        this.lonClient$scaffoldSent = false;
    }
}