package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.EntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class PopParticleEventMixin {
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void lonClient$totemCosmetics(ClientboundEntityEventPacket packet, CallbackInfo callback) {
        if (packet.getEventId() != EntityEvent.PROTECTED_FROM_DEATH) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var entity = packet.getEntity(level);
        if (entity == null) return;
        com.example.examplemod.client.CombatTools.pop(entity);
        if (ModuleManager.POP_PARTICLES.isEnabled()) ModuleManager.POP_PARTICLES.onPop(entity);
    }
}
