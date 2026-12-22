package com.example.examplemod.mixin;

import com.example.examplemod.client.building.CrafterSetup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class CrafterMenuSyncMixin {
    // After vanilla's packet thread check, immediately before the current screen is replaced.
    @Inject(method = "handleOpenScreen", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/MenuScreens;create(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/client/Minecraft;ILnet/minecraft/network/chat/Component;)V"))
    private void lonClient$beforeCrafterOpen(ClientboundOpenScreenPacket packet, CallbackInfo ci) {
        CrafterSetup.beforeOpen(Minecraft.getInstance());
    }

    @Inject(method = "handleOpenScreen", at = @At("RETURN"))
    private void lonClient$afterCrafterOpen(ClientboundOpenScreenPacket packet, CallbackInfo ci) {
        CrafterSetup.afterOpen(Minecraft.getInstance(), packet.getType(), packet.getContainerId());
    }

    @Inject(method = "handleContainerSetData", at = @At("RETURN"))
    private void lonClient$crafterData(ClientboundContainerSetDataPacket packet, CallbackInfo ci) {
        CrafterSetup.afterMenuData(Minecraft.getInstance(), packet.getContainerId(), packet.getId(), packet.getValue());
    }

    @Inject(method = "handleBlockUpdate", at = @At("RETURN"))
    private void lonClient$crafterTarget(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        CrafterSetup.afterBlockUpdate(Minecraft.getInstance(), packet.getPos(), packet.getBlockState());
    }
}
