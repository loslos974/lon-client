package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/** Spend a block only for a jump that will open a placement on the active layer. */
public final class StepUp {
    private static final int MAX_GOALS = 16;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private record Step(BlockPos block, Vec3 landing, PlacementPlanner.Shot shot) {}

    private StepUp() {}

    public static PlacementPlanner.Plan find(ClientLevel level, LocalPlayer player, SchematicView source, double reach,
                                              boolean inventorySwap, Map<BlockPos, Long> retryAt, Set<BlockPos> pending) {
        if (!player.onGround()) return null;
        var material = LeafSupport.material(player, inventorySwap);
        if (material == null) return null;
        BlockPos feet = LeafClimb.feet(player);
        var terrain = new FarmPathfinder.Terrain(player, null);
        var steps = new ArrayList<Step>(4);
        for (Direction side : SIDES) {
            BlockPos step = feet.relative(side);
            if (pending.contains(step) || retryAt.containsKey(step) || !LeafClimb.clearCell(level, source, step)
                || !PlacementPlanner.canTarget(level, player, step, material.state())) continue;
            Vec3 landing = Vec3.atBottomCenterOf(step.above());
            if (!terrain.canJumpToStep(player.position(), landing)) continue;
            var block = new PlacementPlanner.Target(step, material.state(), material.slot());
            if (!PlacementPlanner.hasSupport(level, block)) continue;
            var shot = PlacementPlanner.findShot(level, player, block, reach);
            if (shot != null) steps.add(new Step(step, landing, shot));
        }
        if (steps.isEmpty()) return null;

        // One unreachable corner used to mask every other goal. Keep cheap distance checks
        // ahead of block-state previews and cap the expensive ray casts per planning pass.
        var goals = higherWork(level, player, source, reach, feet, inventorySwap, pending, steps);
        int tried = 0;
        for (var goal : goals) {
            if (++tried > MAX_GOALS) break;
            if (PlacementPlanner.findShot(level, player, goal, reach) != null) continue;
            Vec3 center = Vec3.atCenterOf(goal.pos());
            steps.sort(Comparator.comparingDouble(step -> step.landing.distanceToSqr(center)));
            for (Step step : steps) {
                if (!SupportClimb.usefulLanding(player.position(), step.landing, goal.pos())
                    || !canWorkFrom(level, player, goal, reach, step.landing)) continue;
                var support = new PlacementPlanner.Target(step.block, material.state(), material.slot(), material.state(), goal);
                return new PlacementPlanner.Plan(support, step.shot, List.of());
            }
        }
        return null;
    }

    private static List<PlacementPlanner.Target> higherWork(ClientLevel level, LocalPlayer player, SchematicView source,
                                                            double reach, BlockPos feet, boolean inventorySwap,
                                                            Set<BlockPos> pending, List<Step> steps) {
        var materials = PlacementPlanner.materials(player, inventorySwap);
        List<PlacementPlanner.Target> goals = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        double limit = (reach + 0.87) * (reach + 0.87);
        double eye = player.getEyeHeight(Pose.CROUCHING);
        PlacementPlanner.visitNearby(level, source, player.getEyePosition(), reach, true, pos -> {
            if (pos.getY() < feet.getY() + 2 || pending.contains(pos) || seen.contains(pos)) return;
            boolean near = false;
            for (Step step : steps) {
                double dx = pos.getX() + 0.5 - step.landing.x;
                double dz = pos.getZ() + 0.5 - step.landing.z;
                double dy = pos.getY() + 0.5 - step.landing.y - eye;
                dy -= Math.clamp(dy, 0, 1.15);
                if (dx * dx + dy * dy + dz * dz <= limit) {
                    near = true;
                    break;
                }
            }
            if (!near) return;
            var state = source.targetAt(pos);
            if (state == null || state.isAir() || PlacementPlanner.multiBlock(state)
                || !PlacementPlanner.canTarget(level, player, pos, state)) return;
            Integer slot = materials.get(state.getBlock().asItem());
            if (slot == null) return;
            BlockPos copy = pos.immutable();
            seen.add(copy);
            var placed = FarmPlacement.expected(level, source, copy, state);
            if (placed == null) return;
            var goal = new PlacementPlanner.Target(copy, state, slot, placed);
            if (PlacementPlanner.hasSupport(level, goal)) goals.add(goal);
        });
        goals.sort(Comparator.comparingDouble(goal -> goal.pos().distSqr(feet) + goal.pos().getY() - feet.getY()));
        return goals;
    }

    static boolean canWorkFrom(ClientLevel level, LocalPlayer player, PlacementPlanner.Target goal, double reach, Vec3 feet) {
        Vec3 eyes = feet.add(0, player.getEyeHeight(Pose.CROUCHING), 0);
        if (PlacementPlanner.findShot(level, player, goal, reach, eyes) != null) return true;
        if (FarmPlacement.doubleChest(goal.placed()) && PlacementPlanner.findShot(level, player, goal, reach,
                feet.add(0, player.getEyeHeight(Pose.STANDING), 0)) != null) return true;
        // The ordinary planner can also make a jump placement once it has landed on this step.
        return goal.pos().getY() >= feet.y + 1 && level.noCollision(player,
                player.getDimensions(Pose.STANDING).makeBoundingBox(feet).expandTowards(0, 1.26, 0))
            && PlacementPlanner.findShot(level, player, goal, reach, eyes.add(0, 1.15, 0)) != null;
    }
}
