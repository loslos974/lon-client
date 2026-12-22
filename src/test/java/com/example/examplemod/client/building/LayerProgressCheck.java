package com.example.examplemod.client.building;

import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import com.example.examplemod.client.building.LayerProgress.Stage;

/** Check full selections, range filters, fixed final layers and multi-tick checks across chunk boundaries. */
final class LayerProgressCheck {
    private LayerProgressCheck() {}

    static void run() {
        duplicateFarm();
        var region = new BoundingBox(-19, 10, -2, 18, 12, 2);
        var all = List.of(region);
        expect(LayerProgress.nextLayer(null, all) == null, "full selection has no next layer");
        expect(LayerProgress.nextLayer(new SchematicView.SingleLayer(Axis.Y, 12), all) == null, "last layer");
        expect(LayerProgress.nextLayer(new SchematicView.SingleLayer(Axis.Y, 11), all) == 12, "advance one layer");
        expect(LayerProgress.nextLayer(new SchematicView.SingleLayer(Axis.Y, 3), all) == 10, "skip a gap before the first region");
        var finalLayer = new SchematicView.Window(Axis.Y, 12, 12).clip(region);
        expect(finalLayer != null && finalLayer.minY() == 12 && finalLayer.maxY() == 12, "clip final layer");
        expect(new SchematicView.Window(Axis.Z, 4, 6).clip(region) == null, "no layer intersection");
        expect(new SchematicView.Window(Axis.X, -1, 2).clip(region).getXSpan() == 4, "X range inclusive");
        expect(new SchematicView.Window(Axis.Z, -20, 0).clip(region).getZSpan() == 3, "all below");
        var empty = new LayerProgress.Cursor(List.of());
        expect(empty.step(1, pos -> null).stage() == Stage.NO_REGION, "an empty selection is not a finished build");

        var cursor = new LayerProgress.Cursor(all);
        var visited = new HashSet<BlockPos>();
        int percent = -1;
        for (int pass = 0; pass < 60; pass++) {
            var result = cursor.step(11, pos -> {
                expect(region.isInside(pos) && visited.add(pos.immutable()), "unique cell inside visible bounds");
                return null;
            });
            expect(result.percent() >= percent && result.percent() <= 100, "progress is monotonic");
            percent = result.percent();
            if (result.stage() == Stage.COMPLETE) break;
            expect(result.stage() == Stage.CHECKING && percent < 100, "only an exhaustive scan can finish");
        }
        expect(visited.size() == 38 * 3 * 5 && percent == 100, "complete full schematic across negative chunks");
        var last = new LayerProgress.Cursor(List.of(finalLayer));
        expect(last.step(190, pos -> null).stage() == Stage.COMPLETE, "finish exactly at the scan budget");
        var blocked = new LayerProgress.Cursor(List.of(finalLayer));
        BlockPos target = new BlockPos(18, 12, 2);
        var found = blocked.step(1024, pos -> pos.equals(target) ? LayerProgress.Result.at(Stage.UNLOADED, pos) : null);
        expect(found.stage() == Stage.UNLOADED && target.equals(found.pos()), "retain position of unknown final cell");
        expect(blocked.step(1, pos -> null).stage() == Stage.COMPLETE, "resume when that cell becomes available");
        System.out.println("Visible selection, final layer, partial scan, blocker and completion checks passed.");
    }

    private static PlacementCoverage.Region farm(Object schematic, int z) {
        return new PlacementCoverage.Region(schematic, "farm", new BlockPos(-15, 4, z), Rotation.NONE,
            Mirror.NONE, BlockPos.ZERO, Rotation.NONE, Mirror.NONE, new BoundingBox(-15, 4, z, 1, 15, z + 20));
    }

    /** Two coincident copies of the same 17x12x21 farm plus a third copy 30 blocks away. */
    private static void duplicateFarm() {
        Object file = new Object();
        var primary = farm(file, 1);
        var clone = farm(file, 1);
        var adjacent = farm(file, 31);
        var coverage = PlacementCoverage.of(List.of(primary), List.of(clone, adjacent));
        expect(coverage.equals(PlacementCoverage.of(List.of(farm(file, 1)), List.of(farm(file, 31)))),
            "duplicate does not invalidate progress when a new snapshot is opened");
        var here = new BlockPos(-8, 5, 8);
        var there = here.offset(0, 0, 30);
        expect("farm".equals(coverage.selectedAt(here)), "select a block covered by an exact duplicate");
        expect(coverage.selectedAt(there) == null && coverage.occupied(there), "protect the separate farm");
        expect(!coverage.occupied(new BlockPos(-8, 5, 26)), "gap between farms stays available");
        var all = new LayerProgress.Cursor(List.of(primary.box()));
        var visited = new HashSet<BlockPos>();
        for (int tick = 0; tick < 2; tick++) {
            var result = all.step(4096, pos -> {
                expect(visited.add(pos.immutable()), "duplicate must not add extra work");
                return coverage.inChunk(pos.getX() >> 4, pos.getZ() >> 4).selectedAt(pos) == null
                    ? LayerProgress.Result.at(Stage.OVERLAP, pos) : null;
            });
            expect(result.stage() == (tick == 0 ? Stage.CHECKING : Stage.COMPLETE), "two-batch duplicate farm proof");
        }
        expect(visited.size() == 4284, "check every cell once");
        var rotated = new PlacementCoverage.Region(file, "farm", primary.origin(), Rotation.CLOCKWISE_180,
            Mirror.NONE, BlockPos.ZERO, Rotation.NONE, Mirror.NONE, primary.box());
        var mirrored = new PlacementCoverage.Region(file, "farm", primary.origin(), Rotation.NONE,
            Mirror.NONE, BlockPos.ZERO, Rotation.NONE, Mirror.FRONT_BACK, primary.box());
        for (var conflict : List.of(rotated, mirrored, farm(new Object(), 1), farm(file, 2))) {
            var mixed = PlacementCoverage.of(List.of(primary), List.of(clone, conflict));
            expect(mixed.occupied(here) && mixed.selectedAt(here) == null, "preserve real overlap conflicts");
        }
        var many = PlacementCoverage.of(List.of(primary), List.of(clone, adjacent, farm(file, 51),
            farm(file, 81), farm(file, 111), farm(file, 151)));
        expect("farm".equals(many.inChunk(-1, 0).selectedAt(here)), "negative chunk still owned");
        expect(many.inChunk(-1, 2).selected().isEmpty() && many.inChunk(-1, 2).occupied(there),
            "chunk filtering cannot claim a separate copy");
        System.out.println("Exact duplicate, separate placement, changed transform and 4,284-cell scan checks passed.");
    }

    private static void expect(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
