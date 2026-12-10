package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

import java.util.Locale;
import java.util.Optional;

/** Smoothly turns the camera toward a target inside the FOV. Mouse movement the other way still wins. */
public final class AimAssistModule extends Module {
    private static final int TARGET_SWITCH_CONFIRM_TICKS = 4;
    private static final String[] TARGETS = {"Players", "Hostile", "All"};
    private static final String[] POINTS = {"Nearest", "Center", "Head", "Body", "Feet"};
    private static final String[] PRIORITIES = {"Direction", "Type", "Health", "Distance", "HurtTime", "Age"};
    private static final String[] AXES = {"Both", "Horizontal", "Vertical"};
    private static final String[] SMOOTH = {"Interpolation", "Instant"};

    private final QuantizedRotationSmoother rotationSmoother = new QuantizedRotationSmoother();
    private KillAuraRotations.Rotation lastTargetRotation;
    private KillAuraRotations.Rotation filteredTargetRotation;
    private float sampledHorizontalSpeed = 0.4F;
    private float sampledVerticalSpeed = 0.3F;
    private float sampledDirectionChange;
    private int trackedTargetId = Integer.MIN_VALUE;
    private int switchCandidateId = Integer.MIN_VALUE;
    private int switchCandidateTicks;
    private Vec3 lastPredictPos;
    private Vec3 smoothedVelocity = Vec3.ZERO;
    private Vec3 stableAim;
    private int predictEntityId = Integer.MIN_VALUE;

    private int target = readInt("aimassist_target", 0, TARGETS.length);
    private float range = readFloat("aimassist_range_f", 4.5F, 1.0F, 8.0F);
    private int fov = readBound("aimassist_fov_f", 80, 1, 180);
    private int point = readInt("aimassist_point", 0, POINTS.length);
    private int priority = readInt("aimassist_priority", 0, PRIORITIES.length);
    private int axis = readInt("aimassist_axis", 0, AXES.length);
    private int smooth = readInt("aimassist_smooth", 0, SMOOTH.length);
    private int safeZone = readBound("aimassist_safe_f", 5, 0, 100);
    private int hurtTime = readBound("aimassist_hurt", 10, 0, 10);
    private int speed = readBound("aimassist_speed", 40, 1, 100);
    private int horizontal = readBound("aimassist_yaw_f", 100, 1, 100);
    private int vertical = readBound("aimassist_pitch_f", 100, 1, 100);
    private int direction = readBound("aimassist_react_f", 100, 0, 100);
    private float midpoint = readFloat("aimassist_curve_f", 0.35F, 0.0F, 1.0F);
    private boolean onlyWeapon = readBool("aimassist_weapon", false);
    private boolean predict = readBool("aimassist_predict", false);
    private int lead = readBound("aimassist_lead", 70, 0, 100);

