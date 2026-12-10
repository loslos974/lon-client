package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.EntityHitResult;

/** Crosshair trigger with reaction, target, weapon, and critical-hit controls. */
public final class TriggerBotV2Module extends Module {
    private static final String[] CRIT_MODES = {"Off", "Smart", "Only"};

    private int reaction = readBound("trigger_v2_reaction", 3, 0, 10);
    private int critMode = readBound("trigger_v2_crits", 1, 0, CRIT_MODES.length - 1);
    private boolean holdAttack = readBool("trigger_v2_hold_attack", false);
    private boolean players = readBool("trigger_v2_players", true);
    private boolean hostiles = readBool("trigger_v2_hostiles", false);
    private boolean invisible = readBool("trigger_v2_invisible", false);
    private boolean weaponsOnly = readBool("trigger_v2_weapons", true);
    private int tick;
    private int targetId = Integer.MIN_VALUE;
    private int attackAfterTick;
    private int critWait;

    public TriggerBotV2Module() {
        super("TRIGGER BOT V2", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || ModuleManager.TRIGGER_BOT.isEnabled() || client.player == null
            || client.level == null || client.gameMode == null || client.gui.screen() != null
            || client.player.isUsingItem() || CombatPause.blocks(client)
            || (this.holdAttack && (client.options.keyAttack == null || !client.options.keyAttack.isDown()))
            || (this.weaponsOnly && !holdingMeleeWeapon(client))) {
            this.reset();
            return;
        }
        this.tick++;
        if (!(client.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
            || !this.matches(client, target)) {
            this.targetId = Integer.MIN_VALUE;
            this.attackAfterTick = 0;
            this.critWait = 0;
            return;
        }

        if (target.getId() != this.targetId) {
            this.targetId = target.getId();
            this.attackAfterTick = this.tick + this.reaction;
            this.critWait = 0;
        }
        if (this.tick < this.attackAfterTick || client.player.getAttackStrengthScale(0.0F) < 1.0F) {
            return;
        }
        if (!this.critsAllow(client)) {
            return;
        }

        ClickQueue.requestAttack();
        this.critWait = 0;
    }

    private boolean matches(Minecraft client, LivingEntity target) {
        if (target == client.player || target.isRemoved() || !target.isAlive() || target.isSpectator()
            || (!this.invisible && target.isInvisible()) || CombatFilter.skip(target)) {
            return false;
        }
        if (target instanceof Player) {
            return this.players;
        }
        return this.hostiles && target instanceof Monster;
    }

    private boolean critsAllow(Minecraft client) {
        if (this.critMode == 0) {
            return true;
        }
        boolean fallingCrit = !client.player.onGround() && client.player.getDeltaMovement().y < 0.0
            && !client.player.isInWater() && !client.player.isPassenger();
        if (fallingCrit) {
            this.critWait = 0;
            return true;
        }
        if (this.critMode == 2) {
            return false;
        }
        if (client.player.onGround() && client.options.keyJump != null && client.options.keyJump.isDown()
            && this.critWait < 12) {
            this.critWait++;
            return false;
        }
        return true;
    }

    private static boolean holdingMeleeWeapon(Minecraft client) {
        ItemStack held = client.player.getMainHandItem();
        return held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES)
            || held.getItem() instanceof MaceItem || held.getItem() instanceof TridentItem;
    }

    private void reset() {
        this.targetId = Integer.MIN_VALUE;
        this.attackAfterTick = 0;
        this.critWait = 0;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (enabled) {
            ModuleManager.TRIGGER_BOT.setEnabled(false);
        } else {
            this.reset();
        }
    }

    @Override
    public void toggle() {
        super.toggle();
        if (this.isEnabled()) {
            ModuleManager.TRIGGER_BOT.setEnabled(false);
        } else {
            this.reset();
        }
    }

    public int getReaction() { return this.reaction; }
    public String getCritMode() { return CRIT_MODES[this.critMode]; }
    public boolean holdsAttack() { return this.holdAttack; }
    public boolean targetsPlayers() { return this.players; }
    public boolean targetsHostiles() { return this.hostiles; }
    public boolean targetsInvisible() { return this.invisible; }
    public boolean weaponsOnly() { return this.weaponsOnly; }

    public void setReaction(int value) {
        this.reaction = Math.clamp(value, 0, 10);
        saveSetting("trigger_v2_reaction", Integer.toString(this.reaction));
    }

    public void cycleCritMode() {
        this.critMode = (this.critMode + 1) % CRIT_MODES.length;
        saveSetting("trigger_v2_crits", Integer.toString(this.critMode));
    }

    public void toggleHoldAttack() { this.holdAttack = this.saveBool("trigger_v2_hold_attack", !this.holdAttack); }
    public void togglePlayers() { this.players = this.saveBool("trigger_v2_players", !this.players); }
    public void toggleHostiles() { this.hostiles = this.saveBool("trigger_v2_hostiles", !this.hostiles); }
    public void toggleInvisible() { this.invisible = this.saveBool("trigger_v2_invisible", !this.invisible); }
    public void toggleWeaponsOnly() { this.weaponsOnly = this.saveBool("trigger_v2_weapons", !this.weaponsOnly); }

    private boolean saveBool(String key, boolean value) {
        saveSetting(key, Boolean.toString(value));
        return value;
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

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
