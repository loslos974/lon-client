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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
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

    private LeafSupport() {}

    static Material material(LocalPlayer player, boolean inventorySwap) {
        Material common = null;
        Material fullCube = null;
        int size = inventorySwap ? 36 : PlacementPlanner.HOTBAR_SIZE;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)
                || player.getCooldowns().isOnCooldown(stack)) continue;
            BlockState state = item.getBlock().defaultBlockState();
            if (state.is(BlockTags.LEAVES)) return new Material(state, slot);
            if (common == null && (state.is(Blocks.COBBLESTONE) || state.is(Blocks.COBBLED_DEEPSLATE) || state.is(Blocks.DIRT)
                || state.is(Blocks.NETHERRACK) || state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE)
                || state.is(Blocks.TUFF) || state.is(Blocks.STONE_BRICKS) || state.is(BlockTags.PLANKS))) {
                common = new Material(state, slot);
            }
            if (fullCube == null && usableCube(player, state)) fullCube = new Material(state, slot);
        }
        return common != null ? common : fullCube;
    }

    /** A plain cube that can be clicked and later broken. Skips containers, redstone, and falling blocks. */
    private static boolean usableCube(LocalPlayer player, BlockState state) {
        var block = state.getBlock();
        if (block instanceof FallingBlock || block instanceof EntityBlock || block instanceof DiodeBlock
            || block instanceof RedStoneWireBlock || block instanceof RedstoneTorchBlock
            || block instanceof ObserverBlock || block instanceof PistonBaseBlock) return false;
        return state.isCollisionShapeFullBlock(player.level(), player.blockPosition());
    }

    static PlacementPlanner.Plan find(ClientLevel level, LocalPlayer player, SchematicView source,
                                      PlacementPlanner.Target goal, double reach, BlockState material, int slot,
                                      boolean autoWalk, boolean floorOnly, Map<BlockPos, Long> retryAt, Set<BlockPos> pending) {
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
            if (floorOnly || node.depth >= MAX_DEPTH) continue;
            for (Direction direction : EXTEND) {
                BlockPos next = pos.relative(direction);
                enqueue(level, source, open, visited, pending, next, node.depth + 1);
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
        if (!visited.add(pos) || pending.contains(pos)) return;
        if (LeafClimb.clearCell(level, source, pos)) {
            open.addLast(new Node(pos, depth));
        }
    }
}
