package com.example.examplemod.client.building;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.ComparatorMode;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** Registry-only regression checks; never opens a game window, world, or connection. */
public final class FarmStatesCheck {
    public static void main(String[] args) {
        try {
            runChecks();
            System.out.println("Farm state and stuck-timer checks passed.");
        } finally {
            net.minecraft.util.Util.shutdownExecutors();
            net.minecraft.util.Util.shutdownTimeSource();
        }
    }

    private static void runChecks() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        SupportClimbCheck.run();
        LayerProgressCheck.run();

        check(FarmPathfinder.reachableRise(0.875, 2), "jump from the top of a chest onto a full support");
        check(!FarmPathfinder.reachableRise(0.5, 2), "reject a step above normal jump height");
        check(!FarmPathfinder.reachableRise(4, 1), "avoid a three-block drop");
        var feet = new Vec3(0.5, 0, 0.5);
        var landing = new Vec3(1.5, 1, 0.5);
        check(SupportClimb.usefulLanding(feet, landing, new BlockPos(2, 3, 0)), "use a confirmed bridge for higher work");
        check(!SupportClimb.usefulLanding(feet, landing, new BlockPos(2, 0, 0)), "stay down for flat storage rows");
        check(!SupportClimb.usefulLanding(feet, landing, new BlockPos(1, 2, 0)), "avoid occupying the target");
        check(!SupportClimb.usefulLanding(landing, landing, new BlockPos(2, 4, 0)), "never repeat a completed jump");

        var repeater = Blocks.REPEATER.defaultBlockState();
        var delay = repeater.setValue(RepeaterBlock.DELAY, 4);
        check(PlacementPlanner.matchesPlacementState(repeater, delay), "accept a newly placed delay-1 repeater");
        check(!PlacementPlanner.matchesState(repeater, delay), "require click adjustment before layer completion");
        check(PlacementPlanner.matchesState(delay.setValue(RepeaterBlock.LOCKED, true).setValue(RepeaterBlock.POWERED, true), delay),
            "let neighbors control repeater power/lock");
        check(!PlacementPlanner.matchesPlacementState(delay.setValue(RepeaterBlock.FACING,
            delay.getValue(RepeaterBlock.FACING).getOpposite()), delay), "never accept backwards repeaters");
        var comparator = Blocks.COMPARATOR.defaultBlockState();
        var subtract = comparator.setValue(ComparatorBlock.MODE, ComparatorMode.SUBTRACT);
        check(PlacementPlanner.matchesPlacementState(comparator, subtract) && !PlacementPlanner.matchesState(comparator, subtract),
            "distinguish placing and configuring comparators");
        var composter = Blocks.COMPOSTER.defaultBlockState();
        check(PlacementPlanner.matchesState(composter, composter.setValue(ComposterBlock.LEVEL, 8)), "ignore composter fill");
        var dust = Blocks.REDSTONE_WIRE.defaultBlockState();
        check(PlacementPlanner.matchesState(dust, dust.setValue(RedStoneWireBlock.NORTH, RedstoneSide.UP)
            .setValue(RedStoneWireBlock.POWER, 15)), "do not block the layer waiting for upper dust");
        var hopper = Blocks.HOPPER.defaultBlockState();
        check(!PlacementPlanner.matchesState(hopper, hopper.setValue(HopperBlock.FACING, Direction.WEST)), "keep hopper output strict");
        var leaf = Blocks.OAK_LEAVES.defaultBlockState();
        check(PlacementPlanner.matchesState(leaf, leaf.setValue(LeavesBlock.PERSISTENT, !leaf.getValue(LeavesBlock.PERSISTENT))),
            "recognize a player-placed leaf");
        check(!PlacementPlanner.matchesState(leaf, Blocks.BIRCH_LEAVES.defaultBlockState()), "do not claim a different leaf species");
        var timer = new BuildDemand.Timer();
        for (int i = 0; i < 1000; i++) check(!timer.expired(false, 45), "no alarm on a finished slice");
        for (int i = 1; i < 900; i++) check(!timer.expired(true, 45), "no early alarm");
        timer.progress(); // A confirmed schematic block, unlike a support or another repath.
        for (int i = 1; i < 900; i++) check(!timer.expired(true, 45), "reset after confirmed work");
        check(timer.expired(true, 45), "stuck for exactly 45 seconds");
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
