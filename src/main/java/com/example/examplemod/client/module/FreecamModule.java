package com.example.examplemod.client.module;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Freecam behavior adapted from Meteor Client's Freecam module.
 * Copyright (c) Meteor Development. Licensed under GPL-3.0-or-later.
 * This client-specific port keeps the frozen-player and render-distance safeguards.
 */
public final class FreecamModule extends Module {
    private boolean initialized;
    private boolean captured;
    private boolean sneakingAtStart;
    private boolean originalNoPhysics;
    private boolean originalNoPhysicsCaptured;
    private boolean staticViewWasApplied;
    private double x;
    private double y;
    private double z;
    private double previousX;
    private double previousY;
    private double previousZ;
    private float yaw;
    private float pitch;
    private float previousYaw;
    private float previousPitch;
    private double frozenX;
    private double frozenY;
    private double frozenZ;
    private float frozenYaw;
    private float frozenPitch;
    private float savedFovEffectScale;
    private boolean savedBobView;
    private float lastHealth;
    private Level capturedLevel;
    private CameraType previousCamera;
    private LocalPlayer capturedPlayer;

    // Meteor defaults: speed 1, static view, reload chunks, show hands, stay sneaking,
    // and toggle off after disconnect. Scroll speed remains enabled for this client.
    private float speed = readFloat("freecam_speed", 1.0F, 0.1F, 10.0F);
    private float scrollSensitivity = readFloat("freecam_scroll_sensitivity", 1.0F, 0.0F, 2.0F);
    private boolean staticView = readBoolean("freecam_static_view", true);
    private boolean reloadChunks = readBoolean("freecam_reload_chunks", true);
    private boolean renderHands = readBoolean("freecam_render_hands", true);
    private boolean staySneaking = readBoolean("freecam_stay_sneaking", true);
    private boolean toggleOnDamage = readBoolean("freecam_toggle_damage", false);
    private boolean toggleOnDeath = readBoolean("freecam_toggle_death", false);
    private boolean toggleOnLog = readBoolean("freecam_toggle_log", true);

    private boolean forward;
    private boolean backward;
    private boolean right;
    private boolean left;
    private boolean up;
    private boolean down;
    private boolean arrowForward;
    private boolean arrowBackward;
    private boolean arrowRight;
    private boolean arrowLeft;

    public FreecamModule() {
        super("FREECAM", GLFW.GLFW_KEY_F6, Category.MISC);
    }

    public boolean isFreecamActive() {
        return this.isEnabled() && this.initialized;
    }

    public double getX() { return this.x; }
    public double getY() { return this.y; }
    public double getZ() { return this.z; }
    public float getYaw() { return this.yaw; }
    public float getPitch() { return this.pitch; }
    public float getSpeed() { return this.speed; }
    public boolean rendersHands() { return !this.isFreecamActive() || this.renderHands; }

    public double getX(float tickDelta) { return Mth.lerp(tickDelta, this.previousX, this.x); }
    public double getY(float tickDelta) { return Mth.lerp(tickDelta, this.previousY, this.y); }
    public double getZ(float tickDelta) { return Mth.lerp(tickDelta, this.previousZ, this.z); }
    public float getYaw(float tickDelta) { return Mth.lerp(tickDelta, this.previousYaw, this.yaw); }
    public float getPitch(float tickDelta) { return Mth.lerp(tickDelta, this.previousPitch, this.pitch); }

    public float getSpeedScrollSensitivity() { return this.scrollSensitivity; }
    public boolean isStaticView() { return this.staticView; }
    public boolean reloadChunks() { return this.reloadChunks; }
    public boolean showHands() { return this.renderHands; }
    public boolean keepsSneaking() { return this.staySneaking; }
    public boolean staySneaking() { return this.staySneaking && this.sneakingAtStart; }
    public boolean togglesOnDamage() { return this.toggleOnDamage; }
    public boolean togglesOnDeath() { return this.toggleOnDeath; }
    public boolean togglesOnLog() { return this.toggleOnLog; }

    public void setSpeed(float speed) {
        this.speed = clamp(speed, 0.1F, 10.0F);
        saveSetting("freecam_speed", Float.toString(this.speed));
    }

    public void scrollSpeed(double scroll, Minecraft client) {
        if (!this.isFreecamActive() || Math.abs(scroll) < 0.01 || client.player == null || this.scrollSensitivity == 0.0F) return;
        this.setSpeed((float) (this.speed + scroll * 0.25 * (this.scrollSensitivity * this.speed)));
        client.player.sendOverlayMessage(Component.literal(String.format(java.util.Locale.ROOT,
            "Freecam speed: %.1f blocks/tick", this.speed)));
    }

