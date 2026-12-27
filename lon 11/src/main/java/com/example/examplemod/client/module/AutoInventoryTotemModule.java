package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Opens the player inventory to refill an empty offhand using a normal inventory click. */
public final class AutoInventoryTotemModule {
    private Module options=ModuleManager.INVENTORY_TOTEM;
    private Step step = Step.IDLE;
    private int waitTicks;
    private boolean openedByModule;

    private enum Step {
        IDLE,
        WAITING_TO_SWAP,
        WAITING_FOR_SERVER
    }

    public void tick(Minecraft client) {
        Module current=ModuleManager.TOTEM_V2.isEnabled()?ModuleManager.TOTEM_V2:ModuleManager.INVENTORY_TOTEM;
        if (options!=current) { reset(); options=current; }
        if (!options.isEnabled() || client.player!=null && (!client.player.inventoryMenu.getCarried().isEmpty() || !client.player.isAlive() || client.player.isSpectator()) || ModuleManager.AUTO_TOTEM.isEnabled() || client.player == null
            || client.gameMode == null) {
            this.reset();
            return;
        }

        if(options==ModuleManager.TOTEM_V2 && (client.player.isCreative() || client.player.isUsingItem()
                || client.player.getHealth()+client.player.getAbsorptionAmount()>options.value("Health"))) {
            if (openedByModule) finish(client); else reset();
            return;
        }
        if (this.step == Step.IDLE) {
            if (client.player.getOffhandItem().isEmpty() ? this.findTotem(client)<0 : spareSource(client)<0) {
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
            if (options==ModuleManager.TOTEM_V2 && options.on("Clicks Only When Idle")
                    && (client.options.keyUse.isDown() || client.options.keyAttack.isDown())) return;
            if (this.waitTicks-- > 0) {
                return;
            }
            if (!client.player.getOffhandItem().isEmpty()) {
                int source=spareSource(client);
                if(source>=0) {
                    client.gameMode.handleInventoryMouseClick(client.player.inventoryMenu.containerId,source,
                            options.value("Totem Slot")-1,ClickType.SWAP,client.player);
                    this.step=Step.WAITING_FOR_SERVER;
                    this.waitTicks=10;
                    return;
                }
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

    private int spareSource(Minecraft client) {
        if(options!=ModuleManager.TOTEM_V2 || !options.on("Reserve Slot"))return -1;
        var bag=client.player.getInventory();
        int slot=options.value("Totem Slot")-1;
        // Keep the user's existing hotbar contents and the active hand intact.
        if(!bag.getItem(slot).isEmpty() || bag.getSelectedSlot()==slot)return -1;
        for(int i=9;i<36;i++)if(bag.getItem(i).is(Items.TOTEM_OF_UNDYING))return i;
        return -1;
    }

    private int findTotem(Minecraft client) {
        int firstSlot = options.on("Hotbar totems") ? 0 : 9;
        int reserve=options==ModuleManager.TOTEM_V2?options.value("Reserve"):0;
        int preferred=-1;
        for (int slot = firstSlot; slot < 36; slot++) {
            if (client.player.getInventory().getItem(slot).is(Items.TOTEM_OF_UNDYING)) {
                if (preferred<0) preferred=slot;
                if (reserve--==0) return preferred;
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