    public AimAssistModule() {
        super("AIM ASSIST", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.level == null || client.gui.screen() != null
            || CombatPause.blocks(client) || ModuleManager.KILL_AURA.isEnabled()
            || ModuleManager.FREECAM.isFreecamActive() || ModuleManager.FREE_LOOK.isCameraOverrideActive()
            || client.mouseHandler == null || !client.mouseHandler.isMouseGrabbed()
            || (this.onlyWeapon && !holdingWeapon(client.player))) {
            this.clearAimState();
            return;
        }
        if (!this.predict) {
            this.lastPredictPos = null;
            this.stableAim = null;
            this.predictEntityId = Integer.MIN_VALUE;
        }
        LivingEntity aimed = this.selectTarget(client);
        if (aimed == null) {
            this.clearAimState();
            return;
        }
        Vec3 eyes = client.player.getEyePosition();
        Vec3 lookPoint = this.aimPoint(client, eyes, aimed);
        if (lookPoint == null) {
            this.clearAimState();
            return;
        }
        if (this.predict) {
            lookPoint = this.leadPoint(client, eyes, aimed, lookPoint);
        }
        KillAuraRotations.Rotation wanted = KillAuraRotations.lookingAt(lookPoint, eyes);
        KillAuraRotations.Rotation current = KillAuraRotations.playerRotation(client.player);
        boolean switchedTarget = this.trackedTargetId != aimed.getId();
        if (switchedTarget) {
            this.trackedTargetId = aimed.getId();
            this.switchCandidateId = Integer.MIN_VALUE;
            this.switchCandidateTicks = 0;
            this.sampledDirectionChange = 0.0F;
            this.sampledHorizontalSpeed = this.lookSpeed(this.horizontal);
            this.sampledVerticalSpeed = this.lookSpeed(this.vertical);
            this.filteredTargetRotation = this.filterTargetRotation(current, wanted, true);
            this.rotationSmoother.reset((((long) aimed.getId()) << 32) ^ System.nanoTime());
            AimAssistMouse.clear();
        } else {
            float measuredDirectionChange = this.lastTargetRotation == null ? 0.0F
                : (angleTo(this.lastTargetRotation, wanted) / 180.0F) * (this.direction / 100.0F);
            this.sampledDirectionChange = approach(this.sampledDirectionChange, measuredDirectionChange, 0.2F);
            this.sampledHorizontalSpeed = approach(this.sampledHorizontalSpeed,
                this.lookSpeed(this.horizontal), 0.25F);
            this.sampledVerticalSpeed = approach(this.sampledVerticalSpeed,
                this.lookSpeed(this.vertical), 0.25F);
            this.filteredTargetRotation = this.filterTargetRotation(current, wanted, false);
        }

        KillAuraRotations.Rotation guidance = this.smooth == 1 ? wanted : this.filteredTargetRotation;
        String axisName = AXES[this.axis];
        if (this.insideSafeZone(client, current, wanted, eyes, lookPoint, aimed, axisName)) {
            this.rotationSmoother.halt();
            AimAssistMouse.clear();
            this.lastTargetRotation = wanted;
            return;
        }
        if (this.smooth == 1) {
            float yawDelta = "Vertical".equals(axisName) ? 0.0F
                : KillAuraRotations.angleDifference(guidance.yaw(), current.yaw()) * this.lookSpeed(this.horizontal);
            float pitchDelta = "Horizontal".equals(axisName) ? 0.0F
                : (Mth.clamp(guidance.pitch(), -90.0F, 90.0F) - Mth.clamp(current.pitch(), -90.0F, 90.0F))
                    * this.lookSpeed(this.vertical);
            AimAssistMouse.queueDegrees(yawDelta, pitchDelta);
        } else if (guidance != null) {
            QuantizedRotationSmoother.Step step = this.rotationSmoother.step(
                KillAuraRotations.angleDifference(guidance.yaw(), current.yaw()),
                KillAuraRotations.angleDifference(guidance.pitch(), current.pitch()),
                KillAuraRotations.mouseGcd(),
                this.sampledHorizontalSpeed,
                this.sampledVerticalSpeed,
                this.sampledDirectionChange,
                this.midpoint,
                !"Vertical".equals(axisName),
                !"Horizontal".equals(axisName)
            );
            AimAssistMouse.queueCounts(step.yawCounts(), step.pitchCounts());
        }
        this.lastTargetRotation = wanted;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (enabled) {
            ModuleManager.AIM_ASSIST_V2.setEnabled(false);
        } else {
            this.clearAimState();
        }
    }

    @Override
    public void toggle() {
        super.toggle();
        if (this.isEnabled()) {
            ModuleManager.AIM_ASSIST_V2.setEnabled(false);
        } else {
            this.clearAimState();
        }
    }

    private void clearAimState() {
        this.lastTargetRotation = null;
        this.filteredTargetRotation = null;
        this.trackedTargetId = Integer.MIN_VALUE;
        this.switchCandidateId = Integer.MIN_VALUE;
        this.switchCandidateTicks = 0;
        this.rotationSmoother.reset();
        AimAssistMouse.clear();
        this.lastPredictPos = null;
        this.smoothedVelocity = Vec3.ZERO;
        this.stableAim = null;
        this.predictEntityId = Integer.MIN_VALUE;
    }

