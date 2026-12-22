package com.example.examplemod.client;

import com.example.examplemod.client.DonutModules.Action;
import com.example.examplemod.client.DonutModules.Switch;
import com.example.examplemod.client.module.CrystalAuraModule;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.VisualOptions.Option;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.example.examplemod.client.module.Module.Category.COMBAT;

public final class CombatTools {
    private CombatTools() {}

    private static final Option APPLES = Option.choice("combat_tools_apples", "Apple type", 0, "Regular", "Enchanted", "Either");
    private static final Option OFFHAND = Option.choice("combat_tools_offhand", "Equip", 0, "Totem", "Shield", "Alternate");
    private static final Option KIT = Option.choice("combat_tools_kit", "Loadout", 0, "Melee", "Crystal", "Mace");
    private static final Option TIMEOUT = Option.slider("combat_tools_timeout", "Quiet seconds", 5, 60, 1, 15);
    private static final Option BUFF_TIME = Option.slider("combat_tools_warning", "Seconds left", 1, 30, 1, 5);

    private static final Switch TIMER = new Switch(COMBAT, "FIGHT TIMER", "Local timer since the last player hit.", TIMEOUT);
    private static final Switch POPS = new Switch(COMBAT, "POP COUNTER", "Count totem uses per player this life.");
    private static final Switch PEARLS = new Switch(COMBAT, "PEARL READY", "Alert when your pearl cooldown ends.");
    private static final Switch BUFFS = new Switch(COMBAT, "BUFF WARNINGS", "Warn before combat effects expire.", BUFF_TIME);
    private static final Switch BOW = new Switch(COMBAT, "BOW READY", "Alert once at full bow draw.");

    static void register(List<Module> list) {
        list.add(new Action(COMBAT, "QUICK GAP", "EAT", "Select and eat one hotbar apple.", mc -> start(mc, Use.GAP), APPLES));
        list.add(new Action(COMBAT, "QUICK WEB", "PLACE", "Place a web at the aimed block.", mc -> start(mc, Use.WEB)));
        list.add(new Action(COMBAT, "PEARL REFILL", "REFILL", "Move pearls into an open hotbar slot.", mc -> equip(mc, true)));
        list.add(new Action(COMBAT, "QUICK XP", "THROW", "Throw one hotbar XP bottle.", mc -> start(mc, Use.XP)));
        list.add(new Action(COMBAT, "OFFHAND KIT", "EQUIP", "Equip from main storage.", mc -> equip(mc, false), OFFHAND));
        list.add(new Action(COMBAT, "WEAPON CYCLE", "NEXT", "Select the next sword, axe or mace.", CombatTools::cycle));
        list.add(new Action(COMBAT, "QUICK CROSSBOW", "FIRE", "Fire a loaded hotbar crossbow.", mc -> start(mc, Use.CROSSBOW)));
        list.add(TIMER);
        list.add(new Action(COMBAT, "FIGHT RECAP", "SHOW", "View the last local fight in chat.", CombatTools::recap));
        list.add(POPS);
        list.add(PEARLS);
        list.add(BUFFS);
        list.add(BOW);
        list.add(new Action(COMBAT, "TARGET CHECK", "INSPECT", "Check the player under your crosshair.", CombatTools::target));
        list.add(new Action(COMBAT, "KIT CHECK", "CHECK", "Check your armor and supplies.", CombatTools::kit, KIT));
    }

    private enum Use { GAP, WEB, XP, CROSSBOW }
    private static Use pending;
    private static ItemStack expected, previousOffhand;
    private static BlockHitResult aim;
    private static InventoryScreen inventory;
    private static int slot, age;
    private static boolean eating, refill;

    static boolean busy() {
        return pending != null || inventory != null;
    }

    private static boolean available(Minecraft mc) {
        DonutModules.returnToGame(mc);
        if (mc.gui.screen() != null || busy() || SellMacros.busy()
            || mc.player.isUsingItem() || mc.options.keyUse.isDown()) {
            Notice.show("Finish the current action first");
            return false;
        }
        return true;
    }

