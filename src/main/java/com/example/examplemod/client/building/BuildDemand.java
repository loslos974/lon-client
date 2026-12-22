package com.example.examplemod.client.building;

import java.util.HashSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.Vec3;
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
        public boolean expired(boolean workRemains, int timeoutSeconds) {
            if (!workRemains) {
                this.progress();
                return false;
            }
            return ++this.ticks >= 20 * timeoutSeconds;
        }
    }

    public record Diagnosis(String message, PlacementPlanner.Plan approach) {
        private Diagnosis(String message) { this(message, null); }
    }

    /** Explain the first unverified cell. Investigate an outlying target only after the local planner runs dry. */
    public static Diagnosis diagnose(ClientLevel level, LocalPlayer player, SchematicView source, LayerProgress.Result result,
                                     double reach, boolean walk, boolean inventory, boolean supports, boolean retry) {
        BlockPos pos = result.pos();
        String where = pos == null ? "" : " · " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        String issue = switch (result.stage()) {
            case CHECKING -> "Checking visible blocks " + result.percent() + "%";
            case CHANGED -> "Rechecking changed chunks";
            case NO_REGION -> source.regions().isEmpty() ? "Enable a schematic region" : "Layer outside the placement";
            case UNLOADED -> "Move closer to load chunk";
            case LOADING -> "Waiting for Litematica data";
            case OVERLAP -> "Overlapping schematic regions";
            case OUTSIDE_WORLD -> "Outside world height";
            case CANNOT_ADVANCE -> "Check Litematica layer controls";
            case ADVANCED -> "Moving to next layer";
            case COMPLETE -> "Visible blocks complete";
            case MISMATCH -> null;
        };
        if (issue != null) return new Diagnosis(issue + where);
        var wanted = result.target();
        var actual = result.actual();
        String name = wanted.getBlock().getName().getString();
        if (!actual.canBeReplaced()) {
            if (actual.getBlock() != wanted.getBlock()) return new Diagnosis("Blocked by " + actual.getBlock().getName().getString() + where);
            boolean tunable = actual.getBlock() instanceof RepeaterBlock || actual.getBlock() instanceof ComparatorBlock
                || actual.getBlock() instanceof CrafterBlock;
            return new Diagnosis((tunable ? "Check settings on " : "Wrong state for ") + name + where);
        }
        if (PlacementPlanner.multiBlock(wanted) || !(wanted.getBlock().asItem() instanceof BlockItem)) {
            return new Diagnosis("Place manually · " + name + where);
        }
        var item = wanted.getBlock().asItem();
        Integer slot = PlacementPlanner.materials(player, inventory).get(item);
        if (slot == null) {
            if (!inventory && PlacementPlanner.materials(player, true).containsKey(item)) {
                return new Diagnosis("Put " + name + " in hotbar" + where);
            }
            return new Diagnosis("Need " + name + where);
        }
        if (!PlacementPlanner.canTarget(level, player, pos, wanted)) return new Diagnosis("Clear space for " + name + where);
        var placed = FarmPlacement.expected(level, source, pos, wanted);
        if (placed == null) return new Diagnosis("Waiting for connected blocks" + where);
        var target = new PlacementPlanner.Target(pos, wanted, slot, placed);
        var center = Vec3.atCenterOf(pos);
        double distance = player.getEyePosition().distanceTo(center);
        if (distance > (walk ? FarmPathfinder.RADIUS : 0) + reach + 0.87) {
            return new Diagnosis("Move closer to " + name + where);
        }
        if (!PlacementPlanner.hasSupport(level, target)) {
            if (!supports) return new Diagnosis("Needs support for " + name + where);
            if (LeafSupport.material(player, inventory) == null) return new Diagnosis("Need a support block" + where);
            return new Diagnosis("No support path to " + name + where);
        }
        if (walk && player.onGround() && !PlacementPlanner.inSearchArea(player, pos, reach)) {
            if (retry) return new Diagnosis("Retrying " + name + where);
            var route = PlacementPlanner.findRoute(level, player, target, reach);
            if (!route.isEmpty()) return new Diagnosis("Walking to " + name, new PlacementPlanner.Plan(target, null, route));
        }
        return new Diagnosis((walk ? "No clear path to " : "Move closer to ") + name + where);
    }

    public static boolean nearby(ClientLevel level, LocalPlayer player, SchematicView source,
                                 double reach, boolean walk, boolean inventory) {
        var materials = new HashSet<Item>();
        for (int i = 0; i < (inventory ? 36 : 9); i++) {
            var stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) materials.add(stack.getItem());
        }
        BlockPos origin = BlockPos.containing(player.getEyePosition());
        int radius = walk ? PlacementPlanner.WALK_RADIUS : (int) Math.ceil(reach) + 1;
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
