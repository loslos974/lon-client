package com.example.examplemod.client.module;

import com.example.examplemod.client.SlotHint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** Dump and steal buttons on chest, barrel, and shulker screens. */
public final class ChestStealModule extends Module {
    public enum Transfer { NONE, DUMP, STEAL }

    private Transfer transfer = Transfer.NONE;

    public ChestStealModule() {
        super("CHEST UTIL", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
        this.setEnabled(true);
    }

    public void dump() {
        this.transfer = Transfer.DUMP;
    }

    public void steal() {
        this.transfer = Transfer.STEAL;
    }

    public static boolean isStorageScreen(AbstractContainerScreen<?> screen) {
        if (screen == null || screen.getMenu() == null) {
            return false;
        }
        String name = screen.getMenu().getClass().getSimpleName();
        return name.contains("Chest") || name.contains("Shulker") || name.contains("Barrel");
    }

    public void tick(Minecraft client) {
        if (this.transfer == Transfer.NONE) {
            return;
        }
        if (!this.isEnabled() || client.player == null || client.gameMode == null
            || !(client.gui.screen() instanceof AbstractContainerScreen<?> screen)
            || !isStorageScreen(screen) || client.player.containerMenu == null) {
            this.transfer = Transfer.NONE;
            return;
        }
        AbstractContainerMenu menu = client.player.containerMenu;
        int moved = 0;
        for (Slot slot : menu.slots) {
            if (moved >= 16 || slot == null || !slot.hasItem()) {
                continue;
            }
            boolean inventory = SlotHint.isInventorySlot(client, slot);
            if (this.transfer == Transfer.STEAL && inventory) {
                continue;
            }
            if (this.transfer == Transfer.DUMP && !inventory) {
                continue;
            }
            if (this.transfer == Transfer.DUMP && slot.getContainerSlot() > 35) {
                continue;
            }
            client.gameMode.handleContainerInput(menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, client.player);
            moved++;
        }
        if (moved == 0) {
            this.transfer = Transfer.NONE;
        }
    }

    @Override
    public String panelNote() {
        return "Chest, barrel, and shulker screens get Dump and Steal above the GUI.";
    }
}
