package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class CrystalHitMixin {
    @Inject(method="attack",at=@At("RETURN"))
    private void lon11$afterHit(Player player, Entity target, CallbackInfo ci) {
        var lon=com.example.examplemod.client.ExampleModClient.instance;
        if(lon!=null && target instanceof EndCrystal crystal)lon.crystal.noteCrystalAttack(crystal);
        if(player.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS))return;
        if (lon!=null && target instanceof EndCrystal && !player.isSpectator()) lon.effects.hit(target);
        if ((ModuleManager.OPTIMIZER.isEnabled() || ModuleManager.OPT_V2.isEnabled() && ModuleManager.OPT_V2.value("Mode")==1)
                && target instanceof EndCrystal c && c.isAlive() && !player.isSpectator()) c.discard();
    }
}
