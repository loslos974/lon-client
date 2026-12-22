package com.example.examplemod.mixin;

import com.example.examplemod.client.module.KillAuraModule;
import com.example.examplemod.client.module.macro.MacroAim;
import com.example.examplemod.client.module.PearlCatchModule;
import com.example.examplemod.client.module.KillAuraRotations;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AUTISM Client silent aim: movement packets use kill-aura yaw/pitch while the camera stays put. */
@Mixin(LocalPlayer.class)
public abstract class KillAuraRotationMixin {
    @Unique
    private float lonClient$savedYaw;
    @Unique
    private float lonClient$savedPitch;
    @Unique
    private boolean lonClient$silentApplied;

    @Inject(method = "tick", at = @At("HEAD"))
    private void lonClient$applyKillAuraRotation(CallbackInfo ci) {
        this.lonClient$silentApplied = false;
        MacroAim.beginTick();
        KillAuraModule aura = ModuleManager.KILL_AURA;
        PearlCatchModule pearlCatch = ModuleManager.PEARL_CATCH;
        LocalPlayer player = (LocalPlayer) (Object) this;
        KillAuraRotations.Rotation rotation = ModuleManager.SCAFFOLD.silentRotation();
        if (rotation != null) {
            this.lonClient$savedYaw = player.getYRot();
            this.lonClient$savedPitch = player.getXRot();
            ModuleManager.SCAFFOLD.noteCamera(this.lonClient$savedYaw);
        } else if ((rotation = pearlCatch.silentRotation()) != null) {
            // Snapshot the real camera. The module's saved pitch can already be the silent one.
            this.lonClient$savedYaw = player.getYRot();
            this.lonClient$savedPitch = player.getXRot();
        } else {
            rotation = ModuleManager.INSTA_CHARGE.silentRotation();
            if (rotation != null) {
                this.lonClient$savedYaw = player.getYRot();
                this.lonClient$savedPitch = player.getXRot();
            } else {
                rotation = ModuleManager.POT_CLUTCH.silentRotation();
                if (rotation != null) {
                    this.lonClient$savedYaw = ModuleManager.POT_CLUTCH.cameraYaw();
                    this.lonClient$savedPitch = ModuleManager.POT_CLUTCH.cameraPitch();
                } else {
                    rotation = ModuleManager.AUTO_POT.silentRotation();
                    if (rotation != null) {
                        this.lonClient$savedYaw = ModuleManager.AUTO_POT.cameraYaw();
                        this.lonClient$savedPitch = ModuleManager.AUTO_POT.cameraPitch();
                    } else {
                        rotation = ModuleManager.CRYSTAL_AURA.silentRotation();
                        if (rotation != null) {
                            this.lonClient$savedYaw = ModuleManager.CRYSTAL_AURA.cameraYaw();
                            this.lonClient$savedPitch = ModuleManager.CRYSTAL_AURA.cameraPitch();
                        }
                    }
                }
            }
        }
        if (rotation == null) {
            rotation = aura.silentPacketRotation();
            if (rotation == null) {
                rotation = MacroAim.packetRotation(player);
            }
            if (rotation == null) {
                return;
            }
            this.lonClient$savedYaw = player.getYRot();
            this.lonClient$savedPitch = player.getXRot();
        }
        player.setYRot(rotation.yaw());
        player.setXRot(rotation.pitch());
        this.lonClient$silentApplied = true;
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void lonClient$restoreKillAuraRotation(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        ModuleManager.SCAFFOLD.flushPlace(player);
        ModuleManager.KILL_AURA.flushQueuedAttack(player);
        ModuleManager.AUTO_POT.flushThrow(player);
        ModuleManager.CRYSTAL_AURA.flush(player);
        if (this.lonClient$silentApplied) {
            ModuleManager.PEARL_CATCH.flushUse(player);
            ModuleManager.INSTA_CHARGE.flushUse(player);
            ModuleManager.POT_CLUTCH.flushThrow(player);
        }
        if (!this.lonClient$silentApplied) {
            return;
        }
        player.setYRot(this.lonClient$savedYaw);
        player.setXRot(this.lonClient$savedPitch);
        player.yRotO = this.lonClient$savedYaw;
        player.xRotO = this.lonClient$savedPitch;
        ModuleManager.SCAFFOLD.clearCameraNote();
        this.lonClient$silentApplied = false;
    }
}
