package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.List;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.PlacementManagerDaemonHandler;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement;
import fi.dy.masa.litematica.util.SchematicUtils;
import fi.dy.masa.litematica.world.ChunkSchematic;
import fi.dy.masa.litematica.world.ChunkSchematicState;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import fi.dy.masa.malilib.util.LayerMode;
import fi.dy.masa.malilib.util.position.LayerRange;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** World-coordinate view of one enabled Litematica placement. */
public interface SchematicView {
    static boolean available() {
        return FabricLoader.getInstance().isModLoaded("litematica")
            && FabricLoader.getInstance().isModLoaded("malilib");
    }

    static SchematicView open() {
        return available() ? LitematicaView.open() : null;
    }

    List<BoundingBox> regions();
    Object revision();
    Object layerRevision();
    boolean hasChunk(int x, int z);
    boolean inLayer(BlockPos pos);
    boolean canScaffoldAt(BlockPos pos);
    BlockState schematicAt(BlockPos pos);
    default BlockState targetAt(BlockPos pos) { return this.inLayer(pos) ? this.schematicAt(pos) : null; }
    /** Bit i disables grid slot i. -1 means the schematic does not specify a known mask. */
    default int crafterMask(BlockPos pos) { return -1; }

    record SingleLayer(Axis axis, int coordinate) {}

    /** Inclusive render range. A null range means the entire enabled placement. */
    record Window(Axis axis, int low, int high) {
        BoundingBox clip(BoundingBox box) {
            int first = Math.max(low, axis.choose(box.minX(), box.minY(), box.minZ()));
            int last = Math.min(high, axis.choose(box.maxX(), box.maxY(), box.maxZ()));
            if (first > last) return null;
            return new BoundingBox(
                axis == Axis.X ? first : box.minX(), axis == Axis.Y ? first : box.minY(), axis == Axis.Z ? first : box.minZ(),
                axis == Axis.X ? last : box.maxX(), axis == Axis.Y ? last : box.maxY(), axis == Axis.Z ? last : box.maxZ());
        }
    }

    default Window window() {
        var layer = fixedSingleLayer();
        return layer == null ? null : new Window(layer.axis(), layer.coordinate(), layer.coordinate());
    }

    default List<BoundingBox> visibleRegions() {
        Window range = window();
        if (range == null) return regions();
        var visible = new ArrayList<BoundingBox>();
        for (BoundingBox box : regions()) {
            BoundingBox part = range.clip(box);
            if (part != null) visible.add(part);
        }
        return visible;
    }

    interface CompletionChunk {
        /** Null means the target is unknown or ambiguous, not schematic air. */
        BlockState stateAt(BlockPos pos);
        boolean isCurrent();
    }

    default SingleLayer fixedSingleLayer() { return null; }
    default Object completionRevision() { return this.revision(); }
    default CompletionChunk completionChunk(int x, int z) { return null; }
    default boolean selectNextLayer(int coordinate) { return false; }

    // Keep references to optional mod types off the interface and its callers.
    final class LitematicaView implements SchematicView {
        private final SchematicPlacementManager manager;
        private final SchematicPlacement placement;
        private final WorldSchematic world;
        private final LayerRange liveLayers = DataManager.getRenderLayerRange();
        private final LayerRange layers = this.liveLayers.copy();
        // MaLiLib's copy() does not copy the follow-player flag.
        private final boolean followsPlayer = this.liveLayers.shouldFollowPlayer();
        private final List<Object> layerRevision = List.of(this.liveLayers, this.layers.getLayerMode(), this.layers.getAxis(),
            this.layers.getMinLayerBoundary(), this.layers.getMaxLayerBoundary(), this.followsPlayer);
        private final List<BoundingBox> regions = new ArrayList<>();
        private final List<Object> revision = new ArrayList<>();
        private final List<PlacementCoverage.Region> selected = new ArrayList<>();
        private PlacementCoverage coverage;
        private long cachedChunk = Long.MIN_VALUE;
        private boolean chunkReady;
        private PlacementCoverage chunkCoverage;

