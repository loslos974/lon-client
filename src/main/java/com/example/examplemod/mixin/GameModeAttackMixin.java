package com.example.examplemod.mixin;

import com.example.examplemod.client.module.KillEffectModule;
import com.example.examplemod.client.module.ComboCounterModule;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers living things you hit so a later death can play a kill effect. */
@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeAttackMixin {
    @Inject(method = "releaseUsingItem", at = @At("HEAD"))
    private void lonClient$releaseMotion(Player player, CallbackInfo callback) {
        com.example.examplemod.client.ActionMotion.release(player);
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void lonClient$noteAttack(Player player, Entity target, CallbackInfo callback) {
        ModuleManager.W_TAP_RECODE.beforeAttack(
            player == Minecraft.getInstance().player ? Minecraft.getInstance().player : null, target);
        if (player == Minecraft.getInstance().player) {
            ModuleManager.SHIELD_BREAKER.beforeAttack(Minecraft.getInstance().player, target);
        }
        if (player == Minecraft.getInstance().player && target instanceof EndCrystal crystal) {
            ModuleManager.CRYSTAL_MACRO.noteCrystalAttack(crystal);
        }
        if (player == Minecraft.getInstance().player && target instanceof LivingEntity living) {
            KillEffectModule.noteAttack(living);
            ComboCounterModule.noteAttack(living);
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void lonClient$finishWTap(Player player, Entity target, CallbackInfo callback) {
        if (player == Minecraft.getInstance().player) {
            ModuleManager.W_TAP_RECODE.afterAttack();
            if (target instanceof EndCrystal crystal) {
                ModuleManager.CRYSTAL_OPTIMIZER.afterLocalAttack(crystal);
            }
        }
    }
}
