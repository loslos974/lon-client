package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(Minecraft.class)
abstract class ClientMixin {
    @org.spongepowered.asm.mixin.Shadow private int rightClickDelay;
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void lon11$useDelay(CallbackInfo ci) {
        var module = com.example.examplemod.client.module.ModuleManager.FAST_USE;
        var mc = Minecraft.getInstance();
        if (module.isEnabled() && ExampleModClient.playing(mc) && !ExampleModClient.instance.hands.busy()
                && (!module.on("Blocks only") || mc.player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BlockItem))
            rightClickDelay = Math.min(rightClickDelay, module.value("Delay"));
    }
    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean lon11$keepEating(KeyMapping key, Operation<Boolean> original) {
        var lon = ExampleModClient.instance;
        var mc=Minecraft.getInstance();
        if (lon != null && key == mc.options.keyUse && (lon.hands.eating() || lon.chargingTrident(mc))) return true;
        return original.call(key);
    }
    @Inject(method="continueAttack", at=@At("HEAD"), cancellable=true)
    private void lon11$mining(boolean attacking, CallbackInfo ci) {
        var lon=ExampleModClient.instance;
        if(!attacking && lon!=null && lon.site.mining())ci.cancel();
    }
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void lon11$attack(CallbackInfoReturnable<Boolean> ci) {
        var lon = ExampleModClient.instance;
        if (lon != null && (lon.view.detached || lon.hands.capturesAttack()
                || com.example.examplemod.client.module.MaceActions.intercept(Minecraft.getInstance())
                || lon.silent.attack(Minecraft.getInstance()))) ci.setReturnValue(false);
    }
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void lon11$use(CallbackInfo ci) {
        var lon = ExampleModClient.instance;
        if (lon != null && (lon.view.detached || lon.anchor.active() || lon.hands.capturesUse())) ci.cancel();
    }
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void lon11$outline(Entity entity, CallbackInfoReturnable<Boolean> ci) {
        if (ITEM_ESP.isEnabled() && entity instanceof net.minecraft.world.entity.item.ItemEntity item && item.isAlive()) {
            var player = Minecraft.getInstance().player;
            int range = ITEM_ESP.value("Range");
            if (player != null && player.distanceToSqr(item) <= range * range) ci.setReturnValue(true);
            return;
        }
        if (ci.getReturnValueZ() || !ENTITY_ESP.isEnabled() || !(entity instanceof Player p)) return;
        var self = Minecraft.getInstance().player;
        var lon = ExampleModClient.instance;
        if (self == null || self == p || !p.isAlive() || p.isSpectator() || lon == null) return;
        int range = ENTITY_ESP.value("Range");
        if (self.distanceToSqr(p) <= range * range && (ENTITY_ESP.on("Show friends") || !lon.combat.friend(p)))
            ci.setReturnValue(true);
    }
}
