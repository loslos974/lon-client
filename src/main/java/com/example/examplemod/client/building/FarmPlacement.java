package com.example.examplemod.client.building;

import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CommandBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Farm placement dependencies, click faces, and player-controlled state. */
final class FarmPlacement {
    private FarmPlacement() {}

    static boolean matches(BlockState actual, BlockState wanted, boolean initialPlacement) {
        if (actual == wanted) return true;
        Block block = wanted.getBlock();
        if (actual.getBlock() != block) return false;
        if (block instanceof RedStoneWireBlock) {
            // Dust only has signal strength and four connections. A climb to dust on a later
            // layer isn't present yet; requiring that arm would prevent installing its neighbor.
            return true;
        } else if (block instanceof RepeaterBlock) {
            actual = actual.setValue(DiodeBlock.POWERED, wanted.getValue(DiodeBlock.POWERED))
                .setValue(RepeaterBlock.LOCKED, wanted.getValue(RepeaterBlock.LOCKED));
            if (initialPlacement) actual = actual.setValue(RepeaterBlock.DELAY, wanted.getValue(RepeaterBlock.DELAY));
        } else if (block instanceof ComparatorBlock) {
            actual = actual.setValue(DiodeBlock.POWERED, wanted.getValue(DiodeBlock.POWERED));
            if (initialPlacement) actual = actual.setValue(ComparatorBlock.MODE, wanted.getValue(ComparatorBlock.MODE));
        } else if (block instanceof ComposterBlock) {
            actual = actual.setValue(ComposterBlock.LEVEL, wanted.getValue(ComposterBlock.LEVEL));
        } else if (block instanceof CrafterBlock) {
            actual = actual.setValue(CrafterBlock.TRIGGERED, wanted.getValue(CrafterBlock.TRIGGERED))
                .setValue(CrafterBlock.CRAFTING, wanted.getValue(CrafterBlock.CRAFTING));
        } else if (block instanceof HopperBlock) {
            actual = actual.setValue(HopperBlock.ENABLED, wanted.getValue(HopperBlock.ENABLED));
        } else if (block instanceof DispenserBlock) { // Includes droppers.
            actual = actual.setValue(DispenserBlock.TRIGGERED, wanted.getValue(DispenserBlock.TRIGGERED));
        } else if (block instanceof ObserverBlock) {
            actual = actual.setValue(ObserverBlock.POWERED, wanted.getValue(ObserverBlock.POWERED));
        } else if (block instanceof PistonBaseBlock) {
            actual = actual.setValue(PistonBaseBlock.EXTENDED, wanted.getValue(PistonBaseBlock.EXTENDED));
        } else if (block instanceof RedstoneTorchBlock) { // Includes wall torches; FACING stays strict.
            actual = actual.setValue(RedstoneTorchBlock.LIT, wanted.getValue(RedstoneTorchBlock.LIT));
        } else if (block instanceof LeavesBlock) {
            actual = actual.setValue(LeavesBlock.PERSISTENT, wanted.getValue(LeavesBlock.PERSISTENT))
                .setValue(LeavesBlock.DISTANCE, wanted.getValue(LeavesBlock.DISTANCE));
        }
        if (block instanceof StairBlock) {
            actual = actual.setValue(StairBlock.SHAPE, wanted.getValue(StairBlock.SHAPE));
        }
        if (block instanceof TrapDoorBlock) {
            actual = actual.setValue(TrapDoorBlock.OPEN, wanted.getValue(TrapDoorBlock.OPEN))
                .setValue(TrapDoorBlock.POWERED, wanted.getValue(TrapDoorBlock.POWERED));
        }
        if (actual.hasProperty(BlockStateProperties.WATERLOGGED) && wanted.hasProperty(BlockStateProperties.WATERLOGGED)) {
            actual = actual.setValue(BlockStateProperties.WATERLOGGED, wanted.getValue(BlockStateProperties.WATERLOGGED));
        }
        if (block instanceof BaseRailBlock && actual.hasProperty(BlockStateProperties.RAIL_SHAPE)
            && wanted.hasProperty(BlockStateProperties.RAIL_SHAPE)) {
            actual = actual.setValue(BlockStateProperties.RAIL_SHAPE, wanted.getValue(BlockStateProperties.RAIL_SHAPE));
        }
        return actual == wanted;
    }

