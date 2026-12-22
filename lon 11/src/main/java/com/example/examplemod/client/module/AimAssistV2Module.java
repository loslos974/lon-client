package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

/** Anubis-style mouse-following aim assist, with smooth mouse deltas and five familiar controls. */
public final class AimAssistV2Module  {
    private final Module options=ModuleManager.AIM_V2;
    private long lastMouseInputAt;
    private record Rotation(float yaw,float pitch){}
    private static Rotation rotation(Vec3 at, Vec3 eyes){
        var v=at.subtract(eyes);
        return new Rotation((float)Math.toDegrees(Math.atan2(-v.x,v.z)),(float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance())));
    }
    private static float delta(float angle, float from){return net.minecraft.util.Mth.wrapDegrees(angle-from);}
    public void reset(){lastMouseInputAt=0;clear();}
    private int targetId = Integer.MIN_VALUE;
    private long previousTickNanos;

    public void tick(Minecraft client) {
        if (!options.isEnabled()) {
            return;
        }
        if (ModuleManager.AIM_ASSIST.isEnabled() || client.player == null
            || client.level == null || client.screen != null || client.mouseHandler == null
            || !client.mouseHandler.isMouseGrabbed() || ModuleManager.KILL_AURA.isEnabled()
            
            || (options.on("Weapons only") && !holdingMeleeWeapon(client.player))) {
            this.clear();
            return;
        }

        long now = System.nanoTime();
        if (now - this.lastMouseInputAt > 150_000_000L) {
            
            this.previousTickNanos = now;
            return;
        }

        Player target = this.chooseTarget(client);
        if (target == null) {
            this.targetId = Integer.MIN_VALUE;
            
            this.previousTickNanos = now;
            return;
        }
        this.targetId = target.getId();

        Vec3 eyes = client.player.getEyePosition();
        Vec3 aimPoint = target.getBoundingBox().getCenter();
        if (!visible(client, eyes, aimPoint)) {
            
            this.previousTickNanos = now;
            return;
        }

        Rotation current = new Rotation(client.player.getYRot(),client.player.getXRot());
        Rotation wanted = rotation(aimPoint, eyes);
        double dt = this.previousTickNanos == 0L ? 0.05
            : Math.clamp((now - this.previousTickNanos) / 1_000_000_000.0, 0.001, 0.05);
        this.previousTickNanos = now;
        double ease = 1.0 - Math.exp(-12.0 * dt);
        float maxStep = (float) (options.value("Speed") * dt);
        float yawError = delta(wanted.yaw(), current.yaw());
        float pitchError = options.on("Vertical")
            ? wanted.pitch() - current.pitch()
            : 0.0F;
        float yawStep = clampMagnitude(yawError * (float) ease, maxStep);
        float pitchStep = clampMagnitude(pitchError * (float) ease * 0.6F, maxStep);
        client.player.setYRot(current.yaw()+yawStep);
        client.player.setXRot(Math.clamp(current.pitch()+pitchStep,-90f,90f));
    }

    /** Called before the assist delta is added, so idle mouse movement never activates the module. */
    public void noteMouseInput(double dx, double dy) {
        if (Math.abs(dx) > 1.0E-4 || Math.abs(dy) > 1.0E-4) {
            this.lastMouseInputAt = System.nanoTime();
        }
    }

    private Player chooseTarget(Minecraft client) {
        Vec3 eyes = client.player.getEyePosition();
        Rotation current = new Rotation(client.player.getYRot(),client.player.getXRot());
        double rangeSquared = (options.value("Range")*.1f) * (options.value("Range")*.1f);
        Player best = null;
        float bestAngle = options.value("Field of view") * 0.5F;
        Player retained = null;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Player candidate) || candidate == client.player || candidate.isRemoved()
                || !candidate.isAlive() || candidate.isSpectator() || candidate.isSleeping()
                || com.example.examplemod.client.ExampleModClient.instance.combat.filtered(candidate) || candidate.distanceToSqr(client.player) > rangeSquared) {
                continue;
            }
            Vec3 point = candidate.getBoundingBox().getCenter();
            if (!visible(client, eyes, point)) {
                continue;
            }
            Rotation wanted = rotation(point, eyes);
            float angle = (float) Math.hypot(
                delta(wanted.yaw(), current.yaw()),
                delta(wanted.pitch(), current.pitch()));
            if (angle > options.value("Field of view")) {
                continue;
            }
            if (candidate.getId() == this.targetId) {
                retained = candidate;
            }
            if (angle < bestAngle) {
                best = candidate;
                bestAngle = angle;
            }
        }
        if (retained != null) {
            Vec3 point = retained.getBoundingBox().getCenter();
            Rotation wanted = rotation(point, eyes);
            float angle = (float) Math.hypot(
                delta(wanted.yaw(), current.yaw()),
                delta(wanted.pitch(), current.pitch()));
            if (angle <= options.value("Field of view") * 0.65F) {
                return retained;
            }
        }
        return best;
    }

    private void clear() {
        this.targetId = Integer.MIN_VALUE;
        this.previousTickNanos = 0L;
        
    }

    private static boolean visible(Minecraft client, Vec3 eyes, Vec3 point) {
        HitResult hit = client.level.clip(new ClipContext(eyes, point, ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, client.player));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(point) < 0.05;
    }

    private static boolean holdingMeleeWeapon(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        return held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES)
            || held.getItem() instanceof MaceItem || held.getItem() instanceof TridentItem;
    }

    private static float clampMagnitude(float value, float max) {
        return Math.clamp(value, -max, max);
    }

}