    public void toggleStaticView() { this.staticView = toggle("freecam_static_view", this.staticView); }
    public void toggleReloadChunks() { this.reloadChunks = toggle("freecam_reload_chunks", this.reloadChunks); }
    public void toggleRenderHands() { this.renderHands = toggle("freecam_render_hands", this.renderHands); }
    public void toggleStaySneaking() { this.staySneaking = toggle("freecam_stay_sneaking", this.staySneaking); }
    public void toggleOnDamage() { this.toggleOnDamage = toggle("freecam_toggle_damage", this.toggleOnDamage); }
    public void toggleOnDeath() { this.toggleOnDeath = toggle("freecam_toggle_death", this.toggleOnDeath); }
    public void toggleOnLog() { this.toggleOnLog = toggle("freecam_toggle_log", this.toggleOnLog); }

    /** Client tick: captures/restores state and advances the detached camera with interpolation. */
    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.level == null || client.gameRenderer == null) {
            if (this.initialized && this.toggleOnLog && (client.player == null || client.level == null)) {
                this.setEnabled(false);
            }
            this.release(client);
            return;
        }

        if (this.initialized && this.capturedLevel != client.level) {
            this.setEnabled(false);
            this.release(client);
            return;
        }
        if (!this.initialized) this.capture(client);
        if (!this.initialized) return;

        LocalPlayer player = client.player;
        if (this.toggleOnDeath && player.isDeadOrDying()) {
            this.disable(client, "Freecam disabled because you died.");
            return;
        }
        if (this.toggleOnDamage && player.getHealth() < this.lastHealth) {
            this.disable(client, "Freecam disabled because you took damage.");
            return;
        }
        this.lastHealth = player.getHealth();

        // Meteor keeps first-person camera controls active while detaching the camera.
        if (client.options.getCameraType() != CameraType.FIRST_PERSON) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        this.lockPlayer(player);
        if (client.getCameraEntity() != null && client.getCameraEntity().isInWall()) player.noPhysics = true;
        else if (this.originalNoPhysicsCaptured) player.noPhysics = this.originalNoPhysics;
        if (client.gui.screen() != null) this.clearMovement();
        else this.readMovement(client);
        this.advanceCameraTick(client);
    }

    /** Called from MouseHandler with Minecraft's configured mouse sensitivity applied. */
    public void turn(double mouseX, double mouseY) {
        if (!this.isFreecamActive()) return;
        this.previousYaw = this.yaw;
        this.previousPitch = this.pitch;
        this.yaw = Mth.wrapDegrees(this.yaw + (float) (mouseX * 0.15));
        this.pitch = Mth.clamp(this.pitch + (float) (mouseY * 0.15), -90.0F, 90.0F);
    }

    /** Input passed to the real player is empty except for the optional captured sneak state. */
    public Input getFrozenPlayerInput() {
        return new Input(false, false, false, false, false, this.staySneaking(), false);
    }

    private void capture(Minecraft client) {
        LocalPlayer player = client.player;
        var camera = client.gameRenderer.mainCamera();
        Vec3 cameraPosition = camera.isInitialized() ? camera.position() : player.getEyePosition();
        this.x = this.previousX = cameraPosition.x;
        this.y = this.previousY = cameraPosition.y;
        this.z = this.previousZ = cameraPosition.z;
        this.yaw = this.previousYaw = camera.isInitialized() ? camera.yaw() : player.getYRot();
        this.pitch = this.previousPitch = camera.isInitialized() ? camera.xRot() : player.getXRot();

        this.frozenX = player.getX();
        this.frozenY = player.getY();
        this.frozenZ = player.getZ();
        this.frozenYaw = player.getYRot();
        this.frozenPitch = player.getXRot();
        this.lastHealth = player.getHealth();
        this.sneakingAtStart = client.options.keyShift.isDown();
        this.capturedLevel = client.level;
        this.capturedPlayer = player;
        this.previousCamera = client.options.getCameraType();
        this.originalNoPhysics = player.noPhysics;
        this.originalNoPhysicsCaptured = true;

        this.savedFovEffectScale = client.options.fovEffectScale().get().floatValue();
        this.savedBobView = client.options.bobView().get();
        if (this.staticView) {
            client.options.fovEffectScale().set(0.0);
            client.options.bobView().set(false);
            this.staticViewWasApplied = true;
        } else {
            this.staticViewWasApplied = false;
        }

        if (this.previousCamera == CameraType.THIRD_PERSON_FRONT) {
            this.yaw = this.previousYaw = Mth.wrapDegrees(this.yaw + 180.0F);
            this.pitch = this.previousPitch = -this.pitch;
        }
        this.readMovement(client);
        this.initialized = true;
        this.captured = true;
        if (this.reloadChunks) client.levelExtractor.allChanged();
    }

    private void advanceCameraTick(Minecraft client) {
        double s = client.options.keySprint.isDown() ? 1.0 : 0.5;
        Vec3 forwardVector = Vec3.directionFromRotation(0.0F, this.yaw);
        Vec3 rightVector = Vec3.directionFromRotation(0.0F, this.yaw + 90.0F);
        double velocityX = 0.0;
        double velocityY = 0.0;
        double velocityZ = 0.0;
        boolean movingForward = false;
        boolean movingSideways = false;

        if (this.forward) {
            velocityX += forwardVector.x * s * this.speed;
            velocityZ += forwardVector.z * s * this.speed;
            movingForward = true;
        }
        // Arrow keys move the detached camera independently of normal WASD controls.
        if (this.arrowForward) {
            velocityX += forwardVector.x * s * this.speed;
            velocityZ += forwardVector.z * s * this.speed;
            movingForward = true;
        }
        if (this.arrowBackward) {
            velocityX -= forwardVector.x * s * this.speed;
            velocityZ -= forwardVector.z * s * this.speed;
            movingForward = true;
        }
        if (this.arrowRight) {
            velocityX += rightVector.x * s * this.speed;
            velocityZ += rightVector.z * s * this.speed;
            movingSideways = true;
        }
        if (this.arrowLeft) {
            velocityX -= rightVector.x * s * this.speed;
            velocityZ -= rightVector.z * s * this.speed;
            movingSideways = true;
        }
        if (this.backward) {
            velocityX -= forwardVector.x * s * this.speed;
            velocityZ -= forwardVector.z * s * this.speed;
            movingForward = true;
        }
        if (this.right) {
            velocityX += rightVector.x * s * this.speed;
            velocityZ += rightVector.z * s * this.speed;
            movingSideways = true;
        }
        if (this.left) {
            velocityX -= rightVector.x * s * this.speed;
            velocityZ -= rightVector.z * s * this.speed;
            movingSideways = true;
        }
        if (movingForward && movingSideways) {
            double diagonal = 1.0 / Math.sqrt(2.0);
            velocityX *= diagonal;
            velocityZ *= diagonal;
        }
        if (this.up) velocityY += s * this.speed;
        if (this.down) velocityY -= s * this.speed;

        this.previousX = this.x;
        this.previousY = this.y;
        this.previousZ = this.z;
        this.x += velocityX;
        this.y += velocityY;
        this.z += velocityZ;
        this.clampToPlayerRenderDistance(client);
    }

    private void readMovement(Minecraft client) {
        var options = client.options;
        this.forward = options.keyUp.isDown();
        this.backward = options.keyDown.isDown();
        this.right = options.keyRight.isDown();
        this.left = options.keyLeft.isDown();
        this.up = options.keyJump.isDown();
        this.down = options.keyShift.isDown();
        long window = client.getWindow().handle();
        this.arrowForward = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS;
        this.arrowBackward = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS;
        this.arrowLeft = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT) == GLFW.GLFW_PRESS;
        this.arrowRight = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT) == GLFW.GLFW_PRESS;
    }

    private void clearMovement() {
        this.forward = this.backward = this.right = this.left = this.up = this.down = false;
        this.arrowForward = this.arrowBackward = this.arrowRight = this.arrowLeft = false;
    }

    private void lockPlayer(LocalPlayer player) {
        player.setPos(this.frozenX, this.frozenY, this.frozenZ);
        player.setDeltaMovement(Vec3.ZERO);
        player.setYRot(this.frozenYaw);
        player.setXRot(this.frozenPitch);
        player.setYHeadRot(this.frozenYaw);
        player.yBodyRot = this.frozenYaw;
        player.yBodyRotO = this.frozenYaw;
        player.yHeadRotO = this.frozenYaw;
        player.yRotO = this.frozenYaw;
        player.xRotO = this.frozenPitch;
        player.resetFallDistance();
    }

    private void clampToPlayerRenderDistance(Minecraft client) {
        double radius = Math.max(0.0, client.options.getEffectiveRenderDistance() * 16.0 - 8.0);
        double dx = this.x - this.frozenX;
        double dz = this.z - this.frozenZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance <= radius || distance < 1.0E-6) return;
        double scale = radius / distance;
        this.x = this.frozenX + dx * scale;
        this.z = this.frozenZ + dz * scale;
    }

    private void disable(Minecraft client, String message) {
        this.setEnabled(false);
        this.release(client);
        if (client.player != null) client.player.sendSystemMessage(Component.literal(message));
    }

    private void release(Minecraft client) {
        if (!this.captured) {
            this.initialized = false;
            this.clearMovement();
            return;
        }
        this.initialized = false;
        if (client != null && client.options != null) {
            if (this.previousCamera != null) client.options.setCameraType(this.previousCamera);
            if (this.staticViewWasApplied) {
                client.options.fovEffectScale().set((double) this.savedFovEffectScale);
                client.options.bobView().set(this.savedBobView);
            }
            if (this.reloadChunks && client.level != null) client.execute(client.levelExtractor::allChanged);
        }
        if (this.originalNoPhysicsCaptured && this.capturedPlayer != null) {
            this.capturedPlayer.noPhysics = this.originalNoPhysics;
        }
        this.previousCamera = null;
        this.capturedLevel = null;
        this.capturedPlayer = null;
        this.sneakingAtStart = false;
        this.originalNoPhysicsCaptured = false;
        this.staticViewWasApplied = false;
        this.captured = false;
        this.clearMovement();
    }

    private static boolean toggle(String key, boolean value) {
        boolean next = !value;
        saveSetting(key, Boolean.toString(next));
        return next;
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static float readFloat(String key, float fallback, float min, float max) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : clamp(Float.parseFloat(value), min, max);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
