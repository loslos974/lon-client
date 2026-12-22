package com.example.examplemod.client.module;

import com.example.examplemod.client.module.KillAuraRotations.Rotation;
import com.example.examplemod.mixin.GameModeCarriedInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WindChargeItem;

/**
 * Looks straight up only for the throw packet. The camera yaw and pitch are restored at the
 * end of that same player tick. The pearl goes first, then the wind charge on the next tick.
 */
public final class PearlCatchModule extends Module {
    private boolean pending;
    private boolean active;
    private boolean throwing;
    private boolean pearlThrown;
    private boolean windThrown;
    private int waitTicks;
    private int pearlSlot = -1;
    private int windSlot = -1;
    private int returnSlot = -1;
    private float savedYaw;
    private float savedPitch;

    public PearlCatchModule() {
        super("PEARL CATCH", -1, Category.COMBAT);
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
        int pearl = this.find(inventory, true);
        if (pearl < 0) {
            return;
        }
        this.pearlSlot = pearl;
        this.windSlot = this.find(inventory, false);
        this.returnSlot = inventory.getSelectedSlot();
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.pearlThrown = false;
        this.windThrown = false;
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
        if (client.gui.screen() != null) {
            this.finish(client);
            return;
        }
        if (this.pending) {
            this.pending = false;
            this.active = true;
        }
        // Start of the client tick, before the player tick overwrites the look.
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.throwing = false;
        if (!this.pearlThrown) {
            if (client.player.getInventory().getSelectedSlot() != this.pearlSlot) {
                this.select(client, this.pearlSlot);
                return;
            }
            this.throwing = true;
            return;
        }
        if (this.waitTicks > 0) {
            this.waitTicks--;
            if (this.waitTicks > 0) {
                return;
            }
        }
        if (this.windSlot >= 0 && !this.windThrown) {
            if (client.player.getInventory().getSelectedSlot() != this.windSlot) {
                this.select(client, this.windSlot);
                return;
            }
            this.throwing = true;
            return;
        }
        this.finish(client);
    }

    /** Called while the silent pitch is still on the player, before the camera is restored. */
    public void flushUse(LocalPlayer player) {
        if (!this.active || !this.throwing || player.level() == null) {
            return;
        }
        if (Math.abs(player.getXRot() - (-90.0F)) > 2.0F) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null) {
            return;
        }
        int selected = player.getInventory().getSelectedSlot();
        if (!this.pearlThrown) {
            if (selected != this.pearlSlot) {
                return;
            }
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            this.throwing = false;
            this.pearlThrown = true;
            this.waitTicks = 1;
            return;
        }
        if (this.windThrown || this.windSlot < 0 || selected != this.windSlot) {
            return;
        }
        client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        this.throwing = false;
        this.windThrown = true;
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
        return new Rotation(this.savedYaw, -90.0F);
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
    }

    private void stop() {
        this.active = false;
        this.pending = false;
        this.throwing = false;
    }

    private int find(Inventory inventory, boolean pearl) {
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (pearl && stack.getItem() instanceof EnderpearlItem) {
                return slot;
            }
            if (!pearl && stack.getItem() instanceof WindChargeItem) {
                return slot;
            }
        }
        return -1;
    }
}
