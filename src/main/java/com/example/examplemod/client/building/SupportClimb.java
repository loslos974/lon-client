package com.example.examplemod.client.building;

import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A short route onto a confirmed temporary block, shared by step and bridge placements. */
public final class SupportClimb {
    private static final double CENTER_RADIUS = 0.18;
    private static final int STALL_TICKS = 22;
    private final BlockPos support;
    private final BlockState confirmed;
    private final BlockPos goal;
    private final Vec3 landing;
    private final long started;
    private List<Vec3> route = List.of();
    private int index;
    private long lastProgress;
    private double bestDistance = Double.POSITIVE_INFINITY;
    private boolean rerouted;

    public SupportClimb(BlockPos support, BlockState confirmed, BlockPos goal, long tick) {
        this.support = support.immutable();
        this.confirmed = confirmed;
        this.goal = goal.immutable();
        this.landing = Vec3.atBottomCenterOf(support.above());
        this.started = tick;
    }

    public BlockPos goal() { return goal; }
    public Vec3 waypoint() { return route.isEmpty() ? null : route.get(index); }

    static boolean usefulLanding(Vec3 current, Vec3 landing, BlockPos goal) {
        if (landing.y <= current.y + FarmPathfinder.WALK_STEP || goal.getY() < landing.y) return false;
        if (goal.getX() == (int) Math.floor(landing.x) && goal.getZ() == (int) Math.floor(landing.z)
            && goal.getY() < landing.y + 2) return false;
        Vec3 center = Vec3.atCenterOf(goal);
        return landing.distanceToSqr(center) < current.distanceToSqr(center);
    }

    /** Called before normal planning. Wait for a grounded arrival, including after takeoff. */
    public boolean advance(ClientLevel level, LocalPlayer player, SchematicView source, double reach,
                           boolean inventorySwap, long tick) {
        if (tick - started > 100 || !level.hasChunkAt(support) || !level.hasChunkAt(goal)
            || !level.getBlockState(goal).canBeReplaced() || !source.canScaffoldAt(support)) return false;
        BlockState wanted = source.targetAt(goal);
        if (wanted == null || wanted.isAir()) return false;
        if (!PlacementPlanner.matchesPlacementState(level.getBlockState(support), confirmed)) {
            // A server block update can arrive before vanilla reconciles the predicted block.
            return route.isEmpty() && tick - started <= 3;
        }
        if (MovementController.arrived(player, landing, CENTER_RADIUS)) return false;
        if (route.isEmpty()) {
            if (!player.onGround()) return tick - started <= 16;
            if (!usefulLanding(player.position(), landing, goal)) return false;
            Integer slot = PlacementPlanner.materials(player, inventorySwap).get(wanted.getBlock().asItem());
            BlockState expected = FarmPlacement.expected(level, source, goal, wanted);
            if (slot == null || expected == null) return false;
            var target = new PlacementPlanner.Target(goal, wanted, slot, expected);
            if (PlacementPlanner.findShot(level, player, target, reach) != null) return false;
            if (PlacementPlanner.hasSupport(level, target) && !StepUp.canWorkFrom(level, player, target, reach, landing)) {
                return false;
            }
            if (!plan(player, null, tick)) return false;
        }
        while (index + 1 < route.size() && MovementController.arrived(player, waypoint(), 0.24)) {
            index++;
            bestDistance = Double.POSITIVE_INFINITY;
            lastProgress = tick;
        }
        double distance = player.position().distanceTo(waypoint());
        if (distance + 0.075 < bestDistance) {
            bestDistance = distance;
            lastProgress = tick;
        }
        if (tick - lastProgress >= STALL_TICKS && player.onGround()) {
            if (rerouted) return false;
            rerouted = true;
            // Even if this was the final jump, approach it from another cell on retry.
            return plan(player, waypoint(), tick);
        }
        return true;
    }

    private boolean plan(LocalPlayer player, Vec3 failed, long tick) {
        var terrain = new FarmPathfinder.Terrain(player, null);
        if (terrain.resolve(landing, FarmPathfinder.EPS) == null) return false;
        if (failed == null && player.position().subtract(landing).horizontalDistanceSqr() <= 1.75 * 1.75
            && terrain.edge(player.position(), landing) != FarmPathfinder.Edge.BLOCKED) {
            route = List.of(landing);
        } else {
            route = FarmPathfinder.find(terrain, player.position(), List.of(landing), failed);
        }
        index = 0;
        bestDistance = Double.POSITIVE_INFINITY;
        lastProgress = tick;
        return !route.isEmpty() && route.getLast().distanceToSqr(landing) < 0.0001;
    }

    public MovementController.Drive drive(LocalPlayer player) {
        if (route.isEmpty()) return new MovementController.Drive(0);
        double radius = index + 1 == route.size() ? CENTER_RADIUS : 0.24;
        return MovementController.followWaypoint(player, waypoint(), null, radius);
    }
}
