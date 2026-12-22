package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.example.examplemod.client.module.ModuleManager.ENTITY_ESP;

@Mixin(Entity.class)
abstract class OutlineMixin {
    @Inject(method = "getTeamColor", at = @At("RETURN"), cancellable = true)
    private void lon11$tint(CallbackInfoReturnable<Integer> ci) {
        if ((Object)this instanceof net.minecraft.world.entity.item.ItemEntity item && !item.isCurrentlyGlowing()
                && com.example.examplemod.client.module.ModuleManager.ITEM_ESP.isEnabled()) {
            ci.setReturnValue(0x76dfff);
            return;
        }
        if (!((Object) this instanceof RemotePlayer other) || !ENTITY_ESP.isEnabled()) return;
        var p = Minecraft.getInstance().player;
        var lon = ExampleModClient.instance;
        int range = ENTITY_ESP.value("Range");
        if (lon == null || p == null || p.distanceToSqr(other) > range * range || other.isCurrentlyGlowing()) return;
        boolean friend = lon.combat.friend(other);
        if (!friend || ENTITY_ESP.on("Show friends")) ci.setReturnValue(friend ? 0x69e5a8 : 0xff7585);
    }
}
