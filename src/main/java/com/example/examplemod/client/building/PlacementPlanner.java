package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.example.examplemod.mixin.SchematicBlockItemInvoker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlacementPlanner {
    public static final int HOTBAR_SIZE = 9;
    private static final int MAIN_INVENTORY_SIZE = 36;
    static final int WALK_RADIUS = 13;
    private static final Direction[] FACES = {
        Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.DOWN
    };
    private static final double[][] FACE_SAMPLES = {
        {0.5, 0.5}, {0.5, 0.25}, {0.5, 0.75}, {0.25, 0.5}, {0.75, 0.5},
        {0.25, 0.25}, {0.25, 0.75}, {0.75, 0.25}, {0.75, 0.75}
    };

    public record Target(BlockPos pos, BlockState state, int slot, BlockState placed, Target supported) {
        public Target(BlockPos pos, BlockState state, int slot) { this(pos, state, slot, state, null); }
        public Target(BlockPos pos, BlockState state, int slot, BlockState placed) { this(pos, state, slot, placed, null); }
        public Target withSlot(int slot) { return new Target(this.pos, this.state, slot, this.placed, this.supported); }
    }

    public record Shot(BlockHitResult hit, boolean sneak) {}
    public record MissingMaterial(Item item, int count) {}

    /** A null hit means we have a walking goal, not permission to place. */
    public record Plan(Target target, Shot shot, List<Vec3> route, boolean jump) {
        public Plan(Target target, Shot shot, List<Vec3> route) { this(target, shot, route, false); }
        public BlockHitResult hit() { return this.shot == null ? null : this.shot.hit(); }
    }

    private PlacementPlanner() {}

    public static Plan find(ClientLevel level, LocalPlayer player, SchematicView source,
                            double reach, boolean autoWalk, boolean bottomUp, boolean inventorySwap,
                            Map<BlockPos, Long> retryAt, long tick, Vec3 focus, boolean fromFar) {
        Map<Item, Integer> available = materials(player, inventorySwap);
        if (available.isEmpty()) return null;

        Vec3 eyes = player.getEyePosition();
        List<Target> targets = collect(level, player, source, available, retryAt, eyes, reach, autoWalk);
        Comparator<Target> distance = Comparator.comparingDouble(t -> clusterScore(t, eyes, focus, fromFar));
        targets.sort(bottomUp ? Comparator.comparingInt((Target t) -> t.pos.getY())
            .thenComparingInt(FarmPlacement::priority).thenComparing(distance) : distance);

        double near = (reach + 0.87) * (reach + 0.87);
        int directCheckedUntil = 0;
        for (int first = 0; first < targets.size();) {
            Target lead = targets.get(first);
            int end = first + 1;
            while (end < targets.size() && (!bottomUp || targets.get(end).pos.getY() == lead.pos.getY()
                    && FarmPlacement.priority(targets.get(end)) == FarmPlacement.priority(lead))) end++;

            // Try placements from the current stand across the whole layer before routing.
            if (first == directCheckedUntil) {
                while (directCheckedUntil < targets.size()
                    && (!bottomUp || targets.get(directCheckedUntil).pos.getY() == lead.pos.getY())) {
                    Target target = targets.get(directCheckedUntil++);
                    if (Vec3.atCenterOf(target.pos).distanceToSqr(eyes) <= near) {
                        Shot shot = findShot(level, player, target, reach);
                        if (shot != null) return new Plan(target, shot, List.of());
                    }
                }
            }
            if (autoWalk && player.onGround() && (!bottomUp || lead.pos.getY() >= player.getY() + 1)
                && level.noCollision(player, player.getBoundingBox().expandTowards(0, 1.26, 0))) {
                Vec3 raised = player.position().add(0, player.getEyeHeight(Pose.CROUCHING) + 1.15, 0);
                for (Target target : targets.subList(first, end)) {
                    if (target.pos.getY() < player.getY() + 1 || raised.distanceToSqr(Vec3.atCenterOf(target.pos)) > near) continue;
                    Shot shot = findShot(level, player, target, reach, raised, player.getInventory().getItem(target.slot), true);
                    if (shot != null) return new Plan(target, shot, List.of(), true);
                }
            }
            List<Target> walk = new ArrayList<>();
            if (autoWalk && player.onGround()) {
                for (Target target : targets.subList(first, end)) {
                    if (hasSupport(level, target)) walk.add(target);
                }
            }
            if (!walk.isEmpty()) {
                Plan plan = nearestPlacement(level, player, walk, reach);
                if (plan != null) return plan;
                for (Target target : walk) retryAt.put(target.pos, tick + 12);
            }
            first = end;
        }
        return null;
    }

    private static Plan nearestPlacement(ClientLevel level, LocalPlayer player, List<Target> targets, double reach) {
        if (targets.size() == 1) {
            Target target = targets.getFirst();
            List<Vec3> route = findRoute(level, player, target, reach);
            return route.isEmpty() ? null : new Plan(target, null, route);
        }
        double crouch = player.getDimensions(Pose.CROUCHING).eyeHeight();
        double standing = player.getDimensions(Pose.STANDING).eyeHeight();
        double limit = (reach + 0.87) * (reach + 0.87);
        int[] probes = new int[targets.size()];
        Target[] chosen = new Target[1];
        // Stands arrive in increasing movement cost. Only raycast reachable ones.
        List<Vec3> route = FarmPathfinder.nearest(player, (feet, avoids) -> {
            Vec3 low = feet.add(0, crouch, 0);
            Vec3 high = feet.add(0, standing, 0);
            for (int i = 0; i < targets.size(); i++) {
                Target target = targets.get(i);
                if (probes[i] >= 110) continue;
                BlockPos pos = target.pos;
                double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
                if (Math.min(low.distanceToSqr(x, y, z), high.distanceToSqr(x, y, z)) > limit
                    || !avoids.test(pos)) continue;
                probes[i]++;
                ItemStack stack = player.getInventory().getItem(target.slot);
                if (findShot(level, player, target, reach, low, stack, true) != null
                    || FarmPlacement.doubleChest(target.placed)
                    && findShot(level, player, target, reach, high, stack, false) != null) {
                    chosen[0] = target;
                    return true;
                }
            }
            return false;
        });
        return route.isEmpty() ? null : new Plan(chosen[0], null, route);
    }

    /** A cell occupied by the player is excluded from normal placement searches.
     * Walk clear before previewing it, since vanilla checks the live player box. */
    public static Plan stepAside(ClientLevel level, LocalPlayer player, SchematicView source,
                                 boolean inventorySwap, Map<BlockPos, Long> retryAt) {
        var terrain = new FarmPathfinder.Terrain(player, null);
        var available = materials(player, inventorySwap);
        AABB body = player.getBoundingBox().deflate(0.001);
        for (BlockPos cell : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY, body.minZ),
                BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            BlockPos pos = cell.immutable();
            if (retryAt.containsKey(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.getBlockState(pos).canBeReplaced()) continue;
            BlockState wanted = source.targetAt(pos);
            if (wanted == null || wanted.isAir() || multiBlock(wanted)) continue;
            Integer slot = available.get(wanted.getBlock().asItem());
            if (slot == null) continue;
            BlockState placed = FarmPlacement.expected(level, source, pos, wanted);
            if (placed == null) continue;
            Target target = new Target(pos, wanted, slot, placed);
            if (!hasSupport(level, target)) continue;
            Vec3 best = null;
            double bestScore = Double.POSITIVE_INFINITY;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = pos.relative(direction);
                Vec3 nominal = new Vec3(neighbor.getX() + 0.5, player.getY(), neighbor.getZ() + 0.5);
                Vec3 stand = terrain.resolve(nominal, 0.5);
                if (stand == null || stand.distanceToSqr(player.position()) > 1.75 * 1.75
                    || terrain.edge(player.position(), stand) == FarmPathfinder.Edge.BLOCKED) continue;
                double score = FarmPlacement.distanceScore(target, stand);
                BlockState next = source.targetAt(BlockPos.containing(stand));
                if (next != null && !next.isAir()) score += 4;
                if (score < bestScore) {
                    best = stand;
                    bestScore = score;
                }
            }
            if (best != null) return new Plan(target, null, List.of(best));
        }
        return null;
    }

    public static Plan findSupport(ClientLevel level, LocalPlayer player, SchematicView source,
                                   double reach, boolean autoWalk, boolean inventorySwap,
                                   Map<BlockPos, Long> retryAt, Set<BlockPos> pending, Vec3 focus, boolean fromFar) {
        var material = LeafSupport.material(player, inventorySwap);
        if (material == null) return null;
        Vec3 eyes = player.getEyePosition();
        List<Target> targets = collect(level, player, source, materials(player, inventorySwap), Map.of(), eyes, reach, autoWalk);
        targets.sort(Comparator.comparingDouble(t -> clusterScore(t, eyes, focus, fromFar)));
        int searched = 0;
        for (Target goal : targets) {
            if (pending.contains(goal.pos) || hasSupport(level, goal)) continue;
            Plan support = LeafSupport.find(level, player, source, goal, reach, material.state(), material.slot(), autoWalk,
                false, retryAt, pending);
            if (support != null) return support;
            if (++searched >= 6) break;
        }
        return null;
    }

    private static double clusterScore(Target target, Vec3 eyes, Vec3 focus, boolean fromFar) {
        Vec3 center = Vec3.atCenterOf(target.pos);
        double eyesScore = FarmPlacement.distanceScore(target, eyes);
        if (!fromFar || focus == null) {
            return focus == null ? eyesScore : eyesScore + center.distanceToSqr(focus) * 0.45;
        }
        // Place the far side of the build first. Blocks against the player are last so they don't become a wall.
        double beside = Math.hypot(center.x - eyes.x, center.z - eyes.z);
        return center.distanceToSqr(focus) * 1.4 + (beside < 2.5 ? 500 : 0) + eyesScore * 0.08;
    }

    /** Look at nearby unmet work on the active render layer, not the entire schematic. */
    public static MissingMaterial missingMaterial(ClientLevel level, LocalPlayer player, SchematicView source,
                                                  double reach, boolean autoWalk, boolean bottomUp,
                                                  Predicate<Item> canBuy) {
        Set<Item> inInventory = new HashSet<>();
        for (int i = 0; i < MAIN_INVENTORY_SIZE; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) inInventory.add(stack.getItem());
        }
        Vec3 eyes = player.getEyePosition();
        BlockPos origin = BlockPos.containing(eyes);
        int vertical = (int) Math.ceil(reach) + (autoWalk ? 5 : 1);
        int radius = autoWalk ? WALK_RADIUS : (int) Math.ceil(reach) + 1;
        var counts = new HashMap<Item, Integer>();
        var seen = new HashSet<BlockPos>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Item best = null;
        int bestY = Integer.MAX_VALUE;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (var region : source.regions()) {
            for (int x = Math.max(origin.getX() - radius, region.minX()); x <= Math.min(origin.getX() + radius, region.maxX()); x++) {
                for (int z = Math.max(origin.getZ() - radius, region.minZ()); z <= Math.min(origin.getZ() + radius, region.maxZ()); z++) {
                    if (!level.hasChunk(x >> 4, z >> 4) || !source.hasChunk(x >> 4, z >> 4)) continue;
                    for (int y = Math.max(origin.getY() - vertical, region.minY()); y <= Math.min(origin.getY() + vertical, region.maxY()); y++) {
                        pos.set(x, y, z);
                        BlockState state = source.targetAt(pos);
                        if (state == null || state.isAir() || multiBlock(state)) continue;
                        Item item = state.getBlock().asItem();
                        if (!(item instanceof BlockItem) || inInventory.contains(item) || !canBuy.test(item)
                            || !canTarget(level, player, pos, state)) continue;
                        double distance = Vec3.atCenterOf(pos).distanceToSqr(eyes);
                        if (!autoWalk && distance > (reach + 0.87) * (reach + 0.87)) continue;
                        if (FarmPlacement.expected(level, source, pos, state) == null || !seen.add(pos.immutable())) continue;
                        counts.merge(item, 1, Integer::sum);
                        if (best == null || (bottomUp && y < bestY)
                            || (!bottomUp || y == bestY) && distance < bestDistance) {
                            best = item;
                            bestY = y;
                            bestDistance = distance;
                        }
                    }
                }
            }
        }
        return best == null ? null : new MissingMaterial(best, counts.get(best));
    }

    public static boolean needsClimbingLeaves(ClientLevel level, LocalPlayer player, SchematicView source, double reach,
                                               boolean inventorySwap) {
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            if (LeafClimb.leafState(player.getInventory().getItem(slot)) != null) return false;
        }
        BlockPos feet = LeafClimb.feet(player);
        return LeafClimb.clearCell(level, source, feet)
            && level.noCollision(player, player.getBoundingBox().deflate(0.01).move(0.0, 1.24, 0.0))
            && findClimbGoal(level, player, source, feet, reach, LeafClimb.MAX_STEPS, inventorySwap, false, Set.of()) != null;
    }

    static Map<Item, Integer> materials(LocalPlayer player, boolean inventorySwap) {
        Map<Item, Integer> available = new HashMap<>();
        remember(player, available, player.getInventory().getSelectedSlot());
        for (int i = 0; i < (inventorySwap ? MAIN_INVENTORY_SIZE : HOTBAR_SIZE); i++) remember(player, available, i);
        return available;
    }

    private static void remember(LocalPlayer player, Map<Item, Integer> available, int slot) {
        ItemStack stack = player.getInventory().getItem(slot);
        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && !player.getCooldowns().isOnCooldown(stack)) {
            available.putIfAbsent(stack.getItem(), slot);
        }
    }

    private static List<Target> collect(ClientLevel level, LocalPlayer player, SchematicView source,
                                       Map<Item, Integer> items, Map<BlockPos, Long> retryAt, Vec3 eyes,
                                       double reach, boolean autoWalk) {
        List<Target> targets = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        visitNearby(level, source, eyes, reach, autoWalk, pos -> {
            BlockState state = source.targetAt(pos);
            if (state == null || state.isAir() || multiBlock(state)) return;
            Integer slot = items.get(state.getBlock().asItem());
            if (slot == null || retryAt.containsKey(pos) || !canTarget(level, player, pos, state)) return;
            BlockPos copy = pos.immutable();
            if (seen.add(copy)) {
                BlockState placed = FarmPlacement.expected(level, source, copy, state);
                if (placed != null) targets.add(new Target(copy, state, slot, placed));
            }
        });
        return targets;
    }

    /** Visits loaded cells only. A caller retaining a position must take an immutable copy. */
    static boolean inSearchArea(LocalPlayer player, BlockPos pos, double reach) {
        BlockPos origin = BlockPos.containing(player.getEyePosition());
        int near = (int) Math.ceil(reach) + 1;
        int radius = Math.max(WALK_RADIUS, near);
        return Math.abs(pos.getX() - origin.getX()) <= radius && Math.abs(pos.getZ() - origin.getZ()) <= radius
            && Math.abs(pos.getY() - origin.getY()) <= near + 4;
    }

    static void visitNearby(ClientLevel level, SchematicView source, Vec3 eyes, double reach,
                            boolean autoWalk, Consumer<BlockPos> visit) {
        int nearRadius = (int) Math.ceil(reach) + 1;
        int verticalRadius = nearRadius + (autoWalk ? 4 : 0);
        int radius = autoWalk ? Math.max(WALK_RADIUS, nearRadius) : nearRadius;
        BlockPos origin = BlockPos.containing(eyes);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        var slice = source.fixedSingleLayer();
        for (var region : source.regions()) {
            int minX = Math.max(region.minX(), origin.getX() - radius);
            int maxX = Math.min(region.maxX(), origin.getX() + radius);
            int minZ = Math.max(region.minZ(), origin.getZ() - radius);
            int maxZ = Math.min(region.maxZ(), origin.getZ() + radius);
            int minY = Math.max(region.minY(), origin.getY() - verticalRadius);
            int maxY = Math.min(region.maxY(), origin.getY() + verticalRadius);
            if (slice != null) {
                int p = slice.coordinate();
                switch (slice.axis()) {
                    case X -> { minX = Math.max(minX, p); maxX = Math.min(maxX, p); }
                    case Y -> { minY = Math.max(minY, p); maxY = Math.min(maxY, p); }
                    case Z -> { minZ = Math.max(minZ, p); maxZ = Math.min(maxZ, p); }
                }
            }
            if (minX > maxX || minY > maxY || minZ > maxZ) continue;
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                    if (!level.hasChunk(cx, cz) || !source.hasChunk(cx, cz)) continue;
                    for (int y = minY; y <= maxY; y++) {
                        for (int x = Math.max(minX, cx << 4); x <= Math.min(maxX, (cx << 4) + 15); x++) {
                            for (int z = Math.max(minZ, cz << 4); z <= Math.min(maxZ, (cz << 4) + 15); z++) {
                                visit.accept(pos.set(x, y, z));
                            }
                        }
                    }
                }
            }
        }
    }

    public static boolean canTarget(ClientLevel level, LocalPlayer player, BlockPos pos, BlockState wanted) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        BlockState actual = level.getBlockState(pos);
        return !matchesState(actual, wanted) && actual.canBeReplaced() && !new AABB(pos).intersects(player.getBoundingBox());
    }

    static boolean multiBlock(BlockState state) {
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof BedBlock
            || state.getBlock() instanceof DoublePlantBlock;
    }

    public static boolean placementStillValid(ClientLevel level, SchematicView source, Target target) {
        return FarmPlacement.expected(level, source, target.pos, target.state) == target.placed;
    }

    public static boolean hasSupport(ClientLevel level, Target target) {
        for (Direction face : FACES) {
            if (!FarmPlacement.acceptsFace(target.state, face)) continue;
            BlockPos support = target.pos.relative(face.getOpposite());
            if (level.hasChunkAt(support) && !level.getBlockState(support).canBeReplaced()
                && !level.getBlockState(support).getShape(level, support).isEmpty()) return true;
        }
        return false;
    }

    /** Finds higher, supported work close enough to reach from this column after a short climb. */
    public static Target findClimbGoal(ClientLevel level, LocalPlayer player, SchematicView source, BlockPos feet,
                                       double reach, int remaining, boolean inventorySwap, boolean allowSupports,
                                       Set<BlockPos> pending) {
        Map<Item, Integer> materials = materials(player, inventorySwap);
        var supportMaterial = allowSupports ? LeafSupport.material(player, inventorySwap) : null;
        Vec3 eyes = new Vec3(feet.getX() + 0.5, player.getY() + player.getEyeHeight(Pose.CROUCHING), feet.getZ() + 0.5);
        int clearSteps = 1;
        while (clearSteps < remaining && LeafClimb.clearCell(level, source, feet.above(clearSteps))
            && level.noCollision(player, player.getBoundingBox().deflate(0.01).move(0.0, clearSteps + 1.24, 0.0))) {
            clearSteps++;
        }
        int radius = (int) Math.ceil(reach);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int tested = 0;
        for (int y = feet.getY() + 2; y <= feet.getY() + clearSteps + radius + 1; y++) {
            Target best = null;
            double bestDistance = Double.POSITIVE_INFINITY;
            for (int x = feet.getX() - radius; x <= feet.getX() + radius; x++) {
                for (int z = feet.getZ() - radius; z <= feet.getZ() + radius; z++) {
                    if (x == feet.getX() && z == feet.getZ()) continue;
                    double dx = x + 0.5 - eyes.x, dz = z + 0.5 - eyes.z;
                    double horizontalSq = dx * dx + dz * dz;
                    double availableHeightSq = (reach - 0.2) * (reach - 0.2) - horizontalSq;
                    if (availableHeightSq <= 0.0 || horizontalSq >= bestDistance) continue;
                    double height = y + 0.5 - eyes.y;
                    if (height <= 0 || height > Math.sqrt(availableHeightSq) + clearSteps + 0.25) continue;
                    pos.set(x, y, z);
                    if (pending.contains(pos)) continue;
                    BlockState state = source.targetAt(pos);
                    if (state == null || state.isAir() || multiBlock(state)) continue;
                    Integer slot = materials.get(state.getBlock().asItem());
                    if (slot == null || !canTarget(level, player, pos, state)) continue;
                    BlockState placed = FarmPlacement.expected(level, source, pos, state);
                    if (placed == null) continue;
                    Target candidate = new Target(pos.immutable(), state, slot, placed);
                    if (!hasSupport(level, candidate)) {
                        if (supportMaterial == null) continue;
                        candidate = LeafSupport.nextRaisedSupport(level, player, source, candidate, feet, supportMaterial, pending);
                        if (candidate == null) continue;
                    }
                    if (++tested > 16) return best;
                    if (findHit(level, player, candidate, reach, eyes) != null) continue;
                    for (int rise = 1; rise <= clearSteps; rise++) {
                        if (findHit(level, player, candidate, reach, eyes.add(0, rise, 0)) != null) {
                            best = candidate;
                            bestDistance = horizontalSq;
                            break;
                        }
                    }
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    public static BlockHitResult findHit(ClientLevel level, LocalPlayer player, Target target, double reach) {
        Shot shot = findShot(level, player, target, reach);
        return shot == null ? null : shot.hit;
    }

    public static Shot findShot(ClientLevel level, LocalPlayer player, Target target, double reach) {
        Vec3 eyes = player.getEyePosition();
        RotationManager.Look current = RotationManager.of(player);
        BlockHitResult seen = ray(level, player, eyes, eyes.add(current.direction().scale(reach)));
        ItemStack stack = player.getInventory().getItem(target.slot);
        if (!suitableStack(player, target, stack)) return null;
        boolean currentlySneaking = player.isSecondaryUseActive();
        if (seen != null && !seen.isInside() && level.hasChunkAt(seen.getBlockPos())
            && (seen.getBlockPos().equals(target.pos) || seen.getBlockPos().relative(seen.getDirection()).equals(target.pos))
            && wouldPlace(player, target, stack, seen, current, currentlySneaking)) {
            return new Shot(seen, currentlySneaking);
        }
        Vec3 crouched = currentlySneaking ? eyes : player.position().add(0, player.getDimensions(Pose.CROUCHING).eyeHeight(), 0);
        Shot sneaking = findShot(level, player, target, reach, crouched, stack, true);
        if (sneaking != null || !FarmPlacement.doubleChest(target.placed)) return sneaking;
        Vec3 standing = currentlySneaking ? player.position().add(0, player.getDimensions(Pose.STANDING).eyeHeight(), 0) : eyes;
        return findShot(level, player, target, reach, standing, stack, false);
    }

    public static List<Vec3> findRoute(ClientLevel level, LocalPlayer player, Target target, double reach) {
        return findRoute(level, player, target, reach, null);
    }

    public static List<Vec3> findRoute(ClientLevel level, LocalPlayer player, Target target, double reach, Vec3 failed) {
        ItemStack stack = player.getInventory().getItem(target.slot);
        if (!suitableStack(player, target, stack)) return List.of();
        double crouchEye = player.getDimensions(Pose.CROUCHING).eyeHeight();
        double standingEye = player.getDimensions(Pose.STANDING).eyeHeight();
        return routeTo(player, target.pos, reach, failed, feet ->
            findShot(level, player, target, reach, feet.add(0, crouchEye, 0), stack, true) != null
            || FarmPlacement.doubleChest(target.placed)
            && level.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(feet).deflate(0.01))
            && findShot(level, player, target, reach, feet.add(0, standingEye, 0), stack, false) != null);
    }

    static List<Vec3> routeTo(LocalPlayer player, BlockPos target, double reach, Predicate<Vec3> canAct) {
        return routeTo(player, target, reach, null, canAct);
    }

    private static List<Vec3> routeTo(LocalPlayer player, BlockPos target, double reach, Vec3 failed, Predicate<Vec3> canAct) {
        if (!player.onGround()) return List.of();
        int baseY = Mth.floor(player.getY() + 0.11);
        Vec3 center = Vec3.atCenterOf(target);
        int radius = (int) Math.ceil(reach + 0.5);
        double crouchEye = player.getDimensions(Pose.CROUCHING).eyeHeight();
        double standingEye = player.getDimensions(Pose.STANDING).eyeHeight();
        double limit = (reach + 0.87) * (reach + 0.87);
        List<Vec3> candidates = new ArrayList<>();
        for (int dy = -6; dy <= 4; dy++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    Vec3 feet = new Vec3(center.x + x, baseY + dy, center.z + z);
                    if (Math.min(feet.add(0, crouchEye, 0).distanceToSqr(center),
                        feet.add(0, standingEye, 0).distanceToSqr(center)) > limit
                        || feet.distanceToSqr(player.position()) > FarmPathfinder.RADIUS * FarmPathfinder.RADIUS
                        || feet.distanceToSqr(player.position()) < 0.05) continue;
                    candidates.add(feet);
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(feet -> feet.distanceToSqr(player.position())
            + Math.abs(feet.y - baseY) * 2.0 + Math.abs(feet.distanceToSqr(center) - 6.25) * 0.12));
        List<Vec3> stands = new ArrayList<>();
        int tested = 0;
        for (Vec3 nominal : candidates) {
            Vec3 feet = FarmPathfinder.resolveStand(player, target, nominal);
            if (feet == null || feet.equals(failed)) continue;
            if (++tested > 110) break;
            if (canAct.test(feet)) {
                stands.add(feet);
                if (stands.size() >= 16) break;
            }
        }
        return stands.isEmpty() ? List.of() : FarmPathfinder.find(player, target, stands, failed);
    }

    private static BlockHitResult findHit(ClientLevel level, LocalPlayer player, Target target, double reach, Vec3 eyes) {
        Shot shot = findShot(level, player, target, reach, eyes);
        return shot == null ? null : shot.hit;
    }

    static Shot findShot(ClientLevel level, LocalPlayer player, Target target, double reach, Vec3 eyes) {
        ItemStack stack = player.getInventory().getItem(target.slot);
        if (!suitableStack(player, target, stack)) return null;
        Shot sneaking = findShot(level, player, target, reach, eyes, stack, true);
        return sneaking != null || !FarmPlacement.doubleChest(target.placed) ? sneaking
            : findShot(level, player, target, reach, eyes, stack, false);
    }

    private static Shot findShot(ClientLevel level, LocalPlayer player, Target target, double reach, Vec3 eyes,
                                 ItemStack stack, boolean sneak) {
        List<RotationManager.Look> locks = FarmPlacement.placementLooks(target.state, eyes, Vec3.atCenterOf(target.pos));
        if (!locks.isEmpty()) {
            for (RotationManager.Look look : locks) {
                BlockHitResult hit = ray(level, player, eyes, eyes.add(look.direction().scale(reach)));
                if (hit == null || hit.isInside() || !level.hasChunkAt(hit.getBlockPos())) continue;
                boolean borders = hit.getBlockPos().equals(target.pos)
                    || hit.getBlockPos().relative(hit.getDirection()).equals(target.pos);
                if (!borders || !FarmPlacement.hitHalfOk(target.state, target.pos, hit)) continue;
                if (wouldPlace(player, target, stack, hit, look, sneak)) return new Shot(hit, sneak);
            }
            // Sneaking on a chest partner can set the facing independently of yaw.
            if (!(target.state.getBlock() instanceof ChestBlock)) return null;
        }
        for (Direction face : FACES) {
            if (!FarmPlacement.acceptsFace(target.state, face)) continue;
            BlockPos support = target.pos.relative(face.getOpposite());
            if (!level.hasChunkAt(support)) continue;
            if (FarmPlacement.doubleChest(target.placed) && sneak
                && face != ChestBlock.getConnectedDirection(target.placed).getOpposite()) continue;
            BlockState base = level.getBlockState(support);
            if (base.canBeReplaced()) continue;
            BlockHitResult hit = faceHit(level, player, eyes, reach, support, base.getShape(level, support).toAabbs(), face,
                seen -> (seen.getBlockPos().equals(target.pos) || seen.getBlockPos().equals(support) && seen.getDirection() == face)
                    && FarmPlacement.hitHalfOk(target.state, target.pos, seen)
                    && wouldPlace(player, target, stack, seen, RotationManager.toward(eyes, seen.getLocation()), sneak));
            if (hit != null) return new Shot(hit, sneak);
        }
        return null;
    }

    static BlockHitResult visibleBlockHit(ClientLevel level, LocalPlayer player, Vec3 eyes, BlockPos pos, double reach) {
        List<AABB> surfaces = level.getBlockState(pos).getShape(level, pos).toAabbs();
        for (Direction face : FACES) {
            BlockHitResult hit = faceHit(level, player, eyes, reach, pos, surfaces, face, seen -> seen.getBlockPos().equals(pos));
            if (hit != null) return hit;
        }
        return null;
    }

    private static BlockHitResult faceHit(ClientLevel level, LocalPlayer player, Vec3 eyes, double reach, BlockPos pos,
                                          List<AABB> surfaces, Direction face, Predicate<BlockHitResult> valid) {
        Vec3 corner = Vec3.atLowerCornerOf(pos);
        for (AABB surface : surfaces) {
            for (double[] sample : FACE_SAMPLES) {
                Vec3 point = sample(surface, face, sample[0], sample[1]).add(corner);
                double front = (eyes.x - point.x) * face.getStepX() + (eyes.y - point.y) * face.getStepY()
                    + (eyes.z - point.z) * face.getStepZ();
                if (front <= 0.0001 || eyes.distanceToSqr(point) > reach * reach) continue;
                Vec3 inside = point.add(-0.002 * face.getStepX(), -0.002 * face.getStepY(), -0.002 * face.getStepZ());
                BlockHitResult hit = ray(level, player, eyes, inside);
                if (hit != null && !hit.isInside() && eyes.distanceToSqr(hit.getLocation()) <= reach * reach
                    && valid.test(hit)) return hit;
            }
        }
        return null;
    }

    public static BlockHitResult aimedHit(ClientLevel level, LocalPlayer player, BlockHitResult planned,
                                         RotationManager.Look current, double reach, float tolerance) {
        Vec3 eyes = player.getEyePosition();
        if (!current.within(RotationManager.toward(eyes, planned.getLocation()), tolerance)) {
            // At straight down, yaw is undefined. The ray must still hit the planned face.
            if (current.pitch() < 89 || eyes.subtract(planned.getLocation()).horizontalDistanceSqr() > 0.0004) return null;
        }
        BlockHitResult hit = ray(level, player, eyes, eyes.add(current.direction().scale(reach)));
        return hit != null && !hit.isInside() && hit.getBlockPos().equals(planned.getBlockPos())
            && hit.getDirection() == planned.getDirection() ? hit : null;
    }

    static BlockHitResult ray(ClientLevel level, LocalPlayer player, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    public static boolean suitableStack(LocalPlayer player, Target target, ItemStack stack) {
        return !stack.isEmpty() && stack.is(target.state.getBlock().asItem()) && stack.getItem() instanceof BlockItem
            && !player.getCooldowns().isOnCooldown(stack);
    }

    public static boolean wouldPlace(LocalPlayer player, Target target, ItemStack stack, BlockHitResult hit,
                                    RotationManager.Look look) {
        return wouldPlace(player, target, stack, hit, look, true);
    }

    public static boolean wouldPlace(LocalPlayer player, Target target, ItemStack stack, BlockHitResult hit,
                                    RotationManager.Look look, boolean sneak) {
        if (!(stack.getItem() instanceof BlockItem item) || !(player.level() instanceof ClientLevel level)
            || !FarmPlacement.canClick(level, target, hit, sneak)) return false;
        return RotationManager.withLook(player, look, () -> {
            var raw = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit) {
                @Override public boolean isSecondaryUseActive() { return sneak; }
            };
            if (!raw.canPlace()) return false;
            var context = item.updatePlacementContext(raw);
            if (context == null || !context.getClickedPos().equals(target.pos)) return false;
            BlockState placed = ((SchematicBlockItemInvoker) item).lonClient$previewPlacementState(context);
            return placed != null && matchesPlacementState(stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .apply(placed), target.placed);
        });
    }

    public static boolean matchesState(BlockState actual, BlockState wanted) {
        return FarmPlacement.matches(actual, wanted, false);
    }

    /** A placement acknowledgement may precede the clicks which set repeater delay/comparator mode. */
    public static boolean matchesPlacementState(BlockState actual, BlockState wanted) {
        return FarmPlacement.matches(actual, wanted, true);
    }

    private static Vec3 sample(AABB box, Direction face, double u, double v) {
        return switch (face) {
            case DOWN, UP -> new Vec3(lerp(box.minX, box.maxX, u), face == Direction.UP ? box.maxY : box.minY,
                lerp(box.minZ, box.maxZ, v));
            case NORTH, SOUTH -> new Vec3(lerp(box.minX, box.maxX, u), lerp(box.minY, box.maxY, v),
                face == Direction.SOUTH ? box.maxZ : box.minZ);
            case WEST, EAST -> new Vec3(face == Direction.EAST ? box.maxX : box.minX, lerp(box.minY, box.maxY, v),
                lerp(box.minZ, box.maxZ, u));
        };
    }

    private static double lerp(double min, double max, double amount) {
        return min + (max - min) * amount;
    }
}
