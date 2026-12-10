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
public final class AimAssistV2Module extends Module {
    private float range = readFloat("aimassistv2_range", 4.0F, 3.0F, 6.0F);
    private float fov = readFloat("aimassistv2_fov", 60.0F, 10.0F, 180.0F);
    private float speed = readFloat("aimassistv2_speed", 60.0F, 10.0F, 180.0F);
    private boolean weaponsOnly = readBool("aimassistv2_weapon", true);
    private boolean vertical = readBool("aimassistv2_vertical", true);
    private long lastMouseInputAt;
    private int targetId = Integer.MIN_VALUE;
    private long previousTickNanos;

    public AimAssistV2Module() {
        super("AIM ASSIST V2", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled()) {
            return;
        }
        if (ModuleManager.AIM_ASSIST.isEnabled() || client.player == null
            || client.level == null || client.gui.screen() != null || client.mouseHandler == null
            || !client.mouseHandler.isMouseGrabbed() || ModuleManager.KILL_AURA.isEnabled()
            || ModuleManager.FREECAM.isFreecamActive() || ModuleManager.FREE_LOOK.isCameraOverrideActive()
            || (this.weaponsOnly && !holdingMeleeWeapon(client.player))) {
            this.clear();
            return;
        }

        long now = System.nanoTime();
        if (now - this.lastMouseInputAt > 150_000_000L) {
            AimAssistMouse.clear();
            this.previousTickNanos = now;
            return;
        }

        Player target = this.chooseTarget(client);
        if (target == null) {
            this.targetId = Integer.MIN_VALUE;
            AimAssistMouse.clear();
            this.previousTickNanos = now;
            return;
        }
        this.targetId = target.getId();

        Vec3 eyes = client.player.getEyePosition();
        Vec3 aimPoint = target.getBoundingBox().getCenter();
        if (!visible(client, eyes, aimPoint)) {
            AimAssistMouse.clear();
            this.previousTickNanos = now;
            return;
        }

        KillAuraRotations.Rotation current = KillAuraRotations.playerRotation(client.player);
        KillAuraRotations.Rotation wanted = KillAuraRotations.lookingAt(aimPoint, eyes);
        double dt = this.previousTickNanos == 0L ? 0.05
            : Math.clamp((now - this.previousTickNanos) / 1_000_000_000.0, 0.001, 0.05);
        this.previousTickNanos = now;
        double ease = 1.0 - Math.exp(-12.0 * dt);
        float maxStep = (float) (this.speed * dt);
        float yawError = KillAuraRotations.angleDifference(wanted.yaw(), current.yaw());
        float pitchError = this.vertical
            ? wanted.pitch() - current.pitch()
            : 0.0F;
        float yawStep = clampMagnitude(yawError * (float) ease, maxStep);
        float pitchStep = clampMagnitude(pitchError * (float) ease * 0.6F, maxStep);
        AimAssistMouse.queueDegrees(yawStep, pitchStep);
    }

    /** Called before the assist delta is added, so idle mouse movement never activates the module. */
    public void noteMouseInput(double dx, double dy) {
        if (Math.abs(dx) > 1.0E-4 || Math.abs(dy) > 1.0E-4) {
            this.lastMouseInputAt = System.nanoTime();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (enabled) {
            ModuleManager.AIM_ASSIST.setEnabled(false);
        } else {
            this.clear();
        }
    }

    @Override
    public void toggle() {
        super.toggle();
        if (this.isEnabled()) {
            ModuleManager.AIM_ASSIST.setEnabled(false);
        } else {
            this.clear();
        }
    }

    private Player chooseTarget(Minecraft client) {
        Vec3 eyes = client.player.getEyePosition();
        KillAuraRotations.Rotation current = KillAuraRotations.playerRotation(client.player);
        double rangeSquared = this.range * this.range;
        Player best = null;
        float bestAngle = this.fov * 0.5F;
        Player retained = null;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Player candidate) || candidate == client.player || candidate.isRemoved()
                || !candidate.isAlive() || candidate.isSpectator() || candidate.isSleeping()
                || CombatFilter.skip(candidate) || candidate.distanceToSqr(client.player) > rangeSquared) {
                continue;
            }
            Vec3 point = candidate.getBoundingBox().getCenter();
            if (!visible(client, eyes, point)) {
                continue;
            }
            KillAuraRotations.Rotation wanted = KillAuraRotations.lookingAt(point, eyes);
            float angle = (float) Math.hypot(
                KillAuraRotations.angleDifference(wanted.yaw(), current.yaw()),
                KillAuraRotations.angleDifference(wanted.pitch(), current.pitch()));
            if (angle > this.fov) {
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
            KillAuraRotations.Rotation wanted = KillAuraRotations.lookingAt(point, eyes);
            float angle = (float) Math.hypot(
                KillAuraRotations.angleDifference(wanted.yaw(), current.yaw()),
                KillAuraRotations.angleDifference(wanted.pitch(), current.pitch()));
            if (angle <= this.fov * 0.65F) {
                return retained;
            }
        }
        return best;
    }

    private void clear() {
        this.targetId = Integer.MIN_VALUE;
        this.previousTickNanos = 0L;
        AimAssistMouse.clear();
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

    public float getRange() { return this.range; }
    public float getFov() { return this.fov; }
    public float getSpeed() { return this.speed; }
    public boolean weaponsOnly() { return this.weaponsOnly; }
    public boolean vertical() { return this.vertical; }

    public void setRange(float value) {
        this.range = Math.clamp(Math.round(value * 10.0F) / 10.0F, 3.0F, 6.0F);
        saveSetting("aimassistv2_range", Float.toString(this.range));
    }

    public void setFov(float value) {
        this.fov = Math.clamp(Math.round(value / 5.0F) * 5.0F, 10.0F, 180.0F);
        saveSetting("aimassistv2_fov", Float.toString(this.fov));
    }

    public void setSpeed(float value) {
        this.speed = Math.clamp(Math.round(value / 5.0F) * 5.0F, 10.0F, 180.0F);
        saveSetting("aimassistv2_speed", Float.toString(this.speed));
    }

    public void toggleWeaponsOnly() {
        this.weaponsOnly = !this.weaponsOnly;
        saveSetting("aimassistv2_weapon", Boolean.toString(this.weaponsOnly));
    }

    public void toggleVertical() {
        this.vertical = !this.vertical;
        saveSetting("aimassistv2_vertical", Boolean.toString(this.vertical));
    }

    private static float readFloat(String key, float fallback, float min, float max) {
        String value = getSavedSetting(key);
        if (value == null) return fallback;
        try {
            return Math.clamp(Float.parseFloat(value), min, max);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
