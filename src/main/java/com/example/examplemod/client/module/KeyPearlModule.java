package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ItemStack;
import com.example.examplemod.client.Notice;
import org.lwjgl.glfw.GLFW;

/**
 * Selects an ender pearl on the hotbar, waits until that selection is the real held slot,
 * throws it with the normal use action, then selects the previous slot again.
 */
public final class KeyPearlModule extends Module {
    private static final int TICKS_ON_PEARL_BEFORE_THROW = 2;
    private static final int TICKS_ON_PEARL_AFTER_THROW = 2;

    private int pearlSlot = -1;
    private int returnSlot = -1;
    private int phase;
    private int ticksLeft;

    public KeyPearlModule() {
        super("KEY PEARL", mouseBind(GLFW.GLFW_MOUSE_BUTTON_4), Category.COMBAT);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled() || this.phase != 0) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gameMode == null || client.level == null
            || client.gui.screen() != null) {
            return;
        }
        Inventory inventory = client.player.getInventory();
        int found = -1;
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof EnderpearlItem) {
                found = slot;
                break;
            }
        }
        if (found < 0) {
            Notice.show("No pearl on hotbar");
            return;
        }
        this.returnSlot = inventory.getSelectedSlot();
        this.pearlSlot = found;
        inventory.setSelectedSlot(found);
        this.phase = 1;
        this.ticksLeft = TICKS_ON_PEARL_BEFORE_THROW;
    }

    /** Advances the select, throw, and return steps. The hotbar selection is the only slot change. */
    public void tick(Minecraft client) {
        if (this.phase == 0) {
            return;
        }
        if (client.player == null || client.gameMode == null || client.gui.screen() != null) {
            this.restore(client);
            return;
        }
        Inventory inventory = client.player.getInventory();
        if (this.phase == 1) {
            if (inventory.getSelectedSlot() != this.pearlSlot) {
                inventory.setSelectedSlot(this.pearlSlot);
            }
            if (--this.ticksLeft > 0) {
                return;
            }
            ItemStack stack = inventory.getItem(this.pearlSlot);
            if (stack.getItem() instanceof EnderpearlItem) {
                client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            }
            this.phase = 2;
            this.ticksLeft = TICKS_ON_PEARL_AFTER_THROW;
            return;
        }
        if (inventory.getSelectedSlot() != this.pearlSlot) {
            inventory.setSelectedSlot(this.pearlSlot);
        }
        if (--this.ticksLeft > 0) {
            return;
        }
        this.restore(client);
    }

    private void restore(Minecraft client) {
        if (client.player != null && this.returnSlot >= 0 && this.returnSlot < Inventory.getSelectionSize()) {
            client.player.getInventory().setSelectedSlot(this.returnSlot);
        }
        this.phase = 0;
        this.pearlSlot = -1;
        this.returnSlot = -1;
        this.ticksLeft = 0;
    }
}
