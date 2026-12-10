package com.example.examplemod.client.macro;

import com.example.examplemod.client.SlotHint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

/** Clicks the slot numbers printed by the slot hinter. */
public final class MacroSlots {
    private MacroSlots() {
    }

    public static void swap(Minecraft client, int from, int to) {
        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null || player.containerMenu == null || from == to) {
            return;
        }
        AbstractContainerMenu menu = player.containerMenu;
        int first = SlotHint.toHandlerSlot(client, from);
        int second = SlotHint.toHandlerSlot(client, to);
        if (first < 0 || second < 0 || first == second) {
            return;
        }
        if (from <= 8 && to <= 8) {
            client.gameMode.handleContainerInput(menu.containerId, first, to, ContainerInput.SWAP, player);
            return;
        }
        click(client, menu, first, 0, ContainerInput.PICKUP);
        click(client, menu, second, 0, ContainerInput.PICKUP);
        click(client, menu, first, 0, ContainerInput.PICKUP);
    }

    public static void clickSlot(Minecraft client, int slot, String mode) {
        LocalPlayer player = client.player;
        if (player == null || client.gameMode == null || player.containerMenu == null) {
            return;
        }
        int resolved = SlotHint.toHandlerSlot(client, slot);
        if (resolved < 0) {
            return;
        }
        String kind = mode == null ? "LEFT" : mode;
        if ("SHIFT".equalsIgnoreCase(kind)) {
            click(client, player.containerMenu, resolved, 0, ContainerInput.QUICK_MOVE);
            return;
        }
        click(client, player.containerMenu, resolved, "RIGHT".equalsIgnoreCase(kind) ? 1 : 0, ContainerInput.PICKUP);
    }

    private static void click(Minecraft client, AbstractContainerMenu menu, int slot, int button, ContainerInput input) {
        client.gameMode.handleContainerInput(menu.containerId, slot, button, input, client.player);
    }
}
