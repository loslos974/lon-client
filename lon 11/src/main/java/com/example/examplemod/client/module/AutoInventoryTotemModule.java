package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Opens the player inventory to refill an empty offhand using a normal inventory click. */
public final class AutoInventoryTotemModule {
    private final Module options=ModuleManager.INVENTORY_TOTEM;
    private Step step = Step.IDLE;
    private int waitTicks;
    private boolean openedByModule;

    private enum Step {
        IDLE,
        WAITING_TO_SWAP,
        WAITING_FOR_SERVER
    }

    public void tick(Minecraft client) {
        if (!options.isEnabled() || client.player!=null && (!client.player.inventoryMenu.getCarried().isEmpty() || !client.player.isAlive() || client.player.isSpectator()) || ModuleManager.AUTO_TOTEM.isEnabled() || client.player == null
            || client.gameMode == null) {
            this.reset();
            return;
        }

        if (this.step == Step.IDLE) {
            if (!client.player.getOffhandItem().isEmpty() || this.findTotem(client) < 0) {
                return;
            }
            if (client.screen == null) {
                client.setScreen(new InventoryScreen(client.player));
                this.openedByModule = true;
            } else if (!(client.screen instanceof InventoryScreen)) {
                return;
            }
            this.waitTicks = options.value("Delay");
            this.step = Step.WAITING_TO_SWAP;
            return;
        }

        if (!(client.screen instanceof InventoryScreen)
            || client.player.containerMenu != client.player.inventoryMenu) {
            this.reset();
            return;
        }

        if (this.step == Step.WAITING_TO_SWAP) {
            if (this.waitTicks-- > 0) {
                return;
            }
            if (!client.player.getOffhandItem().isEmpty()) {
                this.finish(client);
                return;
            }
            int source = this.findTotem(client);
            if (source < 0) {
                this.finish(client);
                return;
            }
            int menuSlot = source < 9 ? source + 36 : source;
            // SWAP button 40 targets offhand and leaves the selected hotbar slot untouched.
            client.gameMode.handleInventoryMouseClick(client.player.inventoryMenu.containerId, menuSlot, 40,
                ClickType.SWAP, client.player);
            this.waitTicks = 10;
            this.step = Step.WAITING_FOR_SERVER;
            return;
        }

        if (!client.player.getOffhandItem().isEmpty()) {
            this.finish(client);
        } else if (this.waitTicks-- <= 0) {
            this.finish(client);
        }
    }

    private int findTotem(Minecraft client) {
        int firstSlot = options.on("Hotbar totems") ? 0 : 9;
        for (int slot = firstSlot; slot < 36; slot++) {
            if (client.player.getInventory().getItem(slot).is(Items.TOTEM_OF_UNDYING)) {
                return slot;
            }
        }
        return -1;
    }

    private void finish(Minecraft client) {
        if (this.openedByModule && options.on("Close after refill")
            && client.screen instanceof InventoryScreen) {
            client.setScreen(null);
        }
        this.step = Step.IDLE;
        this.waitTicks = 0;
        this.openedByModule = false;
    }

    public void reset() {
        this.step = Step.IDLE;
        this.waitTicks = 0;
        this.openedByModule = false;
    }

    public boolean wantsHotbar() { return this.step != Step.IDLE; }
}
