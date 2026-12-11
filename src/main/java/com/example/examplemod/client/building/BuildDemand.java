package com.example.examplemod.client.building;

import java.util.HashSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.RepeaterBlock;

/** Separate from reachability: a failed route must not look like a finished build to the watchdog. */
public final class BuildDemand {
    private BuildDemand() {}

    /** Tick only while automation has control; placement confirmations, not motion, reset the timer. */
    public static final class Timer {
        private int ticks;
        public void progress() { this.ticks = 0; }
        public int elapsed() { return this.ticks; }
        /** Keeps some of the stall so a rethink still has a deadline. */
        public void rewind(int ticks) { this.ticks = Math.max(0, ticks); }
        public boolean expired(boolean workRemains, int timeoutSeconds) {
            if (!workRemains) {
                this.progress();
                return false;
            }
            return ++this.ticks >= 20 * timeoutSeconds;
        }
    }

    public static boolean nearby(ClientLevel level, LocalPlayer player, SchematicView source,
                                 double reach, boolean walk, boolean inventory) {
        var materials = new HashSet<Item>();
        for (int i = 0; i < (inventory ? 36 : 9); i++) {
            var stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) materials.add(stack.getItem());
        }
        BlockPos origin = BlockPos.containing(player.getEyePosition());
        int radius = walk ? 13 : (int) Math.ceil(reach) + 1;
        int height = (int) Math.ceil(reach) + (walk ? 6 : 1);
        var pos = new BlockPos.MutableBlockPos();
        for (var box : source.regions()) {
            for (int x = Math.max(box.minX(), origin.getX() - radius); x <= Math.min(box.maxX(), origin.getX() + radius); x++) {
                for (int z = Math.max(box.minZ(), origin.getZ() - radius); z <= Math.min(box.maxZ(), origin.getZ() + radius); z++) {
                    if (!level.hasChunk(x >> 4, z >> 4) || !source.hasChunk(x >> 4, z >> 4)) continue;
                    for (int y = Math.max(box.minY(), origin.getY() - height); y <= Math.min(box.maxY(), origin.getY() + height); y++) {
                        pos.set(x, y, z);
                        if (!walk && !origin.closerThan(pos, reach + 1.5)) continue;
                        var wanted = source.targetAt(pos);
                        if (wanted == null || wanted.isAir()) continue;
                        var actual = level.getBlockState(pos);
                        if (actual.getBlock() instanceof CrafterBlock && actual.getBlock() == wanted.getBlock()
                            && CrafterSetup.needsUpdate(level, source, pos)) return true;
                        if (PlacementPlanner.matchesState(actual, wanted)) continue;
                        if (materials.contains(wanted.getBlock().asItem()) || actual.getBlock() == wanted.getBlock()
                            && (actual.getBlock() instanceof RepeaterBlock || actual.getBlock() instanceof ComparatorBlock)) return true;
                    }
                }
            }
        }
        return false;
    }
}
