package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import java.util.function.Predicate;

/** Visible mouse assistance. Acquire once per game tick and follow the chosen point between ticks. */
final class AimTracker {
    record Settings(double range, float yawFov, float pitchFov, float yawSpeed, float pitchSpeed,
                    int priority, int point, boolean retain) {}
    record Turn(float yaw, float pitch) {}
    private Player locked;
    private long lastInput;
    private int lastScan = Integer.MIN_VALUE;
    private Settings previous;

    void mouse(double dx, double dy) {
        if (Math.abs(dx) + Math.abs(dy) > 0.0001) lastInput = System.nanoTime();
    }

    void reset() {
        locked = null;
        lastScan = Integer.MIN_VALUE;
        lastInput = 0;
    }

    Turn turn(Minecraft mc, Settings options, Predicate<Player> skip, double seconds, double fine) {
        if (lastInput == 0 || System.nanoTime() - lastInput > 150_000_000L) {
            reset();
            return null;
        }
        return track(mc, options, skip, seconds, fine);
    }

    Turn track(Minecraft mc, Settings options, Predicate<Player> skip, double seconds) {
        return track(mc,options,skip,seconds,1.0);
    }

    private Turn track(Minecraft mc, Settings options, Predicate<Player> skip, double seconds, double fine) {
        var self = mc.player;
        var eye = self.getEyePosition();
        if (lastScan != self.tickCount || !options.equals(previous)) {
            lastScan = self.tickCount;
            previous = options;
            Player best = null;
            double bestScore = Double.POSITIVE_INFINITY;
            for (Player other : mc.level.players()) {
                if (other == self || other.isRemoved() || !other.isAlive() || other.isSpectator()
                        || other.isCreative() || other.isSleeping() || other.isInvisible()) continue;
                double distance = other.distanceToSqr(self);
                if (distance > options.range * options.range || skip.test(other)) continue;
                var goal = point(other, eye, self.getLookAngle(), options.point);
                var aim = error(self, goal.subtract(eye));
                if (!inside(aim, options)) continue;
                double score = switch (options.priority) {
                    case 1 -> distance;
                    case 2 -> other.getHealth() + other.getAbsorptionAmount();
                    default -> Math.hypot(aim.yaw, aim.pitch);
                };
                boolean keep = options.retain && other == locked;
                if (!keep && score >= bestScore) continue;
                var hit = mc.level.clip(new ClipContext(eye, goal, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
                if (hit.getType() != HitResult.Type.MISS) continue;
                best = other;
                bestScore = score;
                if (keep) break;
            }
            locked = best;
        }
        if (locked == null || locked.level() != mc.level || locked.isRemoved() || !locked.isAlive()) return null;
        var goal = point(locked, eye, self.getLookAngle(), options.point);
        var aim = error(self, goal.subtract(eye));
        if (!inside(aim, options)) return null;
        float dt = (float)Math.clamp(seconds, 0.0, 0.05);
        double distance = Math.min(1,Math.hypot(aim.yaw,aim.pitch)/14.0);
        double speed = fine+(1-fine)*distance*distance*(3-2*distance);
        float gain = (float)-Math.expm1(-12 * dt * speed);
        return new Turn(limit(aim.yaw, gain, options.yawSpeed * dt),
                        limit(aim.pitch, gain, options.pitchSpeed * dt));
    }

    private static boolean inside(Turn error, Settings options) {
        return Math.abs(error.yaw) <= options.yawFov * .5 && Math.abs(error.pitch) <= options.pitchFov * .5;
    }

    private static float limit(float angle, float gain, float step) {
        return Math.abs(angle) < .03f ? 0 : Math.clamp(angle * gain, -step, step);
    }

    private static Turn error(Player player, Vec3 offset) {
        double yaw = Math.toDegrees(Math.atan2(-offset.x, offset.z)) - player.getYRot();
        double pitch = -Math.toDegrees(Math.atan2(offset.y, offset.horizontalDistance())) - player.getXRot();
        return new Turn((float)Math.IEEEremainder(yaw, 360), (float)pitch);
    }

    private static Vec3 point(Player player, Vec3 eye, Vec3 look, int mode) {
        var box = player.getBoundingBox();
        var center = box.getCenter();
        if (mode == 1) return center;
        if (mode == 2) return center.add(0, (box.maxY - box.minY) * .2, 0);
        // A smaller interior gives the player room to aim without pulling them to one pixel.
        var ray = eye.add(look.scale(Math.max(0, center.subtract(eye).dot(look))));
        double w = (box.maxX - box.minX) * .31;
        double h = (box.maxY - box.minY) * .31;
        double d = (box.maxZ - box.minZ) * .31;
        return new Vec3(Math.clamp(ray.x, center.x-w, center.x+w), Math.clamp(ray.y, center.y-h, center.y+h),
                        Math.clamp(ray.z, center.z-d, center.z+d));
    }
}
