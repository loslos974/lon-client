package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Random;

/** Attacks when the crosshair is already on a configured entity. It does not turn the camera. */
public final class TriggerBotModule extends Module {
    private static final String[] TARGETS = {"Players", "Hostile", "All"};

    private int target = readInt("trigger_target", 0, TARGETS.length);
    private boolean respectCooldown = readBool("trigger_cooldown", true);
    private boolean jitter = readBool("trigger_jitter", false);
    private boolean armed;
    private long readyAtNanos;
    private final Random rng = new Random();

    public TriggerBotModule() {
        super("TRIGGER BOT", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || ModuleManager.TRIGGER_BOT_V2.isEnabled() || client.player == null || client.level == null || client.gui.screen() != null
            || client.player.isUsingItem() || CombatPause.blocks(client)) {
            this.reset();
            return;
        }
        if (!(client.hitResult instanceof EntityHitResult entityHit) || !this.matches(client, entityHit.getEntity())) {
            this.reset();
            return;
        }
        if (this.respectCooldown && client.player.getAttackStrengthScale(0.0F) < 1.0F) {
            this.reset();
            return;
        }
        long now = System.nanoTime();
        if (this.respectCooldown && this.jitter) {
            if (!this.armed) {
                double delay = 50.0 + this.rng.nextGaussian() * 30.0;
                delay = Math.max(0.0, Math.min(150.0, delay));
                this.readyAtNanos = now + (long) (delay * 1_000_000.0);
                this.armed = true;
            }
            if (now < this.readyAtNanos) {
                return;
            }
        }
        ClickQueue.requestAttack();
        this.reset();
    }

    private boolean matches(Minecraft client, net.minecraft.world.entity.Entity entity) {
        if (CombatFilter.skip(entity)) {
            return false;
        }
        if (!(entity instanceof LivingEntity living) || living == client.player || !living.isAlive()
            || living.isSpectator()) {
            return false;
        }
        return switch (this.target) {
            case 1 -> living instanceof Monster;
            case 2 -> true;
            default -> living instanceof Player;
        };
    }

    private void reset() {
        this.armed = false;
        this.readyAtNanos = 0L;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (enabled) {
            ModuleManager.TRIGGER_BOT_V2.setEnabled(false);
        } else {
            this.reset();
        }
    }

    @Override
    public void toggle() {
        super.toggle();
        if (this.isEnabled()) {
            ModuleManager.TRIGGER_BOT_V2.setEnabled(false);
        } else {
            this.reset();
        }
    }

    @Override
    protected String getToggleNote() {
        return this.getTargetName();
    }

    public String getTargetName() {
        return TARGETS[this.target];
    }

    public boolean respectsCooldown() {
        return this.respectCooldown;
    }

    public boolean jitters() {
        return this.jitter;
    }

    public void cycleTarget() {
        this.target = (this.target + 1) % TARGETS.length;
        saveSetting("trigger_target", Integer.toString(this.target));
    }

    public void toggleCooldown() {
        this.respectCooldown = !this.respectCooldown;
        saveSetting("trigger_cooldown", Boolean.toString(this.respectCooldown));
    }

    public void toggleJitter() {
        this.jitter = !this.jitter;
        saveSetting("trigger_jitter", Boolean.toString(this.jitter));
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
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
