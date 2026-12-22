package com.example.examplemod.mixin;

import com.example.examplemod.client.module.KillEffectModule;
import com.example.examplemod.client.module.WaypointModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kill effects for your kills, and a death waypoint when you die. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDeathMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void lonClient$onDeath(DamageSource source, CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self == client.player) {
            WaypointModule.onLocalDeath(self);
            return;
        }
        if (source.getEntity() == client.player) {
            KillEffectModule.onKill(self);
        }
    }

    @Inject(method = "tickDeath", at = @At("HEAD"))
    private void lonClient$deathTick(CallbackInfo callback) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.deathTime != 0) {
            return;
        }
        KillEffectModule.onDying(self);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void lonClient$removed(Entity.RemovalReason reason, CallbackInfo callback) {
        if (reason != Entity.RemovalReason.KILLED) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.deathTime == 0) {
            KillEffectModule.onDying(self);
        }
    }
}
