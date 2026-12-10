package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.client.SlotHint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.alchemy.PotionContents;

/** Opens your inventory and shift-clicks health pots into empty hotbar slots. */
public final class PotRefillModule extends Module {
    private boolean open;
    private boolean filling;
    private boolean movedAny;

    public PotRefillModule() {
        super("POT REFILL", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled() || this.open || this.filling) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) {
            return;
        }
        this.movedAny = false;
        this.open = true;
    }

    public void tick(Minecraft client) {
        if (!this.open && !this.filling) {
            return;
        }
        if (client.player == null || client.gameMode == null) {
            this.stop(client);
            return;
        }
        if (this.open) {
            client.gui.setScreen(new InventoryScreen(client.player));
            this.open = false;
            this.filling = true;
            return;
        }
        if (!(client.gui.screen() instanceof InventoryScreen) || client.player.containerMenu == null) {
            this.stop(client);
            return;
        }
        int moved = 0;
        while (moved < 3 && this.hasEmptyHotbar(client.player.getInventory())) {
            int from = this.findStoredPot(client.player.getInventory());
            if (from < 0) {
                break;
            }
            int handler = SlotHint.toHandlerSlot(client, from);
            if (handler < 0) {
                break;
            }
            client.gameMode.handleContainerInput(client.player.containerMenu.containerId, handler, 0,
                ContainerInput.QUICK_MOVE, client.player);
            this.movedAny = true;
            moved++;
        }
        if (moved == 0) {
            if (!this.movedAny) {
                Notice.show("No health pots to refill");
            }
            client.gui.setScreen(null);
            this.filling = false;
        }
    }

    private boolean hasEmptyHotbar(Inventory inventory) {
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private int findStoredPot(Inventory inventory) {
        int storage = Math.min(36, inventory.getContainerSize());
        for (int slot = Inventory.getSelectionSize(); slot < storage; slot++) {
            if (isHealthPot(inventory.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }

    public static boolean isHealthPot(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ThrowablePotionItem)) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return false;
        }
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.is(MobEffects.INSTANT_HEALTH)) {
                return true;
            }
        }
        return false;
    }

    private void stop(Minecraft client) {
        this.open = false;
        this.filling = false;
        if (client.gui.screen() instanceof InventoryScreen) {
            client.gui.setScreen(null);
        }
    }

    @Override
    public String panelNote() {
        return "The bind opens your inventory, shift-clicks health pots into empty hotbar slots, then closes it.";
    }
}
