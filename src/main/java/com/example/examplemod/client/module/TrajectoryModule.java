package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Draws the path and landing spot of a throwable held in the main hand. */
public final class TrajectoryModule extends Module {
    private static final int LINE = 0xFF73DDEC;
    private static final int MARKER = 0xFFFFC96F;

    private List<Vec3> cachedPoints;
    private Object cachedLevel;
    private long cachedTime;
    private double cachedSpeed;
    private double cachedGravity;
    private Vec3 cachedEye;
    private Vec3 cachedLook;

    public TrajectoryModule() {
        super("TRAJECTORY", -1, Category.COMBAT);
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.player == null || client.level == null || client.gui.screen() != null) {
            return;
        }
        double[] motion = motion(client.player.getMainHandItem().getItem().getDescriptionId());
        if (motion == null) {
            return;
        }
        // The simulation is up to 160 ray casts. While nothing changed (still mouse, same tick) reuse it.
        Vec3 eye = client.player.getEyePosition();
        Vec3 look = client.player.getLookAngle();
        long gameTime = client.level.getGameTime();
        List<Vec3> points;
        if (this.cachedPoints != null && this.cachedLevel == client.level && this.cachedTime == gameTime
            && this.cachedSpeed == motion[0] && this.cachedGravity == motion[1]
            && eye.equals(this.cachedEye) && look.equals(this.cachedLook)) {
            points = this.cachedPoints;
        } else {
            points = this.simulate(client, motion[0], motion[1]);
            this.cachedPoints = points;
            this.cachedLevel = client.level;
            this.cachedTime = gameTime;
            this.cachedSpeed = motion[0];
            this.cachedGravity = motion[1];
            this.cachedEye = eye;
            this.cachedLook = look;
        }
        if (points.size() < 2) {
            return;
        }
        for (int index = 1; index < points.size(); index++) {
            Gizmos.line(points.get(index - 1), points.get(index), LINE, 2.0F).setAlwaysOnTop();
        }
        Vec3 end = points.get(points.size() - 1);
        Gizmos.cuboid(new AABB(end.x - 0.12, end.y - 0.12, end.z - 0.12, end.x + 0.12, end.y + 0.12, end.z + 0.12),
            GizmoStyle.fill(MARKER)).setAlwaysOnTop();
    }

    private List<Vec3> simulate(Minecraft client, double speed, double gravity) {
        List<Vec3> points = new ArrayList<>();
        Vec3 position = client.player.getEyePosition();
        Vec3 velocity = client.player.getLookAngle().scale(speed);
        points.add(position);
        for (int tick = 0; tick < 160; tick++) {
            Vec3 next = position.add(velocity);
            BlockHitResult hit = client.level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, client.player));
            if (hit.getType() != HitResult.Type.MISS) {
                points.add(hit.getLocation());
                break;
            }
            points.add(next);
            position = next;
            velocity = velocity.scale(0.99).add(0.0, -gravity, 0.0);
            if (position.y < client.level.getMinY()) {
                break;
            }
        }
        return points;
    }

    private static double[] motion(String description) {
        if (description == null) {
            return null;
        }
        if (description.contains("ender_pearl") || description.contains("snowball") || description.contains("egg")) {
            return new double[] {1.5, 0.03};
        }
        if (description.contains("splash_potion") || description.contains("lingering_potion")) {
            return new double[] {0.5, 0.05};
        }
        if (description.contains("experience_bottle")) {
            return new double[] {0.7, 0.07};
        }
        if (description.contains("trident")) {
            return new double[] {2.5, 0.05};
        }
        if (description.contains("wind_charge")) {
            return new double[] {1.5, 0.0};
        }
        return null;
    }
}
