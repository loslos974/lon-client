package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class DamageMixin {
    @Inject(method="handleMovePlayer",at=@At("RETURN"))
    private void lon11$corrected(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet,CallbackInfo ci) {
        var lon=ExampleModClient.instance;
        if(lon!=null)lon.effects.correction(Minecraft.getInstance());
    }
    @Inject(method="handleEntityEvent",at=@At("RETURN"))
    private void lon11$effect(net.minecraft.network.protocol.game.ClientboundEntityEventPacket packet, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        var lon = ExampleModClient.instance;
        if (lon != null && mc.level != null && (packet.getEventId()==35 || packet.getEventId()==3))
            lon.hud.effect(packet.getEntity(mc.level),packet.getEventId()==35);
    }
    @Inject(method = "handleDamageEvent", at = @At("RETURN"))
    private void lon11$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        var lon = ExampleModClient.instance;
        if (lon != null) lon.combat.onDamage(Minecraft.getInstance(), packet);
    }
}
