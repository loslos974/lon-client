package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.client.RealInput;
import com.example.examplemod.client.module.KillAuraRotations.Rotation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;

/** Silent aim throws one health splash at your feet. The camera stays where it is. */
public final class PotClutchModule extends Module {
    private boolean pending;
    private boolean active;
    private boolean ready;
    private boolean thrown;
    private int potSlot = -1;
    private int returnSlot = -1;
    private boolean offhand;
    private float savedYaw;
    private float savedPitch;

    public PotClutchModule() {
        super("POT CLUTCH", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled() || this.pending || this.active) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) {
            return;
        }
        Inventory inventory = client.player.getInventory();
        this.offhand = PotRefillModule.isHealthPot(inventory.getItem(Inventory.SLOT_OFFHAND));
        this.potSlot = this.offhand ? -1 : this.findHotbar(inventory);
        if (!this.offhand && this.potSlot < 0) {
            Notice.show("No health pot on the hotbar");
            return;
        }
        this.returnSlot = inventory.getSelectedSlot();
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.thrown = false;
        this.ready = false;
        this.pending = true;
    }

    public void tick(Minecraft client) {
        if (client.player == null) {
            this.clear();
            return;
        }
        if (!this.pending && !this.active) {
            return;
        }
        if (client.gui.screen() != null) {
            this.clear();
            return;
        }
        if (this.pending) {
            this.pending = false;
            this.active = true;
        }
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        if (this.thrown) {
            if (!this.offhand && this.returnSlot >= 0
                && client.player.getInventory().getSelectedSlot() != this.returnSlot) {
                RealInput.hotbar(client, this.returnSlot);
            }
            this.clear();
            return;
        }
        if (this.offhand || client.player.getInventory().getSelectedSlot() == this.potSlot) {
            this.ready = true;
            return;
        }
        RealInput.hotbar(client, this.potSlot);
    }

    public void flushThrow(LocalPlayer player) {
        if (!this.ready || this.thrown) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null) {
            return;
        }
        client.gameMode.useItem(player, this.offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        this.ready = false;
        this.thrown = true;
    }

    public float cameraYaw() {
        return this.savedYaw;
    }

    public float cameraPitch() {
        return this.savedPitch;
    }

    public Rotation silentRotation() {
        if (!this.ready) {
            return null;
        }
        return new Rotation(this.savedYaw, 90.0F);
    }

    private int findHotbar(Inventory inventory) {
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (PotRefillModule.isHealthPot(inventory.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }

    private void clear() {
        this.pending = false;
        this.active = false;
        this.ready = false;
        this.thrown = false;
    }

    @Override
    public String panelNote() {
        return "The bind looks straight down only on the server and throws one health pot at your feet.";
    }
}
