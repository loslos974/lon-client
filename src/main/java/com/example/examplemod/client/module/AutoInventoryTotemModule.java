package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

/** Opens the player inventory to refill an empty offhand using a normal inventory click. */
public final class AutoInventoryTotemModule extends Module {
    private int delayTicks = readBound("auto_inv_totem_delay", 3, 1, 10);
    private boolean useHotbarTotems = readBool("auto_inv_totem_hotbar", false);
    private boolean closeAfterRefill = readBool("auto_inv_totem_close", true);
    private Step step = Step.IDLE;
    private int waitTicks;
    private boolean openedByModule;

    private enum Step {
        IDLE,
        WAITING_TO_SWAP,
        WAITING_FOR_SERVER
    }

    public AutoInventoryTotemModule() {
        super("AUTO INVENTORY TOTEM", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || ModuleManager.AUTO_TOTEM.isEnabled() || client.player == null
            || client.gameMode == null) {
            this.reset();
            return;
        }

        if (this.step == Step.IDLE) {
            if (!client.player.getOffhandItem().isEmpty() || this.findTotem(client) < 0) {
                return;
            }
            if (client.gui.screen() == null) {
                client.gui.setScreen(new InventoryScreen(client.player));
                this.openedByModule = true;
            } else if (!(client.gui.screen() instanceof InventoryScreen)) {
                return;
            }
            this.waitTicks = this.delayTicks;
            this.step = Step.WAITING_TO_SWAP;
            return;
        }

        if (!(client.gui.screen() instanceof InventoryScreen)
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
            client.gameMode.handleContainerInput(client.player.inventoryMenu.containerId, menuSlot, 40,
                ContainerInput.SWAP, client.player);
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
        int firstSlot = this.useHotbarTotems ? 0 : 9;
        for (int slot = firstSlot; slot < 36; slot++) {
            if (client.player.getInventory().getItem(slot).is(Items.TOTEM_OF_UNDYING)) {
                return slot;
            }
        }
        return -1;
    }

    private void finish(Minecraft client) {
        if (this.openedByModule && this.closeAfterRefill
            && client.gui.screen() instanceof InventoryScreen) {
            client.gui.setScreen(null);
        }
        this.step = Step.IDLE;
        this.waitTicks = 0;
        this.openedByModule = false;
    }

    private void reset() {
        this.step = Step.IDLE;
        this.waitTicks = 0;
        this.openedByModule = false;
    }

    public boolean wantsHotbar() { return this.step != Step.IDLE; }
    public int getDelayTicks() { return this.delayTicks; }
    public boolean usesHotbarTotems() { return this.useHotbarTotems; }
    public boolean closesAfterRefill() { return this.closeAfterRefill; }

    public void setDelayTicks(int value) {
        this.delayTicks = Math.clamp(value, 1, 10);
        saveSetting("auto_inv_totem_delay", Integer.toString(this.delayTicks));
    }

    public void toggleHotbarTotems() {
        this.useHotbarTotems = !this.useHotbarTotems;
        saveSetting("auto_inv_totem_hotbar", Boolean.toString(this.useHotbarTotems));
    }

    public void toggleCloseAfterRefill() {
        this.closeAfterRefill = !this.closeAfterRefill;
        saveSetting("auto_inv_totem_close", Boolean.toString(this.closeAfterRefill));
    }

    private static int readBound(String key, int fallback, int min, int max) {
        String value = getSavedSetting(key);
        if (value == null) return fallback;
        try {
            return Math.clamp(Integer.parseInt(value), min, max);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