    private static boolean accepts(Use action, ItemStack stack) {
        return switch (action) {
            case GAP -> (APPLES.index() != 1 && stack.is(Items.GOLDEN_APPLE))
                || (APPLES.index() != 0 && stack.is(Items.ENCHANTED_GOLDEN_APPLE));
            case WEB -> stack.is(Items.COBWEB);
            case XP -> stack.is(Items.EXPERIENCE_BOTTLE);
            case CROSSBOW -> stack.is(Items.CROSSBOW) && CrossbowItem.isCharged(stack);
        };
    }

    private static void start(Minecraft mc, Use action) {
        if (!available(mc)) return;
        if (action == Use.WEB && (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)) {
            Notice.show("Aim at a block first");
            return;
        }
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            int index = (inv.getSelectedSlot() + i) % 9;
            var stack = inv.getItem(index);
            if (!accepts(action, stack) || mc.player.getCooldowns().isOnCooldown(stack)) continue;
            // Normal visible selection. Never send a slot packet or restore a previous slot.
            inv.setSelectedSlot(index);
            expected = stack.copy();
            pending = action;
            aim = action == Use.WEB ? (BlockHitResult) mc.hitResult : null;
            slot = index;
            age = 0;
            return;
        }
        Notice.show(action == Use.CROSSBOW ? "No ready loaded crossbow in hotbar" : "No ready matching item in hotbar");
    }

    private static void cycle(Minecraft mc) {
        if (!available(mc)) return;
        var inv = mc.player.getInventory();
        for (int i = 1; i < 9; i++) {
            int index = (inv.getSelectedSlot() + i) % 9;
            var stack = inv.getItem(index);
            if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.MACE)) {
                inv.setSelectedSlot(index);
                return;
            }
        }
        Notice.show("No other hotbar weapon");
    }

    private static void equip(Minecraft mc, boolean pearls) {
        if (!available(mc)) return;
        var actor = mc.player;
        var inv = actor.getInventory();
        Item item = pearls ? Items.ENDER_PEARL : switch (OFFHAND.index()) {
            case 1 -> Items.SHIELD;
            case 2 -> actor.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? Items.SHIELD : Items.TOTEM_OF_UNDYING;
            default -> Items.TOTEM_OF_UNDYING;
        };
        if (!pearls && actor.getOffhandItem().is(item)) {
            Notice.show("Already equipped");
            return;
        }
        if (pearls && !hasRoom(mc)) {
            Notice.show("Free a hotbar slot first");
            return;
        }
        for (int i = 9; i < 36; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(item)) continue;
            expected = stack.copy();
            previousOffhand = actor.getOffhandItem().copy();
            refill = pearls;
            age = 0;
            slot = i;
            inventory = new InventoryScreen(actor);
            mc.gui.setScreen(inventory);
            return;
        }
        Notice.show("No matching item in main storage");
    }

    private static boolean hasRoom(Minecraft mc) {
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).isEmpty()) return true;
        return false;
    }

    private static void advanceInventory(Minecraft mc) {
        var player = mc.player;
        if (mc.gui.screen() != inventory || !DonutModules.ready(mc)) {
            cancel(mc);
            return;
        }
        if (++age == 3) {
            var menu = player.inventoryMenu;
            var source = menu.getSlot(slot); // Main storage uses the same indices in InventoryMenu.
            if (source.container != player.getInventory() || source.getContainerSlot() != slot
                || !ItemStack.matches(expected, source.getItem()) || !source.mayPickup(player)
                || (refill ? !hasRoom(mc) : !ItemStack.matches(previousOffhand, player.getOffhandItem()))) {
                cancel(mc);
                Notice.show("Inventory changed · action cancelled");
                return;
            }
            // Button 40 targets the offhand. Never swap a hidden hotbar slot.
            mc.gameMode.handleContainerInput(menu.containerId, slot, refill ? 0 : 40,
                refill ? ContainerInput.QUICK_MOVE : ContainerInput.SWAP, player);
        } else if (age >= 6) {
            player.closeContainer();
            cancel(mc);
        }
    }

    private static void advanceUse(Minecraft mc) {
        var player = mc.player;
        if (mc.gui.screen() != null || !DonutModules.ready(mc) || player.getInventory().getSelectedSlot() != slot
            || !ItemStack.matches(expected, player.getMainHandItem()) || ++age > 55) {
            cancel(mc);
            return;
        }
        if (eating) {
            if (!player.isUsingItem() || !mc.options.keyUse.isDown()) cancel(mc);
            return;
        }
        if (player.isUsingItem() || mc.options.keyUse.isDown()) {
            cancel(mc);
            return;
        }
        if (age < 2) return;
        var hand = InteractionHand.MAIN_HAND;
        if (pending == Use.WEB) {
            if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(aim.getBlockPos()) && hit.getDirection() == aim.getDirection()) {
                if (mc.gameMode.useItemOn(player, hand, hit).consumesAction()) player.swing(hand);
            } else Notice.show("Aim changed · web cancelled");
        } else {
            var result = mc.gameMode.useItem(player, hand);
            if (pending == Use.GAP && result.consumesAction() && player.isUsingItem()) {
                eating = true;
                mc.options.keyUse.setDown(true);
                return;
            }
        }
        cancel(mc);
    }

    private static void cancel(Minecraft mc) {
        if (eating && mc.options != null) {
            mc.options.keyUse.setDown(false);
            if (CrystalAuraModule.useHeld(mc)) mc.options.keyUse.setDown(true);
        }
        pending = null;
        inventory = null;
        expected = previousOffhand = null;
        aim = null;
        eating = false;
    }

    static void tick(Minecraft mc) {
        if (inventory != null) advanceInventory(mc);
        else if (pending != null) advanceUse(mc);
        if (mc.player.isAlive()) alerts(mc);
    }

    static void reset(Minecraft mc) {
        cancel(mc);
        firstHit = lastHit = 0;
        opponent = null;
        popCounts.clear();
        timing = pearlCooling = fullDraw = false;
        pearl = null;
        warnedEffects = 0;
    }

    private static final Map<UUID, Integer> popCounts = new LinkedHashMap<>();
    private static long firstHit, lastHit;
    private static String opponent;
    private static int dealt, taken, ownPops, enemyPops;
    private static boolean timing, pearlCooling, fullDraw;
    private static ItemStack pearl;
    private static int warnedEffects;

    // Observe actual damage packets, including projectiles whose owner is a player.
    public static void damage(ClientboundDamageEventPacket event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity victim = mc.level.getEntity(event.entityId());
        Entity source = event.getSource(mc.level).getEntity();
        if (victim == source || !(victim instanceof Player) || !(source instanceof Player)) return;
        if (victim != mc.player && source != mc.player) return;
        long now = System.nanoTime();
        if (!recentFight()) {
            firstHit = now;
            dealt = taken = ownPops = enemyPops = 0;
            if (TIMER.isEnabled()) Notice.show("Fight started");
        }
        lastHit = now;
        timing = TIMER.isEnabled();
        if (victim == mc.player) taken++;
        else dealt++;
        opponent = (victim == mc.player ? source : victim).getName().getString();
    }

    public static void pop(Entity entity) {
        if (!(entity instanceof Player player)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (recentFight()) {
            if (player == mc.player) ownPops++;
            else if (player.getName().getString().equals(opponent)) enemyPops++;
        }
        if (!POPS.isEnabled()) return;
        if (popCounts.size() >= 128 && !popCounts.containsKey(player.getUUID())) {
            popCounts.remove(popCounts.keySet().iterator().next());
        }
        int count = popCounts.merge(player.getUUID(), 1, Integer::sum);
        Notice.show(player.getName().getString() + " popped " + count + (count == 1 ? " totem" : " totems"));
    }

    static boolean recentFight() {
        return lastHit != 0 && System.nanoTime() - lastHit < (long) TIMEOUT.value() * 1_000_000_000L;
    }

    private static void recap(Minecraft mc) {
        if (lastHit == 0) {
            Notice.show("No player hits recorded this session");
            return;
        }
        chat(mc, "Last foe " + opponent + " | " + ((lastHit - firstHit) / 1_000_000_000L)
            + "s | hits dealt " + dealt + ", taken " + taken + " | pops you " + ownPops + ", foe " + enemyPops);
    }

    private static void alerts(Minecraft mc) {
        var player = mc.player;
        if (timing && !recentFight()) {
            if (TIMER.isEnabled()) Notice.show("Local fight timer ended");
            timing = false;
        }
        if (!POPS.isEnabled()) popCounts.clear();
        else if (!popCounts.isEmpty() && player.tickCount % 10 == 0) {
            for (Player other : mc.level.players()) {
                if (!other.isAlive()) popCounts.remove(other.getUUID());
            }
        }
        if (PEARLS.isEnabled()) {
            if (pearl == null) pearl = new ItemStack(Items.ENDER_PEARL);
            boolean cooling = player.getCooldowns().isOnCooldown(pearl);
            if (pearlCooling && !cooling) Notice.show("Pearl ready");
            pearlCooling = cooling;
        } else pearlCooling = false;
        boolean drawn = BOW.isEnabled() && player.isUsingItem() && player.getUseItem().is(Items.BOW)
            && player.getTicksUsingItem() >= 20;
        if (drawn && !fullDraw) Notice.show("Bow at full draw");
        fullDraw = drawn;
        if (!BUFFS.isEnabled()) warnedEffects = 0;
        else if (player.tickCount % 5 == 0) {
            int mask = 0;
            List<String> expiring = new ArrayList<>();
            for (var effect : player.getActiveEffects()) {
                int bit = effect.getEffect().equals(MobEffects.STRENGTH) ? 1
                    : effect.getEffect().equals(MobEffects.SPEED) ? 2
                    : effect.getEffect().equals(MobEffects.FIRE_RESISTANCE) ? 4 : 0;
                if (bit == 0 || effect.isInfiniteDuration() || effect.getDuration() > 20 * BUFF_TIME.value()) continue;
                mask |= bit;
                if ((warnedEffects & bit) == 0) expiring.add(bit == 1 ? "Strength" : bit == 2 ? "Speed" : "Fire resistance");
            }
            if (!expiring.isEmpty()) Notice.show("Expiring soon · " + String.join(", ", expiring));
            warnedEffects = mask;
        }
    }

    private static void target(Minecraft mc) {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Player p)) {
            Notice.show("Aim at a player first");
            return;
        }
        chat(mc, p.getName().getString() + " | " + Math.round(p.getHealth()) + " HP + " + Math.round(p.getAbsorptionAmount())
            + " | armor " + p.getArmorValue() + " | " + Math.round(mc.player.distanceTo(p) * 10) / 10.0 + "m | "
            + itemName(p.getMainHandItem()) + " / " + itemName(p.getOffhandItem()));
    }

    private static String itemName(ItemStack stack) {
        return stack.isEmpty() ? "Empty" : stack.getHoverName().getString();
    }

    private static void kit(Minecraft mc) {
        var p = mc.player;
        int armor = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            if (!p.getItemBySlot(slot).isEmpty()) armor++;
        }
        StringBuilder result = new StringBuilder("Armor ").append(armor).append("/4");
        List<Item> supplies = new ArrayList<>(List.of(Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.TOTEM_OF_UNDYING));
        switch (KIT.index()) {
            case 1 -> supplies.addAll(List.of(Items.OBSIDIAN, Items.END_CRYSTAL));
            case 2 -> supplies.addAll(List.of(Items.MACE, Items.WIND_CHARGE));
            default -> supplies.addAll(List.of(Items.SHIELD, Items.COBWEB));
        }
        for (Item item : supplies) {
            int n = DonutModules.count(p, item);
            if (p.getOffhandItem().is(item)) n += p.getOffhandItem().getCount();
            result.append(" | ").append(itemName(item.getDefaultInstance())).append(" ").append(n);
        }
        chat(mc, result.toString());
    }

    private static void chat(Minecraft mc, String line) {
        mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Lon] " + line));
    }
}