    /** Leads the body along smoothed velocity so small position jitter does not whip the camera. */
    private Vec3 leadPoint(Minecraft client, Vec3 eyes, LivingEntity entity, Vec3 aim) {
        Vec3 origin = entity.position();
        if (this.predictEntityId != entity.getId() || this.lastPredictPos == null) {
            this.predictEntityId = entity.getId();
            this.lastPredictPos = origin;
            this.smoothedVelocity = entity.getDeltaMovement();
            this.stableAim = aim;
            return aim;
        }
        Vec3 step = origin.subtract(this.lastPredictPos);
        this.lastPredictPos = origin;
        if (step.lengthSqr() > 2.25) {
            step = Vec3.ZERO;
            this.smoothedVelocity = Vec3.ZERO;
        }
        this.smoothedVelocity = this.smoothedVelocity.scale(0.62).add(step.scale(0.38));
        Vec3 relative = this.smoothedVelocity.subtract(client.player.getDeltaMovement());
        if (relative.x * relative.x + relative.z * relative.z < 2.5E-5) {
            relative = new Vec3(0.0, relative.y, 0.0);
        }
        if (Math.abs(relative.y) < 0.02) {
            relative = new Vec3(relative.x, 0.0, relative.z);
        }
        double distance = Math.max(0.5, eyes.distanceTo(aim));
        double ticks = (1.2 + Math.min(5.5, distance * 0.28)) * (this.lead / 100.0);
        Vec3 offset = new Vec3(relative.x, relative.y * 0.4, relative.z).scale(ticks);
        double maxLead = 0.25 + distance * 0.1;
        if (offset.lengthSqr() > maxLead * maxLead && offset.lengthSqr() > 1.0E-8) {
            offset = offset.normalize().scale(maxLead);
        }
        Vec3 desired = aim.add(offset);
        Vec3 blended = this.stableAim == null ? desired
            : this.stableAim.add(desired.subtract(this.stableAim).scale(0.42));
        if (!visible(client, eyes, blended)) {
            blended = aim.add(blended.subtract(aim).scale(0.35));
            if (!visible(client, eyes, blended)) {
                blended = aim;
            }
        }
        this.stableAim = blended;
        return blended;
    }

