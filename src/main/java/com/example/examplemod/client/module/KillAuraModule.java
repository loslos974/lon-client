package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Attackable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * AUTISM Client KillAura (GPL-3.0) running inside Triple T. Targets are selected from the enabled
 * HOSTILE, PASSIVE, and PLAYERS categories in the ClickGUI. Use only where automated PvP is permitted.
 *
 * // explanation: option indexes
 * HOSTILES, PASSIVE, and PLAYERS independently control hostile mobs, passive/neutral mobs, and other
 * players. Sleeping players are skipped. Neutral mobs that have a persistent anger target matching
 * the local player use HOSTILES; otherwise they use PASSIVE.
 * SILENT keeps your camera still and only substitutes the aim yaw/pitch into the movement packet.
 * PACKET sends ServerboundAttackPacket and also runs the local attack; with it off, the normal
 * gameMode.attack path is used. MISS occasionally aims beside the target and swings without hitting.
 * AUTO_SWORD moves the hotbar to the best sword, or to an axe while a shield break is active.
 * SWITCH_BACK remembers the slot you were on and returns to it after the swing. SHIELD_BREAK holds
 * an axe target for a few ticks after the shield drops and bypasses the click timer for that hit.
 * CRITICALS delays the swing while a jump would still produce a critical hit. HIT_MARKER draws a
 * red box on a confirmed hurt. HITSOUND plays examplemod:hitsound when that hurt is confirmed.
 *
 * // explanation: timing constants
 * HURT_TIME skips entities that were just hit, so the aura does not keep selecting an invulnerable
 * hurt flash. SCAN_ADDITION is extra blocks added to reach while choosing a target, then removed
 * after a hit so the next search is not stuck on the same far entity. CPS_MIN/MAX and CLICK_CYCLE
 * build a 20-tick pattern of 5 to 8 clicks instead of swinging every tick. ENFORCED_CLICK forces a
 * click attempt about once a second if the pattern produced a gap. SWITCH_BACK_TICKS is how long
 * the swapped weapon stays selected. SHIELD_BREAK_HOLD_TICKS keeps treating a target as blocking
 * for a short time after the shield animation ends. SHIELD_DISABLE_TICKS is how long an axe stun
 * counts as already broken. POST_USE_SUPPRESS_TICKS stops attacks right after you use an item.
 * HIT_CONFIRM_TICKS is how long the aura waits to see the target's hurtTime rise before drawing
 * the marker. The miss distances push the aim point just outside the hitbox. The window and
 * throttled step limits slow the aim in the frames around a swing so the turn does not snap.
 * AIM insets keep sampled points off the exact edge of the box, where a ray often misses.
 */
public final class KillAuraModule extends Module {
    public static final int HOSTILES = 0;
    public static final int PASSIVE = 1;
    public static final int PLAYERS = 2;
    public static final int SILENT = 3;
    public static final int PACKET = 4;
    public static final int MISS = 5;
    public static final int AUTO_SWORD = 6;
    public static final int SWITCH_BACK = 7;
    public static final int SHIELD_BREAK = 8;
    public static final int CRITICALS = 9;
    public static final int HIT_MARKER = 10;
    public static final int HITSOUND = 11;
    public static final String[] OPTION_LABELS = {
            "HOSTILE", "PASSIVE", "PLAYERS", "SILENT", "PACKET", "MISS",
            "SWORD", "SWAP BACK", "SHIELD", "CRITS", "MARKER", "HITSOUND"
    };
    private static final String[] OPTION_KEYS = {
            "killaura_hostiles", "killaura_passive", "killaura_players", "killaura_silent",
            "killaura_packet", "killaura_miss", "killaura_auto_sword", "killaura_switch_back",
            "killaura_shield_break", "killaura_criticals", "killaura_hit_marker", "killaura_hitsound"
    };
    // All three target categories are enabled by default; the ClickGUI can turn each category off.
    private static final boolean[] OPTION_DEFAULTS = {
            true, true, true, true, false, false, true, true, true, false, true, true
    };
    private static final String[] TARGETING_MODES = {"TYPE", "HP", "DISTANCE", "FOV", "HURT TIME", "AGE"};
    private static final String[] THROWABLE_MODES = {"MAIN", "BOTH"};

