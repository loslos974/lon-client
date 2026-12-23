package com.example.examplemod.client.module;

import com.example.examplemod.client.Combat;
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
public final class TriggerBotV2Module {
    private Module options=ModuleManager.TRIGGER_V2;
    private int tick;
    private int targetId = Integer.MIN_VALUE;
    private int attackAfterTick;
    private int critWait;

    public void tick(Minecraft client) {
        Module current = ModuleManager.TRIGGER_V3.isEnabled() ? ModuleManager.TRIGGER_V3 : ModuleManager.TRIGGER_V2;
        if (options!=current) { reset(); options=current; }
        if (!options.isEnabled() || ModuleManager.TRIGGER_BOT.isEnabled() || client.player == null
            || client.level == null || client.gameMode == null || client.screen != null
            || client.player.isUsingItem() || client.gameMode.isDestroying()
            || (options.on("Hold attack") && (client.options.keyAttack == null || !client.options.keyAttack.isDown()))
            || (options.on("Weapons only") && !holdingMeleeWeapon(client))) {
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
            this.attackAfterTick = this.tick + options.value("Reaction");
            this.critWait = 0;
        }
        var weapon=client.player.getMainHandItem();
        float minimum=options==ModuleManager.TRIGGER_V3 ? .01f*options.value(
            weapon.is(ItemTags.SWORDS)?"Sword":weapon.is(ItemTags.AXES)?"Axe":"Other") : 1f;
        if (this.tick < this.attackAfterTick || client.player.getAttackStrengthScale(0.0F) < minimum) {
            return;
        }
        if (options.on("Wait hurt") && target.hurtTime > 0) return;
        if (options.on("Skip shields") && target.isBlocking()
                && target.getLookAngle().dot(client.player.position().subtract(target.position())) > 0) return;
        if ((!options.on("Crit mode on jump only") || client.options.keyJump.isDown()) && !this.critsAllow(client)) {
            return;
        }

        Combat.attack(client);
        this.critWait = 0;
    }

    private boolean matches(Minecraft client, LivingEntity target) {
        if (target == client.player || target.isRemoved() || !target.isAlive() || target.isSpectator()
            || (!options.on("Invisible") && target.isInvisible()) || com.example.examplemod.client.ExampleModClient.instance.combat.filtered(target) || !client.player.isWithinEntityInteractionRange(target,0)) {
            return false;
        }
        if (target instanceof Player) {
            return options.on("Players");
        }
        return options.on("Hostile mobs") && target instanceof Monster;
    }

    private boolean critsAllow(Minecraft client) {
        if (options.value("Critical hits") == 0) {
            return true;
        }
        boolean fallingCrit = !client.player.onGround() && client.player.getDeltaMovement().y < 0.0
            && !client.player.isInWater() && !client.player.isPassenger();
        if (fallingCrit) {
            this.critWait = 0;
            return true;
        }
        if (options.value("Critical hits") == 2) {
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
        return held.is(ItemTags.SWORDS) || held.is(ItemTags.SPEARS) || held.is(ItemTags.AXES)
            || held.getItem() instanceof MaceItem || held.getItem() instanceof TridentItem;
    }

    public void reset() {
        this.targetId = Integer.MIN_VALUE;
        this.attackAfterTick = 0;
        this.critWait = 0;
    }

}
