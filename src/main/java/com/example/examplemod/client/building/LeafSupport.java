package com.example.examplemod.client.building;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Finds the placeable end of a short temporary support chain leading back to real terrain. */
final class LeafSupport {
    private static final int MAX_NODES = 96, MAX_DEPTH = 6;
    private static final Direction[] EXTEND = {
        Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP
    };

    record Material(BlockState state, int slot) {}
    private record Node(BlockPos pos, int depth) {}

    /** When set, supports come from a random plain full cube instead of leaves. */
    private static boolean randomInert;

    private LeafSupport() {}

    static void preferRandomInert(boolean enabled) {
        randomInert = enabled;
    }

    static Material material(LocalPlayer player, boolean inventorySwap) {
        if (randomInert) return randomPlain(player, inventorySwap);
        Material fallback = null;
        int size = inventorySwap ? 36 : PlacementPlanner.HOTBAR_SIZE;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!usableBlock(player, stack)) continue;
            BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
            if (state.is(BlockTags.LEAVES)) return new Material(state, slot);
            if (fallback == null && plainCube(state)) fallback = new Material(state, slot);
        }
        return fallback;
    }

    /** Picks one plain cube already in the inventory. Functional blocks are skipped. */
    private static Material randomPlain(LocalPlayer player, boolean inventorySwap) {
        int size = inventorySwap ? 36 : PlacementPlanner.HOTBAR_SIZE;
        int matches = 0;
        Material chosen = null;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!usableBlock(player, stack)) continue;
            BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
            if (!plainCube(state)) continue;
            matches++;
            if (player.getRandom().nextInt(matches) == 0) chosen = new Material(state, slot);
        }
        return chosen;
    }

    private static boolean usableBlock(LocalPlayer player, ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem && !player.getCooldowns().isOnCooldown(stack);
    }

    /** Solid cubes with no inventory, redstone, or other special use. */
    private static boolean plainCube(BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || state.getBlock() instanceof EntityBlock
            || state.getBlock() instanceof FallingBlock || state.is(BlockTags.LEAVES)) return false;
        if (!state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) return false;
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return !path.contains("redstone") && !path.contains("piston") && !path.contains("observer")
            && !path.contains("dispenser") && !path.contains("dropper") && !path.contains("hopper")
            && !path.contains("crafter") && !path.contains("note") && !path.contains("jukebox")
            && !path.contains("chest") && !path.contains("barrel") && !path.contains("shulker")
            && !path.contains("furnace") && !path.contains("smoker") && !path.contains("anvil")
            && !path.contains("enchant") && !path.contains("beacon") && !path.contains("spawner")
            && !path.contains("command") && !path.contains("door") && !path.contains("fence")
            && !path.contains("button") && !path.contains("plate") && !path.contains("lever")
            && !path.contains("repeater") && !path.contains("comparator") && !path.contains("tnt")
            && !path.contains("composter") && !path.contains("lectern") && !path.contains("grindstone")
            && !path.contains("campfire") && !path.contains("bed") && !path.contains("sign")
            && !path.contains("banner") && !path.contains("head") && !path.contains("skull")
            && !path.contains("target") && !path.contains("respawn") && !path.contains("crafter");
    }

    static PlacementPlanner.Plan find(ClientLevel level, LocalPlayer player, SchematicView source,
                                      PlacementPlanner.Target goal, double reach, BlockState material, int slot,
                                      boolean autoWalk, Map<BlockPos, Long> retryAt, Set<BlockPos> pending) {
        var open = new ArrayDeque<Node>();
        Set<BlockPos> visited = new HashSet<>();
        visited.add(goal.pos());
        for (Direction direction : EXTEND) {
            if (FarmPlacement.acceptsFace(goal.state(), direction.getOpposite())) {
                enqueue(level, source, open, visited, pending, goal.pos().relative(direction), 1);
            }
        }

        List<PlacementPlanner.Target> walkCandidates = new ArrayList<>(2);
        int depth = 1, remainingPaths = 3;
        for (int count = 0; count < MAX_NODES && !open.isEmpty(); count++) {
            Node node = open.removeFirst();
            if (node.depth > depth) {
                // Try walking to the shorter bridge before adding another row of scaffolding.
                for (var candidate : walkCandidates) {
                    if (remainingPaths-- <= 0) break;
                    var route = PlacementPlanner.findRoute(level, player, candidate, reach);
                    if (!route.isEmpty()) return new PlacementPlanner.Plan(candidate, null, route);
                }
                walkCandidates.clear();
                depth = node.depth;
            }
            BlockPos pos = node.pos;
            var support = new PlacementPlanner.Target(pos, material, slot, material, goal);
            if (!retryAt.containsKey(pos) && PlacementPlanner.canTarget(level, player, pos, material)
                && PlacementPlanner.hasSupport(level, support)) {
                if (!touchesPending(pos, pending)) {
                    if (player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))
                        < (reach + 0.87) * (reach + 0.87)) {
                        var shot = PlacementPlanner.findShot(level, player, support, reach);
                        if (shot != null) return new PlacementPlanner.Plan(support, shot, List.of());
                    }
                    if (autoWalk && walkCandidates.size() < Math.min(2, remainingPaths)) walkCandidates.add(support);
                }
            }
            if (node.depth >= MAX_DEPTH) continue;
            for (Direction direction : EXTEND) {
                enqueue(level, source, open, visited, pending, pos.relative(direction), node.depth + 1);
            }
        }
        for (var support : walkCandidates) {
            var route = PlacementPlanner.findRoute(level, player, support, reach);
            if (!route.isEmpty()) return new PlacementPlanner.Plan(support, null, route);
        }
        return null;
    }

    /** A vertical support run the player could finish after climbing on a separate column. */
    static PlacementPlanner.Target nextRaisedSupport(ClientLevel level, LocalPlayer player, SchematicView source,
                                                     PlacementPlanner.Target goal, BlockPos pillar, Material material,
                                                     Set<BlockPos> pending) {
        for (Direction side : EXTEND) {
            if (!FarmPlacement.acceptsFace(goal.state(), side.getOpposite())) continue;
            BlockPos pos = goal.pos().relative(side);
            for (int i = 0; i < MAX_DEPTH && pos.getY() >= pillar.getY(); i++, pos = pos.below()) {
                if (pos.equals(goal.pos()) || (pos.getX() == pillar.getX() && pos.getZ() == pillar.getZ())
                    || pending.contains(pos) || !LeafClimb.clearCell(level, source, pos)) break;
                var target = new PlacementPlanner.Target(pos, material.state, material.slot, material.state, goal);
                if (PlacementPlanner.hasSupport(level, target) && !touchesPending(pos, pending)) return target;
            }
        }
        return null;
    }

    private static boolean touchesPending(BlockPos pos, Set<BlockPos> pending) {
        for (Direction direction : EXTEND) {
            if (pending.contains(pos.relative(direction))) return true;
        }
        return false;
    }

    private static void enqueue(ClientLevel level, SchematicView source, ArrayDeque<Node> open,
                                Set<BlockPos> visited, Set<BlockPos> pending, BlockPos pos, int depth) {
        if (visited.add(pos) && !pending.contains(pos) && LeafClimb.clearCell(level, source, pos)) {
            open.addLast(new Node(pos, depth));
        }
    }
}
