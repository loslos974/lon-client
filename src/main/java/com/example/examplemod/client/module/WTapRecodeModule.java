package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;

/** Briefly releases forward after a charged sprint hit, optionally adding an S tap. */
public final class WTapRecodeModule extends Module {
    private static final String[] MODES = {"W Tap", "S Tap"};
    private int mode = readBound("wtap_v2_mode", 0, 0, MODES.length - 1);
    private int holdTicks = readBound("wtap_v2_hold", 1, 1, 3);
    private boolean eligibleHit;
    private int tapsRemaining;
    private int lastAppliedTick = Integer.MIN_VALUE;

    public WTapRecodeModule() {
        super("W TAP RECODE", -1, Category.COMBAT);
    }

    public void beforeAttack(LocalPlayer player, Entity target) {
        this.eligibleHit = this.isEnabled() && player != null && target instanceof LivingEntity
            && player.isSprinting() && player.getAttackStrengthScale(0.0F) > 0.9F
            && Minecraft.getInstance().options != null
            && Minecraft.getInstance().options.keyUp.isDown();
    }

    public void afterAttack() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (this.eligibleHit && player != null) {
            this.tapsRemaining = this.holdTicks;
            this.lastAppliedTick = player.tickCount;
        }
        this.eligibleHit = false;
    }

    public Input apply(LocalPlayer player, Input input) {
        if (!this.isEnabled() || this.tapsRemaining <= 0 || player == null
            || this.lastAppliedTick == player.tickCount) {
            return input;
        }
        this.lastAppliedTick = player.tickCount;
        this.tapsRemaining--;
        boolean backward = input.backward() || this.mode == 1;
        return new Input(false, backward, input.left(), input.right(), input.jump(), input.shift(), input.sprint());
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) this.reset();
    }

    @Override
    public void toggle() {
        super.toggle();
        if (!this.isEnabled()) this.reset();
    }

    private void reset() {
        this.eligibleHit = false;
        this.tapsRemaining = 0;
        this.lastAppliedTick = Integer.MIN_VALUE;
    }

    public String getModeName() { return MODES[this.mode]; }
    public int getHoldTicks() { return this.holdTicks; }

    public void cycleMode() {
        this.mode = (this.mode + 1) % MODES.length;
        saveSetting("wtap_v2_mode", Integer.toString(this.mode));
    }

    public void setHoldTicks(int value) {
        this.holdTicks = Math.clamp(value, 1, 3);
        saveSetting("wtap_v2_hold", Integer.toString(this.holdTicks));
    }

    private static int readBound(String key, int fallback, int min, int max) {
        String value = getSavedSetting(key);
        if (value == null) return fallback;
        try {
            return Math.clamp(Integer.parseInt(value), min, max);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
