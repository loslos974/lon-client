package com.example.examplemod.client.module;

import com.example.examplemod.client.RealInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;

/** Selects a hotbar axe visibly before attacking a blocking player. */
public final class ShieldBreakerModule extends Module {
    private boolean autoMode;
    private boolean switchBack = true;
    private int range = 4;
    private int attackDelay = 8;
    private int returnDelay = 2;
    private int ticks;
    private int nextAttackTick;
    private int returnAtTick = -1;
    private int originalSlot = -1;
    private int axeSlot = -1;
    private boolean swapSent;
    private boolean axeSelected;

    public ShieldBreakerModule() {
        super("SHIELD BREAKER", -1, Category.COMBAT);
        this.autoMode = Boolean.parseBoolean(getSavedSetting("shield_breaker_auto"));
        this.switchBack = readBoolean("shield_breaker_switch_back", true);
        this.range = readInt("shield_breaker_range", 4, 1, 6);
        this.attackDelay = readInt("shield_breaker_attack_delay", 8, 1, 20);
        this.returnDelay = readInt("shield_breaker_return_delay", 2, 1, 10);
    }

    public void tick(Minecraft client) {
        this.ticks++;
        if (!isEnabled() || client.player == null || client.level == null || client.gameMode == null
            || client.gui.screen() != null) {
            restore(client);
            return;
        }
        if (this.returnAtTick >= 0 && this.ticks >= this.returnAtTick) {
            restore(client);
            return;
        }
        if (!(client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit)
            || !(hit.getEntity() instanceof Player target) || !target.isBlocking()
            || client.player.distanceToSqr(target) > this.range * this.range) {
            return;
        }
        if (!this.autoMode && (client.options == null || !client.options.keyAttack.isDown())) return;

        int selected = client.player.getInventory().getSelectedSlot();
        if (this.axeSelected && selected != this.axeSlot) {
            // A manual slot change wins; do not keep pulling the player's selection back to the axe.
            this.originalSlot = -1;
            this.axeSlot = -1;
            this.swapSent = false;
            this.axeSelected = false;
            return;
        }
        if (this.axeSlot < 0) this.axeSlot = bestAxe(client.player);
        if (this.axeSlot < 0) return;
        if (selected != this.axeSlot) {
            if (this.originalSlot < 0) this.originalSlot = selected;
            if (!this.swapSent) {
                RealInput.hotbar(client, this.axeSlot);
                this.swapSent = true;
            }
            return;
        }
        this.swapSent = false;
        this.axeSelected = true;
        if (this.autoMode && this.ticks >= this.nextAttackTick) {
            client.gameMode.attack(client.player, target);
            client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            this.nextAttackTick = this.ticks + this.attackDelay;
            if (this.switchBack) this.returnAtTick = this.ticks + this.returnDelay;
        }
    }

    public void beforeAttack(LocalPlayer player, Entity target) {
        if (!isEnabled() || !(target instanceof Player other) || !other.isBlocking()) return;
        if (player.getInventory().getSelectedSlot() == this.axeSlot && this.switchBack) {
            this.returnAtTick = this.ticks + this.returnDelay;
        }
    }

    private static int bestAxe(LocalPlayer player) {
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getItem(i).getItem() instanceof AxeItem) return i;
        }
        return -1;
    }

    private void restore(Minecraft client) {
        if (this.switchBack && client != null && client.player != null && this.originalSlot >= 0
            && client.player.getInventory().getSelectedSlot() == this.axeSlot) {
            RealInput.hotbar(client, this.originalSlot);
        }
        this.originalSlot = -1;
        this.axeSlot = -1;
        this.swapSent = false;
        this.axeSelected = false;
        this.returnAtTick = -1;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) restore(Minecraft.getInstance());
    }

    public boolean autoMode() { return this.autoMode; }
    public boolean switchBack() { return this.switchBack; }
    public int range() { return this.range; }
    public int attackDelay() { return this.attackDelay; }
    public int returnDelay() { return this.returnDelay; }
    public void cycleMode() { this.autoMode = !this.autoMode; saveSetting("shield_breaker_auto", Boolean.toString(this.autoMode)); }
    public void toggleSwitchBack() { this.switchBack = !this.switchBack; saveSetting("shield_breaker_switch_back", Boolean.toString(this.switchBack)); }
    public void setRange(int value) { this.range = clamp(value, 1, 6); saveSetting("shield_breaker_range", Integer.toString(this.range)); }
    public void setAttackDelay(int value) { this.attackDelay = clamp(value, 1, 20); saveSetting("shield_breaker_attack_delay", Integer.toString(this.attackDelay)); }
    public void setReturnDelay(int value) { this.returnDelay = clamp(value, 1, 10); saveSetting("shield_breaker_return_delay", Integer.toString(this.returnDelay)); }
    @Override public String panelNote() { return "Selects an axe visibly when you target a blocking player."; }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    private static int readInt(String key, int fallback, int min, int max) {
        try { return clamp(Integer.parseInt(getSavedSetting(key)), min, max); }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
