package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * AUTISM Client's kill-aura rotation stream (GPL-3.0): GCD-stepped human turns, wind-down back to
 * the camera, and a current yaw/pitch the silent-aim mixin can send in movement packets.
 */
public final class KillAuraRotations {
    public static final float TURN_SPEED = 72.0F;
    public static final float WIND_DOWN_MAX_STEP = 37.0F;
    public static final float RESET_THRESHOLD = 2.0F;
    public static final int TICKS_UNTIL_RESET = 5;
    private static final int WIND_DOWN_MAX_TICKS = 27;
    private static final double FALLBACK_GCD = 0.15;
    private static final double PITCH_LIMIT = 89.9;

    public record Rotation(float yaw, float pitch) {
    }

    private static final Channel MAIN = new Channel();
    private static final Channel UTILITY = new Channel();

    private KillAuraRotations() {
    }

    public static void setTarget(Rotation rotation) {
        aim(MAIN, rotation);
    }

    public static void beginWindDown() {
        release(MAIN);
    }

    public static boolean hasCurrentRotation() {
        return MAIN.current != null;
    }

    public static boolean isWindingDown() {
        return MAIN.windingDown && MAIN.current != null;
    }

    public static Rotation getCurrentRotation() {
        return MAIN.current;
    }

    public static void reset() {
        clear(MAIN);
    }

    /** A second turn stream for pearl catch and insta charge. Kill Aura keeps {@link #MAIN}. */
    public static void setUtilityTarget(Rotation rotation) {
        aim(UTILITY, rotation);
    }

    public static void beginUtilityWindDown() {
        release(UTILITY);
    }

    public static Rotation getUtilityRotation() {
        return UTILITY.current;
    }

    public static void updateUtility(LocalPlayer player, float maxYawStep, float maxPitchStep) {
        stepChannel(UTILITY, player, maxYawStep, maxPitchStep, false);
    }

    /** Same GCD stream, paced so a straight up or down look finishes in one tick. */
    public static void rushUtility(LocalPlayer player) {
        stepChannel(UTILITY, player, 180.0F, 180.0F, true);
    }

    public static void resetUtility() {
        clear(UTILITY);
    }

    public static Rotation playerRotation(LocalPlayer player) {
        return new Rotation(player.getYRot(), player.getXRot());
    }

