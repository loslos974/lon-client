package com.example.examplemod.client.module;

import com.example.examplemod.client.SlotHint;
import com.example.examplemod.client.module.KillAuraRotations.Rotation;
import com.example.examplemod.mixin.GameModeCarriedInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.alchemy.PotionContents;

/** Looks straight down and throws every allowed splash or lingering potion onto you. */
public final class AutoPotModule extends Module {
    private boolean throwSlowFalling = readBool("auto_pot_slow", false);
    private boolean throwPoison = readBool("auto_pot_poison", false);
    private boolean throwBadEffects = readBool("auto_pot_bad", false);
    private boolean active;
    private int[] slots = new int[0];
    private int cursor;
    private int returnSlot = -1;
    private boolean swapped;
    private boolean throwReady;
    private InteractionHand throwHand = InteractionHand.MAIN_HAND;
    private float savedYaw;
    private float savedPitch;

    public AutoPotModule() {
        super("AUTO POT", -1, Category.COMBAT);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled() || this.active) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gameMode == null || client.gui.screen() != null) {
            return;
        }
        int[] found = this.findPotions(client);
        if (found.length == 0) {
            return;
        }
        this.slots = found;
        this.cursor = 0;
        this.swapped = false;
        this.throwReady = false;
        this.returnSlot = client.player.getInventory().getSelectedSlot();
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.active = true;
    }

    /** Selects the next potion. The throw itself waits until silent aim is applied. */
    public void tick(Minecraft client) {
        this.throwReady = false;
        if (!this.active) {
            return;
        }
        if (client.player == null || client.gameMode == null || client.gui.screen() != null) {
            this.finish(client);
            return;
        }
        if (this.cursor >= this.slots.length) {
            this.finish(client);
            return;
        }
        int slot = this.slots[this.cursor];
        if (slot == Inventory.SLOT_OFFHAND) {
            if (!this.shouldThrow(client.player.getInventory().getItem(slot))) {
                this.cursor++;
                return;
            }
            this.throwHand = InteractionHand.OFF_HAND;
            this.throwReady = true;
            return;
        }
        if (slot >= Inventory.getSelectionSize()) {
            this.swapWithHotbar(client, slot, this.returnSlot);
            this.swapped = true;
            slot = this.returnSlot;
        }
        ItemStack stack = client.player.getInventory().getItem(slot);
        if (!this.shouldThrow(stack)) {
            this.undoSwap(client);
            this.cursor++;
            return;
        }
        client.player.getInventory().setSelectedSlot(slot);
        ((GameModeCarriedInvoker) client.gameMode).lonClient$sendCarriedSlot();
        this.throwHand = InteractionHand.MAIN_HAND;
        this.throwReady = true;
    }

    /**
     * Runs at the end of the player tick, after silent aim has set pitch to 90 and before the
     * camera is restored. One use per stack.
     */
    public void flushThrow(net.minecraft.client.player.LocalPlayer player) {
        if (!this.active || !this.throwReady || player == null) {
            return;
        }
        this.throwReady = false;
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null) {
            return;
        }
        client.gameMode.useItem(player, this.throwHand);
        this.undoSwap(client);
        this.cursor++;
        if (this.cursor >= this.slots.length) {
            this.finish(client);
        }
    }

    public float cameraYaw() {
        return this.savedYaw;
    }

    public float cameraPitch() {
        return this.savedPitch;
    }

    /** Pitch 90 is straight down. */
    public Rotation silentRotation() {
        if (!this.active) {
            return null;
        }
        return new Rotation(this.savedYaw, 90.0F);
    }

    public boolean throwsSlowFalling() {
        return this.throwSlowFalling;
    }

    public boolean throwsPoison() {
        return this.throwPoison;
    }

    public boolean throwsBadEffects() {
        return this.throwBadEffects;
    }

    public void toggleSlowFalling() {
        this.throwSlowFalling = !this.throwSlowFalling;
        saveSetting("auto_pot_slow", Boolean.toString(this.throwSlowFalling));
    }

    public void togglePoison() {
        this.throwPoison = !this.throwPoison;
        saveSetting("auto_pot_poison", Boolean.toString(this.throwPoison));
    }

    public void toggleBadEffects() {
        this.throwBadEffects = !this.throwBadEffects;
        saveSetting("auto_pot_bad", Boolean.toString(this.throwBadEffects));
    }

    private void undoSwap(Minecraft client) {
        if (!this.swapped || this.cursor >= this.slots.length) {
            this.swapped = false;
            return;
        }
        this.swapWithHotbar(client, this.slots[this.cursor], this.returnSlot);
        this.swapped = false;
    }

    private void finish(Minecraft client) {
        if (this.swapped && client.player != null && client.gameMode != null && this.cursor < this.slots.length) {
            this.swapWithHotbar(client, this.slots[this.cursor], this.returnSlot);
        }
        if (client.player != null && client.gameMode != null && this.returnSlot >= 0) {
            client.player.getInventory().setSelectedSlot(this.returnSlot);
            ((GameModeCarriedInvoker) client.gameMode).lonClient$sendCarriedSlot();
        }
        this.active = false;
        this.swapped = false;
        this.throwReady = false;
        this.slots = new int[0];
        this.cursor = 0;
    }

    private int[] findPotions(Minecraft client) {
        Inventory inventory = client.player.getInventory();
        int[] found = new int[inventory.getContainerSize()];
        int count = 0;
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (this.shouldThrow(inventory.getItem(slot))) {
                found[count++] = slot;
            }
        }
        if (this.shouldThrow(inventory.getItem(Inventory.SLOT_OFFHAND))) {
            found[count++] = Inventory.SLOT_OFFHAND;
        }
        int storage = Math.min(36, inventory.getContainerSize());
        for (int slot = Inventory.getSelectionSize(); slot < storage; slot++) {
            if (this.shouldThrow(inventory.getItem(slot))) {
                found[count++] = slot;
            }
        }
        int[] trimmed = new int[count];
        System.arraycopy(found, 0, trimmed, 0, count);
        return trimmed;
    }

    private void swapWithHotbar(Minecraft client, int inventorySlot, int hotbarSlot) {
        if (client.player.containerMenu == null || hotbarSlot < 0 || hotbarSlot >= Inventory.getSelectionSize()) {
            return;
        }
        int handlerSlot = SlotHint.toHandlerSlot(client, inventorySlot);
        if (handlerSlot < 0) {
            return;
        }
        client.gameMode.handleContainerInput(client.player.containerMenu.containerId, handlerSlot, hotbarSlot,
            ContainerInput.SWAP, client.player);
    }

    private boolean shouldThrow(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ThrowablePotionItem)) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) {
            return false;
        }
        boolean allowed = false;
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.is(MobEffects.SLOW_FALLING)) {
                if (!this.throwSlowFalling) {
                    return false;
                }
            } else if (effect.is(MobEffects.POISON)) {
                if (!this.throwPoison) {
                    return false;
                }
            } else if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                if (!this.throwBadEffects) {
                    return false;
                }
            }
            allowed = true;
        }
        return allowed;
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
