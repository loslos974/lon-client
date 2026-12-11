package com.example.examplemod.client.building;

import com.example.examplemod.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Short-range, camera-relative steering using the vanilla movement bindings. */
public final class MovementController {
    private static final int FORWARD = 1, BACK = 2, LEFT = 4, RIGHT = 8, JUMP = 16, SNEAK = 32;
    private static final double LANDING_Y_TOLERANCE = 0.035;
    private static final int[] DIRECTIONS = {
        FORWARD, FORWARD | LEFT, LEFT, BACK | LEFT, BACK, BACK | RIGHT, RIGHT, FORWARD | RIGHT
    };
    private final KeyMapping[] changed = new KeyMapping[6];
    private int changedCount;
    private boolean syntheticSneak;

    public record Drive(int keys) {}

    public static Drive jump() { return new Drive(JUMP); }

    /** A passing jump arc or an adjacent rim is not a completed waypoint. */
    public static boolean arrived(LocalPlayer player, Vec3 point, double radius) {
        return point != null && player.onGround() && Math.abs(point.y - player.getY()) <= LANDING_Y_TOLERANCE
            && Math.hypot(point.x - player.getX(), point.z - player.getZ()) <= radius;
    }

    /** Follow a collision-checked adjacent waypoint. Never detour off the planned footing. */
    public static Drive followWaypoint(LocalPlayer player, Vec3 destination, BlockPos avoid, double stopDistance) {
        if (destination == null || !destination.isFinite()) return new Drive(SNEAK);
        Vec3 feet = player.position();
        double dx = destination.x - feet.x, dz = destination.z - feet.z;
        double distance = Math.hypot(dx, dz);
        double rise = destination.y - feet.y;
        if (distance > 1.75 || rise > FarmPathfinder.MAX_STEP + FarmPathfinder.EPS
            || rise < -FarmPathfinder.MAX_DROP - FarmPathfinder.EPS) return new Drive(SNEAK);
        var terrain = new FarmPathfinder.Terrain(player, avoid);
        // The route stores real landing heights. If the step disappeared, never substitute a lower floor.
        if (terrain.resolve(destination, FarmPathfinder.EPS) == null) return new Drive(SNEAK);
        if (arrived(player, destination, stopDistance)) return new Drive(0);
        boolean grounded = player.onGround();
        var edge = grounded ? terrain.edge(feet, destination) : FarmPathfinder.Edge.WALK;
        if (edge == FarmPathfinder.Edge.BLOCKED) return new Drive(SNEAK);
        // Approach from an off-center start before launching. At the side of a full block
        // the player's center is ~0.8 from the destination, not at a fixed waypoint radius.
        boolean jump = edge == FarmPathfinder.Edge.JUMP && (distance <= 1.0 || player.horizontalCollision);
        double arrival = Math.abs(rise) > LANDING_Y_TOLERANCE ? Math.min(stopDistance, 0.035) : stopDistance;
        if (distance <= arrival) return new Drive(jump ? JUMP : 0);
        Vec3 velocity = player.getDeltaMovement();
        double approachSpeed = (velocity.x * dx + velocity.z * dz) / distance;
        // Don't cut horizontal input at the riser. Brake on approach to the landing center,
        // especially in air, where releasing a direction leaves more residual momentum.
        if (!jump && Math.abs(rise) < 0.30 && approachSpeed > 0.055
            && distance - arrival < approachSpeed * (grounded ? 1.7 : 2.6)) return new Drive(0);
        double yaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
        int octant = Math.floorMod((int) Math.round((player.getYRot() - yaw) / 45.0), 8);
        Vec3 step = Vec3.directionFromRotation(0, player.getYRot() - 45.0F * octant).scale(Math.min(0.35, distance));
        if (!terrain.safeSteer(feet, feet.add(step), destination, grounded)) return new Drive(SNEAK);
        // A 0.6-wide player only has a narrow centered area in which to settle into a hopper.
        // Slow the final correction with ordinary sneak; don't sneak over a full-block drop.
        boolean centerPocket = grounded && distance < 0.45 && rise < -LANDING_Y_TOLERANCE && rise >= -0.5;
        return new Drive(DIRECTIONS[octant] | (jump ? JUMP : 0) | (centerPocket ? SNEAK : 0));
    }

    public static boolean canStand(LocalPlayer player, BlockPos avoid, Vec3 feet) {
        return FarmPathfinder.resolveStand(player, avoid, feet) != null;
    }

    public static boolean manualMovement(Minecraft client) {
        var options = client.options;
        return options.keyUp.isDown() || options.keyDown.isDown() || options.keyLeft.isDown()
            || options.keyRight.isDown() || options.keyJump.isDown();
    }

    public void beginKeys(Minecraft client, Drive drive, boolean precisionSneak) {
        this.endKeys();
        var options = client.options;
        // Let the player take over as soon as they press a movement key.
        if (manualMovement(client) || (!precisionSneak && options.keyShift.isDown())) return;
        int keys = drive.keys | (precisionSneak ? SNEAK : 0);
        this.press(options.keyUp, keys, FORWARD);
        this.press(options.keyDown, keys, BACK);
        this.press(options.keyLeft, keys, LEFT);
        this.press(options.keyRight, keys, RIGHT);
        this.press(options.keyJump, keys, JUMP);
        this.syntheticSneak = this.press(options.keyShift, keys, SNEAK);
    }

    private boolean press(KeyMapping mapping, int keys, int mask) {
        if ((keys & mask) == 0 || mapping.isDown()) return false;
        // Write the held state directly; ToggleKeyMapping#setDown would flip toggle-sneak.
        ((KeyMappingAccessor) mapping).tripleT$setHeld(true);
        this.changed[this.changedCount++] = mapping;
        return true;
    }

    public boolean endKeys() {
        boolean sneak = this.syntheticSneak;
        this.syntheticSneak = false;
        while (this.changedCount > 0) {
            int index = --this.changedCount;
            ((KeyMappingAccessor) this.changed[index]).tripleT$setHeld(false);
            this.changed[index] = null;
        }
        return sneak;
    }
}
