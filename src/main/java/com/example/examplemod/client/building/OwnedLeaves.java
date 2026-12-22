package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import com.example.examplemod.mixin.BlockOverlayGameModeAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Session-local provenance. Never infer ownership from a world scan or from client prediction. */
public final class OwnedLeaves {
    private static final int CAPACITY = 1024, SCAN_BATCH = 32, RETRY = 80;
    private static final double ARRIVAL = 0.18;
    private static final Set<OwnedLeaves> LEDGERS = Collections.newSetFromMap(new WeakHashMap<>());

    static {
        // A whole-chunk snapshot can replace a block without an individual block update. Once the
        // chain of observations is broken, even an identical-looking leaf must not be reclaimed.
        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            for (var ledger : LEDGERS) ledger.entries.keySet().removeIf(chunk.getPos()::contains);
        });
    }

    private static final class Entry {
        final BlockPos pos, goal;
        final BlockState leaf;
        long retry;

        Entry(BlockPos pos, BlockState leaf, BlockPos goal) {
            this.pos = pos.immutable();
            this.leaf = leaf;
            this.goal = goal.immutable();
        }

        boolean matches(BlockState actual) {
            // Log distance can change on an otherwise untouched hand-placed leaf.
            return persistentLeaf(actual) && actual.getBlock() == this.leaf.getBlock();
        }
    }

    private final LinkedHashMap<BlockPos, Entry> entries = new LinkedHashMap<>();
    private Entry job;
    private LocalPlayer actor;
    private BlockHitResult hit;
    private List<Vec3> route = List.of();
    private int index;
    private long nextScan, deadline, lastProgress;
    private double bestDistance;
    private boolean mayWalk, mining;
    private boolean peeling;

    /** Call only with the server-confirmed result of our own temporary placement. */
    public void record(BlockPos pos, BlockState leaf, BlockPos goal) {
        if (pos == null || goal == null || !persistentLeaf(leaf)) return;
        LEDGERS.add(this);
        Entry entry = new Entry(pos, leaf, goal);
        this.entries.putLast(entry.pos, entry);
        if (this.entries.size() > CAPACITY) this.entries.pollFirstEntry();
        this.nextScan = 0;
    }

    private static boolean persistentLeaf(BlockState state) {
        return state != null && state.is(BlockTags.LEAVES) && state.hasProperty(BlockStateProperties.PERSISTENT)
            && state.getValue(BlockStateProperties.PERSISTENT);
    }

    /** Authoritative packet states only. In particular, never call this with local predicted air. */
    public void observe(BlockPos pos, BlockState state) {
        Entry entry = this.entries.get(pos);
        if (entry != null && !entry.matches(state)) this.entries.remove(pos);
    }

    public void clear() {
        this.cancel(Minecraft.getInstance());
        this.entries.clear();
        LEDGERS.remove(this);
        this.nextScan = 0;
    }

    public boolean tracking() { return !this.entries.isEmpty(); }
    public BlockPos target() { return this.job == null ? null : this.job.pos; }
    public BlockHitResult hit() { return this.hit; }
    public Vec3 waypoint() { return this.index < this.route.size() ? this.route.get(this.index) : null; }

    public boolean select(Minecraft client, SchematicView source, double reach, boolean walk) {
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.gameMode == null || source == null || !Double.isFinite(reach)
            || reach <= 0 || MovementController.manualMovement(client) || client.options.keyAttack.isDown()) {
            this.cancel(client);
            return false;
        }
        double range = Math.min(reach, player.blockInteractionRange());
        this.mayWalk = walk;
        long now = level.getGameTime();
        if (this.job != null) {
            if (player == this.actor && now < this.deadline && this.eligible(level, source, this.job)) {
                if (this.refresh(player, level, range)) return true;
                if (walk && this.waypoint() != null && now - this.lastProgress < 40) return true;
            }
            this.defer(client);
            return false;
        }
        if (!player.onGround() || client.gameMode.isDestroying() || this.entries.isEmpty() || now < this.nextScan) return false;
        this.nextScan = now + 5;

        // Rotate a bounded batch so an enclosed group can't starve later supports.
        List<Entry> candidates = new ArrayList<>();
        int count = Math.min(SCAN_BATCH, this.entries.size());
        double limit = (walk ? 18 : 0) + range + 1;
        Vec3 eyes = player.getEyePosition();
        for (int i = 0; i < count; i++) {
            var first = this.entries.pollFirstEntry();
            Entry entry = first.getValue();
            this.entries.putLast(first.getKey(), entry);
            if (entry.retry <= now && eyes.distanceToSqr(Vec3.atCenterOf(entry.pos)) <= limit * limit
                && this.eligible(level, source, entry)) candidates.add(entry);
        }
        candidates.sort(Comparator.comparingDouble(e -> eyes.distanceToSqr(Vec3.atCenterOf(e.pos))));
        for (Entry entry : candidates) {
            if (aboveLeaf(player.getBoundingBox(), entry.pos)) continue;
            var direct = FarmTuning.hit(level, player, entry.pos, range);
            if (direct != null) {
                this.begin(player, entry, direct, List.of(), now);
                return true;
            }
        }
        if (walk && !candidates.isEmpty()) {
            Entry entry = candidates.getFirst();
            var standing = player.getDimensions(Pose.STANDING);
            // The pathfinder's avoid box excludes the leaf volume, NOT its top surface.
            // Exclude the whole footing column separately, including overhanging toes.
            var path = PlacementPlanner.routeTo(player, entry.pos, range, feet ->
                !aboveLeaf(standing.makeBoundingBox(feet), entry.pos)
                    && PlacementPlanner.visibleBlockHit(level, player, feet.add(0, standing.eyeHeight(), 0),
                        entry.pos, range) != null);
            if (!path.isEmpty()) {
                this.begin(player, entry, null, path, now);
                return true;
            }
            // A tall isolated pillar may have no path off it. Remove the top leaf only
            // when our entire stationary footprint will land exactly one block lower.
            if (safeDescent(level, player, entry.pos)) {
                var down = FarmTuning.hit(level, player, entry.pos, range);
                if (down != null && down.getDirection() == Direction.UP) {
                    this.begin(player, entry, down, List.of(), now);
                    this.peeling = true;
                    return true;
                }
            }
            entry.retry = now + RETRY;
        }
        return false;
    }

    private void begin(LocalPlayer player, Entry entry, BlockHitResult direct, List<Vec3> path, long now) {
        this.actor = player;
        this.job = entry;
        this.hit = direct;
        this.route = path;
        this.index = 0;
        this.bestDistance = Double.POSITIVE_INFINITY;
        this.lastProgress = now;
        this.deadline = now + (path.isEmpty() ? 200 : 400);
    }

    private boolean eligible(ClientLevel level, SchematicView source, Entry entry) {
        if (this.entries.get(entry.pos) != entry || !level.hasChunkAt(entry.pos) || !level.hasChunkAt(entry.goal)
            || !level.getWorldBorder().isWithinBounds(entry.pos) || !supportCanGo(level, source, entry)) return false;
        BlockState actual = level.getBlockState(entry.pos);
        if (!entry.matches(actual) || !actual.getFluidState().isEmpty()) return false;
        BlockState wanted = source.schematicAt(entry.goal); // Deliberately independent of the render slice.
        if (wanted == null ? !source.canScaffoldAt(entry.goal)
            : !wanted.isAir() && !PlacementPlanner.matchesState(level.getBlockState(entry.goal), wanted)) return false;
        return independent(level, entry.pos);
    }

    /** A support sitting in the next hopper's cell can be broken once the hopper it held is placed. */
    private static boolean supportCanGo(ClientLevel level, SchematicView source, Entry entry) {
        if (source.canScaffoldAt(entry.pos)) return true;
        BlockState wanted = source.schematicAt(entry.goal);
        return wanted != null && !wanted.isAir()
            && PlacementPlanner.matchesState(level.getBlockState(entry.goal), wanted);
    }

    private static boolean independent(ClientLevel level, BlockPos pos) {
        if (!level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) return false;
        for (Direction side : Direction.values()) {
            BlockPos near = pos.relative(side);
            BlockState state = level.getBlockState(near);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof RedStoneWireBlock || state.getBlock() instanceof DiodeBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.TorchBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock) {
                // The floor under dust, a repeater, a torch, carpet, or a rail has to stay.
                if (side == Direction.UP) return false;
                continue;
            }
            if (side == Direction.UP && state.getBlock() instanceof Fallable) return false;
            // Be conservative about partial shapes (rails, signs, ladders, hanging plants, etc.)
            // touching the leaf. Containers on temporary supports are free-standing in vanilla.
            if (!(state.getBlock() instanceof HopperBlock) && !(state.getBlock() instanceof ChestBlock)
                && !state.isCollisionShapeFullBlock(level, near)
                && !state.is(Blocks.FARMLAND) && !state.is(Blocks.DIRT_PATH)) return false;
        }
        return true;
    }

    private static boolean aboveLeaf(AABB body, BlockPos pos) {
        return body.maxY > pos.getY() && body.maxX > pos.getX() && body.minX < pos.getX() + 1
            && body.maxZ > pos.getZ() && body.minZ < pos.getZ() + 1;
    }

    private boolean refresh(LocalPlayer player, ClientLevel level, double range) {
        if (!this.safeFeet(level, player)) {
            this.hit = null;
            return false;
        }
        if (this.waypoint() != null && player.getDeltaMovement().horizontalDistanceSqr() > 0.004
            && !arrived(player, this.route.getLast())) return false;
        this.hit = FarmTuning.hit(level, player, this.job.pos, range);
        if (this.hit == null) return false;
        this.route = List.of();
        return true;
    }

    public void follow(Minecraft client, MovementController movement) {
        LocalPlayer player = client.player;
        Vec3 waypoint = this.waypoint();
        if (!this.mayWalk || this.job == null || waypoint == null || player != this.actor
            || MovementController.manualMovement(client) || this.entries.get(this.job.pos) != this.job) return;
        long now = player.level().getGameTime();
        if (player.onGround() && arrived(player, waypoint) && this.index + 1 < this.route.size()) {
            waypoint = this.route.get(++this.index);
            this.bestDistance = Double.POSITIVE_INFINITY;
        }
        double distance = player.position().distanceTo(waypoint);
        if (distance + 0.08 < this.bestDistance) {
            this.bestDistance = distance;
            this.lastProgress = now;
        }
        movement.beginKeys(client, MovementController.followWaypoint(player, waypoint, this.job.pos, ARRIVAL), false);
    }

    private static boolean arrived(LocalPlayer player, Vec3 point) {
        return Math.hypot(player.getX() - point.x, player.getZ() - point.z) <= ARRIVAL
            && Math.abs(player.getY() - point.y) < 0.25;
    }

    /** End of client tick. The ledger survives predicted completion; only observe() retires it. */
    public boolean tick(Minecraft client, SchematicView source, double reach, float tolerance) {
        if (this.job == null) return false;
        LocalPlayer player = client.player;
        if (player != this.actor || client.level == null || client.gameMode == null || source == null
            || !Double.isFinite(reach) || reach <= 0
            || client.options.keyAttack.isDown() || client.options.keyUse.isDown() || MovementController.manualMovement(client)
            || !this.eligible(client.level, source, this.job) || client.level.getGameTime() >= this.deadline) {
            this.defer(client);
            return true;
        }
        double range = Math.min(reach, player.blockInteractionRange());
        if (this.hit == null) return false;
        BlockHitResult aimed = this.aimed(client, range, tolerance);
        if (aimed == null) {
            this.releaseMining(client);
            return false;
        }
        // SchematicMiningMixin preserves only this break across vanilla's idle-attack handling.
        // Both instant and progressive breaks use the normal game mode; never hold Attack.
        boolean acted = this.ownsBreak(client) ? client.gameMode.continueDestroyBlock(this.job.pos, aimed.getDirection())
            : !client.gameMode.isDestroying() && client.gameMode.startDestroyBlock(this.job.pos, aimed.getDirection());
        if (!acted) {
            this.defer(client);
            return true;
        }
        player.swing(InteractionHand.MAIN_HAND);
        if (client.gameMode.isDestroying()) {
            this.mining = true;
            return false;
        }
        // Creative/instant breaks may predict air immediately. A later rollback can retry.
        this.defer(client);
        return true;
    }

    private BlockHitResult aimed(Minecraft client, double range, float tolerance) {
        LocalPlayer player = client.player;
        if (player != this.actor || player == null || !player.onGround() || this.hit == null
            || !this.safeFeet(client.level, player)
            || !(client.hitResult instanceof BlockHitResult crosshair) || crosshair.getType() != HitResult.Type.BLOCK
            || !crosshair.getBlockPos().equals(this.job.pos)) return null;
        return PlacementPlanner.aimedHit(client.level, player, this.hit, RotationManager.of(player), range, tolerance);
    }

    private boolean safeFeet(ClientLevel level, LocalPlayer player) {
        return player.onGround() && (!aboveLeaf(player.getBoundingBox(), this.job.pos)
            || this.peeling && this.mayWalk && safeDescent(level, player, this.job.pos));
    }

    private static boolean safeDescent(ClientLevel level, LocalPlayer player, BlockPos pos) {
        AABB body = player.getBoundingBox();
        if (!player.onGround() || Math.abs(body.minY - pos.getY() - 1) > 0.015
            || player.getDeltaMovement().horizontalDistanceSqr() > 0.0004
            || body.minX < pos.getX() + 0.01 || body.maxX > pos.getX() + 0.99
            || body.minZ < pos.getZ() + 0.01 || body.maxZ > pos.getZ() + 0.99) return false;
        var landing = pos.below();
        var floor = level.getBlockState(landing);
        return floor.isCollisionShapeFullBlock(level, landing) && floor.getFluidState().isEmpty()
            && !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.POWDER_SNOW) && !floor.is(Blocks.CAMPFIRE)
            && !floor.is(Blocks.SOUL_CAMPFIRE) && !floor.is(Blocks.CACTUS) && !(floor.getBlock() instanceof Fallable);
    }

    public boolean ownsBreak(Minecraft client) {
        return this.mining && this.actor == client.player && client.gameMode instanceof BlockOverlayGameModeAccessor access
            && client.gameMode.isDestroying() && this.job != null && this.job.pos.equals(access.lonClient$destroyBlockPos());
    }

    private void releaseMining(Minecraft client) {
        if (client != null && client.level != null && this.ownsBreak(client)) client.gameMode.stopDestroyBlock();
        this.mining = false;
    }

    private void defer(Minecraft client) {
        if (this.job != null && client.level != null) this.job.retry = client.level.getGameTime() + RETRY;
        this.cancel(client);
    }

    public void cancel(Minecraft client) {
        this.releaseMining(client);
        this.job = null;
        this.actor = null;
        this.hit = null;
        this.route = List.of();
        this.index = 0;
        this.mayWalk = false;
        this.peeling = false;
    }

}
