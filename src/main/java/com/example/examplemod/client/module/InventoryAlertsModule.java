package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;

/** Banner alerts for a full inventory and stackable items running low. */
public final class InventoryAlertsModule extends Module {
    private final Map<Item, Integer> previousCounts = new LinkedHashMap<>();
    private boolean seeded;
    private boolean previouslyFull;
    private boolean fullAlert = true;
    private boolean lowAlert = true;
    private int lowThreshold = 8;

    public InventoryAlertsModule() {
        super("INVENTORY ALERTS", GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
        this.fullAlert = readBoolean("inventory_alert_full", true);
        this.lowAlert = readBoolean("inventory_alert_low", true);
        this.lowThreshold = readInt("inventory_alert_threshold", 8);
    }

    public boolean alertsWhenFull() { return this.fullAlert; }
    public boolean alertsWhenLow() { return this.lowAlert; }
    public int getLowThreshold() { return this.lowThreshold; }
    public void toggleFullAlert() {
        this.fullAlert = !this.fullAlert;
        saveSetting("inventory_alert_full", Boolean.toString(this.fullAlert));
    }
    public void toggleLowAlert() {
        this.lowAlert = !this.lowAlert;
        saveSetting("inventory_alert_low", Boolean.toString(this.lowAlert));
    }
    public void setLowThreshold(int threshold) {
        this.lowThreshold = Math.max(1, Math.min(64, threshold));
        saveSetting("inventory_alert_threshold", Integer.toString(this.lowThreshold));
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null) {
            this.seeded = false;
            this.previousCounts.clear();
            return;
        }

        Inventory inventory = client.player.getInventory();
        Map<Item, Integer> counts = new LinkedHashMap<>();
        boolean full = true;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                full = false;
                continue;
            }
            if (stack.getItem().getDefaultMaxStackSize() > 1) {
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }

        if (!this.seeded) {
            this.previousCounts.putAll(counts);
            this.previouslyFull = full;
            this.seeded = true;
            return;
        }

        if (this.fullAlert && full && !this.previouslyFull) {
            Notice.banner("Inventory", "Your inventory is full");
        }
        if (this.lowAlert) {
            for (Map.Entry<Item, Integer> entry : this.previousCounts.entrySet()) {
                int previous = entry.getValue();
                int current = counts.getOrDefault(entry.getKey(), 0);
                if (previous > this.lowThreshold && current <= this.lowThreshold) {
                    ItemStack displayStack = findStack(inventory, entry.getKey());
                    String itemName = displayStack.isEmpty()
                        ? entry.getKey().getName(ItemStack.EMPTY).getString()
                        : displayStack.getHoverName().getString();
                    Notice.banner("Inventory", itemName + " running low (" + current + ")");
                }
            }
        }

        this.previousCounts.clear();
        this.previousCounts.putAll(counts);
        this.previouslyFull = full;
    }

    @Override
    public String panelNote() {
        return "Shows a banner when all 36 storage slots fill or a stackable item drops to "
            + this.lowThreshold + " or fewer.";
    }

    private static ItemStack findStack(Inventory inventory, Item item) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && stack.getItem() == item) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readInt(String key, int fallback) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Math.max(1, Math.min(64, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
