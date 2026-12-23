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

    static boolean needed(LocalPlayer p, ItemStack s) {
        if (!s.is(Items.SPLASH_POTION)) return false;
        if (p.getHealth()<=SMART_POT.value("Health") && find(p.getInventory(),0,9,InventoryTools::heal)>=0) return heal(s);
        var potion=s.get(DataComponents.POTION_CONTENTS);
        if (potion==null) return false;
        for (var effect:potion.getAllEffects()) {
            var type=effect.getEffect();
            if (p.hasEffect(type)) continue;
            if (SMART_POT.on("Speed") && type.equals(net.minecraft.world.effect.MobEffects.SPEED)
                    || SMART_POT.on("Strength") && type.equals(net.minecraft.world.effect.MobEffects.STRENGTH)) return true;
        }
        return false;
    }

    private final ItemStack[] previousStacks=new ItemStack[9];
    private int kitDelay, warned, depleted, layoutSteps;
    private boolean inWorld;
    private String[] desired;
    private int profile;

    private static String id(ItemStack s) {
        return s.isEmpty()?"-":net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    void action(Minecraft mc,com.example.examplemod.client.module.Module m) {
        var inv=mc.player.getInventory();
        if(m==CYCLE) {
            for(int i=1;i<=9;i++) {
                int slot=(inv.getSelectedSlot()+i)%9;
                var stack=inv.getItem(slot);
                if(stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || CYCLE.on("Include spear") && stack.is(ItemTags.SPEARS)
                        || CYCLE.on("Include mace") && stack.is(Items.MACE)) {
                    inv.setSelectedSlot(slot);
                    return;
                }
            }
            lon.notice("No matching weapon");
            return;
        }
        String key="hotbar."+LAYOUT.value("Layout");
        if (LAYOUT.value("Operation")==0) {
            var out=new java.util.StringJoiner(",");
            for(int i=0;i<9;i++) out.add(id(inv.getItem(i)));
            lon.config.kitValue(key,out.toString());
            lon.notice("Saved hotbar · "+lon.config.name());
        } else {
            var slots=lon.config.kitValue(key).split(",");
            if(slots.length!=9) {lon.notice("Save this layout first");return;}
            desired=slots; layoutSteps=0; profile=lon.config.index();
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        }
    }

    // Only rearrange stacks while the survival inventory is visible. Never change the selected slot.
    boolean kitTick(Minecraft mc,boolean free) {
        var p=mc.player;
        if (p==null || mc.gameMode==null || !p.isAlive()) return false;
        var inv=p.getInventory();
        boolean open=mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
        if(!open || !LAYOUT.isEnabled() || profile!=lon.config.index())desired=null;
        if (!SMART_REFILL.isEnabled() && (inWorld || depleted!=0)) {
            depleted=0;
            java.util.Arrays.fill(previousStacks,null);
        }
        if (!open && mc.screen==null && SMART_REFILL.isEnabled()) {
            for (int i=0;i<9;i++) {
                var stack=inv.getItem(i);
                if (stack.isEmpty()) {
                    if (inWorld && previousStacks[i]!=null) depleted|=1<<i;
                    continue;
                }
                depleted&=~(1<<i);
                if (!stack.isStackable()) previousStacks[i]=null;
                else if (previousStacks[i]==null || !ItemStack.isSameItemSameComponents(previousStacks[i],stack))
                    previousStacks[i]=stack.copy();
            }
        }
        inWorld=SMART_REFILL.isEnabled() && mc.screen==null;
        if (!ARMOR_WARN.isEnabled()) warned=0;
        else if(p.tickCount%10==0) {
            int mask=0;
            for (int i=0;i<4;i++) {
                var stack=p.inventoryMenu.getSlot(InventoryMenu.ARMOR_SLOT_START+i).getItem();
                if(stack.isDamageableItem() && (stack.getMaxDamage()-stack.getDamageValue())*100<=ARMOR_WARN.value("Threshold")*stack.getMaxDamage()) {
                    mask|=1<<i;
                    if((warned&(1<<i))==0)lon.notice(stack.getHoverName().getString()+" · low durability");
                }
            }
            warned=mask;
        }
        if (!open || !free || !ready(p) || p.isCreative() || p.isSpectator() || p.isUsingItem() || !mc.isWindowActive() || mc.isPaused())return false;
        if(p.tickCount<kitDelay)return true;
        kitDelay=p.tickCount+4;
        if (desired!=null) {
            if(layoutSteps++>=12) { desired=null;lon.notice("Layout stopped · check inventory");return true; }
            int missing=0;
            for (int i=0;i<9;i++) {
                String want=desired[i];
                if (want.equals("-") || want.equals(id(inv.getItem(i))))continue;
                int slot=find(inv,9,36,s->want.equals(id(s)));
                if(slot<0)for(int j=0;j<9;j++) {
                    if(want.equals(id(inv.getItem(j))) && !want.equals(desired[j])) {slot=j;break;}
                }
                if(slot<0) {missing++;continue;}
                click(mc,menuSlot(slot),i,ClickType.SWAP);
                return true;
            }
            desired=null;
            lon.notice(missing==0?"Hotbar restored":"Missing stacks · "+missing);
        }
        if (AUTO_ARMOR.isEnabled()) for(int i=0;i<4;i++) {
            int index=InventoryMenu.ARMOR_SLOT_START+i;
            var dst=p.inventoryMenu.getSlot(index);
            var worn=dst.getItem();
            if (!dst.mayPickup(p) || worn.is(Items.ELYTRA) || AUTO_ARMOR.on("Empty only") && !worn.isEmpty())continue;
            int best=-1;
            double value=armorScore(worn);
            for(int j=9;j<36;j++) {
                var stack=inv.getItem(j);
                if(stack.isEmpty() || !dst.mayPlace(stack) || stack.is(Items.ELYTRA) || stack.getCount()!=1)continue;
                double score=armorScore(stack);
                if(score>value) {best=j;value=score;}
            }
            if(best<0)continue;
            click(mc,best,0,ClickType.PICKUP);
            if(!p.inventoryMenu.getCarried().isEmpty())click(mc,index,0,ClickType.PICKUP);
            if(!p.inventoryMenu.getCarried().isEmpty())click(mc,best,0,ClickType.PICKUP);
            return true;
        }
        if(SMART_REFILL.isEnabled()) for(int i=0;i<9;i++) {
            var old=previousStacks[i];
            if ((depleted&(1<<i))==0 || old==null || !inv.getItem(i).isEmpty())continue;
            int src=find(inv,9,36,s->ItemStack.isSameItemSameComponents(s,old));
            if(src<0)continue;
            click(mc,src,i,ClickType.SWAP);
            previousStacks[i]=null;
            depleted&=~(1<<i);
            return true;
        }
        kitDelay=p.tickCount;
        return false;
    }

    private static double armorScore(ItemStack stack) {
        var mods=stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if(mods==null)return 0;
        double value=0;
        for(var entry:mods.modifiers()) {
            if(entry.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR))value+=entry.modifier().amount();
            if(entry.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS))value+=entry.modifier().amount()*.1;
        }
        return value;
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
    public void clear() { desired=null; java.util.Arrays.fill(previousStacks,null); inWorld=false; depleted=warned=kitDelay=0; forget(); nextInventory = refillAfter = 0; }
}
