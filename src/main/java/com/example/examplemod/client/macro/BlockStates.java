package com.example.examplemod.client.macro;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Functional block states. Facing, axis, and other rotation properties are left out. */
public final class BlockStates {

    private static final Set<String> PLACEMENT = Set.of(
        "facing", "axis", "rotation", "orientation", "face", "hinge", "shape",
        "vertical_direction", "half", "attachment"
    );
    private static List<String> all;

    private BlockStates() {
    }

    public static List<String> all() {
        if (all != null) {
            return all;
        }
        List<String> states = new ArrayList<>();
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                unique.add(format(state, true));
            }
        }
        states.addAll(unique);
        all = List.copyOf(states);
        return all;
    }

    public static String format(BlockState state) {
        return format(state, false);
    }

    public static String format(BlockState state, boolean functional) {
        StringBuilder builder = new StringBuilder(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        boolean any = false;
        for (Property<?> property : state.getProperties()) {
            if (functional && PLACEMENT.contains(property.getName().toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (!any) {
                builder.append('[');
                any = true;
            } else {
                builder.append(',');
            }
            builder.append(property.getName()).append('=').append(value(property, state));
        }
        if (any) {
            builder.append(']');
        }
        return builder.toString();
    }

    public static boolean lookingAt(Minecraft client, String expected) {
        if (client == null || client.level == null || expected == null || expected.isBlank()) {
            return false;
        }
        if (!(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        String looked = format(client.level.getBlockState(hit.getBlockPos()), true);
        return looked.equals(expected) || format(client.level.getBlockState(hit.getBlockPos())).equals(expected);
    }

    public static String shortName(String id) {
        if (id == null || id.isBlank()) {
            return "any";
        }
        int slash = id.indexOf(':');
        String body = slash >= 0 ? id.substring(slash + 1) : id;
        return body.length() > 28 ? body.substring(0, 25) + "..." : body;
    }

    private static <T extends Comparable<T>> String value(Property<T> property, BlockState state) {
        return property.getName(state.getValue(property));
    }
}
