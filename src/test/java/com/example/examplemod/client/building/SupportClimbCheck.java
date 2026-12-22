package com.example.examplemod.client.building;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static com.example.examplemod.client.building.MovementController.*;

/** Exercise the actual route search and input decisions against deterministic voxel collisions. */
final class SupportClimbCheck {
    private static final AABB BODY = new AABB(-0.3, 0, -0.3, 0.3, 1.8, 0.3);

    private static final class Room implements FarmPathfinder.CollisionSpace {
        final List<VoxelShape> blocks = new ArrayList<>();

        @Override public boolean loadedWithinBorder(AABB box) { return true; }
        @Override public boolean farmland(BlockPos pos) { return false; }
        @Override public Iterable<VoxelShape> collisions(AABB box) { return blocks; }
        @Override public boolean clear(AABB box) {
            AABB inside = box.deflate(FarmPathfinder.EPS);
            return blocks.stream().noneMatch(shape -> shape.bounds().intersects(inside));
        }
    }

    private SupportClimbCheck() {}

    static void run() {
        Room room = new Room();
        var terrain = new FarmPathfinder.Terrain(room, BODY, null);
        Vec3 start = new Vec3(0.5, 0, 0.5), step = new Vec3(1.5, 1, 0.5);
        room.blocks.add(Shapes.box(-3, -1, -3, 4, 0, 4));
        expect(terrain.canJumpToStep(start, step), "possible step before placement");
        expect(steer(terrain, start, Vec3.ZERO, -90, true, false, step, 0.18).keys() == SNEAK,
            "wait for solid footing");
        room.blocks.add(Shapes.box(0, 2, 0, 1, 3, 1));
        expect(!terrain.canJumpToStep(start, step), "blocked departure despite an open landing");
        room.blocks.removeLast();
        room.blocks.add(Shapes.box(0, 3, 0, 2, 4, 1));
        expect(terrain.canJumpToStep(start, step), "ordinary low ceiling still permits a clipped jump");
        room.blocks.removeLast();

        room.blocks.add(Shapes.box(1, 0, 0, 2, 1, 1));
        expect(FarmPathfinder.find(terrain, start, List.of(step), null).equals(List.of(step)), "direct step");
        var alternate = FarmPathfinder.find(terrain, start, List.of(step), step);
        expect(alternate.size() > 1 && !alternate.getFirst().equals(step) && alternate.getLast().equals(step),
            "a stalled final jump retries from a different block");
        expect(steer(terrain, start, Vec3.ZERO, -90, true, false, step, 0.18).keys() == (FORWARD | JUMP),
            "ordinary jump moves toward the support");
        expect(steer(terrain, start, Vec3.ZERO, 0, true, false, step, 0.18).keys() == (LEFT | JUMP),
            "steer correctly while camera turns");
        expect(steer(terrain, start.add(0.2, 0.75, 0), Vec3.ZERO, -90, false, true, step, 0.18).keys() == FORWARD,
            "keep steering through the ascent without re-triggering jump");
        expect(!arrived(step, false, step, 0.18) && !arrived(start, true, step, 0.18), "air or lower floor is not arrival");
        expect(arrived(step, true, step, 0.18) && steer(terrain, step, Vec3.ZERO, -90, true, false, step, 0.18).keys() == 0,
            "land, center and release movement");
        room.blocks.clear();
        Vec3 chest = start.add(0, 0.875, 0), upper = step.add(0, 1, 0);
        room.blocks.add(Shapes.box(0.0625, 0, 0.0625, 0.9375, 0.875, 0.9375));
        room.blocks.add(Shapes.box(1, 1, 0, 2, 2, 1));
        expect(FarmPathfinder.find(terrain, chest, List.of(upper), null).equals(List.of(upper)), "chest to full block");
        expect(steer(terrain, chest, Vec3.ZERO, -90, true, true, upper, 0.18).keys() == (FORWARD | JUMP),
            "launch from chest rim");
        room.blocks.removeLast();
        expect(steer(terrain, chest, Vec3.ZERO, -90, true, false, upper, 0.18).keys() == SNEAK,
            "cancel if supporting block disappears");
        System.out.println("Support routing, jump inputs, clearance and landing checks passed.");
    }

    private static void expect(boolean result, String description) {
        if (!result) throw new AssertionError(description);
    }
}