    private static boolean holdingWeapon(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return false;
        }
        if (held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES) || held.is(ItemTags.SPEARS)) {
            return true;
        }
        return held.getItem() instanceof MaceItem
            || held.getItem() instanceof TridentItem
            || held.getItem() instanceof BowItem
            || held.getItem() instanceof CrossbowItem;
    }

    private LivingEntity selectTarget(Minecraft client) {
        double rangeSq = this.range * this.range;
        KillAuraRotations.Rotation current = KillAuraRotations.playerRotation(client.player);
        Vec3 eyes = client.player.getEyePosition();
        LivingEntity best = null;
        LivingEntity tracked = null;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !this.valid(client, living, rangeSq, current)) {
                continue;
            }
            if (living.getId() == this.trackedTargetId) {
                tracked = living;
            }
            if (best == null || this.compareTargets(client, living, best, current, eyes) < 0) {
                best = living;
            }
        }
        if (tracked == null || best == null || best == tracked) {
            this.switchCandidateId = Integer.MIN_VALUE;
            this.switchCandidateTicks = 0;
            return tracked == null ? best : tracked;
        }
        if (this.compareTargets(client, best, tracked, current, eyes) >= 0) {
            this.switchCandidateId = Integer.MIN_VALUE;
            this.switchCandidateTicks = 0;
            return tracked;
        }
        if (this.switchCandidateId == best.getId()) {
            this.switchCandidateTicks++;
        } else {
            this.switchCandidateId = best.getId();
            this.switchCandidateTicks = 1;
        }
        if (this.switchCandidateTicks < TARGET_SWITCH_CONFIRM_TICKS) {
            return tracked;
        }
        this.switchCandidateId = Integer.MIN_VALUE;
        this.switchCandidateTicks = 0;
        return best;
    }

    private boolean valid(Minecraft client, LivingEntity entity, double rangeSq, KillAuraRotations.Rotation current) {
        if (entity == client.player || entity.isRemoved() || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        if (entity instanceof Player player && player.isSleeping()) {
            return false;
        }
        if (CombatFilter.skip(entity)) {
            return false;
        }
        if (entity.hurtTime > this.hurtTime) {
            return false;
        }
        if (!this.matches(entity)) {
            return false;
        }
        if (entity.distanceToSqr(client.player) > rangeSq) {
            return false;
        }
        KillAuraRotations.Rotation toEntity = KillAuraRotations.lookingAt(
            entity.getBoundingBox().getCenter(), client.player.getEyePosition());
        return angleTo(current, toEntity) <= this.fov;
    }

    private boolean matches(LivingEntity entity) {
        return switch (this.target) {
            case 1 -> entity instanceof Enemy;
            case 2 -> true;
            default -> entity instanceof Player;
        };
    }

    private int compareTargets(Minecraft client, LivingEntity a, LivingEntity b,
                               KillAuraRotations.Rotation current, Vec3 eyes) {
        return switch (PRIORITIES[this.priority]) {
            case "Type" -> Integer.compare(typeWeight(a), typeWeight(b));
            case "Health" -> Float.compare(a.getHealth() + a.getAbsorptionAmount(),
                b.getHealth() + b.getAbsorptionAmount());
            case "Distance" -> Double.compare(a.distanceToSqr(client.player), b.distanceToSqr(client.player));
            case "HurtTime" -> Integer.compare(a.hurtTime, b.hurtTime);
            case "Age" -> Integer.compare(b.tickCount, a.tickCount);
            default -> Float.compare(this.crosshairAngle(a, current, eyes), this.crosshairAngle(b, current, eyes));
        };
    }

    private static int typeWeight(LivingEntity entity) {
        if (entity instanceof Player) {
            return 0;
        }
        if (entity instanceof Enemy) {
            return 1;
        }
        return 100;
    }

    private float crosshairAngle(LivingEntity entity, KillAuraRotations.Rotation current, Vec3 eyes) {
        return angleTo(current, KillAuraRotations.lookingAt(entity.getBoundingBox().getCenter(), eyes));
    }

    private Vec3 aimPoint(Minecraft client, Vec3 eyes, LivingEntity entity) {
        if (entity instanceof Player) {
            return this.playerAimPoint(client, eyes, entity);
        }
        AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
        double cx = (box.minX + box.maxX) * 0.5;
        double cz = (box.minZ + box.maxZ) * 0.5;
        Vec3 preferred = switch (POINTS[this.point]) {
            case "Center", "Body" -> box.getCenter();
            case "Head" -> entity.getEyePosition();
            case "Feet" -> new Vec3(cx, box.minY + 0.1, cz);
            default -> nearestPoint(eyes, box);
        };
        if (visible(client, eyes, preferred)) {
            return preferred;
        }
        return this.bestVisiblePoint(client, eyes, box);
    }

    private Vec3 playerAimPoint(Minecraft client, Vec3 eyes, LivingEntity player) {
        AABB modelBox = player.getBoundingBox();
        Vec3 preferred = playerModelPoint(eyes, modelBox, player.getX(), player.getEyeY(), player.getZ(),
            POINTS[this.point]);
        if (visible(client, eyes, preferred)) {
            return preferred;
        }
        return this.bestVisiblePlayerPoint(client, eyes, modelBox, player.getX(), player.getZ(), preferred.y);
    }

    static Vec3 playerModelPoint(Vec3 eyes, AABB modelBox, double modelX, double eyeY, double modelZ,
                                  String targetPoint) {
        double height = Math.max(1.0E-9, modelBox.maxY - modelBox.minY);
        double low = modelBox.minY + Math.min(0.1, height * 0.1);
        double high = modelBox.maxY - Math.min(0.1, height * 0.1);
        String chosen = targetPoint == null ? "nearest" : targetPoint.trim().toLowerCase(Locale.ROOT);
        double y = switch (chosen) {
            case "center", "body" -> (modelBox.minY + modelBox.maxY) * 0.5;
            case "head" -> Mth.clamp(Double.isFinite(eyeY) ? eyeY : modelBox.maxY, low, high);
            case "feet" -> low;
            default -> Mth.clamp(eyes == null ? (modelBox.minY + modelBox.maxY) * 0.5 : eyes.y, low, high);
        };
        return new Vec3(modelX, y, modelZ);
    }

    private Vec3 bestVisiblePlayerPoint(Minecraft client, Vec3 eyes, AABB modelBox, double modelX, double modelZ,
                                        double preferredY) {
        double height = Math.max(0.001, modelBox.maxY - modelBox.minY);
        Vec3 best = null;
        double bestVerticalDistance = Double.MAX_VALUE;
        for (int iy = 0; iy < 9; iy++) {
            double y = modelBox.minY + height * ((iy + 0.5) / 9.0);
            Vec3 candidate = new Vec3(modelX, y, modelZ);
            if (!visible(client, eyes, candidate)) {
                continue;
            }
            double verticalDistance = Math.abs(y - preferredY);
            if (verticalDistance < bestVerticalDistance) {
                bestVerticalDistance = verticalDistance;
                best = candidate;
            }
        }
        return best;
    }

    private static Vec3 nearestPoint(Vec3 eyes, AABB box) {
        Vec3 closest = new Vec3(
            Mth.clamp(eyes.x, box.minX, box.maxX),
            Mth.clamp(eyes.y, box.minY, box.maxY),
            Mth.clamp(eyes.z, box.minZ, box.maxZ)
        );
        if (closest.distanceToSqr(eyes) < 1.0E-6) {
            return box.getCenter();
        }
        return closest;
    }

    private Vec3 bestVisiblePoint(Minecraft client, Vec3 eyes, AABB box) {
        KillAuraRotations.Rotation current = KillAuraRotations.playerRotation(client.player);
        Vec3 best = null;
        float bestAngle = Float.MAX_VALUE;
        for (int ix = 0; ix <= 2; ix++) {
            double x = Mth.lerp(ix / 2.0, box.minX, box.maxX);
            for (int iy = 0; iy <= 2; iy++) {
                double y = Mth.lerp(iy / 2.0, box.minY, box.maxY);
                for (int iz = 0; iz <= 2; iz++) {
                    double z = Mth.lerp(iz / 2.0, box.minZ, box.maxZ);
                    Vec3 candidate = new Vec3(x, y, z);
                    if (!visible(client, eyes, candidate)) {
                        continue;
                    }
                    float angle = angleTo(current, KillAuraRotations.lookingAt(candidate, eyes));
                    if (angle < bestAngle) {
                        bestAngle = angle;
                        best = candidate;
                    }
                }
            }
        }
        return best;
    }

    private static boolean visible(Minecraft client, Vec3 eyes, Vec3 point) {
        if (client.level == null || client.player == null || point == null) {
            return false;
        }
        HitResult hit = client.level.clip(new ClipContext(eyes, point, ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, client.player));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(point) < 0.05;
    }

    private boolean insideSafeZone(Minecraft client, KillAuraRotations.Rotation current,
                                   KillAuraRotations.Rotation targetRotation, Vec3 eyes, Vec3 targetPoint,
                                   LivingEntity aimed, String axisName) {
        int configured = this.safeZone;
        if (configured <= 0 || current == null || targetRotation == null || eyes == null || targetPoint == null
            || aimed == null) {
            return false;
        }
        if (!this.crosshairIntersectsTarget(client, eyes, aimed)) {
            return false;
        }
        AABB box = aimed.getBoundingBox().inflate(aimed.getPickRadius());
        double targetWidth = Math.max(box.maxX - box.minX, box.maxZ - box.minZ);
        double radius = targetWidth * (configured / 100.0);
        double distance = Math.max(1.0E-4, eyes.distanceTo(targetPoint));
        double angularRadius = Math.toDegrees(Math.atan2(radius, distance));
        double hardwareStep = KillAuraRotations.mouseGcd();
        if (hardwareStep > 0.0 && Double.isFinite(hardwareStep)) {
            angularRadius = Math.max(angularRadius, hardwareStep);
        }
        boolean yawInside = "Vertical".equals(axisName)
            || Math.abs(KillAuraRotations.angleDifference(targetRotation.yaw(), current.yaw())) <= angularRadius;
        boolean pitchInside = "Horizontal".equals(axisName)
            || Math.abs(KillAuraRotations.angleDifference(targetRotation.pitch(), current.pitch())) <= angularRadius;
        return yawInside && pitchInside;
    }

    private boolean crosshairIntersectsTarget(Minecraft client, Vec3 eyes, LivingEntity aimed) {
        if (client.player == null) {
            return false;
        }
        AABB hitbox = aimed.getBoundingBox().inflate(aimed.getPickRadius());
        double span = Math.max(hitbox.maxX - hitbox.minX,
            Math.max(hitbox.maxY - hitbox.minY, hitbox.maxZ - hitbox.minZ));
        double rayLength = Math.max(this.range, eyes.distanceTo(hitbox.getCenter()) + span);
        Vec3 rayEnd = eyes.add(client.player.getViewVector(1.0F).scale(rayLength));
        Optional<Vec3> intersection = hitbox.clip(eyes, rayEnd);
        return intersection.isPresent() && visible(client, eyes, intersection.get());
    }

    private KillAuraRotations.Rotation filterTargetRotation(KillAuraRotations.Rotation current,
                                                            KillAuraRotations.Rotation wanted,
                                                            boolean switchedTarget) {
        KillAuraRotations.Rotation base = switchedTarget || this.filteredTargetRotation == null
            ? current
            : this.filteredTargetRotation;
        float blend = switchedTarget ? 0.35F : 0.5F;
        float yawStep = Math.abs(KillAuraRotations.angleDifference(wanted.yaw(), base.yaw())) * blend;
        float pitchStep = Math.abs(KillAuraRotations.angleDifference(wanted.pitch(), base.pitch())) * blend;
        return towardsLinear(base, wanted, yawStep, pitchStep);
    }

    private static KillAuraRotations.Rotation towardsLinear(KillAuraRotations.Rotation current,
                                                            KillAuraRotations.Rotation wanted,
                                                            float horizontalFactor, float verticalFactor) {
        float yawDiff = KillAuraRotations.angleDifference(wanted.yaw(), current.yaw());
        float pitchDiff = KillAuraRotations.angleDifference(wanted.pitch(), current.pitch());
        double length = Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff);
        if (length < 1.0E-9) {
            return wanted;
        }
        float yawLimit = Math.abs((float) (yawDiff / length)) * horizontalFactor;
        float pitchLimit = Math.abs((float) (pitchDiff / length)) * verticalFactor;
        return new KillAuraRotations.Rotation(
            current.yaw() + Mth.clamp(yawDiff, -yawLimit, yawLimit),
            current.pitch() + Mth.clamp(pitchDiff, -pitchLimit, pitchLimit)
        );
    }

    private static float angleTo(KillAuraRotations.Rotation current, KillAuraRotations.Rotation wanted) {
        float yaw = KillAuraRotations.angleDifference(wanted.yaw(), current.yaw());
        float pitch = KillAuraRotations.angleDifference(wanted.pitch(), current.pitch());
        return (float) Math.min(180.0, Math.sqrt(yaw * yaw + pitch * pitch));
    }

    /** Speed sets the pace. Yaw and pitch scale that pace on each axis. */
    private float lookSpeed(int axisPercent) {
        return Mth.clamp((this.speed / 100.0F) * (axisPercent / 100.0F), 0.01F, 1.0F);
    }

    private static float approach(float current, float wanted, float factor) {
        return current + (wanted - current) * Mth.clamp(factor, 0.0F, 1.0F);
    }

    @Override
    protected String getToggleNote() {
        return this.getTargetName();
    }

    public String getTargetName() {
        return TARGETS[this.target];
    }

    public float getRange() {
        return this.range;
    }

    public String getRangeLabel() {
        return trim(this.range);
    }

    public int getFov() {
        return this.fov;
    }

    public String getPointName() {
        return POINTS[this.point];
    }

    public String getPriorityName() {
        return PRIORITIES[this.priority];
    }

    public String getAxisName() {
        return AXES[this.axis];
    }

    public String getSmoothName() {
        return SMOOTH[this.smooth];
    }

    public boolean onlyWeapon() {
        return this.onlyWeapon;
    }

    public boolean predicts() {
        return this.predict;
    }

    public int getLead() {
        return this.lead;
    }

    public int getSafeZone() {
        return this.safeZone;
    }

    public int getHurtTime() {
        return this.hurtTime;
    }

    public int getSpeed() {
        return this.speed;
    }

    public int getHorizontalSpeed() {
        return this.horizontal;
    }

    public int getVerticalSpeed() {
        return this.vertical;
    }

    public int getDirectionFactor() {
        return this.direction;
    }

    public float getMidpoint() {
        return this.midpoint;
    }

    public String getMidpointLabel() {
        return trim(this.midpoint);
    }

    public void cycleTarget() {
        this.target = (this.target + 1) % TARGETS.length;
        saveSetting("aimassist_target", Integer.toString(this.target));
    }

    public void setRange(float range) {
        this.range = Math.round(Mth.clamp(range, 1.0F, 8.0F) * 10.0F) / 10.0F;
        saveSetting("aimassist_range_f", Float.toString(this.range));
    }

    public void setFov(int fov) {
        this.fov = Mth.clamp(fov, 1, 180);
        saveSetting("aimassist_fov_f", Integer.toString(this.fov));
    }

    public void cyclePoint() {
        this.point = (this.point + 1) % POINTS.length;
        saveSetting("aimassist_point", Integer.toString(this.point));
    }

    public void cyclePriority() {
        this.priority = (this.priority + 1) % PRIORITIES.length;
        saveSetting("aimassist_priority", Integer.toString(this.priority));
    }

    public void cycleAxis() {
        this.axis = (this.axis + 1) % AXES.length;
        saveSetting("aimassist_axis", Integer.toString(this.axis));
    }

    public void cycleSmooth() {
        this.smooth = (this.smooth + 1) % SMOOTH.length;
        saveSetting("aimassist_smooth", Integer.toString(this.smooth));
    }

    public void toggleOnlyWeapon() {
        this.onlyWeapon = !this.onlyWeapon;
        saveSetting("aimassist_weapon", Boolean.toString(this.onlyWeapon));
    }

    public void togglePredict() {
        this.predict = !this.predict;
        if (!this.predict) {
            this.lastPredictPos = null;
            this.smoothedVelocity = Vec3.ZERO;
            this.stableAim = null;
            this.predictEntityId = Integer.MIN_VALUE;
        }
        saveSetting("aimassist_predict", Boolean.toString(this.predict));
    }

    public void setLead(int lead) {
        this.lead = Mth.clamp(lead, 0, 100);
        saveSetting("aimassist_lead", Integer.toString(this.lead));
    }

    public void setSafeZone(int safeZone) {
        this.safeZone = Mth.clamp(safeZone, 0, 100);
        saveSetting("aimassist_safe_f", Integer.toString(this.safeZone));
    }

    public void setHurtTime(int hurtTime) {
        this.hurtTime = Mth.clamp(hurtTime, 0, 10);
        saveSetting("aimassist_hurt", Integer.toString(this.hurtTime));
    }

    public void setSpeed(int speed) {
        this.speed = Mth.clamp(speed, 1, 100);
        saveSetting("aimassist_speed", Integer.toString(this.speed));
    }

    public void setHorizontal(int horizontal) {
        this.horizontal = Mth.clamp(horizontal, 1, 100);
        saveSetting("aimassist_yaw_f", Integer.toString(this.horizontal));
    }

    public void setVertical(int vertical) {
        this.vertical = Mth.clamp(vertical, 1, 100);
        saveSetting("aimassist_pitch_f", Integer.toString(this.vertical));
    }

    public void setDirection(int direction) {
        this.direction = Mth.clamp(direction, 0, 100);
        saveSetting("aimassist_react_f", Integer.toString(this.direction));
    }

    public void setMidpoint(float midpoint) {
        this.midpoint = Math.round(Mth.clamp(midpoint, 0.0F, 1.0F) * 100.0F) / 100.0F;
        saveSetting("aimassist_curve_f", Float.toString(this.midpoint));
    }

    private static String trim(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        if (text.indexOf('.') >= 0) {
            text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return text;
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static float readFloat(String key, float fallback, float min, float max) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            float parsed = Float.parseFloat(value);
            return Float.isFinite(parsed) ? Mth.clamp(parsed, min, max) : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readBound(String key, int fallback, int min, int max) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= min && parsed <= max ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readInt(String key, int fallback, int length) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 0 && parsed < length ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
