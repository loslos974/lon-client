package com.example.examplemod.client.building;

import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Ownership of blocks in Litematica's merged world, shared by planning and completion. */
record PlacementCoverage(List<Region> selected, List<Region> other) {
    // Litematica's holder reuses the same in-memory schematic for duplicate placements.
    // Matching just the name or the bounding box would merge unrelated or rotated builds.
    record Region(Object schematic, String name, BlockPos origin, Rotation rotation, Mirror mirror,
                  BlockPos offset, Rotation subRotation, Mirror subMirror, BoundingBox box) {}

    static PlacementCoverage of(List<Region> selected, List<Region> other) {
        if (other.isEmpty()) return new PlacementCoverage(List.copyOf(selected), List.of());
        var owned = new HashSet<>(selected);
        return new PlacementCoverage(List.copyOf(selected), other.stream().filter(region -> !owned.contains(region)).toList());
    }

    /** Keep the inner loop local when many subregions are loaded. */
    PlacementCoverage inChunk(int x, int z) {
        if (selected.size() + other.size() <= 4) return this;
        int minX = x << 4, minZ = z << 4;
        return new PlacementCoverage(intersecting(selected, minX, minZ), intersecting(other, minX, minZ));
    }

    private static List<Region> intersecting(List<Region> regions, int x, int z) {
        return regions.stream().filter(r -> r.box.intersects(x, z, x + 15, z + 15)).toList();
    }

    /** A non-null name identifies exactly one selected source for this cell. */
    String selectedAt(BlockPos pos) {
        String name = null;
        for (int i = 0; i < selected.size(); i++) {
            Region region = selected.get(i);
            if (!region.box.isInside(pos)) continue;
            if (name != null) return null;
            name = region.name;
        }
        return name != null && !contains(other, pos) ? name : null;
    }

    boolean occupied(BlockPos pos) {
        return contains(selected, pos) || contains(other, pos);
    }

    private static boolean contains(List<Region> regions, BlockPos pos) {
        for (int i = 0; i < regions.size(); i++) if (regions.get(i).box.isInside(pos)) return true;
        return false;
    }
}
