package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.mixin.MinecraftInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;
import static com.example.examplemod.client.module.ModuleManager.*;

public final class Combat {
    public final com.example.examplemod.client.module.AimAssistV2Module follow=new com.example.examplemod.client.module.AimAssistV2Module();
    public final com.example.examplemod.client.module.AimAssistV3Module followV3 = new com.example.examplemod.client.module.AimAssistV3Module();
    private final com.example.examplemod.client.module.TriggerBotV2Module triggerV2=new com.example.examplemod.client.module.TriggerBotV2Module();
    public boolean filtered(Entity e) {
        if(protectedPlayer(e)) return true;
        if(e instanceof Player p) {
            if (p.isCreative() || p.isSleeping()) return true;
            if (ANTI_BOT.isEnabled() && ANTI_BOT.on("Check player list") && Minecraft.getInstance().player.connection.getPlayerInfo(p.getUUID())==null) return true;
            if (ANTI_BOT.isEnabled() && ANTI_BOT.on("Skip invisible") && p.isInvisible()) return true;
        }
        return false;
    }
    private final ClientProfiles config;
    private final GuiMotion.Clock clock = new GuiMotion.Clock();
    private LivingEntity aiming, trigger, pending, target;
    private int reaction, comboId, combo, criticalWait, waitForJump, stopForward;
    private long nextClick, lastAttack, lastHit, lastTarget, lastCombo;
    private double reach;
    private float zoom = 1;
    private boolean jump;
    private int lastReset=-100;

    public Combat(ClientProfiles config) { this.config = config; }

    public boolean friend(Entity e) {
        if (!(e instanceof Player other)) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        return teammate(other) || config.isFriend(other.getUUID()) || (FRIEND_GUARD.on("Protect teammates")
            && p != null && p.getTeam() != null && p.isAlliedTo(other));
    }
    private boolean teammate(Entity entity) {
        var p = Minecraft.getInstance().player;
        if (!TEAMS.isEnabled() || p == null || !(entity instanceof Player other) || other == p) return false;
        if (p.getTeam() != null && p.getTeam() == other.getTeam() || TEAMS.on("Allies") && p.isAlliedTo(other)) return true;
        if (TEAMS.on("Name color")) {
            var color = p.getDisplayName().getStyle().getColor();
            if (color != null && color.equals(other.getDisplayName().getStyle().getColor())) return true;
            if (p.getTeam() != null && other.getTeam() != null && p.getTeam().getColor().isColor()
                    && p.getTeam().getColor() == other.getTeam().getColor()) return true;
        }
        if (!TEAMS.on("Helmet color")) return false;
        var head = net.minecraft.world.entity.EquipmentSlot.HEAD;
        var dye = net.minecraft.core.component.DataComponents.DYED_COLOR;
        var color = p.getItemBySlot(head).get(dye);
        return color != null && color.equals(other.getItemBySlot(head).get(dye));
    }
    public boolean protectedPlayer(Entity e) { return FRIEND_GUARD.isEnabled() ? friend(e) : teammate(e); }
    public static boolean weapon(ItemStack item) {
        return item.is(ItemTags.SWORDS) || item.is(ItemTags.AXES) || item.is(ItemTags.SPEARS)
            || item.is(Items.TRIDENT) || item.is(Items.MACE);
    }

