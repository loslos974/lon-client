package com.example.examplemod.client.building;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.Function;

import com.example.examplemod.client.building.SchematicView.CompletionChunk;
import com.example.examplemod.client.building.SchematicView.SingleLayer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Verifies the whole visible slice, independently of the builder's nearby placement search. */
public final class LayerProgress {
    private static final int SCAN_BUDGET = 4096;
    // A full chunk packet can replace the states in an existing live chunk object.
    private static final Map<LevelChunk, Object> LIVE_CHUNK_RELOADS = new WeakHashMap<>();

    static {
        ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> LIVE_CHUNK_RELOADS.replace(chunk, new Object()));
    }

    private record ChunkCheck(int x, int z, LevelChunk live, Object reload, CompletionChunk schematic) {
        static ChunkCheck open(ClientLevel level, SchematicView source, int x, int z) {
            LevelChunk live = liveChunk(level, x, z);
            if (live == null) return null;
            CompletionChunk schematic = source.completionChunk(x, z);
            return schematic == null ? null : new ChunkCheck(x, z, live,
                LIVE_CHUNK_RELOADS.computeIfAbsent(live, unused -> new Object()), schematic);
        }

        boolean isCurrent(ClientLevel level) {
            return liveChunk(level, this.x, this.z) == this.live && LIVE_CHUNK_RELOADS.get(this.live) == this.reload
                && this.schematic.isCurrent();
        }

        private static LevelChunk liveChunk(ClientLevel level, int x, int z) {
            return level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
        }
    }

    private ClientLevel level;
    private Object revision;
    private Object layerRevision;
    private Object completionRevision;
    private final Map<Long, ChunkCheck> checkedChunks = new HashMap<>();
    private long crafterProofRevision;
    private List<BoundingBox> visible = List.of();
    private Cursor scan;
    private ChunkCheck current;
    private BlockPos blocker;
    private Integer nextLayer;

    public enum Stage {
        CHECKING, CHANGED, NO_REGION, UNLOADED, LOADING, OVERLAP, OUTSIDE_WORLD,
        MISMATCH, CANNOT_ADVANCE, ADVANCED, COMPLETE
    }

    public record Result(Stage stage, int percent, BlockPos pos, BlockState target, BlockState actual) {
        static Result of(Stage stage) { return new Result(stage, stage == Stage.COMPLETE ? 100 : 0, null, null, null); }
        static Result at(Stage stage, BlockPos pos) { return new Result(stage, 0, pos.immutable(), null, null); }
    }

    /** Called while idle, even on the last layer or when auto-advance is disabled. */
    public Result check(ClientLevel level, SchematicView source, boolean autoAdvance) {
        if (this.level != level || !Objects.equals(this.revision, source.revision())
            || !Objects.equals(this.layerRevision, source.layerRevision())) {
            this.reset();
            this.level = level;
            this.revision = source.revision();
            this.layerRevision = source.layerRevision();
            this.visible = List.copyOf(source.visibleRegions());
            this.nextLayer = nextLayer(source.fixedSingleLayer(), source.regions());
        }

        Object completion = source.completionRevision();
        if (!Objects.equals(this.completionRevision, completion)
            || this.crafterProofRevision != CrafterSetup.proofRevision()) {
            this.completionRevision = completion;
            this.crafterProofRevision = CrafterSetup.proofRevision();
            this.blocker = null;
            this.clearScan();
        }

        this.current = null;
        if (this.blocker != null) {
            // Recheck only the known obstruction until it changes. A resolved blocker
            // starts a fresh proof, including cells that may have changed in the meantime.
            Result result = this.inspect(source, this.blocker);
            this.clearScan();
            if (result != null) return result;
            this.blocker = null;
        }
        if (this.scan == null) this.scan = new Cursor(this.visible);
        Result result = this.scan.step(SCAN_BUDGET, pos -> this.inspect(source, pos));
        if (result.stage == Stage.CHECKING) return result;
        if (result.stage != Stage.COMPLETE && result.stage != Stage.NO_REGION) {
            this.blocker = result.pos;
            this.clearScan();
            return result;
        }

        // A later batch can only finish the build if all earlier chunks are still valid.
        boolean stable = this.checkedChunks.values().stream().allMatch(check -> check.isCurrent(level));
        this.clearScan();
        if (!stable) return Result.of(Stage.CHANGED);
        if (autoAdvance && this.nextLayer != null) {
            return Result.of(source.selectNextLayer(this.nextLayer) ? Stage.ADVANCED : Stage.CANNOT_ADVANCE);
        }
        return result;
    }

    static Integer nextLayer(SingleLayer layer, List<BoundingBox> regions) {
        if (layer == null) return null;
        Integer next = null;
        for (BoundingBox region : regions) {
            if (maxOn(layer, region) <= layer.coordinate()) continue;
            int candidate = Math.max(layer.coordinate() + 1, minOn(layer, region));
            if (next == null || candidate < next) next = candidate;
        }
        return next;
    }

    public void reset() {
        this.level = null;
        this.revision = this.layerRevision = this.completionRevision = null;
        this.visible = List.of();
        this.nextLayer = null;
        this.blocker = null;
        this.clearScan();
    }

    public boolean watching() { return !this.checkedChunks.isEmpty(); }

    public void noteBlockUpdate(ClientLevel level, BlockPos pos, BlockState actual) {
        if (this.level != level || !this.watching()) return;
        var chunk = this.checkedChunks.get(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
        if (chunk == null || this.visible.stream().noneMatch(box -> box.isInside(pos))) return;
        var target = chunk.schematic.stateAt(pos);
        if (target != null && !target.isAir() && !PlacementPlanner.matchesState(actual, target)) {
            this.blocker = pos.immutable();
            this.clearScan();
        }
    }

    private void clearScan() {
        this.scan = null;
        this.current = null;
        this.checkedChunks.clear();
    }

    /** Null is a verified cell. Unknown or ambiguous cells never count as air. */
    private Result inspect(SchematicView source, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return Result.at(Stage.OUTSIDE_WORLD, pos);
        int x = pos.getX() >> 4, z = pos.getZ() >> 4;
        if (current == null || current.x != x || current.z != z) {
            long key = ChunkPos.pack(x, z);
            current = checkedChunks.get(key);
            if (current == null) {
                current = ChunkCheck.open(level, source, x, z);
                if (current == null) return Result.at(level.hasChunk(x, z) ? Stage.LOADING : Stage.UNLOADED, pos);
                checkedChunks.put(key, current);
            } else if (!current.isCurrent(level)) {
                return Result.of(Stage.CHANGED);
            }
        }

        var target = current.schematic.stateAt(pos);
        if (target == null) return Result.at(Stage.OVERLAP, pos);
        if (target.isAir()) return null;
        var actual = current.live.getBlockState(pos);
        if (!PlacementPlanner.matchesState(actual, target) || target.is(Blocks.CRAFTER) && CrafterSetup.needsUpdate(level, source, pos)) {
            return new Result(Stage.MISMATCH, 0, pos.immutable(), target, actual);
        }
        return null;
    }

    /** Bounded proof across all active subregions, independent of the local planning radius. */
    static final class Cursor {
        private final List<BoundingBox> regions;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private int region;
        private SliceCursor cursor;
        private long checked;
        private long total;

        Cursor(List<BoundingBox> regions) {
            this.regions = regions;
            for (var box : regions) total += (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
        }

        Result step(int budget, Function<BlockPos, Result> inspect) {
            if (regions.isEmpty()) return Result.of(Stage.NO_REGION);
            while (budget-- > 0) {
                if (cursor == null) cursor = new SliceCursor(regions.get(region++));
                cursor.read(pos);
                Result failure = inspect.apply(pos);
                if (failure != null) return failure;
                checked++;
                if (!cursor.advance()) {
                    cursor = null;
                    if (region == regions.size()) return Result.of(Stage.COMPLETE);
                }
            }
            return new Result(Stage.CHECKING, (int) (100.0 * checked / total), null, null, null);
        }
    }

    private static int minOn(SingleLayer layer, BoundingBox box) {
        return layer.axis().choose(box.minX(), box.minY(), box.minZ());
    }

    private static int maxOn(SingleLayer layer, BoundingBox box) {
        return layer.axis().choose(box.maxX(), box.maxY(), box.maxZ());
    }

    /** Visits the clipped visible part of a box, one X/Z chunk at a time. */
    private static final class SliceCursor {
        private final int minX, minY, minZ, maxX, maxY, maxZ;
        private int chunkX, chunkZ, startX, startZ, endX, endZ, x, y, z;

        SliceCursor(BoundingBox box) {
            this.minX = box.minX();
            this.maxX = box.maxX();
            this.minY = box.minY();
            this.maxY = box.maxY();
            this.minZ = box.minZ();
            this.maxZ = box.maxZ();
            this.chunkX = this.minX >> 4;
            this.chunkZ = this.minZ >> 4;
            this.startChunk();
        }

        void read(BlockPos.MutableBlockPos pos) {
            pos.set(this.x, this.y, this.z);
        }

        boolean advance() {
            if (++this.x <= this.endX) return true;
            this.x = this.startX;
            if (++this.z <= this.endZ) return true;
            this.z = this.startZ;
            if (++this.y <= this.maxY) return true;
            if (++this.chunkX > (this.maxX >> 4)) {
                this.chunkX = this.minX >> 4;
                if (++this.chunkZ > (this.maxZ >> 4)) return false;
            }
            this.startChunk();
            return true;
        }

        private void startChunk() {
            this.startX = Math.max(this.minX, this.chunkX << 4);
            this.startZ = Math.max(this.minZ, this.chunkZ << 4);
            this.endX = Math.min(this.maxX, (this.chunkX << 4) + 15);
            this.endZ = Math.min(this.maxZ, (this.chunkZ << 4) + 15);
            this.x = this.startX;
            this.y = this.minY;
            this.z = this.startZ;
        }
    }
}
