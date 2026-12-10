package com.example.examplemod.mixin;

import autismclient.modules.ScaffoldModule;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import com.example.examplemod.client.module.macro.MacroCombat;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ScaffoldAckMixin {
    @Inject(method = "handleBlockChangedAck", at = @At("RETURN"))
    private void tripleT$scaffoldAck(ClientboundBlockChangedAckPacket packet, CallbackInfo callback) {
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
            return;
        }
        ScaffoldModule.onBlockChangedAckHandled(packet.sequence());
    }

    @Inject(method = "handleMovePlayer", at = @At("RETURN"))
    private void tripleT$scaffoldCorrection(ClientboundPlayerPositionPacket packet, CallbackInfo callback) {
        if (ModuleManager.SCAFFOLD.isEnabled()) {
            ScaffoldModule.onServerPositionCorrection();
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("RETURN"))
    private void tripleT$macroDeath(ClientboundEntityEventPacket packet, CallbackInfo callback) {
        if (packet.getEventId() != 3) {
            return;
        }
        var client = net.minecraft.client.Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            return;
        }
        if (packet.getEntity(client.level) instanceof Player other) {
            MacroCombat.noteDeathPacket(other, client.player);
        }
    }

    @Inject(method = "handleBlockUpdate", at = @At("RETURN"))
    private void tripleT$macroBlock(ClientboundBlockUpdatePacket packet, CallbackInfo callback) {
        ModuleManager.ANCHOR_MACRO.noteBlock(packet.getPos(), packet.getBlockState());
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("RETURN"))
    private void tripleT$macroSection(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo callback) {
        packet.runUpdates(ModuleManager.ANCHOR_MACRO::noteBlock);
    }
}