    public static LivingEntity underCursor(Minecraft mc) {
        return mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    private boolean eligible(LocalPlayer p, LivingEntity e, Module mode) {
        if (e == null || p == e || e.isRemoved() || !e.isAlive() || e.isSpectator() || !e.isAttackable()
            || protectedPlayer(e) || p.isPassengerOfSameVehicle(e)) return false;
        if (ANTI_BOT.isEnabled() && ANTI_BOT.on("Skip invisible") && e.isInvisibleTo(p)) return false;
        if (e instanceof Player other) {
            if (other.isCreative() || other.isSleeping()) return false;
            if (ANTI_BOT.isEnabled() && ANTI_BOT.on("Check player list")
                && p.connection.getPlayerInfo(other.getUUID()) == null) return false;
        } else if (!mode.on("Hostile mobs") || !(e instanceof Monster)) return false;
        return p.hasLineOfSight(e);
    }

    private static boolean allowed(Minecraft mc, Module m) {
        return m.isEnabled() && (!m.on("Weapons only") || weapon(mc.player.getMainHandItem()))
            && (m == KILL_AURA || !m.on("Hold attack") || mc.options.keyAttack.isDown());
    }

    /** Search only the configured neighborhood on a game tick. Rendering follows the cached target. */
    private LivingEntity choose(Minecraft mc, Module mode) {
        LocalPlayer p = mc.player;
        double range = mode.value("Range") / 10.0;
        double limit = Math.cos(Math.toRadians(mode.value("Field of view") / 2.0));
        double best = Double.POSITIVE_INFINITY;
        int priority = mode == AIM_ASSIST ? 2 : mode.value("Priority");
        LivingEntity candidate = null;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var entities = mode.on("Hostile mobs")
            ? mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range)) : mc.level.players();
        for (LivingEntity e : entities) {
            if (e == p) continue;
            double distance = e.getBoundingBox().distanceToSqr(eye);
            if (distance > range * range) continue;
            Vec3 direction = point(e).subtract(eye).normalize();
            double dot = look.dot(direction);
            if (dot < limit || !eligible(p, e, mode)) continue;
            double score = switch (priority) {
                case 1 -> e.getHealth() + e.getAbsorptionAmount() + distance * .001;
                case 2 -> (1.0 - dot) * 100 + distance * .002;
                default -> distance;
            };
            if (e == aiming) score *= .90;
            if (score < best) { best = score; candidate = e; }
        }
        return candidate;
    }
    private static Vec3 point(LivingEntity e) { return e.position().add(0, e.getEyeHeight() * .86, 0); }

    private boolean critsAllow(Minecraft mc, Module mode) {
        int critical = mode.value("Critical hits");
        if (critical == 0) return true;
        LocalPlayer p = mc.player;
        boolean airborne = !p.onGround() && !p.isInWater() && !p.isPassenger() && !p.onClimbable() && !p.isFallFlying();
        if (airborne && p.fallDistance > 0 && p.getDeltaMovement().y < 0 && !p.isSprinting()) return true;
        if (critical == 2) return false;
        if ((airborne || mc.options.keyJump.isDown()) && criticalWait++ < 12) return false;
        return true;
    }

    /** Called once per tick after item actions have claimed the hand. */
    public void tick(Minecraft mc, boolean handBusy) {
        long now = System.nanoTime();
        if (lastCombo != 0 && now - lastCombo > 1_800_000_000L) combo = 0;
        LivingEntity hover = underCursor(mc);
        if ((hud(TARGET) || hud(TARGET_V2) || hud(POPS) || TARGET_ESP.isEnabled()) && TARGET.on("On hover") && hover != null && hover.isAlive()) {
            target = hover; lastTarget = now;
        }
        if (target != null && (target.isRemoved() || now - lastTarget > TARGET.value("Stay visible") * 1_000_000_000L)) target = null;
        if (now - lastAttack > 700_000_000L) pending = null;
        if (handBusy || mc.player.isUsingItem() || mc.gameMode.isDestroying()) { pause(); return; }
        triggerV2.tick(mc);
        boolean aura = allowed(mc, KILL_AURA);
        aiming = aura ? choose(mc, KILL_AURA) : allowed(mc, AIM_ASSIST) ? choose(mc, AIM_ASSIST) : null;
        Module mode = aura ? KILL_AURA : allowed(mc, TRIGGER_BOT) ? TRIGGER_BOT : null;
        if (mode == null || hover == null || (aura && hover != aiming) || !eligible(mc.player, hover, mode)
                || !mc.player.isWithinEntityInteractionRange(hover, 0)) {
            trigger = null;
            criticalWait = 0;
        } else {
            if (hover != trigger) { trigger = hover; reaction = aura ? 0 : TRIGGER_BOT.value("Reaction"); criticalWait = 0; }
            if (reaction > 0) reaction--;
            else if (mc.player.getAttackStrengthScale(0) >= .999f && critsAllow(mc, mode)) {
                attack(mc);
                criticalWait = 0;
            }
        }
        if (AUTO_CLICKER.isEnabled() && mc.options.keyAttack.isDown() && now >= nextClick
                && (!AUTO_CLICKER.on("Weapons only") || weapon(mc.player.getMainHandItem()))
                && (!AUTO_CLICKER.on("Wait for cooldown") || mc.player.getAttackStrengthScale(0) >= .999f)
                && (hover == null || !protectedPlayer(hover))) {
            attack(mc);
            nextClick = now + 1_000_000_000L / AUTO_CLICKER.value("Clicks per second");
        }
    }

    public static void attack(Minecraft mc) { ((MinecraftInvoker) mc).lon11$attack(); }

    public void frame(Minecraft mc, boolean canAim) {
        float dt = clock.tick();
        com.example.examplemod.client.module.MaceActions.frame(mc,canAim,dt);
        canAim &= !com.example.examplemod.client.module.MaceActions.busy();
        float targetZoom = ZOOM.isActive() && mc.screen == null ? ZOOM.value("Magnification") : 1;
        zoom = MOTION.isEnabled() ? GuiMotion.damp(zoom, targetZoom, dt, .075f) : targetZoom;
        if(canAim && AIM_V2.isEnabled() && !mc.player.isUsingItem() && !mc.gameMode.isDestroying()) follow.tick(mc);
        else follow.reset();
        if (canAim && (AIM_V3.isEnabled() || AIM_V4.isEnabled())) followV3.frame(mc, this, dt);
        else followV3.reset();
        if (!canAim || aiming == null || !aiming.isAlive() || aiming.isRemoved() || mc.player.isUsingItem()) return;
        Module mode = KILL_AURA.isEnabled() ? KILL_AURA : AIM_ASSIST;
        if (!allowed(mc, mode)) return;
        LocalPlayer p = mc.player;
        Vec3 v = point(aiming).subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(v.y, v.horizontalDistance()));
        float step = mode.value("Turn speed") * dt;
        float gain = mode == AIM_ASSIST ? 1f - (float) Math.exp(-dt * 9) : 1f;
        p.setYRot(p.getYRot() + Math.clamp(Mth.wrapDegrees(yaw - p.getYRot()) * gain, -step, step));
        if (mode == KILL_AURA || mode.on("Vertical aim")) {
            float delta = Math.clamp((pitch - p.getXRot()) * gain, -step, step);
            p.setXRot(Math.clamp(p.getXRot() + delta, -90f, 90f));
        }
    }

    public void onAttack(Minecraft mc, LivingEntity living) {
        ExampleModClient.instance.fights.attack(living);
        pending = target = living;
        lastTarget = lastAttack = System.nanoTime();
        reach = mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == living
            ? mc.player.getEyePosition().distanceTo(hit.getLocation())
            : Math.sqrt(living.getBoundingBox().distanceToSqr(mc.player.getEyePosition()));
        if (W_TAP.isEnabled() && (!W_TAP.on("Players only") || living instanceof Player)
                && mc.player.isSprinting() && mc.options.keyUp.isDown()) stopForward = W_TAP.value("Release");
    }

    /** Confirm our own melee event. A nearby mob taking unrelated damage must not count as a hit. */
    public void onDamage(Minecraft mc, ClientboundDamageEventPacket event) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        if (event.entityId() == p.getId()) {
            combo = 0;
            if (AUTO_RESET.isEnabled() && p.onGround() && !p.isInWater() && p.level().getEntity(event.sourceCauseId()) instanceof net.minecraft.world.entity.player.Player other
                    && other!=p && (p.tickCount<lastReset || p.tickCount-lastReset>=AUTO_RESET.value("Cooldown"))) {
                jump=true; waitForJump=2; lastReset=p.tickCount;
            } else if (JUMP_RESET.isEnabled() && event.sourceCauseId() >= 0 && p.onGround() && !p.isInWater()
                    && ThreadLocalRandom.current().nextInt(100) < JUMP_RESET.value("Chance")) {
                jump = true; waitForJump = 2;
            }
        }
        if (pending == null || pending.getId() != event.entityId() || event.sourceCauseId() != p.getId()
                || event.sourceDirectId() != p.getId() || System.nanoTime() - lastAttack > 700_000_000L) return;
        lastHit = lastCombo = lastTarget = System.nanoTime();
        combo = comboId == pending.getId() ? combo + 1 : 1;
        comboId = pending.getId();
        ExampleModClient.instance.duel.confirm(p.tickCount);
        ExampleModClient.instance.fights.hit(pending,combo);
        pending = null;
        if (HIT_SOUND.isEnabled()) {
            SoundEvent sound = switch (HIT_SOUND.value("Sound")) {
                case 1 -> SoundEvents.NOTE_BLOCK_HAT.value();
                case 2 -> SoundEvents.NOTE_BLOCK_BELL.value();
                default -> SoundEvents.NOTE_BLOCK_CHIME.value();
            };
            p.playSound(sound, HIT_SOUND.value("Volume") / 100f, 1.5f);
        }
    }

    public boolean consumeForwardPause() {
        if (stopForward <= 0 || !W_TAP.isEnabled()) return false;
        stopForward--;
        return true;
    }
    public boolean consumeJump(boolean moving) {
        var reset=AUTO_RESET.isEnabled()?AUTO_RESET:JUMP_RESET;
        if (!jump || !reset.isEnabled() || waitForJump-- <= 0) return false;
        if (reset.on("Moving only") && !moving) return false;
        jump = false;
        return true;
    }

    public float zoom() { return zoom; }
    public int combo() { return combo; }
    public double reach() { return reach; }
    public long lastHit() { return lastHit; }
    public LivingEntity target() { return target; }
    public void pause() { triggerV2.reset(); follow.reset(); followV3.reset(); aiming = trigger = null; reaction = criticalWait = 0; }
    public void suspend() { pause(); stopForward = waitForJump = 0; jump = false; }
    public void clear() {
        suspend();
        pending = target = null;
        combo = comboId = 0; reach = 0; zoom = 1;
        nextClick = lastAttack = lastHit = lastTarget = lastCombo = 0;
        clock.reset();
    }
}
