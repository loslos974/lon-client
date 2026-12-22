package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.BiPredicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Bounded, read-only path search for a grounded player using vanilla movement. */
public final class FarmPathfinder {
    static final int RADIUS = 22;
    private static final int MAX_VISITED = 1600;
    // One nominal block up from a recessed surface can be more than 1.0 in world Y
    // (e.g. 1.125 chest -> full block). Leave margin below the ordinary ~1.252 jump apex.
    static final double EPS = 0.0001, MAX_STEP = 1.1875, MAX_DROP = 2.0, WALK_STEP = 0.6;
    private static final double JUMP_CLEARANCE = 1.26, NOMINAL_FLOOR_DEPTH = 0.5, VERTICAL_COST = 0.5;
    private static final int[][] CARDINAL = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] DIAGONAL = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private FarmPathfinder() {}

    /**
     * Finds the cheapest reachable supplied stand within this search's limits.
     * The route contains actual collision-surface feet positions (including the goal),
     * omits the current position, and is immutable.
     */
    public static List<Vec3> find(LocalPlayer player, BlockPos avoid, Collection<Vec3> stands) {
        return find(player, avoid, stands, null);
    }

    static List<Vec3> find(LocalPlayer player, BlockPos avoid, Collection<Vec3> stands, Vec3 failed) {
        if (stands.isEmpty() || !player.onGround()) return List.of();
        return find(new Terrain(player, avoid), player.position(), stands, failed);
    }

    static List<Vec3> find(Terrain terrain, Vec3 start, Collection<Vec3> stands, Vec3 failed) {
        Search search = new Search(terrain, start);
        search.failed = failed;
        return search.find(stands);
    }

    /** One uniform-cost traversal for all placement targets in a build-order group. */
    static List<Vec3> nearest(LocalPlayer player, BiPredicate<Vec3, Predicate<BlockPos>> usable) {
        if (!player.onGround()) return List.of();
        Search search = new Search(new Terrain(player, null), player.position());
        if (search.terrain.resolve(search.start, EPS) == null) return List.of();
        return search.traverse(node -> usable.test(node.feet(), pos -> {
            AABB cell = new AABB(pos);
            for (Node n = node; n.previous() != null; n = n.previous()) {
                AABB body = search.terrain.body;
                if (body.move(n.feet()).minmax(body.move(n.previous().feet())).intersects(cell)) return false;
            }
            return true;
        }));
    }

    /** Resolve a planner's nominal feet height to a real surface before testing placement rays. */
    public static Vec3 resolveStand(LocalPlayer player, BlockPos avoid, Vec3 nominal) {
        if (nominal == null || !nominal.isFinite()) return null;
        return new Terrain(player, avoid).resolve(nominal, NOMINAL_FLOOR_DEPTH);
    }

    private record Node(Vec3 feet, double cost, double estimate, Node previous) {}

    private static final class Search {
        private final Terrain terrain;
        private final Vec3 start;
        private Vec3 failed;
        private final Set<Vec3> goals = new HashSet<>();
        private final Map<BlockPos, List<Vec3>> landings = new HashMap<>();
        private final Map<Vec3, Boolean> standable = new HashMap<>();
        private final Map<Vec3, Node> best = new HashMap<>();
        private final PriorityQueue<Node> open = new PriorityQueue<>(
            Comparator.comparingDouble(Node::estimate).thenComparingDouble(node -> -node.cost()));

        private Search(Terrain terrain, Vec3 start) {
            this.terrain = terrain;
            this.start = start;
        }

        private List<Vec3> find(Collection<Vec3> stands) {
            if (this.terrain.resolve(this.start, EPS) == null) return List.of();

            for (Vec3 stand : stands) {
                if (stand == null || !stand.isFinite() || !this.inRange(stand)) continue;
                int x = Mth.floor(stand.x), z = Mth.floor(stand.z);
                if (Math.abs(stand.x - (x + 0.5)) > EPS || Math.abs(stand.z - (z + 0.5)) > EPS) continue;
                // Older callers supply integer feet Y. Never tell the controller to land in midair.
                Vec3 highest = null;
                for (Vec3 landing : this.landings(x, stand.y, z)) {
                    if (landing.y <= stand.y + EPS && stand.y - landing.y <= NOMINAL_FLOOR_DEPTH + EPS
                        && (highest == null || landing.y > highest.y)) highest = landing;
                }
                if (highest != null && highest.distanceToSqr(this.start) > EPS * EPS) this.goals.add(highest);
            }
            if (this.goals.isEmpty()) return List.of();
            return this.traverse(node -> this.goals.contains(node.feet()));
        }

        private List<Vec3> traverse(Predicate<Node> usable) {
            this.offer(this.start, 0.0, null);
            int visited = 0;
            while (!this.open.isEmpty() && visited < MAX_VISITED) {
                Node node = this.open.remove();
                Vec3 feet = node.feet();
                if (this.best.get(feet) != node) continue;
                visited++;
                if (node.previous() != null && usable.test(node)) return route(node);

                int x = Mth.floor(feet.x), z = Mth.floor(feet.z);
                // The actual starting pose need not be centered. Try both a direct exit
                // and recentering in its own column, without allowing a same-column jump.
                if (node.previous() == null) this.expand(node, x, z, true);
                for (int[] direction : CARDINAL) {
                    this.expand(node, x + direction[0], z + direction[1], false);
                }
                for (int[] direction : DIAGONAL) {
                    this.expand(node, x + direction[0], z + direction[1], false);
                }
            }
            return List.of();
        }

        private void expand(Node node, int x, int z, boolean sameColumn) {
            Vec3 from = node.feet();
            for (Vec3 to : this.landings(x, from.y, z)) {
                // A failed intermediate node is unavailable. A failed final jump can
                // still be reached from another adjacent block after a detour.
                if (to.equals(this.failed) && (node.previous() == null || !this.goals.contains(to))) continue;
                if (Math.hypot(to.x - from.x, to.z - from.z) > 1.75) continue;
                double rise = to.y - from.y;
                if (sameColumn ? Math.abs(rise) > WALK_STEP + EPS : !reachableRise(from.y, to.y)) continue;
                double cost = node.cost() + distance(from, to) + (Math.abs(rise) > WALK_STEP + EPS ? 0.5 : 0.0);
                Node known = this.best.get(to);
                if ((known == null || cost < known.cost()) && this.terrain.edge(from, to) != Edge.BLOCKED) {
                    this.offer(to, cost, node);
                }
            }
        }

        private void offer(Vec3 feet, double cost, Node previous) {
            double heuristic = this.goals.isEmpty() ? 0.0 : Double.POSITIVE_INFINITY;
            for (Vec3 goal : this.goals) heuristic = Math.min(heuristic, distance(feet, goal));
            Node node = new Node(feet, cost, cost + heuristic, previous);
            this.best.put(feet, node);
            this.open.add(node);
        }

        private List<Vec3> landings(int x, double nearY, int z) {
            int band = Mth.floor(nearY);
            return this.landings.computeIfAbsent(new BlockPos(x, band, z), key -> {
                double cx = x + 0.5, cz = z + 0.5;
                if (!this.inRange(new Vec3(cx, this.start.y, cz))) return List.of();
                List<Vec3> result = new ArrayList<>();
                for (double y : this.terrain.floorTops(cx, cz, band - MAX_DROP, band + 1 + MAX_STEP)) {
                    Vec3 feet = new Vec3(cx, y, cz);
                    if (this.inRange(feet) && this.standable.computeIfAbsent(feet, this.terrain::fits)) {
                        result.add(feet);
                    }
                }
                return result;
            });
        }

        private boolean inRange(Vec3 feet) {
            double dx = feet.x - this.start.x, dz = feet.z - this.start.z;
            return dx * dx + dz * dz <= RADIUS * RADIUS && Math.abs(feet.y - this.start.y) <= RADIUS;
        }
    }

    enum Edge { BLOCKED, WALK, JUMP }

    static boolean reachableRise(double from, double to) {
        // Use actual sole heights. A chest at 0.875 and a step at 2.0 are one jump apart.
        double rise = to - from;
        return rise <= MAX_STEP + EPS && rise >= -MAX_DROP - EPS;
    }

    /** The search, step preview and steering use the same view of the collision surfaces. */
    interface CollisionSpace {
        boolean clear(AABB box);
        boolean loadedWithinBorder(AABB box);
        boolean farmland(BlockPos block);
        Iterable<VoxelShape> collisions(AABB box);
    }

    static final class Terrain {
        private final CollisionSpace space;
        private final AABB body, avoid;

        Terrain(LocalPlayer player, BlockPos avoid) {
            // Walking releases precision sneak; test clearance at the height the player will actually use.
            this(new LiveSpace(player, player.level()), player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.ZERO), avoid);
        }

        Terrain(CollisionSpace space, AABB body, BlockPos avoid) {
            this.space = space;
            this.body = body;
            this.avoid = avoid == null ? null : new AABB(avoid);
        }

        Vec3 resolve(Vec3 nominal, double depth) {
            Vec3 best = null;
            for (double y : this.floorTops(nominal.x, nominal.z, nominal.y - depth, nominal.y)) {
                if (best != null && best.y >= y) continue;
                Vec3 feet = new Vec3(nominal.x, y, nominal.z);
                if (this.fits(feet)) best = feet;
            }
            return best;
        }

        private boolean fits(Vec3 feet) { return this.clear(this.body.move(feet)); }

        /** Check the whole jump before spending a block. The future floor is still air. */
        boolean canJumpToStep(Vec3 from, Vec3 to) {
            return to.y > from.y + WALK_STEP && reachableRise(from.y, to.y)
                && from.subtract(to).horizontalDistanceSqr() <= 1.75 * 1.75
                && Double.isFinite(this.jumpApex(from, to));
        }

        private double jumpApex(Vec3 from, Vec3 to) {
            double apex = from.y + JUMP_CLEARANCE;
            if (this.clearTransfer(from, to, apex)) return apex;
            // A low ceiling can clip the apex while leaving enough room to clear the lip.
            double clipped = Math.max(to.y + 0.06, from.y + 1.12);
            return this.clearTransfer(from, to, clipped) ? clipped : Double.NaN;
        }

        Edge edge(Vec3 from, Vec3 to) {
            double rise = to.y - from.y;
            if (!reachableRise(from.y, to.y)) return Edge.BLOCKED;
            double high = Math.max(from.y, to.y), low = Math.min(from.y, to.y);
            double transferY = high;
            Edge motion = Edge.WALK;
            if (rise > WALK_STEP + EPS || !this.clearTransfer(from, to, high)) {
                if (rise < WALK_STEP - EPS && this.clearTransfer(from, to, from.y + WALK_STEP)) {
                    // The hopper rim can stand above both endpoint heights.
                    transferY = from.y + WALK_STEP;
                } else {
                    if (rise <= EPS) return Edge.BLOCKED;
                    transferY = this.jumpApex(from, to);
                    if (!Double.isFinite(transferY)) return Edge.BLOCKED;
                    motion = Edge.JUMP;
                }
            }
            if (transferY - to.y > MAX_DROP + EPS || transferY - to.y > 0.5 + EPS
                && this.space.farmland(BlockPos.containing(to.x, to.y - EPS, to.z))) {
                return Edge.BLOCKED;
            }
            for (int i = 1; i < 4; i++) {
                Vec3 sample = from.lerp(to, i * 0.25);
                if (this.floorTops(sample.x, sample.z, low - EPS, Math.min(transferY, from.y + MAX_STEP)).isEmpty()) return Edge.BLOCKED;
            }
            return motion;
        }

        boolean safeSteer(Vec3 from, Vec3 projected, Vec3 to, boolean grounded) {
            AABB swept = this.body.move(from).minmax(this.body.move(projected));
            if ((this.avoid != null && this.avoid.intersects(swept)) || !this.space.loadedWithinBorder(swept)) return false;
            // While airborne the sole is supposed to be unsupported. Continue steering toward the
            // validated landing; using the current feet height as a floor probe cancels real jumps.
            return !grounded || !this.floorTops(projected.x, projected.z, Math.min(from.y, to.y) - EPS,
                Math.max(to.y, from.y + MAX_STEP)).isEmpty();
        }

        private boolean clearTransfer(Vec3 from, Vec3 to, double transferY) {
            AABB departure = this.body.move(from);
            AABB lifted = departure.move(0, transferY - from.y, 0);
            AABB landing = this.body.move(to);
            AABB overLanding = landing.move(0, transferY - to.y, 0);
            // Rise before the riser; cross the lip before dropping.
            if ((transferY > from.y && !this.clear(departure.minmax(lifted)))
                || (transferY > to.y && !this.clear(overLanding.minmax(landing)))) return false;
            if (this.clear(lifted.minmax(overLanding))) return true;
            if (Math.abs(to.x - from.x) < EPS || Math.abs(to.z - from.z) < EPS) return false;
            // An off-center exit is diagonal. The rectangle enclosing its endpoints
            // can hit the avoid cell in a corner the player never crosses. Check shorter
            // contiguous swept boxes; don't replace the sweep with point samples.
            AABB previous = lifted;
            for (int i = 1; i <= 4; i++) {
                AABB next = lifted.move((to.x - from.x) * i * 0.25, 0, (to.z - from.z) * i * 0.25);
                if (!this.clear(previous.minmax(next))) return false;
                previous = next;
            }
            return true;
        }

        private List<Double> floorTops(double x, double z, double low, double high) {
            // Vanilla lands on anything touching the sole, not just what's below its center.
            // This matters when starting off-center on a chest edge or on the rim of a hopper.
            AABB probe = new AABB(x + this.body.minX + EPS, low - EPS, z + this.body.minZ + EPS,
                x + this.body.maxX - EPS, high + EPS, z + this.body.maxZ - EPS);
            if (!this.space.loadedWithinBorder(probe)) return List.of();
            List<Double> tops = new ArrayList<>();
            for (var shape : this.space.collisions(probe)) {
                for (AABB surface : shape.toAabbs()) {
                    if (surface.maxY >= low - EPS && surface.maxY <= high + EPS && surface.intersects(probe)
                        && !tops.contains(surface.maxY)) tops.add(surface.maxY);
                }
            }
            return tops;
        }

        private boolean clear(AABB box) {
            return (this.avoid == null || !this.avoid.intersects(box)) && this.space.clear(box);
        }
    }

    private record LiveSpace(LocalPlayer player, Level level) implements CollisionSpace {
        @Override public boolean farmland(BlockPos block) {
            return level.getBlockState(block).is(Blocks.FARMLAND);
        }

        @Override public Iterable<VoxelShape> collisions(AABB box) {
            if (box.maxY < level.getMinY() || box.minY > level.getMaxY()) return List.of();
            return level.getBlockCollisions(player, box);
        }

        @Override public boolean clear(AABB box) {
            int minY = Mth.floor(box.minY), maxY = Mth.floor(Math.nextDown(box.maxY));
            if (this.level.isOutsideBuildHeight(minY) || this.level.isOutsideBuildHeight(maxY)
                || !this.loadedWithinBorder(box)
                || !this.level.noCollision(this.player, box.deflate(EPS))) return false;
            BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
            for (int x = Mth.floor(box.minX); x <= Mth.floor(Math.nextDown(box.maxX)); x++) {
                for (int z = Mth.floor(box.minZ); z <= Mth.floor(Math.nextDown(box.maxZ)); z++) {
                    for (int y = Mth.floor(box.minY - EPS); y <= maxY; y++) {
                        var state = this.level.getBlockState(cell.set(x, y, z));
                        if (!state.getFluidState().isEmpty() || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.MAGMA_BLOCK)
                            || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.CACTUS)
                            || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.WITHER_ROSE)) return false;
                    }
                }
            }
            return true;
        }

        @Override public boolean loadedWithinBorder(AABB box) {
            var border = this.level.getWorldBorder();
            if (box.minX < border.getMinX() || box.maxX > border.getMaxX()
                || box.minZ < border.getMinZ() || box.maxZ > border.getMaxZ()) return false;
            int fromX = Mth.floor(box.minX) >> 4, toX = Mth.floor(Math.nextDown(box.maxX)) >> 4;
            int fromZ = Mth.floor(box.minZ) >> 4, toZ = Mth.floor(Math.nextDown(box.maxZ)) >> 4;
            BlockPos.MutableBlockPos chunk = new BlockPos.MutableBlockPos();
            for (int x = fromX; x <= toX; x++) {
                for (int z = fromZ; z <= toZ; z++) {
                    if (!this.level.hasChunkAt(chunk.set(x << 4, 0, z << 4))) return false;
                }
            }
            return true;
        }
    }

    private static double distance(Vec3 from, Vec3 to) {
        return Math.hypot(from.x - to.x, from.z - to.z) + VERTICAL_COST * Math.abs(from.y - to.y);
    }

    private static List<Vec3> route(Node node) {
        List<Vec3> reversed = new ArrayList<>();
        reversed.add(node.feet());
        for (Node previous = node.previous(); previous != null && previous.previous() != null; previous = previous.previous()) {
            reversed.add(previous.feet());
        }
        Collections.reverse(reversed);
        return List.copyOf(reversed);
    }
}
