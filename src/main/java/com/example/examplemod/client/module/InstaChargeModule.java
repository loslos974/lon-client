package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.client.module.KillAuraRotations.Rotation;
import com.example.examplemod.mixin.GameModeCarriedInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WindChargeItem;

/**
 * Looks straight down only for the throw packet. The camera is restored at the end of that
 * same player tick, and the wind charge is thrown with the item-use packet rather than a block click.
 */
public final class InstaChargeModule extends Module {
    private boolean pending;
    private boolean active;
    private boolean throwing;
    private boolean thrown;
    private int windSlot = -1;
    private int returnSlot = -1;
    private float savedYaw;
    private float savedPitch;

    public InstaChargeModule() {
        super("INSTA CHARGE", -1, Category.COMBAT);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled() || this.active || this.pending) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) {
            return;
        }
        Inventory inventory = client.player.getInventory();
        int wind = -1;
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof WindChargeItem) {
                wind = slot;
                break;
            }
        }
        if (wind < 0) {
            Notice.show("No wind charge on hotbar");
            return;
        }
        this.windSlot = wind;
        this.returnSlot = inventory.getSelectedSlot();
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.thrown = false;
        this.throwing = false;
        this.pending = true;
    }

    public void tick(Minecraft client) {
        if (client.player == null) {
            this.stop();
            return;
        }
        if (!this.pending && !this.active) {
            return;
        }
        if (client.gui.screen() != null || this.thrown) {
            this.finish(client);
            return;
        }
        if (this.pending) {
            this.pending = false;
            this.active = true;
        }
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.throwing = false;
        if (client.player.getInventory().getSelectedSlot() != this.windSlot) {
            this.select(client, this.windSlot);
            return;
        }
        this.throwing = true;
    }

    /** Called while the silent pitch is still on the player, before the camera is restored. */
    public void flushUse(LocalPlayer player) {
        if (!this.active || !this.throwing || this.thrown) {
            return;
        }
        if (player.getInventory().getSelectedSlot() != this.windSlot) {
            return;
        }
        if (Math.abs(player.getXRot() - 90.0F) > 2.0F) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null) {
            return;
        }
        client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        this.throwing = false;
        this.thrown = true;
    }

    public boolean isAiming() {
        return this.throwing;
    }

    public float cameraYaw() {
        return this.savedYaw;
    }

    public float cameraPitch() {
        return this.savedPitch;
    }

    public Rotation silentRotation() {
        if (!this.active || !this.throwing) {
            return null;
        }
        return new Rotation(this.savedYaw, 90.0F);
    }

    private void select(Minecraft client, int slot) {
        LocalPlayer player = client.player;
        if (player == null || slot < 0 || slot >= Inventory.getSelectionSize()) {
            return;
        }
        player.getInventory().setSelectedSlot(slot);
        if (client.gameMode != null) {
            ((GameModeCarriedInvoker) client.gameMode).lonClient$sendCarriedSlot();
        }
    }

    private void finish(Minecraft client) {
        if (client.player != null && this.returnSlot >= 0) {
            this.select(client, this.returnSlot);
        }
        this.active = false;
        this.pending = false;
        this.throwing = false;
        this.thrown = false;
    }

    private void stop() {
        this.active = false;
        this.pending = false;
        this.throwing = false;
        this.thrown = false;
    }
}
