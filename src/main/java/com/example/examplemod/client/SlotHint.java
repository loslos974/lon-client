package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * Slot numbers copied from Autism Client's inventory helper.
 * Player inventory slots stay their inventory index. Other container slots start at 100.
 */
public final class SlotHint {
    public static final int FIRST_GUI_SLOT = 100;

    private SlotHint() {
    }

    /** Autism launcher metric: "Slot: " plus the hovered slot, or "--". */
    public static String text(Minecraft client) {
        String slotText = "--";
        if (client != null && client.player != null && client.player.containerMenu != null
            && client.gui.screen() instanceof AbstractContainerScreen<?> handled) {
            Slot focused = ((com.example.examplemod.mixin.HoveredSlotAccessor) handled).lonClient$hoveredSlot();
            if (focused != null) {
                slotText = Integer.toString(toUserVisibleSlot(client, focused.index));
            }
        }
        return "Slot: " + slotText;
    }

    public static int toUserVisibleSlot(Minecraft client, int handlerSlotId) {
        if (client == null || client.player == null || client.player.containerMenu == null) {
            return handlerSlotId;
        }
        AbstractContainerMenu handler = client.player.containerMenu;
        if (handlerSlotId < 0 || handlerSlotId >= handler.slots.size()) {
            return handlerSlotId;
        }
        Slot slot = handler.slots.get(handlerSlotId);
        int playerSlot = getInventorySlot(client, slot);
        if (playerSlot >= 0) {
            return playerSlot;
        }
        int extraOrdinal = 0;
        for (int index = 0; index < handler.slots.size(); index++) {
            Slot current = handler.slots.get(index);
            if (current == null || isInventorySlot(client, current)) {
                continue;
            }
            if (index == handlerSlotId) {
                return FIRST_GUI_SLOT + extraOrdinal;
            }
            extraOrdinal++;
        }
        return handlerSlotId;
    }

    public static int toHandlerSlot(Minecraft client, int userVisibleSlot) {
        if (client == null || client.player == null || client.player.containerMenu == null) {
            return -1;
        }
        AbstractContainerMenu handler = client.player.containerMenu;
        Inventory inventory = client.player.getInventory();
        if (userVisibleSlot >= 0 && userVisibleSlot < inventory.getContainerSize()) {
            for (int index = 0; index < handler.slots.size(); index++) {
                if (getInventorySlot(client, handler.slots.get(index)) == userVisibleSlot) {
                    return index;
                }
            }
        }
        if (userVisibleSlot >= FIRST_GUI_SLOT) {
            int extraOrdinal = userVisibleSlot - FIRST_GUI_SLOT;
            for (int index = 0; index < handler.slots.size(); index++) {
                Slot slot = handler.slots.get(index);
                if (slot == null || isInventorySlot(client, slot)) {
                    continue;
                }
                if (extraOrdinal == 0) {
                    return index;
                }
                extraOrdinal--;
            }
        }
        return -1;
    }

    public static boolean isInventorySlot(Minecraft client, Slot slot) {
        return getInventorySlot(client, slot) >= 0;
    }

    public static int getInventorySlot(Minecraft client, Slot slot) {
        if (client == null || client.player == null || slot == null || slot.container != client.player.getInventory()) {
            return -1;
        }
        int index = slot.getContainerSlot();
        return index >= 0 && index < client.player.getInventory().getContainerSize() ? index : -1;
    }
}