    static final int HURT_TIME = 10;
    static final double SCAN_ADDITION_MIN = 2.0;
    static final double SCAN_ADDITION_MAX = 3.0;
    static final int CPS_MIN = 5;
    static final int CPS_MAX = 8;
    static final int CLICK_CYCLE = 20;
    static final int CLICK_ITERATIONS = 2;
    static final long ENFORCED_CLICK_INTERVAL_MS = 1_000L;
    static final int SWITCH_BACK_TICKS = 20;
    static final int SHIELD_BREAK_HOLD_TICKS = 10;
    static final int SHIELD_DISABLE_TICKS = 100;
    static final int POST_USE_SUPPRESS_TICKS = 3;
    static final int HIT_CONFIRM_TICKS = 8;
    static final double MISS_LATERAL_MIN = 0.10;
    static final double MISS_LATERAL_MAX = 0.20;
    static final double MISS_DEPTH_JITTER = 0.10;
    static final double MISS_VERTICAL_JITTER = 0.02;
    static final long ATTACK_ACCURACY_WINDOW_MS = 60L;
    static final float WINDOW_MAX_YAW_STEP = 12.0F;
    static final float WINDOW_MAX_PITCH_STEP = 6.0F;
    static final float THROTTLED_MAX_YAW_STEP = 5.5F;
    static final float THROTTLED_MAX_PITCH_STEP = 1.2F;
    static final float WHIFF_CONVERGENCE_DEG = 2.0F;
    static final double AIM_HORIZONTAL_INSET = 0.12;
    static final double AIM_VERTICAL_INSET = 0.20;
    private static final double[] AIM_SCAN_HORIZONTAL = {0.12, 0.31, 0.50, 0.69, 0.88};
    private static final double[] AIM_SCAN_VERTICAL = {0.20, 0.35, 0.50, 0.65, 0.80};
    private static final long HIT_MARKER_DURATION_MS = 500L;
    private static final int ACCENT_RGB = 0x00FF3B3B;
    public static final int[] MARKER_COLORS = {
        0xFFFF3B3B, 0xFFFF9B55, 0xFFFFE14A, 0xFF65D99B, 0xFF75DDEE, 0xFF7C9BFF, 0xFFD57CFF, 0xFFF4F7FB
    };
    private int markerColor = readMarkerColor();
    private static final SoundEvent HIT_SOUND =
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "hitsound"));

    private final boolean[] options = new boolean[OPTION_KEYS.length];
    private int targeting = readIndex("killaura_targeting", 3, TARGETING_MODES.length);
    private int throwables = readIndex("killaura_throwables", 0, THROWABLE_MODES.length);
    private float fov = readFloat("killaura_fov_cone", 180.0F, 10.0F, 360.0F);
    private int missChance = readIndex("killaura_miss_chance", 5, 20) + 1;

    private final Random random = new Random();
    private final AimPointTracker aimPointTracker = new AimPointTracker(new Random());
    private final Clicker clicker = new Clicker();
    private final Random missRandom = new Random();
    private final MissState missState = new MissState();
    private final AccuracyGovernor accuracyGovernor = new AccuracyGovernor();

    private LivingEntity currentTarget;
    private double closestSquaredEnemyDistance;
    private double scanAddition = nextScanAddition();
    private int tickCounter;
    private int previousSlot = -1;
    private int switchedToSlot = -1;
    private int switchBackTicks;
    private int hotbarChangeTick = Integer.MIN_VALUE;
    private int lastShieldSeenTick = Integer.MIN_VALUE;
    private int shieldHoldEntityId = -1;
    private int shieldBreakLandedTick = Integer.MIN_VALUE;
    private int shieldBreakLandedEntityId = -1;
    private int postUseSuppressTicks;
    private int pendingHitEntityId = -1;
    private int pendingHitPrevHurtTime;
    private int pendingHitTicks;
    private float nextCooldown = 1.0F;
    private float clickOffsetTicks;
    private boolean attackQueued;
    private volatile AABB hitMarkerBox;
    private volatile long hitMarkerAtMs;

    public KillAuraModule() {
        super("KILL AURA", -1, Category.COMBAT);
        for (int option = 0; option < OPTION_KEYS.length; option++) {
            String saved = getSavedSetting(OPTION_KEYS[option]);
            this.options[option] = saved == null ? OPTION_DEFAULTS[option] : Boolean.parseBoolean(saved);
        }
        this.clickOffsetTicks = this.rollClickOffsetTicks();
    }

    public boolean isOptionOn(int option) { return this.options[option]; }
    public String getTargetingName() { return TARGETING_MODES[this.targeting]; }
    public String getThrowablesName() { return THROWABLE_MODES[this.throwables]; }
    public float getFov() { return this.fov; }
    public int getMissChance() { return this.missChance; }
    public int getMarkerColor() { return this.markerColor; }

    public void setMarkerColor(int color) {
        this.markerColor = 0xFF000000 | (color & 0x00FFFFFF);
        saveSetting("killaura_marker_color", Integer.toHexString(this.markerColor));
    }

    private static int readMarkerColor() {
        String value = getSavedSetting("killaura_marker_color");
        if (value == null) {
            return 0xFF000000 | ACCENT_RGB;
        }
        try {
            return 0xFF000000 | (int) Long.parseLong(value, 16);
        } catch (NumberFormatException ignored) {
            return 0xFF000000 | ACCENT_RGB;
        }
    }
    public LivingEntity getCurrentTarget() { return this.currentTarget; }
    public boolean isSilent() { return this.options[SILENT]; }

    // explanation: the LocalPlayer mixin reads this at the start of the player tick. A null return
    // leaves the camera rotation alone. A rotation is returned only while the module is on, silent
    // aim is on, and a turn is in progress. The
    // mixin copies that yaw and pitch onto the player so the movement packet carries the aim, then
    // puts the camera angles back at the end of the tick.
    public KillAuraRotations.Rotation silentPacketRotation() {
        if (!this.isEnabled() || !this.options[SILENT] || !KillAuraRotations.hasCurrentRotation()) {
            return null;
        }
        Minecraft client = Minecraft.getInstance();
        return isAllowedMultiplayerWorld(client) ? KillAuraRotations.getCurrentRotation() : null;
    }

    // explanation: flips one combat option and writes it to the settings file. Turning off auto
    // sword or shield break immediately restores the hotbar slot and forgets the shield target, so
    // the aura does not keep holding an axe after you disable those features. Turning off switch
    // back forgets the saved slot so it will not snap back later.
    public void toggleOption(int option) {
        this.options[option] = !this.options[option];
        saveSetting(OPTION_KEYS[option], Boolean.toString(this.options[option]));
        if ((option == AUTO_SWORD || option == SHIELD_BREAK) && !this.options[option]) {
            this.restorePreviousSlot(Minecraft.getInstance());
            this.shieldHoldEntityId = -1;
            this.lastShieldSeenTick = Integer.MIN_VALUE;
        } else if (option == SWITCH_BACK && !this.options[option]) {
            this.previousSlot = -1;
            this.switchBackTicks = 0;
        }
    }

    // explanation: moves the sort order through TYPE, HP, DISTANCE, FOV, HURT TIME and AGE.
    // TYPE prefers players, then hostiles, then angry neutral mobs. The others sort by that value.
    public void cycleTargeting() {
        this.targeting = (this.targeting + 1) % TARGETING_MODES.length;
        saveSetting("killaura_targeting", Integer.toString(this.targeting));
    }

    // explanation: MAIN pauses the aura whenever the main hand is a pearl, snowball, egg, bottle,
    // potion or wind charge. BOTH also pauses when that item is only in the offhand, so a throw
    // you start yourself is not interrupted by an attack swing.
    public void cycleThrowables() {
        this.throwables = (this.throwables + 1) % THROWABLE_MODES.length;
        saveSetting("killaura_throwables", Integer.toString(this.throwables));
    }

    // explanation: the aim cone in degrees, snapped to tens. A target is kept only when the angle
    // from your real camera to the centre of its box is within half of this value.
    public void setFov(float fov) {
        this.fov = Mth.clamp(Math.round(fov / 10.0F) * 10.0F, 10.0F, 360.0F);
        saveSetting("killaura_fov_cone", Float.toString(this.fov));
    }

    // explanation: percent chance, from 1 to 20, that a ready click becomes a deliberate miss.
    // The saved value is stored as chance minus one so older index-style settings still load.
    public void setMissChance(int chance) {
        this.missChance = Mth.clamp(chance, 1, 20);
        saveSetting("killaura_miss_chance", Integer.toString(this.missChance - 1));
    }

    // explanation: the attack is not sent during the early client tick. The player tick first
    // writes the aim into the movement packet, and this method runs at the end of that tick, while
    // the silent rotation is still applied, so the swing and the look describe the same direction.
    public void flushQueuedAttack(LocalPlayer player) {
        if (!this.attackQueued) {
            return;
        }
        this.attackQueued = false;
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || player == null || client.gameMode == null || !isAllowedMultiplayerWorld(client)) {
            return;
        }
        this.attackPhase(client, player);
    }

    // explanation: one combat frame. If the multiplayer connection is no longer valid, the module stops. Otherwise it advances the click pattern, confirms any pending hit marker, and
    // bails out while you are mining, using an item, holding a throwable, looking at a screen, or
    // dead. On a normal frame it picks a target and an aim point, steps the human rotation toward
    // that point, and queues the attack for the end of the player tick.
    public void tick(Minecraft client) {
        this.attackQueued = false;
        if (this.isEnabled() && !isAllowedMultiplayerWorld(client)) {

            return;
        }
        LocalPlayer player = client.player;
        if (!this.isEnabled() || player == null || client.level == null || client.gameMode == null) {
            this.resetRuntime();
            return;
        }
        if (ModuleManager.SCAFFOLD.blocksCombat()) {
            KillAuraRotations.reset();
            return;
        }
        this.tickCounter++;
        boolean usingItem = player.isUsingItem();
        if (usingItem) {
            this.postUseSuppressTicks = POST_USE_SUPPRESS_TICKS;
        } else if (this.postUseSuppressTicks > 0) {
            this.postUseSuppressTicks--;
        }
        this.clicker.tick();
        this.confirmHitFeedback(client);

        boolean throwable = this.holdsInstantThrowable(player);
        if (client.gameMode.isDestroying() || usingItem || throwable || client.gui.screen() != null
                || !this.canRun(player)) {
            this.currentTarget = null;
            this.missState.clear();
            KillAuraRotations.beginWindDown();
            KillAuraRotations.update(player, KillAuraRotations.TURN_SPEED, KillAuraRotations.TURN_SPEED);
            this.applyVisibleRotation(player);
            this.recordOutgoingRotation(player);
            this.tickSwitchBack(client, player);
            return;
        }

        boolean postAttackWindow = this.accuracyGovernor.attackedRecently();
        this.updateTargetRotation(client, player, postAttackWindow);
        this.tickSwitchBack(client, player);

        boolean inAttackWindow = postAttackWindow || this.attackImminentThisTick(client, player);
        boolean throttle = inAttackWindow && this.accuracyGovernor.speedAtRisk();
        KillAuraRotations.update(player,
                !inAttackWindow ? KillAuraRotations.TURN_SPEED
                        : throttle ? THROTTLED_MAX_YAW_STEP : WINDOW_MAX_YAW_STEP,
                !inAttackWindow ? KillAuraRotations.TURN_SPEED
                        : throttle ? THROTTLED_MAX_PITCH_STEP : WINDOW_MAX_PITCH_STEP);
        this.applyVisibleRotation(player);
        this.attackQueued = true;
        this.recordOutgoingRotation(player);
    }

    // explanation: true in a loaded world, including singleplayer, so mobs can be attacked there.
    // The client, player, and level checks keep it from running at the main menu.
    private boolean isAllowedMultiplayerWorld(Minecraft client) {
        return client.player != null
                && client.level != null
                && client.getConnection() != null;
    }

    // explanation: when silent aim is off, the stepped yaw and pitch are written onto the player,
    // so the camera itself turns toward the target. Silent aim skips this and lets the mixin
    // apply the same angles only for the movement packet.
    private void applyVisibleRotation(LocalPlayer player) {
        if (this.options[SILENT]) {
            return;
        }
        KillAuraRotations.Rotation rotation = KillAuraRotations.getCurrentRotation();
        if (rotation != null) {
            player.setYRot(rotation.yaw());
            player.setXRot(rotation.pitch());
        }
    }

    // explanation: tells the accuracy governor what yaw and pitch were actually produced this tick
    // and what a perfect yaw toward the target's feet would have been. The governor uses that
    // error to slow later turns if the recent aim has been too exact.
    private void recordOutgoingRotation(LocalPlayer player) {
        KillAuraRotations.Rotation sent = KillAuraRotations.getCurrentRotation();
        if (sent == null) {
            sent = KillAuraRotations.playerRotation(player);
        }
        this.accuracyGovernor.onOutgoingRotation(sent.yaw(), sent.pitch(), this.perfectYaw(player, this.currentTarget));
    }

    private float perfectYaw(LocalPlayer player, LivingEntity target) {
        if (target == null) {
            return Float.NaN;
        }
        return (float) (Math.toDegrees(Math.atan2(target.getZ() - player.getZ(), target.getX() - player.getX())) - 90.0);
    }

    private boolean canRun(LocalPlayer player) {
        return !player.isDeadOrDying() && !player.isSpectator() && !ModuleManager.FREECAM.isFreecamActive();
    }

    private static boolean isInstantThrowable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof EnderpearlItem || item instanceof SnowballItem || item instanceof EggItem
                || item instanceof ExperienceBottleItem || item instanceof ThrowablePotionItem
                || item instanceof WindChargeItem;
    }

    private boolean holdsInstantThrowable(LocalPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        if (isInstantThrowable(mainHand)) {
            return true;
        }
        if (this.throwables == 0 && !mainHand.isEmpty()) {
            return false;
        }
        return isInstantThrowable(player.getOffhandItem());
    }

    // explanation: candidates are ordered by the selected targeting mode, then by whether they are
    // inside normal attack range. Always evaluate them in that order so a previously selected
    // player cannot lock the aura and prevent enabled mob categories from being considered.
    private void updateTargetRotation(Minecraft client, LocalPlayer player, boolean inAttackWindow) {
        boolean allowExcursion = !this.accuracyGovernor.errorAtRisk();
        double interactionRange = interactionRange(player);
        double normalRangeSq = interactionRange * interactionRange;
        double maximumRange = this.closestSquaredEnemyDistance > normalRangeSq
                ? this.scanRange(player)
                : interactionRange;

        List<LivingEntity> filtered = new ArrayList<>();
        for (LivingEntity entity : this.collectTargets(client, player)) {
            if (boxedDistanceSqr(entity, player) <= maximumRange * maximumRange) {
                filtered.add(entity);
            }
        }
        // Keep the comparator's priority within each range group. Entities inside normal reach
        // should still come before candidates that only fit the temporary scan extension.
        filtered.sort(Comparator.comparingInt(
                entity -> boxedDistanceSqr(entity, player) <= normalRangeSq ? 0 : 1));

        LivingEntity chosen = null;
        KillAuraRotations.Rotation chosenRotation = null;
        Vec3 eyes = player.getEyePosition();

        for (LivingEntity entity : filtered) {
            AABB box = entity.getBoundingBox();
            KillAuraRotations.Rotation rotation;

            if (entity == this.currentTarget) {
                // Keep the smoother aim-point tracking when the current target still wins
                // according to the configured target ordering.
                Vec3 preferred = this.aimPointTracker.advance(entity.getId(), box, eyes,
                        inAttackWindow, allowExcursion);
                rotation = this.rotationForAimPoint(client, player, entity, maximumRange, preferred);
            } else {
                Vec3 acquisition = safeAimPoint(box, 0.50, 0.56, 0.50);
                rotation = this.findRotation(client, player, entity, maximumRange, acquisition);
                if (rotation != null) {
                    Vec3 preferred = this.aimPointTracker.begin(entity.getId(), box, eyes,
                            inAttackWindow, allowExcursion);
                    KillAuraRotations.Rotation tracked = this.rotationForAimPoint(
                            client, player, entity, maximumRange, preferred);
                    if (tracked != null) {
                        rotation = tracked;
                    }
                }
            }

            // A candidate may be in the list but hidden behind a block or impossible to aim at.
            // Skip it and try the next enabled target type instead of giving up on mob targets.
            if (rotation == null) {
                continue;
            }

            chosen = entity;
            chosenRotation = rotation;
            break;
        }

        if (chosen != null && chosenRotation != null) {
            KillAuraRotations.setTarget(this.applyMissOverride(player, chosen, chosenRotation));
        } else {
            this.aimPointTracker.clear();
            this.missState.clear();
            KillAuraRotations.beginWindDown();
        }
        this.currentTarget = chosen;
    }

    // explanation: walks every entity the client is rendering, keeps living ones that pass
    // validate, sorts them with the selected priority, and remembers the closest squared distance
    // so the scan range can extend a little past normal reach when nothing is already in range.
    private List<LivingEntity> collectTargets(Minecraft client, LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        List<LivingEntity> entities = new ArrayList<>();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && this.validate(living, player, eyes)) {
                entities.add(living);
            }
        }
        entities.sort(this.targetComparator(player));
        this.closestSquaredEnemyDistance = Double.MAX_VALUE;
        for (LivingEntity entity : entities) {
            this.closestSquaredEnemyDistance = Math.min(this.closestSquaredEnemyDistance, boxedDistanceSqr(entity, player));
        }
        return entities;
    }

    // explanation: rejects self, removed or recently hurt entities, category-disabled targets, and
    // entities outside the configured camera FOV cone.
    private boolean validate(LivingEntity entity, LocalPlayer player, Vec3 eyes) {
        if (entity == player || entity.isRemoved() || entity.hurtTime > HURT_TIME
            || CombatFilter.skip(entity) || !this.shouldBeAttacked(entity, player)) {
            return false;
        }
        return this.crosshairAngle(player, entity, eyes) <= this.fov * 0.5F;
    }

    // explanation: targets must be alive, attackable, and pickable. Self and vehicle-related entities
    // are excluded. The ClickGUI category toggles determine which living entities are valid targets.
    private boolean shouldBeAttacked(LivingEntity entity, LocalPlayer player) {
        if (!(entity instanceof Attackable) || !EntitySelector.CAN_BE_PICKED.test(entity) || !entity.isAlive()) {
            return false;
        }
        if (entity == player || entity.hasPassenger(player) || player.isPassengerOfSameVehicle(entity)) {
            return false;
        }

        // Players have their own category and sleeping players should not be selected.
        if (entity instanceof Player other) {
            return !other.isSleeping() && this.options[PLAYERS];
        }

        // Neutral mobs can implement Enemy even while calm, so classify them by persistent anger first.
        if (entity instanceof NeutralMob neutral) {
            EntityReference<LivingEntity> angerTarget = neutral.getPersistentAngerTarget();
            return angerTarget != null && angerTarget.matches(player)
                    ? this.options[HOSTILES]
                    : this.options[PASSIVE];
        }
        if (entity instanceof Enemy) {
            return this.options[HOSTILES];
        }
        return this.options[PASSIVE];
    }

    private Comparator<LivingEntity> targetComparator(LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        return switch (this.targeting) {
            case 0 -> Comparator.comparingInt(entity -> typeWeight(entity, player));
            case 1 -> Comparator.comparingDouble(LivingEntity::getHealth);
            case 2 -> Comparator.comparingDouble(entity -> boxedDistanceSqr(entity, player));
            case 4 -> Comparator.comparingInt(entity -> entity.hurtTime);
            case 5 -> Comparator.comparingInt(entity -> -entity.tickCount);
            default -> Comparator.comparingDouble(entity -> this.crosshairAngle(player, entity, eyes));
        };
    }

    private static int typeWeight(LivingEntity entity, LocalPlayer player) {
        if (entity instanceof Player) {
            return 0;
        }
        if (entity instanceof Enemy) {
            return 1;
        }
        if (entity instanceof NeutralMob neutral) {
            EntityReference<LivingEntity> angerTarget = neutral.getPersistentAngerTarget();
            if (angerTarget != null && angerTarget.matches(player)) {
                return 2;
            }
        }
        return Integer.MAX_VALUE;
    }

    private float crosshairAngle(LocalPlayer player, LivingEntity entity, Vec3 eyes) {
        KillAuraRotations.Rotation toCenter = KillAuraRotations.lookingAt(entity.getBoundingBox().getCenter(), eyes);
        return KillAuraRotations.rotationAngleTo(KillAuraRotations.playerRotation(player), toCenter);
    }

    private static double boxedDistanceSqr(LivingEntity entity, LocalPlayer player) {
        return entity.getBoundingBox().inflate(entity.getPickRadius()).distanceToSqr(player.getEyePosition());
    }

    private static double interactionRange(LocalPlayer player) {
        return player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
    }

    private double scanRange(LocalPlayer player) {
        return interactionRange(player) + this.scanAddition;
    }

    // explanation: tries the preferred point first. If that ray hits a block or misses the box, it
    // samples a 5 by 5 by 5 grid of inset points and keeps the visible one closest to the current
    // aim, with a small penalty for being far from the preferred point.
    private KillAuraRotations.Rotation findRotation(Minecraft client, LocalPlayer player, Entity entity,
                                                    double range, Vec3 preferredPoint) {
        Vec3 eyes = player.getEyePosition();
        AABB box = entity.getBoundingBox();
        double rangeSq = range * range;
        Vec3 preferred = clampToSafeAimPoint(box, preferredPoint);
        KillAuraRotations.Rotation direct = this.visibleInteriorRotation(client, player, eyes, box, preferred, rangeSq);
        if (direct != null) {
            return direct;
        }
        KillAuraRotations.Rotation reference = KillAuraRotations.getCurrentRotation();
        if (reference == null) {
            reference = KillAuraRotations.playerRotation(player);
        }
        KillAuraRotations.Rotation best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        double diagonal = Math.max(1.0E-6, Math.sqrt(box.getXsize() * box.getXsize()
                + box.getYsize() * box.getYsize() + box.getZsize() * box.getZsize()));
        for (double x : AIM_SCAN_HORIZONTAL) {
            for (double y : AIM_SCAN_VERTICAL) {
                for (double z : AIM_SCAN_HORIZONTAL) {
                    Vec3 point = safeAimPoint(box, x, y, z);
                    KillAuraRotations.Rotation candidate = this.visibleInteriorRotation(client, player, eyes, box, point, rangeSq);
                    if (candidate == null) {
                        continue;
                    }
                    double score = KillAuraRotations.rotationAngleTo(reference, candidate)
                            + Math.sqrt(point.distanceToSqr(preferred)) / diagonal * 8.0;
                    if (score < bestScore) {
                        best = candidate;
                        bestScore = score;
                    }
                }
            }
        }
        return best;
    }

    private KillAuraRotations.Rotation rotationForAimPoint(Minecraft client, LocalPlayer player, Entity entity,
                                                           double range, Vec3 point) {
        if (!entity.getBoundingBox().contains(point)) {
            return KillAuraRotations.lookingAt(point, player.getEyePosition());
        }
        return this.findRotation(client, player, entity, range, point);
    }

    // explanation: accepts a point only when a short ray from the eyes meets the box inside attack
    // range and the same segment does not hit a collider block. The returned rotation looks at the
    // point, not at the box centre, so the later hit test and this aim agree.
    private KillAuraRotations.Rotation visibleInteriorRotation(Minecraft client, LocalPlayer player, Vec3 eyes,
                                                               AABB box, Vec3 point, double rangeSq) {
        if (eyes.distanceToSqr(point) <= 1.0E-12) {
            return null;
        }
        Vec3 hit = box.contains(eyes) ? eyes
                : box.clip(eyes, eyes.add(point.subtract(eyes).scale(1.25))).orElse(null);
        if (hit == null || !(eyes.distanceToSqr(hit) < rangeSq)) {
            return null;
        }
        if (client.level.clip(new ClipContext(eyes, hit, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() != HitResult.Type.MISS) {
            return null;
        }
        return KillAuraRotations.lookingAt(point, eyes);
    }

    private static Vec3 safeAimPoint(AABB box, double x, double y, double z) {
        double safeX = Mth.clamp(x, AIM_HORIZONTAL_INSET, 1.0 - AIM_HORIZONTAL_INSET);
        double safeY = Mth.clamp(y, AIM_VERTICAL_INSET, 1.0 - AIM_VERTICAL_INSET);
        double safeZ = Mth.clamp(z, AIM_HORIZONTAL_INSET, 1.0 - AIM_HORIZONTAL_INSET);
        return new Vec3(box.minX + box.getXsize() * safeX, box.minY + box.getYsize() * safeY,
                box.minZ + box.getZsize() * safeZ);
    }

    private static Vec3 clampToSafeAimPoint(AABB box, Vec3 point) {
        if (point == null) {
            return safeAimPoint(box, 0.50, 0.56, 0.50);
        }
        return safeAimPoint(box, normalized(point.x, box.minX, box.maxX),
                normalized(point.y, box.minY, box.maxY), normalized(point.z, box.minZ, box.maxZ));
    }

    private static double normalized(double value, double min, double max) {
        double size = max - min;
        return size > 1.0E-9 ? (value - min) / size : 0.5;
    }

    // explanation: casts the current aim forward by the interaction range and accepts the hit only
    // when it is this exact target, the impact is inside range, and no block sits between the eyes
    // and that impact. This is the gate every real swing has to pass.
    private EntityHitResult isLookingAtEntity(Minecraft client, LocalPlayer player, Entity target,
                                              KillAuraRotations.Rotation rotation, double range) {
        Vec3 eyes = player.getEyePosition();
        Vec3 direction = Vec3.directionFromRotation(rotation.pitch(), rotation.yaw());
        Vec3 end = eyes.add(direction.scale(range));
        AABB search = player.getBoundingBox().expandTowards(direction.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eyes, end, search,
                EntitySelector.CAN_BE_PICKED.and(entity -> entity == target), range * range);
        if (hit == null || hit.getEntity() != target) {
            return null;
        }
        if (eyes.distanceToSqr(hit.getLocation()) > range * range) {
            return null;
        }
        if (client.level.clip(new ClipContext(eyes, hit.getLocation(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
            return null;
        }
        return hit;
    }

    // explanation: if a miss is pending, the hand swings only once the aim has converged on the
    // miss point, and no attack packet is sent. Otherwise the current rotation is tested and, when
    // it hits, attackTarget runs the weapon swap, cooldown and the actual hit.
    private void attackPhase(Minecraft client, LocalPlayer player) {
        LivingEntity target = this.currentTarget;
        if (target == null) {
            return;
        }
        if (this.missState.isPending()) {
            if (this.missState.isFireTick()) {
                KillAuraRotations.Rotation current = KillAuraRotations.getCurrentRotation();
                KillAuraRotations.Rotation toMiss = KillAuraRotations.lookingAt(this.missState.point(), player.getEyePosition());
                if (current == null || KillAuraRotations.rotationAngleTo(current, toMiss) > WHIFF_CONVERGENCE_DEG) {
                    return;
                }
                player.swing(InteractionHand.MAIN_HAND);
                this.missState.advance();
            } else {
                this.missState.advance();
            }
            return;
        }
        KillAuraRotations.Rotation rotation = KillAuraRotations.getCurrentRotation();
        if (rotation == null) {
            rotation = KillAuraRotations.playerRotation(player);
        }
        this.attackTarget(client, player, target, rotation);
    }

    // explanation: true on a click tick when the weapon cooldown allows a hit and the aim ray is
    // already on the target. The rotation stepper uses this to slow down in the frames just before
    // the swing instead of snapping the last few degrees.
    private boolean attackImminentThisTick(Minecraft client, LocalPlayer player) {
        LivingEntity target = this.currentTarget;
        if (target == null || this.missState.isPending() || !this.clicker.isClickTick()) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        if (!this.canAttackNow(player, target, stack, this.shieldBreakHitPending(player, target))) {
            return false;
        }
        KillAuraRotations.Rotation rotation = KillAuraRotations.getCurrentRotation();
        if (rotation == null) {
            rotation = KillAuraRotations.playerRotation(player);
        }
        EntityHitResult hit = this.isLookingAtEntity(client, player, target, rotation, interactionRange(player));
        return hit != null && attackRangeAllows(player, hit.getLocation());
    }

    // explanation: requires a confirmed ray hit inside the item's attack range. A weapon swap or a
    // due switch-back consumes the tick without swinging. A shield-break hit may ignore the click
    // pattern. The clicker then calls attackEntity once the attack-strength cooldown has passed.
    private void attackTarget(Minecraft client, LocalPlayer player, LivingEntity target,
                              KillAuraRotations.Rotation rotation) {
        EntityHitResult attackHit = this.isLookingAtEntity(client, player, target, rotation, interactionRange(player));
        if (attackHit == null || !attackRangeAllows(player, attackHit.getLocation())) {
            return;
        }
        if (this.prepareWeaponSwitchTick(player, target) || this.performDueSwitchBack(player)) {
            return;
        }
        ItemStack mainHand = player.getMainHandItem();
        boolean shieldBreakHit = this.shieldBreakHitPending(player, target);
        if ((!this.clicker.isClickTick() && !shieldBreakHit)
                || !this.canAttackNow(player, target, mainHand, shieldBreakHit)) {
            return;
        }
        this.clicker.shieldBreakBypass = shieldBreakHit;
        this.clickerPrepareForAttack(player, () -> {
            if (!this.canAttackNow(player, target, mainHand, shieldBreakHit)) {
                return false;
            }
            if (!this.attackEntity(client, player, target)) {
                return false;
            }
            boolean brokeShield = shieldBreakHit && mainHand.is(ItemTags.AXES);
            if (brokeShield) {
                this.shieldBreakLandedTick = this.tickCounter;
                this.shieldBreakLandedEntityId = target.getId();
            }
            this.accuracyGovernor.onAttackSent();
            this.missState.onAttackFired();
            if (this.options[SWITCH_BACK] && this.previousSlot >= 0) {
                this.switchBackTicks = brokeShield ? 0 : SWITCH_BACK_TICKS;
            }
            this.scanAddition = this.nextScanAddition();
            return true;
        });
    }

    // explanation: while a miss is already running, the aim is forced onto that outside point.
    // A new miss is rolled only on a click tick, when misses are enabled, the hit would not be
    // lethal, and a shield break is not waiting. The chance is missChance percent.
    private KillAuraRotations.Rotation applyMissOverride(LocalPlayer player, LivingEntity target,
                                                         KillAuraRotations.Rotation rotation) {
        if (this.missState.isPending()) {
            if (this.missState.matches(target.getId())) {
                return KillAuraRotations.lookingAt(this.missState.point(), player.getEyePosition());
            }
            this.missState.clear();
            return rotation;
        }
        if (!this.missState.mayRoll() || !this.options[MISS] || !this.clicker.isClickTick()) {
            return rotation;
        }
        if (!this.canAttackNow(player, target, player.getMainHandItem(), false) || this.wouldBeLethal(player, target)
                || this.shieldBreakHitPending(player, target)) {
            return rotation;
        }
        if (this.missRandom.nextDouble() >= this.missChance * 0.01) {
            return rotation;
        }
        this.missState.begin(target.getId(), missAimPoint(target.getBoundingBox(), player.getEyePosition(), this.missRandom));
        return KillAuraRotations.lookingAt(this.missState.point(), player.getEyePosition());
    }

    private boolean wouldBeLethal(LocalPlayer player, LivingEntity target) {
        return target.getHealth() <= player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.5;
    }

    static Vec3 missAimPoint(AABB box, Vec3 eyes, Random random) {
        Vec3 center = box.getCenter();
        double halfWidth = Math.min(box.getXsize(), box.getZsize()) * 0.5;
        double lateral = halfWidth + MISS_LATERAL_MIN + random.nextDouble() * (MISS_LATERAL_MAX - MISS_LATERAL_MIN);
        if (random.nextBoolean()) {
            lateral = -lateral;
        }
        double depth = (random.nextDouble() * 2.0 - 1.0) * MISS_DEPTH_JITTER;
        double dy = (random.nextDouble() * 2.0 - 1.0) * MISS_VERTICAL_JITTER;
        if (dy == 0.0) {
            dy = 0.01;
        }
        double dx = center.x - eyes.x;
        double dz = center.z - eyes.z;
        double horizontal = Math.max(Math.sqrt(dx * dx + dz * dz), 0.3);
        double dirX = dx / horizontal;
        double dirZ = dz / horizontal;
        return new Vec3(center.x + dirX * depth - dirZ * lateral, center.y + dy, center.z + dirZ * depth + dirX * lateral);
    }

    private static boolean attackRangeAllows(LocalPlayer player, Vec3 point) {
        AttackRange attackRange = player.getMainHandItem().get(DataComponents.ATTACK_RANGE);
        if (attackRange == null) {
            attackRange = AttackRange.defaultFor(player);
        }
        return attackRange.isInRange(player, point);
    }

    // explanation: blocks the swing when the held item is disabled by the world, the item itself
    // refuses an attack, or the post-use suppress timer is running. With criticals on, it also waits
    // while a jump would still turn into a critical, unless this hit is the shield-break axe hit.
    private boolean canAttackNow(LocalPlayer player, LivingEntity target, ItemStack stack, boolean shieldBreakHit) {
        if (!stack.isItemEnabled(player.level().enabledFeatures()) || player.cannotAttackWithItem(stack, 0)) {
            return false;
        }
        if (this.postUseSuppressTicks > 0) {
            return false;
        }
        return !(this.options[CRITICALS] && !player.isFallFlying() && !shieldBreakHit && this.shouldWaitForCrit(player));
    }

    // explanation: predicts the falling arc for a short time. It waits only when that fall would
    // still be airborne, clear of blocks, and add more damage than swinging immediately.
    private boolean shouldWaitForCrit(LocalPlayer player) {
        double motionY = player.getDeltaMovement().y;
        if (!this.allowsCriticalHit(player) || motionY < -0.08) {
            return false;
        }
        float delay = player.getCurrentItemAttackStrengthDelay();
        float ticker = player.getAttackStrengthScale(0.0F) * delay;
        float ticksTillCrit = Math.max(Math.max(delay * 0.9F - 0.5F - ticker, 0.0F), (float) (motionY / 0.08));
        float damageOnCrit = 0.5F * 0.75F;
        float base = (ticksTillCrit + 0.5F) / delay;
        if (damageOnCrit <= Math.min(0.2F + base * base * 0.8F, 1.0F)) {
            return false;
        }
        AABB box = player.getBoundingBox();
        for (int tick = 0; tick < (int) (ticksTillCrit * 1.3F); tick++) {
            motionY = (motionY - 0.08) * 0.98;
            box = box.move(0.0, motionY, 0.0);
            if (!player.level().noCollision(player, box)) {
                return false;
            }
        }
        return true;
    }

    // explanation: the same situations vanilla refuses a critical: liquids, mounts, cobwebs,
    // levitation, blindness, slow falling, climbing, no gravity, flying, survival fly, or standing
    // on the ground. If any of those is true, the aura does not delay for a crit.
    private boolean allowsCriticalHit(LocalPlayer player) {
        return !ModuleManager.SURVIVAL_FLY.isEnabled()
                && !player.isInLiquid()
                && !player.isPassenger()
                && player.level().getBlockStates(player.getBoundingBox()).noneMatch(state -> state.getBlock() instanceof WebBlock)
                && !player.hasEffect(MobEffects.LEVITATION)
                && !player.hasEffect(MobEffects.BLINDNESS)
                && !player.hasEffect(MobEffects.SLOW_FALLING)
                && !player.onClimbable()
                && !player.isNoGravity()
                && !player.isHandsBusy()
                && !player.getAbilities().flying
                && !player.onGround();
    }

    private void clickerPrepareForAttack(LocalPlayer player, BooleanSupplier attack) {
        if (!this.clicker.canExecuteClickNow(player) || player.isBlocking() || player.isUsingItem()) {
            return;
        }
        this.clicker.click(player, attack);
    }

    // explanation: a piercing weapon uses the game's piercing attack. Packet mode sends an attack
    // packet and also runs the local player attack so the integrated server and the client agree.
    // The normal path calls gameMode.attack, which sends the carried-slot update and the swing.
    private boolean attackEntity(Minecraft client, LocalPlayer player, LivingEntity target) {
        if (!target.isAttackable()) {
            return false;
        }
        var piercing = player.getMainHandItem().get(DataComponents.PIERCING_WEAPON);
        if (piercing != null && !client.gameMode.isSpectator()) {
            client.gameMode.piercingAttack(piercing);
            player.swing(InteractionHand.MAIN_HAND);
            this.queueHitFeedback(target);
            return true;
        }
        if (this.options[PACKET] && client.getConnection() != null) {
            client.getConnection().send(new ServerboundAttackPacket(target.getId()));
            if (!client.gameMode.isSpectator()) {
                player.attack(target);
                player.resetAttackStrengthTicker();
            }
            player.swing(InteractionHand.MAIN_HAND);
            this.queueHitFeedback(target);
            return true;
        }
        client.gameMode.attack(player, target);
        player.swing(InteractionHand.MAIN_HAND);
        player.resetAttackStrengthTicker();
        this.queueHitFeedback(target);
        return true;
    }

    // explanation: when auto sword or a shield break wants a different hotbar slot, this selects
    // it and spends the tick on the swap. The slot you came from is stored when switch back is on,
    // and the aura does not swing on the same tick the selection changes.
    private boolean prepareWeaponSwitchTick(LocalPlayer player, LivingEntity target) {
        boolean shieldBreak = this.shieldBreakEngaged(player, target);
        if (!this.options[AUTO_SWORD] && !shieldBreak) {
            return false;
        }
        Integer slot = this.determineWeaponSlot(player, target, shieldBreak);
        if (slot == null || this.isAutoWeaponBusy(player)) {
            return false;
        }
        int selected = player.getInventory().getSelectedSlot();
        if (selected == slot) {
            return false;
        }
        if (this.options[SWITCH_BACK]) {
            if (this.previousSlot < 0) {
                this.previousSlot = selected;
            }
            this.switchBackTicks = SWITCH_BACK_TICKS;
        }
        if (this.tickCounter == this.hotbarChangeTick) {
            return true;
        }
        player.getInventory().setSelectedSlot(slot);
        this.switchedToSlot = slot;
        this.hotbarChangeTick = this.tickCounter;
        return true;
    }

    // explanation: true while the target is blocking, for a few ticks after that block was last
    // seen, or during the disable window after an axe hit already landed. That window is what makes
    // the aura keep the axe out until the shield stun is over.
    private boolean shieldBreakEngaged(LocalPlayer player, LivingEntity target) {
        if (!this.options[SHIELD_BREAK]) {
            return false;
        }
        if (this.wouldBlockHit(player, target)) {
            this.lastShieldSeenTick = this.tickCounter;
            this.shieldHoldEntityId = target.getId();
            return true;
        }
        if (target instanceof Player && target.getId() == this.shieldBreakLandedEntityId
                && this.tickCounter - this.shieldBreakLandedTick <= SHIELD_DISABLE_TICKS) {
            return false;
        }
        return target.getId() == this.shieldHoldEntityId
                && this.tickCounter - this.lastShieldSeenTick <= SHIELD_BREAK_HOLD_TICKS;
    }

    private boolean shieldBreakHitPending(LocalPlayer player, LivingEntity target) {
        return this.options[SHIELD_BREAK] && this.wouldBlockHit(player, target);
    }

    private boolean wouldBlockHit(LocalPlayer player, LivingEntity target) {
        DamageSource source = target.level().damageSources().playerAttack(player);
        ItemStack blockingStack = target.getItemBlockingWith();
        if (blockingStack == null) {
            return false;
        }
        var blocksAttacks = blockingStack.get(DataComponents.BLOCKS_ATTACKS);
        if (blocksAttacks == null
                || blocksAttacks.bypassedBy().map(tag -> tag.contains(source.typeHolder())).orElse(false)
                || source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return false;
        }
        double horizontalAngle = Math.PI;
        Vec3 sourcePosition = source.getSourcePosition();
        if (sourcePosition != null) {
            Vec3 view = target.calculateViewVector(0.0F, target.getYHeadRot());
            Vec3 offset = sourcePosition.subtract(target.position());
            Vec3 direction = new Vec3(offset.x, 0.0, offset.z).normalize();
            horizontalAngle = Math.acos(direction.dot(view));
        }
        return blocksAttacks.resolveBlockedDamage(source, 1.0F, horizontalAngle) > 0.0F;
    }

    private boolean performDueSwitchBack(LocalPlayer player) {
        if (!this.options[SWITCH_BACK] || this.previousSlot < 0 || this.switchBackTicks > 0) {
            return false;
        }
        if (this.switchedToSlot >= 0 && player.getInventory().getSelectedSlot() != this.switchedToSlot) {
            this.previousSlot = -1;
            this.switchedToSlot = -1;
            return false;
        }
        int back = this.previousSlot;
        if (player.getInventory().getSelectedSlot() == back) {
            this.previousSlot = -1;
            this.switchedToSlot = -1;
            return false;
        }
        if (this.tickCounter == this.hotbarChangeTick) {
            return false;
        }
        player.getInventory().setSelectedSlot(back);
        this.hotbarChangeTick = this.tickCounter;
        this.previousSlot = -1;
        this.switchedToSlot = -1;
        return true;
    }

    // explanation: searches the hotbar for the best sword, or the best axe when the hit has to
    // break a shield. A mace is preferred when a smash attack is available and a shield does not
    // force an axe. The comparison uses attack damage, then durability and enchantments.
    private Integer determineWeaponSlot(LocalPlayer player, LivingEntity target, boolean enforceShield) {
        boolean requiresShield = enforceShield || this.wouldBlockHit(player, target);
        boolean requiresMace = MaceItem.canSmashAttack(player) && (this.hotbarContainsMace(player) || !requiresShield);
        Integer bestSlot = null;
        ItemStack bestStack = null;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            boolean eligible = requiresMace ? stack.getItem() instanceof MaceItem
                    : requiresShield ? stack.is(ItemTags.AXES) : stack.is(ItemTags.SWORDS);
            if (!eligible) {
                continue;
            }
            if (bestStack == null || (requiresMace
                    ? this.compareMaces(player, stack, bestStack)
                    : this.compareWeapons(player, stack, bestStack)) > 0) {
                bestSlot = slot;
                bestStack = stack;
            }
        }
        return bestSlot;
    }

    private boolean hotbarContainsMace(LocalPlayer player) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).getItem() instanceof MaceItem) {
                return true;
            }
        }
        return false;
    }

    private boolean isAutoWeaponBusy(LocalPlayer player) {
        return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && player.getUseItem().has(DataComponents.CONSUMABLE);
    }

    // explanation: counts down the ticks the swapped weapon should stay selected. At zero, and only
    // when there is no current target, it puts the hotbar back on the slot saved before the swap.
    private void tickSwitchBack(Minecraft client, LocalPlayer player) {
        if (!this.options[SWITCH_BACK] || this.previousSlot < 0 || this.switchBackTicks <= 0) {
            return;
        }
        if (this.switchedToSlot >= 0 && player.getInventory().getSelectedSlot() != this.switchedToSlot) {
            this.previousSlot = -1;
            this.switchedToSlot = -1;
            this.switchBackTicks = 0;
            return;
        }
        this.switchBackTicks--;
        if (this.switchBackTicks == 0 && this.currentTarget == null && this.tickCounter != this.hotbarChangeTick) {
            this.restorePreviousSlot(client);
            this.hotbarChangeTick = this.tickCounter;
        }
    }

    private void restorePreviousSlot(Minecraft client) {
        if (this.previousSlot >= 0 && client.player != null
                && client.player.getInventory().getSelectedSlot() != this.previousSlot) {
            client.player.getInventory().setSelectedSlot(this.previousSlot);
        }
        this.previousSlot = -1;
        this.switchedToSlot = -1;
        this.switchBackTicks = 0;
    }

    private int compareWeapons(LocalPlayer player, ItemStack first, ItemStack second) {
        int result = Double.compare(this.estimatedWeaponDamage(player, first), this.estimatedWeaponDamage(player, second));
        if (result != 0) return result;
        result = Double.compare(this.secondaryWeaponValue(player, first), this.secondaryWeaponValue(player, second));
        if (result != 0) return result;
        result = Boolean.compare(first.is(ItemTags.SWORDS), second.is(ItemTags.SWORDS));
        if (result != 0) return result;
        result = Integer.compare(durability(first), durability(second));
        if (result != 0) return result;
        return Integer.compare(enchantableValue(first), enchantableValue(second));
    }

    private int compareMaces(LocalPlayer player, ItemStack first, ItemStack second) {
        int result = Double.compare(this.estimatedMaceDamage(player, first), this.estimatedMaceDamage(player, second));
        if (result != 0) return result;
        result = Integer.compare(durability(first), durability(second));
        if (result != 0) return result;
        return Integer.compare(enchantableValue(first), enchantableValue(second));
    }

    private double estimatedWeaponDamage(LocalPlayer player, ItemStack stack) {
        double damage = attributeValue(player, stack, Attributes.ATTACK_DAMAGE);
        int sharpness = enchantmentLevel(player, stack, Enchantments.SHARPNESS);
        if (sharpness > 0) damage += 0.5 * sharpness + 0.5;
        double speed = attributeValue(player, stack, Attributes.ATTACK_SPEED);
        double probability = Math.pow(0.85, 1.0 / 20.0);
        double adjusted = Math.pow(probability, Math.ceil((20.0 / speed) * 0.9));
        double fire = Math.max(0.0, enchantmentLevel(player, stack, Enchantments.FIRE_ASPECT) * 4.0 - 1.0) * 0.33;
        double factor = enchantmentLevel(player, stack, Enchantments.SMITE) * 0.2
                + enchantmentLevel(player, stack, Enchantments.BANE_OF_ARTHROPODS) * 0.2
                + enchantmentLevel(player, stack, Enchantments.KNOCKBACK) * 0.2;
        return damage * speed * adjusted * (1.0 + factor) + fire;
    }

    private double estimatedMaceDamage(LocalPlayer player, ItemStack stack) {
        double damage = attributeValue(player, stack, Attributes.ATTACK_DAMAGE);
        int sharpness = enchantmentLevel(player, stack, Enchantments.SHARPNESS);
        if (sharpness > 0) damage += 0.5 * sharpness + 0.5;
        double speed = attributeValue(player, stack, Attributes.ATTACK_SPEED);
        double probability = Math.pow(0.85, 1.0 / 20.0);
        double adjusted = Math.pow(probability, Math.ceil((20.0 / speed) * 0.9));
        double factor = enchantmentLevel(player, stack, Enchantments.DENSITY) * 0.5
                + enchantmentLevel(player, stack, Enchantments.BREACH) * 0.15
                + enchantmentLevel(player, stack, Enchantments.SMITE) * 0.2
                + enchantmentLevel(player, stack, Enchantments.BANE_OF_ARTHROPODS) * 0.2
                + enchantmentLevel(player, stack, Enchantments.WIND_BURST) * 0.2;
        return damage * speed * adjusted + factor + 29.0;
    }

    private double secondaryWeaponValue(LocalPlayer player, ItemStack stack) {
        return enchantmentLevel(player, stack, Enchantments.LOOTING) * 0.05
                + enchantmentLevel(player, stack, Enchantments.UNBREAKING) * 0.05
                + enchantmentLevel(player, stack, Enchantments.MENDING) * 0.1
                - enchantmentLevel(player, stack, Enchantments.VANISHING_CURSE) * 0.1
                + enchantmentLevel(player, stack, Enchantments.SWEEPING_EDGE) * 0.2
                + enchantmentLevel(player, stack, Enchantments.KNOCKBACK) * 0.25;
    }

    private static int durability(ItemStack stack) {
        return stack.getMaxDamage() - stack.getDamageValue();
    }

    private static int enchantableValue(ItemStack stack) {
        var enchantable = stack.get(DataComponents.ENCHANTABLE);
        return enchantable == null ? 0 : enchantable.value();
    }

    private static double attributeValue(LocalPlayer player, ItemStack stack, Holder<Attribute> attribute) {
        double base = player.getAttributeBaseValue(attribute);
        var modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        return modifiers == null ? attribute.value().sanitizeValue(base)
                : attribute.value().sanitizeValue(modifiers.compute(attribute, base, EquipmentSlot.MAINHAND));
    }

    private static int enchantmentLevel(LocalPlayer player, ItemStack stack, ResourceKey<Enchantment> key) {
        try {
            Holder<Enchantment> holder = player.level().registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(key);
            return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    private boolean hasCooldown(LocalPlayer player) {
        return player.getAttributeValue(Attributes.ATTACK_SPEED) < 20.0;
    }

    private float currentItemAttackStrengthDelay(LocalPlayer player) {
        return player.getCurrentItemAttackStrengthDelay();
    }

    // explanation: compares charged attack ticks with a full weapon delay plus a small random
    // offset. The requirement is clamped to the weapon delay, because attack strength never charges
    // past 100 percent. A positive offset therefore means "wait until fully charged".
    private boolean isCooldownPassed(LocalPlayer player, int ticks) {
        float delay = this.currentItemAttackStrengthDelay(player);
        if (delay <= 1.0E-3F) {
            return true;
        }
        float chargedTicks = player.getAttackStrengthScale(0.0F) * delay;
        float required = this.nextCooldown * delay + this.clickOffsetTicks - ticks;
        required = Math.min(required, delay);
        return chargedTicks + 1.0E-3F >= required;
    }

    private void newCooldown() {
        this.nextCooldown = 1.0F;
        this.clickOffsetTicks = this.rollClickOffsetTicks();
    }

    private float rollClickOffsetTicks() {
        double magnitude = (this.random.nextDouble() + this.random.nextDouble()) * 0.5;
        return (float) (this.random.nextDouble() < 0.2 ? -magnitude : magnitude);
    }

    private double nextScanAddition() {
        return SCAN_ADDITION_MIN + this.random.nextDouble() * (SCAN_ADDITION_MAX - SCAN_ADDITION_MIN);
    }

    // explanation: remembers the target and its hurtTime at the moment the swing is sent. The
    // marker and hitsound wait until a later tick sees that hurtTime rise, so a whiff stays quiet.
    private void queueHitFeedback(LivingEntity target) {
        if (!this.options[HITSOUND] && !this.options[HIT_MARKER]) {
            return;
        }
        this.pendingHitEntityId = target.getId();
        this.pendingHitPrevHurtTime = target.hurtTime;
        this.pendingHitTicks = HIT_CONFIRM_TICKS;
    }

    private void confirmHitFeedback(Minecraft client) {
        if (this.pendingHitEntityId < 0) {
            return;
        }
        var entity = client.level.getEntity(this.pendingHitEntityId);
        boolean landed = entity instanceof LivingEntity living
                && (living.hurtTime > this.pendingHitPrevHurtTime
                || this.pendingHitPrevHurtTime >= HURT_TIME && living.hurtTime >= HURT_TIME);
        if (landed) {
            if (this.options[HIT_MARKER]) {
                this.hitMarkerBox = entity.getBoundingBox().inflate(entity.getPickRadius());
                this.hitMarkerAtMs = System.currentTimeMillis();
            }
            if (this.options[HITSOUND]) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(HIT_SOUND, 1.0F, 0.7F));
            }
        }
        if (landed || entity == null || --this.pendingHitTicks <= 0) {
            this.pendingHitEntityId = -1;
        }
    }

    @Override
    // explanation: draws the red corner brackets around the last confirmed hit for about half a
    // second. It does nothing when the marker option is off or the timer has expired.
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || !this.options[HIT_MARKER] || client.level == null || client.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        float wave = 0.5F + 0.5F * (float) Math.sin(now * 0.001 * Math.PI * 2.0 * 1.2);
        LivingEntity target = this.currentTarget;
        if (target != null && target.isAlive()) {
            float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            AABB box = target.getBoundingBox().inflate(0.06)
                    .move(target.getPosition(partialTick).subtract(target.position()));
            int rgb = this.markerColor & 0x00FFFFFF;
            int fill = ((0x10 + (int) (0x10 * wave)) << 24) | rgb;
            Gizmos.cuboid(box, GizmoStyle.fill(fill)).setAlwaysOnTop();
            drawCornerBrackets(box, ((0xD0 + (int) (0x2F * wave)) << 24) | rgb);
        }
        AABB marker = this.hitMarkerBox;
        if (marker != null && now - this.hitMarkerAtMs < HIT_MARKER_DURATION_MS) {
            Gizmos.cuboid(marker, GizmoStyle.fill(0x59000000 | (this.markerColor & 0x00FFFFFF))).setAlwaysOnTop();
        }
    }

    private static void drawCornerBrackets(AABB box, int color) {
        double bracket = Math.min(0.35, Math.min(box.getXsize(), Math.min(box.getYsize(), box.getZsize())) * 0.3);
        if (bracket <= 0.0) {
            return;
        }
        for (int corner = 0; corner < 8; corner++) {
            double x = (corner & 1) == 0 ? box.minX : box.maxX;
            double y = (corner & 2) == 0 ? box.minY : box.maxY;
            double z = (corner & 4) == 0 ? box.minZ : box.maxZ;
            double dx = (corner & 1) == 0 ? bracket : -bracket;
            double dy = (corner & 2) == 0 ? bracket : -bracket;
            double dz = (corner & 4) == 0 ? bracket : -bracket;
            Vec3 origin = new Vec3(x, y, z);
            Gizmos.line(origin, new Vec3(x + dx, y, z), color, 2.0F).setAlwaysOnTop();
            Gizmos.line(origin, new Vec3(x, y + dy, z), color, 2.0F).setAlwaysOnTop();
            Gizmos.line(origin, new Vec3(x, y, z + dz), color, 2.0F).setAlwaysOnTop();
        }
    }

    // explanation: puts the hotbar back, drops the target, and clears aim, misses, shield-break
    // memory, the queued attack and the accuracy samples. Called when the module turns off and
    // while it is disabled, so a later enable starts from a still camera.
    private void resetRuntime() {
        this.attackQueued = false;
        this.restorePreviousSlot(Minecraft.getInstance());
        this.currentTarget = null;
        this.aimPointTracker.clear();
        this.missState.clear();
        KillAuraRotations.reset();
        this.lastShieldSeenTick = Integer.MIN_VALUE;
        this.shieldHoldEntityId = -1;
        this.shieldBreakLandedTick = Integer.MIN_VALUE;
        this.shieldBreakLandedEntityId = -1;
        this.postUseSuppressTicks = 0;
        this.pendingHitEntityId = -1;
        this.hitMarkerBox = null;
        this.accuracyGovernor.reset();
    }

    private static int readIndex(String key, int fallback, int count) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Mth.clamp(Integer.parseInt(value), 0, count - 1);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float readFloat(String key, float fallback, float min, float max) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Mth.clamp(Float.parseFloat(value), min, max);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    // explanation: spreads 5 to 8 clicks across each 20-tick cycle and keeps two cycles queued so
    // the pattern does not run out. A shield-break bypass can click even when this tick's slot in
    // the pattern is empty. The enforced click fills a one-second gap so a bad roll cannot stall
    // the aura forever, but the weapon cooldown in isCooldownPassed still has to be ready.
    private final class Clicker {
        private final RollingClickArray clickArray = new RollingClickArray(CLICK_CYCLE, CLICK_ITERATIONS);
        private boolean shieldBreakBypass;
        private static long lastClickTime;

        Clicker() {
            this.fill();
        }

        void tick() {
            if (this.clickArray.advance(1)) {
                int[] cycle = new int[CLICK_CYCLE];
                stabilizedFill(cycle, KillAuraModule.this.random);
                this.clickArray.push(cycle);
            }
        }

        private void fill() {
            this.clickArray.clear();
            int[] cycle = new int[CLICK_CYCLE];
            for (int i = 0; i < this.clickArray.iterations; i++) {
                Arrays.fill(cycle, 0);
                stabilizedFill(cycle, KillAuraModule.this.random);
                this.clickArray.push(cycle);
                this.clickArray.advance(CLICK_CYCLE);
            }
        }

        int getClickAmount(LocalPlayer player, int tick) {
            if (this.isEnforcedClick(player)) {
                return 1;
            }
            return this.clickArray.get(tick);
        }

        private boolean isEnforcedClick(LocalPlayer player) {
            return KillAuraModule.this.hasCooldown(player) && KillAuraModule.this.isCooldownPassed(player, 0)
                    || System.currentTimeMillis() - lastClickTime >= ENFORCED_CLICK_INTERVAL_MS;
        }

        boolean isClickTick() {
            LocalPlayer player = Minecraft.getInstance().player;
            return player != null && this.getClickAmount(player, 0) > 0;
        }

        boolean canExecuteClickNow(LocalPlayer player) {
            return this.shieldBreakBypass || this.getClickAmount(player, 0) > 0
                    && KillAuraModule.this.isCooldownPassed(player, 0);
        }

        void click(LocalPlayer player, BooleanSupplier attack) {
            int amount = this.shieldBreakBypass ? Math.max(1, this.getClickAmount(player, 0))
                    : this.getClickAmount(player, 0);
            for (int i = 0; i < amount; i++) {
                if ((this.shieldBreakBypass || KillAuraModule.this.isCooldownPassed(player, 0)) && attack.getAsBoolean()) {
                    KillAuraModule.this.newCooldown();
                    lastClickTime = System.currentTimeMillis();
                }
            }
        }
    }

    // explanation: a ring buffer of click counts. advance moves the read head, and push writes the
    // next 20-tick pattern into the half of the buffer that is not currently being read.
    static final class RollingClickArray {
        private final int cycleLength;
        final int iterations;
        private final int[] array;
        private int head;

        RollingClickArray(int cycleLength, int iterations) {
            this.cycleLength = cycleLength;
            this.iterations = iterations;
            this.array = new int[cycleLength * iterations];
        }

        int get(int relativeIndex) {
            return this.array[(this.head + relativeIndex) % this.array.length];
        }

        boolean advance(int amount) {
            this.head = (this.head + amount) % this.array.length;
            return this.head % this.cycleLength == 0;
        }

        void clear() {
            Arrays.fill(this.array, 0);
            this.head = 0;
        }

        void push(int[] cycle) {
            if (this.head == 0) {
                System.arraycopy(cycle, 0, this.array, this.cycleLength, this.cycleLength);
            } else if (this.head == this.cycleLength) {
                System.arraycopy(cycle, 0, this.array, 0, this.cycleLength);
            }
        }
    }

    // explanation: places the clicks with nearly even gaps, then shuffles those gaps and rotates
    // the start position so two cycles in a row do not click on the same ticks.
    static void stabilizedFill(int[] cycle, Random random) {
        if (cycle.length == 0) {
            return;
        }
        int clicks = Math.min(cycle.length, CPS_MIN + random.nextInt(CPS_MAX - CPS_MIN + 1));
        int[] gaps = new int[clicks];
        int baseGap = cycle.length / clicks;
        int remainder = cycle.length % clicks;
        Arrays.fill(gaps, baseGap);
        for (int i = 0; i < remainder; i++) {
            gaps[i]++;
        }
        shuffle(gaps, random);
        int position = random.nextInt(cycle.length);
        for (int gap : gaps) {
            cycle[position]++;
            position = (position + gap) % cycle.length;
        }
    }

    private static void shuffle(int[] values, Random random) {
        for (int i = values.length - 1; i > 0; i--) {
            int other = random.nextInt(i + 1);
            int value = values[i];
            values[i] = values[other];
            values[other] = value;
        }
    }

    // explanation: picks a point inside the target box and walks the aim toward it. Between attacks
    // it is allowed a small sideways error so the crosshair is not glued to the same pixel. During
    // the attack window that error is pulled back inside the box so the ray can still connect.
    static final class AimPointTracker {
        static final double FREE_MAX_STEP_DEGREES = 30.0;
        static final double WINDOW_MAX_STEP_DEGREES = 4.0;
        private final Random random;
        private int entityId = Integer.MIN_VALUE;
        private int side = 1;
        private int sideFlipTicks;
        private boolean sideChangePending;
        private int excursionCountdown;
        private int excursionTicksLeft;
        private double excursionDegrees;
        private double errorDegrees = Double.NaN;
        private double verticalOffsetDegrees;
        private double verticalTargetDegrees;
        private int verticalHoldTicks;

        AimPointTracker(Random random) {
            this.random = random;
        }

        Vec3 begin(int targetEntityId, AABB box, Vec3 eyes, boolean inAttackWindow, boolean allowExcursion) {
            if (this.entityId != targetEntityId) {
                this.resetTarget(targetEntityId);
            }
            return this.aimPoint(box, eyes, inAttackWindow, allowExcursion);
        }

        Vec3 advance(int targetEntityId, AABB box, Vec3 eyes, boolean inAttackWindow, boolean allowExcursion) {
            if (this.entityId != targetEntityId) {
                return this.begin(targetEntityId, box, eyes, inAttackWindow, allowExcursion);
            }
            this.tickState(inAttackWindow, allowExcursion);
            return this.aimPoint(box, eyes, inAttackWindow, allowExcursion);
        }

        void clear() {
            this.entityId = Integer.MIN_VALUE;
        }

        private void resetTarget(int targetEntityId) {
            this.entityId = targetEntityId;
            this.side = this.random.nextBoolean() ? 1 : -1;
            this.sideFlipTicks = 2 + this.random.nextInt(4);
            this.sideChangePending = false;
            this.excursionCountdown = 30 + this.random.nextInt(10);
            this.excursionTicksLeft = 0;
            this.errorDegrees = Double.NaN;
            this.verticalOffsetDegrees = (0.5 + this.random.nextDouble() * 1.5) * (this.random.nextBoolean() ? 1 : -1);
            this.verticalTargetDegrees = this.verticalOffsetDegrees;
            this.verticalHoldTicks = 50 + this.random.nextInt(50);
        }

        private void tickState(boolean inAttackWindow, boolean allowExcursion) {
            if (this.excursionTicksLeft > 0 && Math.abs(this.errorDegrees) >= this.excursionDegrees - 1.0E-9) {
                this.excursionTicksLeft--;
            }
            if (--this.excursionCountdown <= 0) {
                if (!allowExcursion || inAttackWindow) {
                    this.excursionCountdown = 1;
                } else {
                    this.excursionTicksLeft = 2;
                    this.excursionDegrees = 13.0 + this.random.nextDouble() * 3.0;
                    this.excursionCountdown = 30 + this.random.nextInt(10);
                }
            }
            if (this.excursionTicksLeft <= 0 && !this.sideChangePending && --this.sideFlipTicks <= 0) {
                this.sideChangePending = true;
            }
            if (--this.verticalHoldTicks <= 0) {
                this.verticalTargetDegrees = Math.copySign(0.5 + this.random.nextDouble() * 1.5, this.verticalOffsetDegrees);
                this.verticalHoldTicks = 50 + this.random.nextInt(50);
            }
            double verticalDelta = this.verticalTargetDegrees - this.verticalOffsetDegrees;
            this.verticalOffsetDegrees += Math.copySign(Math.min(0.5, Math.abs(verticalDelta)), verticalDelta);
        }

        private Vec3 aimPoint(AABB box, Vec3 eyes, boolean inAttackWindow, boolean allowExcursion) {
            Vec3 center = box.getCenter();
            double dx = center.x - eyes.x;
            double dz = center.z - eyes.z;
            double horizontal = Math.max(Math.sqrt(dx * dx + dz * dz), 0.3);
            double halfWidth = Math.min(box.getXsize(), box.getZsize()) * 0.5;
            double hwa = Math.toDegrees(Math.atan(Math.max(halfWidth - 0.04, 0.01) / horizontal));
            double signed = this.advanceErrorAngle(hwa, inAttackWindow, allowExcursion);
            double perpX = -dz / horizontal;
            double perpZ = dx / horizontal;
            double lateral = horizontal * Math.tan(Math.toRadians(signed));
            double dy = horizontal * Math.tan(Math.toRadians(this.verticalOffsetDegrees));
            return new Vec3(center.x + perpX * lateral, center.y + dy, center.z + perpZ * lateral);
        }

        private double advanceErrorAngle(double hwa, boolean inAttackWindow, boolean allowExcursion) {
            double bandLo = Math.min(2.2, 0.55 * hwa);
            double bandHi = Math.max(bandLo + 3.6, 0.85 * hwa);
            if (Double.isNaN(this.errorDegrees)) {
                this.errorDegrees = this.side * (bandLo + this.random.nextDouble() * (bandHi - bandLo));
                return this.errorDegrees;
            }
            boolean excursion = allowExcursion && this.excursionTicksLeft > 0;
            if (this.sideChangePending && !excursion && Math.abs(this.errorDegrees) <= bandLo + 1.0E-9) {
                this.side = -this.side;
                this.errorDegrees = -this.errorDegrees;
                this.sideChangePending = false;
                this.sideFlipTicks = 2 + this.random.nextInt(4);
                return this.errorDegrees;
            }
            double goal = excursion ? this.side * this.excursionDegrees
                    : this.sideChangePending ? this.side * bandLo
                      : this.side * (bandLo + this.random.nextDouble() * (bandHi - bandLo));
            double cap = inAttackWindow ? WINDOW_MAX_STEP_DEGREES : FREE_MAX_STEP_DEGREES;
            double delta = goal - this.errorDegrees;
            this.errorDegrees = Math.abs(delta) > cap ? this.errorDegrees + Math.copySign(cap, delta) : goal;
            if (Math.abs(this.errorDegrees) < bandLo) {
                this.errorDegrees = Math.copySign(bandLo, this.errorDegrees == 0.0 ? this.side : this.errorDegrees);
            }
            return this.errorDegrees;
        }
    }

    // explanation: watches the recent difference between the sent yaw and a perfect yaw. If that
    // average is too small, later turns are throttled to the slow step limits. attackedRecently
    // marks the short window after a swing where that throttle applies.
    static final class AccuracyGovernor {
        static final double SAMPLE_YAW_SPEED = 5.0;
        static final int WINDOW_SAMPLES = 21;
        static final int STALE_TICKS = 30;
        static final double SAFE_MEAN = 8.5;
        private long lastAttackMs = Long.MIN_VALUE;
        private int samples;
        private double speedSum;
        private double errorSum;
        private float lastYaw;
        private float lastPitch;
        private boolean seeded;
        private int ticksSinceSample;

        void onAttackSent() {
            this.lastAttackMs = System.currentTimeMillis();
        }

        boolean attackedRecently() {
            return this.lastAttackMs != Long.MIN_VALUE
                    && System.currentTimeMillis() - this.lastAttackMs <= ATTACK_ACCURACY_WINDOW_MS;
        }

        void onOutgoingRotation(float yaw, float pitch, float perfectYaw) {
            if (!this.seeded) {
                this.lastYaw = yaw;
                this.lastPitch = pitch;
                this.seeded = true;
                return;
            }
            double yawSpeed = Math.abs(Mth.wrapDegrees(yaw - this.lastYaw));
            double pitchSpeed = Math.abs(Mth.wrapDegrees(pitch - this.lastPitch));
            this.lastYaw = yaw;
            this.lastPitch = pitch;
            if (yawSpeed <= SAMPLE_YAW_SPEED || Float.isNaN(perfectYaw) || !this.attackedRecently()) {
                this.ticksSinceSample++;
                return;
            }
            this.ticksSinceSample = 0;
            if (this.samples >= WINDOW_SAMPLES) {
                this.samples = 0;
                this.speedSum = 0.0;
                this.errorSum = 0.0;
            }
            this.samples++;
            this.speedSum += yawSpeed + pitchSpeed;
            this.errorSum += Math.abs(Mth.wrapDegrees(yaw - perfectYaw));
        }

        boolean speedAtRisk() {
            return !this.discardIfStale() && this.projectedMean(this.speedSum, THROTTLED_MAX_YAW_STEP + THROTTLED_MAX_PITCH_STEP) > SAFE_MEAN;
        }

        boolean errorAtRisk() {
            return !this.discardIfStale() && this.projectedMean(this.errorSum, 6.5) > SAFE_MEAN;
        }

        private boolean discardIfStale() {
            if (this.samples <= 0 || this.ticksSinceSample <= STALE_TICKS) {
                return false;
            }
            this.samples = 0;
            this.speedSum = 0.0;
            this.errorSum = 0.0;
            return true;
        }

        private double projectedMean(double sum, double remainingSample) {
            return this.samples <= 0 ? 0.0 : (sum + (WINDOW_SAMPLES - this.samples) * remainingSample) / WINDOW_SAMPLES;
        }

        void reset() {
            this.lastAttackMs = Long.MIN_VALUE;
            this.samples = 0;
            this.speedSum = 0.0;
            this.errorSum = 0.0;
            this.seeded = false;
            this.ticksSinceSample = 0;
        }
    }

    // explanation: holds one deliberate miss. begin stores a point just outside the box. The attack
    // phase swings the hand when the aim reaches that point, then advance clears the miss so the
    // next click can be a real hit again.
    static final class MissState {
        private int pendingTicks;
        private boolean lastWasMiss;
        private int targetId = -1;
        private Vec3 point;

        boolean isPending() { return this.pendingTicks > 0; }
        boolean isFireTick() { return this.pendingTicks == 1; }
        boolean mayRoll() { return this.pendingTicks == 0 && !this.lastWasMiss; }
        boolean matches(int entityId) { return this.targetId == entityId; }
        Vec3 point() { return this.point; }

        void begin(int entityId, Vec3 missPoint) {
            this.pendingTicks = 2;
            this.targetId = entityId;
            this.point = missPoint;
        }

        void advance() {
            if (this.pendingTicks == 1) {
                this.lastWasMiss = true;
            }
            if (this.pendingTicks > 0) {
                this.pendingTicks--;
            }
            if (this.pendingTicks == 0) {
                this.targetId = -1;
                this.point = null;
            }
        }

        void onAttackFired() {
            this.lastWasMiss = false;
        }

        void clear() {
            this.pendingTicks = 0;
            this.lastWasMiss = false;
            this.targetId = -1;
            this.point = null;
        }
    }
}