        private LitematicaView(SchematicPlacementManager manager, SchematicPlacement placement, WorldSchematic world) {
            this.manager = manager;
            this.placement = placement;
            this.world = world;
            this.revision.addAll(List.of(world, placement, placement.getSchematic(),
                placement.getOrigin(), placement.getRotation(), placement.getMirror()));
            var boxes = placement.getSubRegionBoxes(SubRegionPlacement.RequiredEnabled.PLACEMENT_ENABLED);
            boxes.forEach((name, box) -> {
                var region = regionOf(placement, name, box.toVanilla());
                this.selected.add(region);
                this.revision.add(region);
                this.regions.add(region.box());
            });
        }

        private static PlacementCoverage.Region regionOf(SchematicPlacement placement, String name, BoundingBox box) {
            var part = placement.getRelativeSubRegionPlacement(name);
            return new PlacementCoverage.Region(placement.getSchematic(), name, placement.getOrigin().immutable(),
                placement.getRotation(), placement.getMirror(), part.getPos().immutable(),
                part.getRotation(), part.getMirror(), box);
        }

        static SchematicView open() {
            var manager = DataManager.getSchematicPlacementManager();
            var world = SchematicWorldHandler.getSchematicWorld();
            if (manager == null || world == null) return null;

            var selected = manager.getSelectedSchematicPlacement();
            if (selected == null) {
                var enabled = manager.getAllSchematicsPlacements().stream().filter(SchematicPlacement::isEnabled).toList();
                if (enabled.size() == 1) selected = enabled.getFirst();
            }
            return selected != null && selected.isEnabled() && selected.getSchematic() != null
                ? new LitematicaView(manager, selected, world) : null;
        }

        @Override public List<BoundingBox> regions() { return this.regions; }
        @Override public Object revision() { return this.revision; }
        @Override public Object layerRevision() { return this.layerRevision; }
        @Override public boolean inLayer(BlockPos pos) { return this.layers.isPositionWithinRange(pos); }

        @Override public Window window() {
            return this.layers.getLayerMode() == LayerMode.ALL ? null
                : new Window(this.layers.getAxis(), this.layers.getMinLayerBoundary(), this.layers.getMaxLayerBoundary());
        }

        @Override
        public SingleLayer fixedSingleLayer() {
            return this.layers.getLayerMode() == LayerMode.SINGLE_LAYER && !this.followsPlayer
                ? new SingleLayer(this.layers.getAxis(), this.layers.getLayerSingle()) : null;
        }

        @Override
        public boolean selectNextLayer(int coordinate) {
            SingleLayer current = this.fixedSingleLayer();
            if (current == null || coordinate <= current.coordinate()) return false;
            if (!(open() instanceof LitematicaView fresh) || fresh.manager != this.manager || fresh.placement != this.placement
                || fresh.liveLayers != this.liveLayers || !this.revision.equals(fresh.revision)
                || !this.layerRevision.equals(fresh.layerRevision)
                || !this.completionRevision().equals(fresh.completionRevision())) return false;

            // The public setter redraws both the old and new slices on the live render range.
            this.liveLayers.setLayerSingle(coordinate);
            return this.liveLayers.getLayerSingle() == coordinate;
        }

        @Override
        public CompletionChunk completionChunk(int x, int z) {
            ChunkSchematic chunk = this.readyCompletionChunk(x, z);
            if (chunk == null) return null;
            var snapshot = this.coverage().inChunk(x, z);
            if (snapshot.selected().isEmpty()) return null;
            return new CompletionChunk() {
                @Override
                public BlockState stateAt(BlockPos pos) {
                    if (LitematicaView.this.world.isOutsideBuildHeight(pos)) return null;
                    return snapshot.selectedAt(pos) != null ? chunk.getBlockState(pos) : null;
                }

                @Override
                public boolean isCurrent() {
                    return LitematicaView.this.readyCompletionChunk(x, z) == chunk;
                }
            };
        }

