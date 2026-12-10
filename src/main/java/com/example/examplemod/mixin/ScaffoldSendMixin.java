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
    private float tripleT$scaffoldYaw;
    @Unique
    private float tripleT$scaffoldPitch;
    @Unique
    private boolean tripleT$scaffoldSent;

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void tripleT$beforeScaffoldSend(CallbackInfo callback) {
        this.tripleT$scaffoldSent = false;
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
            return;
        }
        LocalPlayer player = (LocalPlayer) (Object) this;
        this.tripleT$scaffoldYaw = player.getYRot();
        this.tripleT$scaffoldPitch = player.getXRot();
        player.setYRot(ScaffoldModule.outgoingMovementYaw(player, this.tripleT$scaffoldYaw));
        player.setXRot(ScaffoldModule.outgoingMovementPitch(player, this.tripleT$scaffoldPitch));
        this.tripleT$scaffoldSent = true;
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void tripleT$afterScaffoldSend(CallbackInfo callback) {
        if (!this.tripleT$scaffoldSent) {
            return;
        }
        LocalPlayer player = (LocalPlayer) (Object) this;
        player.setYRot(this.tripleT$scaffoldYaw);
        player.setXRot(this.tripleT$scaffoldPitch);
        this.tripleT$scaffoldSent = false;
    }
}