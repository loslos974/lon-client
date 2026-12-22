package com.example.examplemod.client;

import com.example.examplemod.client.building.AuctionText;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.regex.Pattern;

/** Immutable snapshot of the exact slots approved for one trip to the sell chest. */
final class SalePlan {
    enum Mode { HAND, MATCH, FARM, BASKET, AUTO }
    record Line(int index, ItemStack stack) {
        boolean matches(ItemStack actual) { return ItemStack.matches(stack,actual); }
    }

    private static final Pattern TITLE = Pattern.compile(
        "^(?:sell|sell items|sell chest|sell menu|sell shop)(?:\\s*[-:|›»•·]?\\s*\\(?\\$[0-9,.]+[kmb]?\\)?)?$");

    static boolean sellTitle(String text) {
        return TITLE.matcher(AuctionText.normalize(text)).matches();
    }

    static boolean eligible(ItemStack stack, Set<String> locked) {
        if (stack.isEmpty() || !stack.isStackable() || stack.isDamageableItem()
            || stack.is(Items.TOTEM_OF_UNDYING) || stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME)
            || stack.has(DataComponents.CONTAINER) || stack.has(DataComponents.BUNDLE_CONTENTS)
            || stack.has(DataComponents.BLOCK_ENTITY_DATA) || stack.has(DataComponents.CUSTOM_DATA)
            || stack.has(DataComponents.STORED_ENCHANTMENTS)) return false;
        // A default component may be present even when empty. Comparing with the default
        // stack also excludes custom lore, custom models and other server item metadata.
        return !locked.contains(DonutModules.id(stack)) && ItemStack.isSameItemSameComponents(stack,stack.getItem().getDefaultInstance());
    }

    static boolean farmProduct(String id, int preset) {
        return switch (id) {
            case "bamboo", "kelp", "dried_kelp", "dried_kelp_block", "sugar_cane", "cactus", "sweet_berries",
                "melon_slice", "melon", "pumpkin", "carrot", "potato", "wheat", "wheat_seeds", "beetroot",
                "beetroot_seeds", "nether_wart", "cocoa_beans", "sea_pickle", "chorus_fruit" -> preset==0 || preset==3;
            case "rotten_flesh", "bone", "bone_meal", "bone_block", "string", "spider_eye", "gunpowder",
                "arrow", "slime_ball", "blaze_rod", "magma_cream", "leather", "feather", "ink_sac" -> preset==1 || preset==3;
            case "cobblestone", "cobbled_deepslate", "netherrack", "dirt", "stone", "andesite", "granite",
                "diorite", "gravel", "sand", "tuff", "basalt", "blackstone" -> preset==2 || preset==3;
            default -> false;
        };
    }

    static List<Line> select(Mode mode, IntFunction<ItemStack> get, int selected, int preset,
                             Set<String> filter, Set<String> locked, int reserve, int limit) {
        List<Line> lines = new ArrayList<>();
        var kept = new HashMap<String,Integer>();
        var hand = get.apply(selected);
        // Only Sell Hand can preselect a hotbar slot.
        for (int i=mode==Mode.HAND ? selected : 9; i<(mode==Mode.HAND ? selected+1 : 36) && lines.size()<limit; i++) {
            ItemStack stack = get.apply(i);
            if (!eligible(stack,locked)) continue;
            String id = DonutModules.id(stack);
            boolean take = switch (mode) {
                case HAND -> true;
                case MATCH -> ItemStack.isSameItemSameComponents(hand,stack);
                case FARM -> farmProduct(id,preset);
                case BASKET -> filter.contains(id);
                case AUTO -> filter.contains(id) && stack.getCount()==stack.getMaxStackSize();
            };
            if (take && kept.merge(id,1,Integer::sum)>reserve) lines.add(new Line(i,stack.copy()));
        }
        return List.copyOf(lines);
    }

    static boolean unchanged(List<Line> lines, IntFunction<ItemStack> get, Set<String> locked) {
        if (lines.isEmpty()) return false;
        long seen = 0;
        for (Line line : lines) {
            int index = line.index();
            if (index < 0 || index >= 36 || (seen & (1L << index)) != 0) return false;
            seen |= 1L << index;
            if (!line.matches(get.apply(index)) || !eligible(line.stack(), locked)) return false;
        }
        return true;
    }

    /** Server slots may merge equal stacks. Require the exact submitted quantities, in any order. */
    static boolean chestMatches(List<Line> lines, int moved, Iterable<ItemStack> contents) {
        var remaining = new HashMap<Item, Integer>();
        for (int i = 0; i < moved; i++) {
            var stack = lines.get(i).stack();
            remaining.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        for (ItemStack stack : contents) {
            if (stack.isEmpty()) continue;
            if (!eligible(stack, Set.of())) return false;
            int left = remaining.getOrDefault(stack.getItem(), 0) - stack.getCount();
            if (left < 0) return false;
            if (left == 0) remaining.remove(stack.getItem());
            else remaining.put(stack.getItem(), left);
        }
        return remaining.isEmpty();
    }

    static int quantity(List<Line> lines) {
        return lines.stream().mapToInt(l -> l.stack().getCount()).sum();
    }
}
