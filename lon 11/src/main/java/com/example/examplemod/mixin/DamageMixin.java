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
    @Inject(method="handleSoundEvent",at=@At("RETURN"))
    private void lon11$sound(net.minecraft.network.protocol.game.ClientboundSoundPacket p,CallbackInfo ci){
        var lon=ExampleModClient.instance;
        if(lon!=null)lon.field.sound(p);
    }
    @Inject(method="handleBlockDestruction",at=@At("RETURN"))
    private void lon11$breaking(net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket p,CallbackInfo ci){
        var lon=ExampleModClient.instance;
        if(lon!=null)lon.field.breaking(p);
    }
    @Inject(method="handleMovePlayer",at=@At("RETURN"))
    private void lon11$corrected(net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket packet,CallbackInfo ci) {
        var lon=ExampleModClient.instance;
        if(lon!=null)lon.effects.correction(Minecraft.getInstance());
    }
    @Inject(method="handleBlockUpdate",at=@At("RETURN"))
    private void lon11$anchorBlock(net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        var lon=ExampleModClient.instance;
        if(lon!=null && lon.anchor.active())lon.anchor.onPacketApplied(packet);
    }
    @Inject(method="handleChunkBlocksUpdate",at=@At("RETURN"))
    private void lon11$anchorBlocks(net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        var lon=ExampleModClient.instance;
        if(lon!=null && lon.anchor.active())lon.anchor.onPacketApplied(packet);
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
