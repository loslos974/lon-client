package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.function.Predicate;
import static com.example.examplemod.client.module.ModuleManager.*;

/** Inventory-menu operations only. Held-item selection belongs exclusively to HandActions. */
public final class InventoryTools {
    private final ExampleModClient lon;
    private int restoreSlot = -1, nextInventory, refillAfter, safeTicks;
    private ItemStack previous = ItemStack.EMPTY;

    public InventoryTools(ExampleModClient lon) { this.lon = lon; }

    public static boolean ready(LocalPlayer p) {
        return p.containerMenu == p.inventoryMenu && p.inventoryMenu.getCarried().isEmpty();
    }

    public static int menuSlot(int inventoryIndex) {
        if (inventoryIndex < 0 || inventoryIndex >= 36) throw new IllegalArgumentException("Invalid player slot");
        return inventoryIndex < 9 ? InventoryMenu.USE_ROW_SLOT_START + inventoryIndex : inventoryIndex;
    }

    public static boolean heal(ItemStack item) {
        if (!item.is(Items.SPLASH_POTION)) return false;
        PotionContents contents = item.get(DataComponents.POTION_CONTENTS);
        return contents != null && (contents.is(Potions.HEALING) || contents.is(Potions.STRONG_HEALING));
    }

    public static boolean food(ItemStack item) {
        if (!item.has(DataComponents.FOOD) || !item.has(DataComponents.CONSUMABLE)) return false;
        if (item.is(Items.GOLDEN_APPLE) || item.is(Items.ENCHANTED_GOLDEN_APPLE)) return AUTO_EAT.on("Allow golden apples");
        return !item.is(Items.CHORUS_FRUIT) && !item.is(Items.PUFFERFISH) && !item.is(Items.ROTTEN_FLESH)
            && !item.is(Items.SPIDER_EYE) && !item.is(Items.POISONOUS_POTATO) && !item.is(Items.SUSPICIOUS_STEW)
            && !item.is(Items.CHICKEN);
    }

    public static int find(Inventory inv, int first, int end, Predicate<ItemStack> check) {
        for (int i = first; i < end; i++) if (check.test(inv.getItem(i))) return i;
        return -1;
    }

    private static void click(Minecraft mc, int slot, int button, ClickType type) {
        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, button, type, mc.player);
    }

    private static boolean danger(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (AUTO_TOTEM.value("Mode") == 1) return true;
        float health = p.getHealth() + (AUTO_TOTEM.on("Include absorption") ? p.getAbsorptionAmount() : 0);
        if (health <= AUTO_TOTEM.value("Health")) return true;
        if (AUTO_TOTEM.on("Fall danger") && p.fallDistance > 3 && p.fallDistance - 2 >= health && !p.isFallFlying()) return true;
        return AUTO_TOTEM.on("Nearby crystals") && !mc.level.getEntitiesOfClass(EndCrystal.class,
            p.getBoundingBox().inflate(5), e -> e.isAlive() && e.distanceToSqr(p) <= 25).isEmpty();
    }

    public boolean totem(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!AUTO_TOTEM.isEnabled()) { forget(); return false; }
        if (p.tickCount < nextInventory || !ready(p) || p.isUsingItem()) return false;
        Inventory inv = p.getInventory();
        ItemStack hand = p.getOffhandItem();
        if (restoreSlot != -1 && (!hand.is(Items.TOTEM_OF_UNDYING) || !ItemStack.matches(inv.getItem(restoreSlot), previous))) forget();
        if (!danger(mc)) {
            if (restoreSlot != -1 && ++safeTicks >= 12 && AUTO_TOTEM.on("Restore offhand")) {
                click(mc, menuSlot(restoreSlot), Inventory.SLOT_OFFHAND, ClickType.SWAP);
                nextInventory = p.tickCount + 4;
                forget();
                return true;
            }
            return false;
        }
        safeTicks = 0;
        if (hand.is(Items.TOTEM_OF_UNDYING)) return false;
        int slot = find(inv, 9, 36, s -> s.is(Items.TOTEM_OF_UNDYING));
        if (slot < 0) slot = find(inv, 0, 9, s -> s.is(Items.TOTEM_OF_UNDYING));
        if (slot < 0) return false;
        if (!hand.isEmpty() && AUTO_TOTEM.on("Restore offhand")) {
            restoreSlot = slot;
            previous = hand.copy();
        }
        click(mc, menuSlot(slot), Inventory.SLOT_OFFHAND, ClickType.SWAP);
        nextInventory = p.tickCount + 4;
        return true;
    }

    public void refill(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!POT_REFILL.isEnabled() || p.tickCount < refillAfter || p.tickCount < nextInventory
                || !ready(p) || p.isUsingItem()) return;
        refillAfter = p.tickCount + POT_REFILL.value("Delay");
        Inventory inv = p.getInventory();
        int empty = -1, potions = 0;
        for (int i = 8; i >= 0; i--) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() && i != inv.getSelectedSlot() && empty == -1) empty = i;
            if (heal(stack)) potions++;
        }
        if (potions >= POT_REFILL.value("Keep ready") || empty < 0) return;
        int slot = find(inv, 9, 36, InventoryTools::heal);
        if (slot >= 0) click(mc, menuSlot(slot), empty, ClickType.SWAP);
    }

    public void chest(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!ready(p) || p.isUsingItem()) { lon.notice("Finish the current item first"); return; }
        Inventory inv = p.getInventory();
        boolean wearing = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        int source = find(inv, 0, 36, s -> wearing ? s.is(ItemTags.CHEST_ARMOR) && !s.is(Items.ELYTRA) : s.is(Items.ELYTRA));
        if (source < 0) { lon.notice(wearing ? "No chestplate available" : "No elytra available"); return; }
        int slot = menuSlot(source), chest = InventoryMenu.ARMOR_SLOT_START + 1;
        var armor = p.inventoryMenu.getSlot(chest);
        if (!armor.mayPickup(p) || !armor.mayPlace(inv.getItem(source))) { lon.notice("Chest slot locked"); return; }
        if (source < 9) click(mc, chest, source, ClickType.SWAP);
        else {
            // Return the old armor directly to the source slot, without borrowing a hotbar slot.
            click(mc, slot, 0, ClickType.PICKUP);
            if (!p.inventoryMenu.getCarried().isEmpty()) click(mc, chest, 0, ClickType.PICKUP);
            if (!p.inventoryMenu.getCarried().isEmpty()) click(mc, slot, 0, ClickType.PICKUP);
        }
        nextInventory = p.tickCount + 4;
    }

    public static boolean preventDrop(LocalPlayer p) {
        if (!DROP_GUARD.isEnabled() || DROP_GUARD.on("Require sneak") && p.isShiftKeyDown()) return false;
        var stack = p.getMainHandItem();
        return DROP_GUARD.on("Weapons") && Combat.weapon(stack)
            || DROP_GUARD.on("Totems") && stack.is(Items.TOTEM_OF_UNDYING)
            || DROP_GUARD.on("Tools") && (stack.has(DataComponents.TOOL) || stack.is(Items.BOW) || stack.is(Items.CROSSBOW));
    }

    private void forget() { restoreSlot = -1; previous = ItemStack.EMPTY; safeTicks = 0; }
    public void clear() { forget(); nextInventory = refillAfter = 0; }
}