    static BlockState expected(ClientLevel level, SchematicView source, BlockPos pos, BlockState wanted) {
        if (wanted.getBlock() instanceof HopperBlock) {
            BlockPos output = pos.relative(wanted.getValue(HopperBlock.FACING));
            if (!level.hasChunkAt(output)) return null;
            BlockState plannedOutput = source.schematicAt(output);
            BlockState there = level.getBlockState(output);
            // Wait for the actual receiving face, including the completed chest pair.
            if (wanted.getValue(HopperBlock.FACING) != Direction.DOWN
                && plannedOutput != null && !plannedOutput.isAir()
                && !PlacementPlanner.matchesPlacementState(there, plannedOutput)) return null;
        } else if (doubleChest(wanted)) {
            Direction towardPartner = ChestBlock.getConnectedDirection(wanted);
            BlockPos partner = pos.relative(towardPartner);
            if (!level.hasChunkAt(partner)) return null;
            BlockState otherHalf = source.schematicAt(partner);
            if (otherHalf == null || otherHalf.getBlock() != wanted.getBlock()
                || otherHalf.getValue(ChestBlock.FACING) != wanted.getValue(ChestBlock.FACING)
                || otherHalf.getValue(ChestBlock.TYPE) != wanted.getValue(ChestBlock.TYPE).getOpposite()
                || ChestBlock.getConnectedDirection(otherHalf) != towardPartner.getOpposite()) return null;

            BlockState existing = level.getBlockState(partner);
            if (existing.canBeReplaced()) {
                // Vanilla needs a single, correctly facing chest before a double chest can exist.
                return wanted.setValue(ChestBlock.TYPE, ChestType.SINGLE);
            }
            if (existing.getBlock() != wanted.getBlock() || existing.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                || existing.getValue(ChestBlock.FACING) != wanted.getValue(ChestBlock.FACING)) return null;
        } else if ((wanted.getBlock() instanceof DiodeBlock || clicksTop(wanted)) && !wanted.canSurvive(level, pos)) {
            // Dust, rails, torches, and carpet need the block under them first. If that cell is
            // air in the schematic, a temporary floor is placed and then its top face is clicked.
            // A real schematic block underneath is placed on its own, before this one.
            if (wanted.getBlock() instanceof DiodeBlock || !scaffoldFloor(level, source, pos.below())) return null;
        }
        return wanted;
    }

    private static boolean scaffoldFloor(ClientLevel level, SchematicView source, BlockPos below) {
        if (!level.hasChunkAt(below) || !level.getWorldBorder().isWithinBounds(below)
            || !level.getBlockState(below).canBeReplaced()) return false;
        BlockState planned = source.schematicAt(below);
        return planned == null || planned.isAir();
    }

    static boolean doubleChest(BlockState state) {
        return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
    }

    static int priority(PlacementPlanner.Target target) {
        if (doubleChest(target.placed())) return 0;
        if (target.state().getBlock() instanceof ChestBlock) return 1;
        return target.state().getBlock() instanceof HopperBlock ? 2 : 3;
    }

    static double distanceScore(PlacementPlanner.Target target, Vec3 eyes) {
        Vec3 center = Vec3.atCenterOf(target.pos());
        double score = center.distanceToSqr(eyes);
        if (doubleChest(target.state()) && !doubleChest(target.placed())) {
            // Prefer a first half whose partner side is already accessible from our side of the farm.
            Direction towardPartner = ChestBlock.getConnectedDirection(target.state());
            double approach = (eyes.x - center.x) * towardPartner.getStepX()
                + (eyes.z - center.z) * towardPartner.getStepZ();
            score -= Math.clamp(approach, -3.0, 3.0) * 2.0;
        }
        return score;
    }

    static boolean acceptsFace(BlockState wanted, Direction face) {
        Block block = wanted.getBlock();
        if (block instanceof HopperBlock) {
            // The nozzle points into the face that was clicked. A top click points the hopper down.
            Direction output = wanted.getValue(HopperBlock.FACING);
            return output == Direction.DOWN ? face.getAxis() == Direction.Axis.Y : face == output.getOpposite();
        }
        if (block instanceof RotatedPillarBlock) return face.getAxis() == wanted.getValue(RotatedPillarBlock.AXIS);
        if (block instanceof WallTorchBlock) return face == wanted.getValue(WallTorchBlock.FACING);
        if (block instanceof RedstoneWallTorchBlock) return face == wanted.getValue(RedstoneWallTorchBlock.FACING);
        // Dust, rails, floor torches, and carpet are placed by clicking the top of the block below.
        if (clicksTop(wanted)) return face == Direction.UP;
        return true;
    }

