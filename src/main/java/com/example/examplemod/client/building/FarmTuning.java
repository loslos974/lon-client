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
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Plans normal use interactions on already placed components. Does not select an item or click. */
public final class FarmTuning {
    private static final int DIRECT_PROBES = 24, ROUTE_PROBES = 2;
    private static int scanSequence;

    public record Job(BlockPos pos, BlockState wanted, BlockHitResult hit, List<Vec3> route, boolean crafter) {}

    private record Candidate(BlockPos pos, BlockState wanted, double distanceSq) {
        Job job(BlockHitResult hit, List<Vec3> route) {
            return new Job(this.pos, this.wanted, hit, route, this.wanted.getBlock() instanceof CrafterBlock);
        }
    }

    private FarmTuning() {}

    public static Job find(ClientLevel level, LocalPlayer player, SchematicView source, double reach,
                           boolean autoWalk, Map<BlockPos, Long> retryAt) {
        if (level == null || player == null || source == null) return null;
        double range = Math.min(reach, player.blockInteractionRange());
        if (!(range > 0) || !Double.isFinite(range)) return null;
        Vec3 eyes = player.getEyePosition();
        double directLimit = (range + 0.87) * (range + 0.87);
        List<Candidate> candidates = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        PlacementPlanner.visitNearby(level, source, eyes, range, autoWalk, pos -> {
            BlockState actual = level.getBlockState(pos);
            if (!tunable(actual) || retryAt.containsKey(pos) || !level.isInWorldBounds(pos)
                || !level.getWorldBorder().isWithinBounds(pos)) return;
            double distance = Vec3.atCenterOf(pos).distanceToSqr(eyes);
            if (!autoWalk && distance > directLimit) return;
            BlockState wanted = source.targetAt(pos);
            if (wanted != null && wanted.getBlock() == actual.getBlock() && seen.add(pos.immutable())
                && needsUpdate(level, source, pos, actual, wanted)) {
                candidates.add(new Candidate(pos.immutable(), wanted, distance));
            }
        });
        if (candidates.isEmpty()) return null;
        candidates.sort(Comparator.comparingDouble(Candidate::distanceSq));
        int near = 0;
        while (near < candidates.size() && candidates.get(near).distanceSq <= directLimit) near++;
        int sequence = scanSequence++;
        BlockHitResult current = near == 0 ? null
            : PlacementPlanner.ray(level, player, eyes, eyes.add(RotationManager.of(player).direction().scale(range)));
        for (int i = 0; i < Math.min(near, DIRECT_PROBES); i++) {
            Candidate candidate = candidates.get(probe(i, near, DIRECT_PROBES, sequence));
            BlockHitResult hit = direct(level, player, candidate.pos, eyes, range, current);
            if (hit != null) return candidate.job(hit, List.of());
        }
        if (autoWalk && player.onGround()) {
            var standing = player.getDimensions(Pose.STANDING);
            for (int i = 0; i < Math.min(candidates.size(), ROUTE_PROBES); i++) {
                Candidate candidate = candidates.get(probe(i, candidates.size(), ROUTE_PROBES, sequence));
                List<Vec3> route = PlacementPlanner.routeTo(player, candidate.pos, range, feet ->
                    level.noCollision(player, standing.makeBoundingBox(feet).deflate(0.01))
                        && PlacementPlanner.visibleBlockHit(level, player, feet.add(0, standing.eyeHeight(), 0),
                            candidate.pos, range) != null);
                if (!route.isEmpty()) return candidate.job(null, route);
            }
        }
        return null;
    }

    // Keep nearest jobs responsive, but also rotate probes past enclosed components each scan.
    private static int probe(int index, int size, int budget, int sequence) {
        int nearest = budget / 2;
        return size <= budget || index < nearest ? index
            : nearest + Math.floorMod((long) sequence + index - nearest, size - nearest);
    }

    public static boolean needed(ClientLevel level, SchematicView source, Job job) {
        if (level == null || source == null || job == null || !available(level, job.pos)) return false;
        BlockState wanted = source.targetAt(job.pos);
        return wanted != null && wanted == job.wanted && (wanted.getBlock() instanceof CrafterBlock) == job.crafter
            && needsUpdate(level, source, job.pos, level.getBlockState(job.pos), wanted);
    }

    private static boolean tunable(BlockState state) {
        return state.getBlock() instanceof RepeaterBlock || state.getBlock() instanceof ComparatorBlock
            || state.getBlock() instanceof CrafterBlock;
    }

    private static boolean needsUpdate(ClientLevel level, SchematicView source, BlockPos pos,
                                       BlockState actual, BlockState wanted) {
        if (!tunable(wanted) || !PlacementPlanner.matchesPlacementState(actual, wanted)) return false;
        return wanted.getBlock() instanceof CrafterBlock ? CrafterSetup.needsUpdate(level, source, pos)
            : !PlacementPlanner.matchesState(actual, wanted);
    }

    public static BlockHitResult hit(ClientLevel level, LocalPlayer player, BlockPos pos, double reach) {
        if (level == null || player == null || !available(level, pos)) return null;
        double range = Math.min(reach, player.blockInteractionRange());
        if (!(range > 0) || !Double.isFinite(range)) return null;
        Vec3 eyes = player.getEyePosition();
        BlockHitResult current = PlacementPlanner.ray(level, player, eyes, eyes.add(RotationManager.of(player).direction().scale(range)));
        return direct(level, player, pos, eyes, range, current);
    }

    private static BlockHitResult direct(ClientLevel level, LocalPlayer player, BlockPos pos, Vec3 eyes,
                                         double range, BlockHitResult current) {
        return current != null && !current.isInside() && current.getBlockPos().equals(pos) ? current
            : PlacementPlanner.visibleBlockHit(level, player, eyes, pos, range);
    }

    private static boolean available(ClientLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos);
    }
}
