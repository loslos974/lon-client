package com.example.examplemod.client.building;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Frame-rate independent look controller; it never sends packets itself. */
public final class RotationManager {
    public record Look(float yaw, float pitch) {
        public Vec3 direction() {
            return Vec3.directionFromRotation(this.pitch, this.yaw);
        }

        public boolean within(Look other, double degrees) {
            return this.direction().dot(other.direction()) >= Math.cos(Math.toRadians(degrees));
        }
    }

    private final Axis yaw = new Axis();
    private final Axis pitch = new Axis();
    private long lastFrame;
    private long nextNoise;
    private float yawNoise;
    private float pitchNoise;
    private float yawNoiseGoal;
    private float pitchNoiseGoal;
    private Look current;

    public static Look of(LocalPlayer player) {
        return new Look(player.getYRot(), player.getXRot());
    }

    public static Look toward(Vec3 eyes, Vec3 point) {
        Vec3 delta = point.subtract(eyes);
        float yaw = (float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)));
        return new Look(yaw, pitch);
    }

    public Look advance(Look initial, Look goal, float maxSpeed, long now) {
        if (this.current == null) {
            this.current = initial;
            this.yaw.set(initial.yaw);
            this.pitch.set(initial.pitch);
            this.lastFrame = now;
            return initial;
        }

        float dt = Math.clamp((now - this.lastFrame) * 1.0e-9F, 0.0F, 0.05F);
        this.lastFrame = now;
        if (now >= this.nextNoise) {
            var random = ThreadLocalRandom.current();
            this.nextNoise = now + random.nextLong(85_000_000L, 160_000_000L);
            this.yawNoiseGoal = random.nextFloat(-0.18F, 0.18F);
            this.pitchNoiseGoal = random.nextFloat(-0.12F, 0.12F);
        }
        float noiseBlend = (float) -Math.expm1(-12.0F * dt);
        this.yawNoise += (this.yawNoiseGoal - this.yawNoise) * noiseBlend;
        this.pitchNoise += (this.pitchNoiseGoal - this.pitchNoise) * noiseBlend;
        float yawError = Mth.wrapDegrees(goal.yaw - this.yaw.position);
        float pitchError = goal.pitch - this.pitch.position;
        // Let the noise fade to zero as the controller settles onto the actual hit point.
        float jitter = Math.clamp(((float) Math.hypot(yawError, pitchError) - 0.5F) / 10.0F, 0.0F, 1.0F);
        this.yaw.advance(yawError + this.yawNoise * jitter, maxSpeed, dt);
        this.pitch.advance(pitchError + this.pitchNoise * jitter, maxSpeed, dt);
        this.pitch.position = Math.clamp(this.pitch.position, -90.0F, 90.0F);
        this.current = new Look(this.yaw.position, this.pitch.position);
        return this.current;
    }

    public void reset() {
        this.current = null;
        this.nextNoise = 0;
        this.yawNoise = this.pitchNoise = this.yawNoiseGoal = this.pitchNoiseGoal = 0.0F;
    }

    /** Vanilla block-item prediction needs the same aim as the interaction packet. */
    public static <T> T withLook(LocalPlayer player, Look look, Supplier<T> action) {
        Look camera = of(player);
        try {
            player.setYRot(look.yaw);
            player.setXRot(look.pitch);
            return action.get();
        } finally {
            player.setYRot(camera.yaw);
            player.setXRot(camera.pitch);
        }
    }

    private static final class Axis {
        private float position;
        private float velocity;

        private void set(float angle) {
            this.position = angle;
            this.velocity = 0.0F;
        }

        private void advance(float error, float maxSpeed, float dt) {
            float acceleration = maxSpeed * 5.0F;
            float desired = Math.clamp(error * 11.0F, -maxSpeed, maxSpeed);
            this.velocity += Math.clamp(desired - this.velocity, -acceleration * dt, acceleration * dt);
            float step = this.velocity * dt;
            if (Math.abs(error) < 0.005F || (step * error > 0.0F && Math.abs(step) >= Math.abs(error))) {
                this.position += error;
                this.velocity = 0.0F;
            } else {
                this.position += step;
            }
        }
    }
}