        @Override public Object completionRevision() { return this.coverage(); }

        private PlacementCoverage coverage() {
            if (this.coverage != null) return this.coverage;
            // The fake world's rebuild uses all enabled placements, even when their rendering is disabled.
            var other = new ArrayList<PlacementCoverage.Region>();
            for (var candidate : this.manager.getAllSchematicsPlacements()) {
                if (candidate == this.placement || !candidate.isEnabled()) continue;
                candidate.getSubRegionBoxes(SubRegionPlacement.RequiredEnabled.PLACEMENT_ENABLED).forEach((name, box) ->
                    other.add(regionOf(candidate, name, box.toVanilla())));
            }
            return this.coverage = PlacementCoverage.of(this.selected, other);
        }

        private ChunkSchematic readyCompletionChunk(int x, int z) {
            ChunkSchematic chunk = this.world.getChunkSource().getChunkIfExists(x, z);
            return chunk != null && chunk.getState().atLeast(ChunkSchematicState.FILLED)
                && !PlacementManagerDaemonHandler.INSTANCE.hasAnyTasksFor(x, z) ? chunk : null;
        }

        @Override
        public int crafterMask(BlockPos pos) {
            if (!this.inLayer(pos) || this.world.isOutsideBuildHeight(pos)) return -1;
            var chunk = this.readyCompletionChunk(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null || !chunk.getBlockState(pos).is(Blocks.CRAFTER)) return -1;
            String name = this.coverage().selectedAt(pos);
            if (name == null) return -1;

            // A generated BE in the schematic world defaults to nine enabled slots even when the
            // file contains no BE data. Read the actual saved field in container coordinates.
            var file = this.placement.getSchematic();
            var container = file.getSubRegionContainer(name);
            var placement = this.placement.getRelativeSubRegionPlacement(name);
            var records = file.getBlockEntityMapForRegion(name);
            if (container == null || placement == null || records == null) return -1;
            BlockPos local = SchematicUtils.getSchematicContainerPositionFromWorldPosition(
                pos, file, name, this.placement, placement, container);
            if (local == null || !container.get(local.getX(), local.getY(), local.getZ()).is(Blocks.CRAFTER)) return -1;
            var record = records.get(local);
            if (record == null || !record.contains("disabled_slots", Tag.TAG_INT_ARRAY)) return -1;
            if (record.containsLenient("id") && !"minecraft:crafter".equals(record.getString("id"))) return -1;
            int mask = 0;
            for (int slot : record.getIntArray("disabled_slots")) {
                if (slot < 0 || slot >= 9) return -1;
                mask |= 1 << slot;
            }
            return mask; // An explicit empty int array means all slots enabled.
        }

        @Override
        public boolean hasChunk(int x, int z) {
            long key = ChunkPos.pack(x, z);
            if (this.cachedChunk != key) {
                this.cachedChunk = key;
                this.chunkReady = this.world.getChunkSource().getChunkState(x, z).atLeast(ChunkSchematicState.FILLED)
                    && !PlacementManagerDaemonHandler.INSTANCE.hasAnyRebuildTasksFor(x, z);
                this.chunkCoverage = this.chunkReady ? this.coverage().inChunk(x, z) : null;
            }
            return this.chunkReady;
        }

        @Override
        public BlockState schematicAt(BlockPos pos) {
            if (!this.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) return null;
            return this.chunkCoverage.selectedAt(pos) != null ? this.world.getBlockState(pos) : null;
        }

        @Override
        public boolean canScaffoldAt(BlockPos pos) {
            // Temporary supports may be outside the visible layer, but must not occupy a schematic block.
            boolean ready = this.hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
            if (!ready) return !this.coverage().occupied(pos);
            if (!this.chunkCoverage.occupied(pos)) return true;
            return this.chunkCoverage.selectedAt(pos) != null && this.world.getBlockState(pos).isAir();
        }
    }
}