    public static Rotation lookingAt(Vec3 point, Vec3 from) {
        Vec3 diff = point.subtract(from);
        double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(diff.y, horiz));
        return new Rotation(Mth.wrapDegrees(yaw), Mth.clamp(Mth.wrapDegrees(pitch), -90.0F, 90.0F));
    }

    public static float rotationAngleTo(Rotation a, Rotation b) {
        Vec3 first = Vec3.directionFromRotation(a.pitch(), a.yaw());
        Vec3 second = Vec3.directionFromRotation(b.pitch(), b.yaw());
        return (float) Math.toDegrees(Math.acos(Mth.clamp(first.dot(second), -1.0, 1.0)));
    }

    public static float angleDifference(float targetYaw, float currentYaw) {
        return Mth.wrapDegrees(targetYaw - currentYaw);
    }

    public static double mouseGcd() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.options == null) {
            return FALLBACK_GCD;
        }
        double f = client.options.sensitivity().get() * 0.6 + 0.2;
        return f * f * f * 8.0 * 0.15;
    }

    public static void update(LocalPlayer player, float maxYawStep, float maxPitchStep) {
        stepChannel(MAIN, player, maxYawStep, maxPitchStep, false);
    }

    private static void aim(Channel channel, Rotation rotation) {
        channel.target = rotation;
        channel.resetTicks = TICKS_UNTIL_RESET;
        channel.windingDown = false;
    }

    private static void release(Channel channel) {
        channel.target = null;
        channel.resetTicks = 0;
        channel.windingDown = channel.current != null;
    }

    private static void clear(Channel channel) {
        channel.current = null;
        channel.target = null;
        channel.resetTicks = 0;
        channel.windDownTicks = 0;
        channel.windingDown = false;
        channel.stream.initialized = false;
    }

    private static void stepChannel(Channel channel, LocalPlayer player, float maxYawStep, float maxPitchStep,
                                    boolean rush) {
        if (player == null) {
            clear(channel);
            return;
        }
        Rotation camera = playerRotation(player);
        if (channel.target == null || channel.resetTicks <= 0) {
            channel.target = null;
            if (channel.current == null) {
                channel.windDownTicks = 0;
                channel.windingDown = false;
                return;
            }
            if (channel.windDownTicks <= 0) {
                channel.windDownTicks = WIND_DOWN_MAX_TICKS;
            }
            Rotation next = step(channel.stream, camera, WIND_DOWN_MAX_STEP, WIND_DOWN_MAX_STEP, mouseGcd(), false);
            channel.windDownTicks--;
            if (rotationAngleTo(next, camera) <= RESET_THRESHOLD || channel.windDownTicks <= 0) {
                channel.current = null;
                channel.windDownTicks = 0;
                channel.windingDown = false;
                channel.stream.initialized = false;
            } else {
                channel.current = next;
            }
            return;
        }
        if (!channel.stream.initialized) {
            seed(channel.stream, channel.current != null ? channel.current : camera);
        }
        channel.current = step(channel.stream, channel.target, maxYawStep, maxPitchStep, mouseGcd(), rush);
        channel.resetTicks--;
    }

    private static void seed(Stream stream, Rotation from) {
        stream.yawAcc = from.yaw();
        stream.pitchAcc = from.pitch();
        stream.lastStepYaw = 0.0;
        stream.lastStepPitch = 0.0;
        stream.lastKYaw = 0;
        stream.lastKPitch = 0;
        stream.peak = 0.85;
        stream.ease = 0.7;
        stream.accel = 12.0;
        stream.offYaw = 0.0;
        stream.offPitch = 0.0;
        stream.goalYaw = from.yaw();
        stream.goalPitch = from.pitch();
        stream.initialized = true;
        stream.random = new Random();
    }

    private static Rotation step(Stream stream, Rotation goal, float maxYawStep, float maxPitchStep, double gcd,
                                 boolean rush) {
        if (!stream.initialized) {
            seed(stream, goal);
            return new Rotation((float) stream.yawAcc, (float) stream.pitchAcc);
        }
        double g = gcd > 0.0 ? gcd : FALLBACK_GCD;
        if (rush) {
            stream.peak = 1.0;
            stream.ease = 1.0;
            stream.accel = Math.max(maxYawStep, maxPitchStep);
            stream.offYaw = 0.0;
            stream.offPitch = 0.0;
        } else if (Math.max(Math.abs(wrap(goal.yaw() - stream.goalYaw)), Math.abs(goal.pitch() - stream.goalPitch)) > 4.0) {
            stream.peak = 0.70 + 0.30 * stream.random.nextDouble();
            stream.ease = 0.55 + 0.35 * stream.random.nextDouble();
            stream.accel = 8.0 + 10.0 * stream.random.nextDouble();
            stream.offYaw = (0.75 + 1.25 * stream.random.nextDouble()) * (stream.random.nextBoolean() ? 1 : -1);
            stream.offPitch = (0.75 + 1.25 * stream.random.nextDouble()) * (stream.random.nextBoolean() ? 1 : -1);
        }
        stream.goalYaw = goal.yaw();
        stream.goalPitch = goal.pitch();
        double remainingYaw = wrap(goal.yaw() + stream.offYaw - stream.yawAcc);
        double remainingPitch = clampPitch(goal.pitch() + stream.offPitch) - stream.pitchAcc;
        int kYaw = axisStep(remainingYaw, maxYawStep, g, stream.lastStepYaw, stream.lastKYaw, stream);
        int kPitch = axisStep(remainingPitch, maxPitchStep, g, stream.lastStepPitch, stream.lastKPitch, stream);
        stream.yawAcc += kYaw * g;
        stream.pitchAcc = clampPitch(stream.pitchAcc + kPitch * g);
        stream.lastStepYaw = Math.abs(kYaw * g);
        stream.lastStepPitch = Math.abs(kPitch * g);
        stream.lastKYaw = kYaw;
        stream.lastKPitch = kPitch;
        return new Rotation((float) stream.yawAcc, (float) stream.pitchAcc);
    }

    private static int axisStep(double remaining, float cap, double gcd, double lastStep, int lastK, Stream stream) {
        double abs = Math.abs(remaining);
        int direction = remaining > 0.0 ? 1 : remaining < 0.0 ? -1 : 0;
        double ramp = lastStep + stream.accel;
        double desired = abs <= 3.0 ? abs : Math.min(Math.min(abs * stream.ease, cap * stream.peak), ramp);
        int k = direction * (int) Math.round(desired / gcd);
        if (direction != 0 && (k == 0 || Integer.signum(k) != direction)) {
            k = direction;
        }
        while (k != 0 && !valid(k, remaining, cap, gcd, ramp, direction)) {
            k -= Integer.signum(k);
        }
        if (k == lastK && Math.abs(k * gcd) > 1.25 && stream.random.nextBoolean()) {
            int nudge = stream.random.nextBoolean() ? 1 : -1;
            if (valid(k + nudge, remaining, cap, gcd, ramp, direction)) {
                k += nudge;
            }
        }
        return k;
    }

    private static boolean valid(int k, double remaining, float cap, double gcd, double ramp, int direction) {
        double delta = Math.abs(k * gcd);
        if (delta > cap || delta > Math.abs(remaining) + gcd + 1.0E-9 || delta > ramp + 1.0E-9) {
            return false;
        }
        return Math.abs(remaining) <= 0.5 || k != 0 && Integer.signum(k) == direction;
    }

    private static double wrap(double degrees) {
        double wrapped = degrees % 360.0;
        if (wrapped >= 180.0) {
            wrapped -= 360.0;
        }
        if (wrapped < -180.0) {
            wrapped += 360.0;
        }
        return wrapped;
    }

    private static double clampPitch(double pitch) {
        return Math.max(-PITCH_LIMIT, Math.min(PITCH_LIMIT, pitch));
    }

    private static final class Channel {
        private final Stream stream = new Stream();
        private Rotation current;
        private Rotation target;
        private int resetTicks;
        private int windDownTicks;
        private boolean windingDown;
    }

    private static final class Stream {
        private Random random = new Random();
        private boolean initialized;
        private double yawAcc;
        private double pitchAcc;
        private double lastStepYaw;
        private double lastStepPitch;
        private int lastKYaw;
        private int lastKPitch;
        private double peak;
        private double ease;
        private double accel;
        private double offYaw;
        private double offPitch;
        private double goalYaw;
        private double goalPitch;
    }
}
