package com.example.examplemod.client;

import com.example.examplemod.client.SalePlan.Line;
import com.example.examplemod.client.SalePlan.Mode;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Offline regression checks. No game connection, inventory clicks or server commands. */
public final class DonutToolsCheck {
    private static int checks;

    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // 26.2 defers item defaults until the registry lookup is available.
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createLookup())
            .forEach(pending -> pending.apply());
        prices();
        menus();
        inventory();
        System.out.println("Donut tools passed " + checks + " checks.");
    }

    private static void prices() {
        check(PriceScreen.amount("2500", 1) == 2500, "regular price");
        check(PriceScreen.amount(" 2.5K ", 64) == 160000, "unit price");
        check(PriceScreen.amount("1.25m", 2) == 2500000, "millions");
        check(PriceScreen.amount("0.5b", 1) == 500000000, "billions");
        check(PriceScreen.amount("0.5", 2) == 1, "whole stack total");
        check(PriceScreen.amount("0.5", 1) == -1, "fractional total");
        check(PriceScreen.amount("100", 0) == -1, "empty stack");
        for (String invalid : List.of("-10", "1e6", "1\n/other", "12m 2", "1..1", "9999999999999b", "", "NaN")) {
            check(PriceScreen.amount(invalid, 64) == -1, "reject " + invalid);
        }
    }

    private static void menus() {
        for (String title : List.of("Sell", "Sell Items", "§aꜱᴇʟʟ", "SELL CHEST", "Sell ($1,250.00)")) {
            check(SalePlan.sellTitle(title), "accept sell title " + title);
        }
        for (String title : List.of("Chest", "Sell History", "Auction House", "Quick Sell", "Seller's items", "Sell Crates", "")) {
            check(!SalePlan.sellTitle(title), "reject unrelated title " + title);
        }
    }

    private static void inventory() {
        var items = new ItemStack[36];
        Arrays.fill(items, ItemStack.EMPTY);
        items[0] = new ItemStack(Items.BAMBOO, 12);
        items[1] = new ItemStack(Items.BAMBOO, 64);
        items[9] = new ItemStack(Items.BAMBOO, 64);
        items[10] = new ItemStack(Items.BAMBOO, 64);
        items[11] = new ItemStack(Items.BAMBOO, 23);
        items[12] = new ItemStack(Items.BONE, 64);
        items[13] = new ItemStack(Items.COBBLESTONE, 64);
        items[14] = new ItemStack(Items.BAMBOO, 64);
        items[14].set(DataComponents.CUSTOM_NAME, Component.literal("Keep this"));
        items[15] = new ItemStack(Items.TOTEM_OF_UNDYING);
        items[16] = new ItemStack(Items.SHULKER_BOX);
        items[17] = new ItemStack(Items.DIAMOND_SWORD);
        items[35] = new ItemStack(Items.BONE, 64);
        Set<String> basket = Set.of("bamboo", "bone", "totem_of_undying", "shulker_box", "diamond_sword");
        Set<String> locks = Set.of("bone");

        var hand = SalePlan.select(Mode.HAND, i -> items[i], 0, 0, basket, locks, 0, 27);
        slots(hand, 0);
        check(SalePlan.quantity(hand) == 12, "only selected stack");
        slots(SalePlan.select(Mode.HAND, i -> items[i], 0, 0, basket, Set.of("bamboo"), 0, 27));
        slots(SalePlan.select(Mode.MATCH, i -> items[i], 0, 0, basket, locks, 1, 27), 10, 11);
        slots(SalePlan.select(Mode.FARM, i -> items[i], 0, 0, basket, locks, 0, 27), 9, 10, 11);
        slots(SalePlan.select(Mode.FARM, i -> items[i], 0, 1, basket, Set.of(), 0, 27), 12, 35);
        slots(SalePlan.select(Mode.FARM, i -> items[i], 0, 2, basket, locks, 0, 27), 13);
        slots(SalePlan.select(Mode.FARM, i -> items[i], 0, 3, basket, locks, 0, 27), 9, 10, 11, 13);
        slots(SalePlan.select(Mode.BASKET, i -> items[i], 0, 0, basket, locks, 0, 27), 9, 10, 11);
        slots(SalePlan.select(Mode.AUTO, i -> items[i], 0, 0, Set.of(), locks, 0, 27));
        slots(SalePlan.select(Mode.AUTO, i -> items[i], 0, 0, basket, Set.of(), 0, 1), 9);
        slots(SalePlan.select(Mode.AUTO, i -> items[i], 0, 0, basket, Set.of(), 1, 27), 10, 35);
        var sale = SalePlan.select(Mode.AUTO, i -> items[i], 0, 0, basket, locks, 1, 27);
        slots(sale, 10);
        for (int slot : List.of(14, 15, 16, 17)) check(!SalePlan.eligible(items[slot], locks), "protected slot " + slot);
        check(SalePlan.unchanged(sale, i -> items[i], locks), "snapshot still matches");
        check(!SalePlan.unchanged(sale, i -> items[i], Set.of("bamboo")), "new lock");
        check(!SalePlan.unchanged(List.of(sale.getFirst(), sale.getFirst()), i -> items[i], locks), "duplicate slot");
        items[10].shrink(1);
        check(!SalePlan.unchanged(sale, i -> items[i], locks), "changed stack");
        check(SalePlan.quantity(sale) == 64, "immutable quantity");
        var two = List.of(new Line(0, items[0]), new Line(11, items[11]));
        check(SalePlan.chestMatches(two, 0, List.of()), "empty sell chest");
        check(!SalePlan.chestMatches(two, 0, List.of(items[0])), "preexisting items");
        check(SalePlan.chestMatches(two, 2, List.of(new ItemStack(Items.BAMBOO, 35))), "merged stacks");
        check(!SalePlan.chestMatches(two, 2, List.of(items[0])), "missing items");
        check(!SalePlan.chestMatches(two, 1, List.of(items[0], items[12])), "unapproved contents");
        check(!SalePlan.chestMatches(sale, 1, List.of(items[14])), "custom contents");
    }

    private static void slots(List<Line> lines, int... expected) {
        int[] actual = lines.stream().mapToInt(Line::index).toArray();
        check(Arrays.equals(actual, expected), "expected " + Arrays.toString(expected) + ", got " + Arrays.toString(actual));
    }

    private static void check(boolean result, String detail) {
        checks++;
        if (!result) throw new AssertionError(detail);
    }
}
