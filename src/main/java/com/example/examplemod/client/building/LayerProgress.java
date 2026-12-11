package com.example.examplemod.client.building;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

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
    private static final int SCAN_BUDGET = 2048;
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
    private SingleLayer scanningLayer;
    private int nextLayer;
    private boolean hasNextLayer;
    private int regionIndex;
    private SliceCursor cursor;
    private BlockPos blocker;
    private final Map<Long, ChunkCheck> checkedChunks = new HashMap<>();
    private long crafterProofRevision;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    /** Returns true only after changing Litematica's live render layer. Call only while idle. */
    public boolean advanceIfComplete(ClientLevel level, SchematicView source) {
        SingleLayer layer = source == null ? null : source.fixedSingleLayer();
        if (level == null || layer == null) {
            this.reset();
            return false;
        }

        List<BoundingBox> regions = source.regions();
        if (this.level != level || !Objects.equals(this.revision, source.revision())
            || !Objects.equals(this.layerRevision, source.layerRevision())) {
            this.reset();
            this.level = level;
            this.revision = source.revision();
            this.layerRevision = source.layerRevision();
            this.scanningLayer = layer;
            for (BoundingBox region : regions) {
                if (maxOn(layer, region) <= layer.coordinate()) continue;
                // Skip only slices outside all enabled subregion boxes.
                int candidate = Math.max(layer.coordinate() + 1, minOn(layer, region));
                if (!this.hasNextLayer || candidate < this.nextLayer) this.nextLayer = candidate;
                this.hasNextLayer = true;
            }
        }
        if (!this.hasNextLayer) return false;

        Object completion = source.completionRevision();
        if (!Objects.equals(this.completionRevision, completion)
            || this.crafterProofRevision != CrafterSetup.proofRevision()) {
            this.completionRevision = completion;
            // Reopening a verified crafter can change its mask without changing a block state.
            this.crafterProofRevision = CrafterSetup.proofRevision();
            this.blocker = null;
            this.clearScan();
        }
        if (this.blocker != null) {
            // Once blocked, cheaply wait for that cell before restarting the full proof.
            if (!cellMatches(level, source, this.blocker, ChunkCheck.open(level, source,
                this.blocker.getX() >> 4, this.blocker.getZ() >> 4))) return false;
            this.blocker = null;
        }

        ChunkCheck chunk = null;
        for (int work = 0; work < SCAN_BUDGET; work++) {
            if (this.cursor == null) {
                if (this.regionIndex == regions.size()) {
                    // Recheck one stamp per visited chunk, not another full block-by-block traversal.
                    boolean current = this.checkedChunks.values().stream().allMatch(check -> check.isCurrent(level));
                    boolean advanced = current && source.selectNextLayer(this.nextLayer);
                    this.clearScan();
                    return advanced;
                }
                BoundingBox region = regions.get(this.regionIndex++);
                if (layer.coordinate() >= minOn(layer, region) && layer.coordinate() <= maxOn(layer, region)) {
                    this.cursor = new SliceCursor(layer, region);
                }
                continue;
            }

            this.cursor.read(this.pos);
            int x = this.pos.getX() >> 4;
            int z = this.pos.getZ() >> 4;
            if (chunk == null || x != chunk.x || z != chunk.z) {
                long key = ChunkPos.pack(x, z);
                chunk = this.checkedChunks.get(key);
                if (chunk == null) {
                    chunk = ChunkCheck.open(level, source, x, z);
                    if (chunk != null) this.checkedChunks.put(key, chunk);
                } else if (!chunk.isCurrent(level)) {
                    this.clearScan();
                    return false;
                }
            }
            if (!cellMatches(level, source, this.pos, chunk)) {
                this.blocker = this.pos.immutable();
                this.clearScan();
                return false;
            }
            if (!this.cursor.advance()) this.cursor = null;
        }
        return false;
    }

    public void reset() {
        this.level = null;
        this.revision = null;
        this.layerRevision = null;
        this.completionRevision = null;
        this.scanningLayer = null;
        this.hasNextLayer = false;
        this.blocker = null;
        this.clearScan();
    }

    public boolean watching() { return !this.checkedChunks.isEmpty(); }

    /** A server update can invalidate a cell that an earlier scan batch had already checked. */
    public void noteBlockUpdate(ClientLevel level, BlockPos pos, BlockState actual) {
        if (this.level != level || this.scanningLayer == null || !this.watching()
            || this.scanningLayer.axis().choose(pos.getX(), pos.getY(), pos.getZ()) != this.scanningLayer.coordinate()) return;
        var chunk = this.checkedChunks.get(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
        if (chunk == null) return;
        var target = chunk.schematic.stateAt(pos);
        if (target != null && !target.isAir() && !PlacementPlanner.matchesState(actual, target)) {
            this.blocker = pos.immutable();
            this.clearScan();
        }
    }

    private void clearScan() {
        this.regionIndex = 0;
        this.cursor = null;
        this.checkedChunks.clear();
    }

    private static boolean cellMatches(ClientLevel level, SchematicView source, BlockPos pos, ChunkCheck chunk) {
        if (chunk == null) return false;
        var target = chunk.schematic.stateAt(pos);
        if (target == null) return false;
        if (target.isAir()) return true;
        if (!level.isInWorldBounds(pos) || !PlacementPlanner.matchesState(chunk.live.getBlockState(pos), target)) return false;
        return !target.is(Blocks.CRAFTER) || !CrafterSetup.needsUpdate(level, source, pos);
    }

    private static int minOn(SingleLayer layer, BoundingBox box) {
        return layer.axis().choose(box.minX(), box.minY(), box.minZ());
    }

    private static int maxOn(SingleLayer layer, BoundingBox box) {
        return layer.axis().choose(box.maxX(), box.maxY(), box.maxZ());
    }

    /** Visits a box intersected by the active plane, one X/Z chunk at a time. */
    private static final class SliceCursor {
        private final int minX, minY, minZ, maxX, maxY, maxZ;
        private int chunkX, chunkZ, startX, startZ, endX, endZ, x, y, z;

        SliceCursor(SingleLayer layer, BoundingBox box) {
            int p = layer.coordinate();
            this.minX = layer.axis().choose(p, box.minX(), box.minX());
            this.maxX = layer.axis().choose(p, box.maxX(), box.maxX());
            this.minY = layer.axis().choose(box.minY(), p, box.minY());
            this.maxY = layer.axis().choose(box.maxY(), p, box.maxY());
            this.minZ = layer.axis().choose(box.minZ(), box.minZ(), p);
            this.maxZ = layer.axis().choose(box.maxZ(), box.maxZ(), p);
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