    static boolean clicksTop(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof WallTorchBlock || block instanceof RedstoneWallTorchBlock) return false;
        return block instanceof RedStoneWireBlock || block instanceof CarpetBlock
            || block instanceof BaseRailBlock || block instanceof TorchBlock;
    }

    /**
     * Looks that make vanilla place this state. Empty means the click face decides orientation,
     * so the crosshair can look directly at the hit.
     */
    static List<RotationManager.Look> placementLooks(BlockState state, Vec3 eyes, Vec3 point) {
        Block block = state.getBlock();
        if (block instanceof PistonBaseBlock || block instanceof ObserverBlock || block instanceof DispenserBlock
            || block instanceof CommandBlock) {
            if (!state.hasProperty(BlockStateProperties.FACING)) return List.of();
            Direction facing = state.getValue(BlockStateProperties.FACING);
            float yaw = yawToward(eyes, point);
            // The front face points at the player. Pitch stays outside the 45° threshold for up/down,
            // and stays at 0 for horizontal so a downward glance cannot flip the block upward.
            if (facing == Direction.UP) return List.of(new RotationManager.Look(yaw, 90), new RotationManager.Look(yaw, 70), new RotationManager.Look(yaw, 55));
            if (facing == Direction.DOWN) return List.of(new RotationManager.Look(yaw, -90), new RotationManager.Look(yaw, -70), new RotationManager.Look(yaw, -55));
            return List.of(new RotationManager.Look(yawLooking(facing.getOpposite()), 0));
        }
        Direction horizontal = horizontalOf(state);
        if (horizontal == null) return List.of();
        boolean toward = block instanceof ChestBlock || block instanceof AbstractFurnaceBlock
            || block instanceof CrafterBlock || block instanceof CarvedPumpkinBlock
            || block instanceof LecternBlock || block instanceof FenceGateBlock || block instanceof TrapDoorBlock;
        boolean away = block instanceof DiodeBlock || block instanceof StairBlock;
        if (!toward && !away) return List.of();
        // Chests and trapdoors face the player. Repeater arrows and stair fronts point the way the player looks.
        float yaw = yawLooking(toward ? horizontal.getOpposite() : horizontal);
        return horizontalPitches(state, eyes, point, yaw);
    }

    /** Upper-half clicks for top slabs, stairs, and trapdoors. Lower-half clicks for the bottom ones. */
    static boolean hitHalfOk(BlockState state, BlockPos pos, BlockHitResult hit) {
        Boolean top = topHalf(state);
        if (top == null) return true;
        Direction face = hit.getDirection();
        if (face == Direction.UP) return !top;
        if (face == Direction.DOWN) return top;
        double local = hit.getLocation().y - pos.getY();
        return top ? local > 0.5 : local < 0.5;
    }

    private static List<RotationManager.Look> horizontalPitches(BlockState state, Vec3 eyes, Vec3 point, float yaw) {
        float aimed = pitchAlong(eyes, point, yaw);
        Boolean top = topHalf(state);
        if (top == null) return List.of(new RotationManager.Look(yaw, aimed), new RotationManager.Look(yaw, 0));
        float biased = Math.clamp(aimed + (top ? 18.0F : -18.0F), -40.0F, 40.0F);
        return List.of(new RotationManager.Look(yaw, biased), new RotationManager.Look(yaw, aimed),
            new RotationManager.Look(yaw, top ? 24.0F : -12.0F));
    }

    private static Boolean topHalf(BlockState state) {
        if (state.getBlock() instanceof SlabBlock) {
            SlabType type = state.getValue(SlabBlock.TYPE);
            if (type == SlabType.DOUBLE) return null;
            return type == SlabType.TOP;
        }
        if (state.hasProperty(BlockStateProperties.HALF)) return state.getValue(BlockStateProperties.HALF) == Half.TOP;
        return null;
    }

    private static Direction horizontalOf(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (!state.hasProperty(BlockStateProperties.FACING)) return null;
        Direction facing = state.getValue(BlockStateProperties.FACING);
        return facing.getAxis().isHorizontal() ? facing : null;
    }

    /** South is 0, west is 90, north is 180, east is -90. */
    private static float yawLooking(Direction direction) {
        return switch (direction) {
            case SOUTH -> 0.0F;
            case WEST -> 90.0F;
            case NORTH -> 180.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
    }

    private static float yawToward(Vec3 eyes, Vec3 point) {
        return (float) Math.toDegrees(Math.atan2(point.z - eyes.z, point.x - eyes.x)) - 90.0F;
    }

    private static float pitchAlong(Vec3 eyes, Vec3 point, float yaw) {
        double radians = Math.toRadians(yaw);
        double lookX = -Math.sin(radians);
        double lookZ = Math.cos(radians);
        Vec3 delta = point.subtract(eyes);
        double horizontal = delta.x * lookX + delta.z * lookZ;
        if (horizontal < 0.2) horizontal = 0.2;
        return (float) Math.clamp(-Math.toDegrees(Math.atan2(delta.y, horizontal)), -40.0, 40.0);
    }

    static boolean canClick(ClientLevel level, PlacementPlanner.Target target, BlockHitResult hit, boolean sneak) {
        if (!acceptsFace(target.state(), hit.getDirection())) return false;
        if (!doubleChest(target.placed())) return sneak;
        if (sneak) {
            Direction towardPartner = ChestBlock.getConnectedDirection(target.placed());
            return hit.getDirection() == towardPartner.getOpposite()
                && hit.getBlockPos().equals(target.pos().relative(towardPartner));
        }
        // Vanilla can auto-merge from an ordinary support. Never unsneak on an interactive support.
        return level.getBlockState(hit.getBlockPos()).getBlock().getClass() == Block.class;
    }
}
