package com.example.examplemod.client.building;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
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
        return actual == wanted;
    }

    static BlockState expected(ClientLevel level, SchematicView source, BlockPos pos, BlockState wanted) {
        if (wanted.getBlock() instanceof HopperBlock) {
            BlockPos output = pos.relative(wanted.getValue(HopperBlock.FACING));
            if (!level.hasChunkAt(output)) return null;
            BlockState plannedOutput = source.schematicAt(output);
            // Install the receiving container (including both halves of a double chest) first.
            if (plannedOutput != null && !plannedOutput.isAir()
                && !PlacementPlanner.matchesPlacementState(level.getBlockState(output), plannedOutput)) return null;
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
        } else if ((wanted.getBlock() instanceof DiodeBlock || wanted.getBlock() instanceof RedStoneWireBlock
            || wanted.getBlock() instanceof RedstoneTorchBlock) && !wanted.canSurvive(level, pos)) {
            // These need a permanent mounting surface. A side click or a temporary leaf
            // underneath won't leave a working circuit once scaffolding is removed.
            return null;
        }
        return wanted;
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
        if (!(wanted.getBlock() instanceof HopperBlock)) return true;
        Direction output = wanted.getValue(HopperBlock.FACING);
        return output == Direction.DOWN ? face.getAxis() == Direction.Axis.Y : face == output.getOpposite();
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
