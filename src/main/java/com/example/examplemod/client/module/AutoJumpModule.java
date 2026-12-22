package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Automatically jumps when grounded, with an optional configurable low hop. */
public final class AutoJumpModule extends Module {
    private boolean lowHop;
    private int jumpIf;
    private float velocityHeight = 0.25F;

    public AutoJumpModule() {
        super("AUTO JUMP", -1, Category.MISC);
        this.lowHop = Boolean.parseBoolean(getSavedSetting("auto_jump_low_hop"));
        this.jumpIf = readInt("auto_jump_condition", 2, 0, 2);
        this.velocityHeight = readFloat("auto_jump_velocity", 0.25F, 0.0F, 2.0F);
    }

    public void tick(Minecraft client) {
        if (!isEnabled() || client.player == null || client.level == null || client.gui.screen() != null
            || ModuleManager.SCHEMATIC_BUILDER.ownsMovement(client)) return;
        var player = client.player;
        if (!player.onGround() || player.isCrouching() || player.isInWater() || player.isPassenger()
            || player.isFallFlying() || !shouldJump(client)) return;
        if (this.lowHop) {
            Vec3 velocity = player.getDeltaMovement();
            player.setDeltaMovement(velocity.x, this.velocityHeight, velocity.z);
        } else {
            player.jumpFromGround();
        }
    }

    private boolean shouldJump(Minecraft client) {
        boolean moving = client.options.keyUp.isDown() || client.options.keyDown.isDown()
            || client.options.keyLeft.isDown() || client.options.keyRight.isDown();
        return switch (this.jumpIf) {
            case 0 -> client.player.isSprinting() && moving;
            case 1 -> moving;
            default -> true;
        };
    }

    public boolean lowHop() { return this.lowHop; }
    public int jumpIf() { return this.jumpIf; }
    public float velocityHeight() { return this.velocityHeight; }
    public String jumpIfName() { return new String[]{"Sprinting", "Walking", "Always"}[this.jumpIf]; }
    public void toggleMode() { this.lowHop = !this.lowHop; saveSetting("auto_jump_low_hop", Boolean.toString(this.lowHop)); }
    public void cycleJumpIf() { this.jumpIf = (this.jumpIf + 1) % 3; saveSetting("auto_jump_condition", Integer.toString(this.jumpIf)); }
    public void setVelocityHeight(float value) {
        this.velocityHeight = Math.max(0.0F, Math.min(2.0F, value));
        saveSetting("auto_jump_velocity", Float.toString(this.velocityHeight));
    }

    private static int readInt(String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(getSavedSetting(key)))); }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static float readFloat(String key, float fallback, float min, float max) {
        try { return Math.max(min, Math.min(max, Float.parseFloat(getSavedSetting(key)))); }
        catch (RuntimeException ignored) { return fallback; }
    }
}
