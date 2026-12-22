package com.example.examplemod.client.module.macro;

import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.mixin.KeyMappingClickAccessor;
import com.example.examplemod.mixin.LocalPlayerSprintAccessor;
import com.example.examplemod.mixin.MinecraftDelayAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Shared Anubis combat-macro pieces: lock, loot pause, click timing, and crystal routing. */
public final class MacroCombat {
    public static final int READY = -2;
    public static final int NO_ROUTE = -1;
    private static final Set<Block> USABLE = Set.of(
        Blocks.RESPAWN_ANCHOR, Blocks.CRAFTING_TABLE, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
        Blocks.CHEST, Blocks.ENDER_CHEST, Blocks.ENCHANTING_TABLE, Blocks.ANVIL, Blocks.CHIPPED_ANVIL,
        Blocks.DAMAGED_ANVIL, Blocks.BREWING_STAND, Blocks.BARREL, Blocks.GRINDSTONE, Blocks.STONECUTTER,
        Blocks.LOOM, Blocks.CARTOGRAPHY_TABLE, Blocks.SMITHING_TABLE, Blocks.BEACON, Blocks.HOPPER);

    private static Object lock;
    private static int actorId;
    private static int actionTick = -1;

    private static final double LOOT_RANGE_SQR = 100.0;
    private static final int LOOT_GRACE = 10;
    private static final java.util.HashMap<Integer, Integer> DEAD = new java.util.HashMap<>();
    private static int lootClock;
    private static boolean lootReported;
    private static boolean lootLatched;
    private static boolean lootKilled;
    private static int lootPlayerId = Integer.MIN_VALUE;
    private static int lootTick = -1;

    private static final List<LootSpot> SPOTS = new ArrayList<>();
    private static final java.util.HashSet<Integer> SEEN = new java.util.HashSet<>();
    private static ResourceKey<Level> spotDimension;
    private static int spotPlayerId = Integer.MIN_VALUE;
    private static int spotTick = -1;
    private static boolean selfDead;

    public static void reset() {lock=null;actionTick=lootTick=spotTick=-1;lootReported=lootLatched=lootKilled=selfDead=false;DEAD.clear();SPOTS.clear();SEEN.clear();} private MacroCombat() {
    }

    public static boolean tryAcquire(Object owner) {
        releaseIfDisabled();
        if (lock == null || lock == owner) {
            lock = owner;
            return true;
        }
        return false;
    }

    public static void take(Object owner) {
        lock = owner;
    }

    public static void release(Object owner) {
        if (lock == owner) {
            lock = null;
        }
    }

    public static boolean heldByOther(Object owner) {
        releaseIfDisabled();
        return lock != null && lock != owner;
    }

    private static void releaseIfDisabled() {
        if (lock instanceof com.example.examplemod.client.module.Module module && !module.isEnabled()) {
            lock = null;
        }
    }

    public static void noteAction(Player player) {
        actorId = player.getId();
        actionTick = player.tickCount;
    }

    public static boolean actedThisTick(Player player) {
        return actionTick == player.tickCount && actorId == player.getId();
    }

    public static boolean handsFree(Minecraft client, LocalPlayer player) {
        return !player.isUsingItem()
            && !player.isHandsBusy()
            && !client.gameMode.isDestroying()
            && !rowing(player)
            && !clickPending(client.options.keyAttack)
            && !clickPending(client.options.keyUse);
    }

    private static boolean rowing(LocalPlayer player) {
        if (!(player.getVehicle() instanceof AbstractBoat)) {
            return false;
        }
        var sent = player.getLastSentInput();
        return sent.forward() != sent.backward() || sent.left() != sent.right();
    }

    public static boolean clickPending(KeyMapping key) {
        return key != null && ((KeyMappingClickAccessor) key).lonClient$clickCount() > 0;
    }

    public static boolean rightClickComing(Minecraft client) {
        return client.options.keyUse.isDown() || clickPending(client.options.keyUse);
    }

    public static void takeAttackClicks(Minecraft client) {
        while (client.options.keyAttack.consumeClick()) {
        }
    }

    public static void claimTick(Minecraft client) {
        takeAttackClicks(client);
        while (client.options.keyUse.consumeClick()) {
        }
        MinecraftDelayAccessor delay = (MinecraftDelayAccessor) client;
        delay.lonClient$setMissTime(Math.max(delay.lonClient$missTime(), 1));
        delay.lonClient$setRightClickDelay(Math.max(delay.lonClient$rightClickDelay(), 2));
    }

    public static boolean canAct(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null || client.screen != null) {
            return false;
        }
        if (com.example.examplemod.client.ExampleModClient.instance.hands.eating()) {
            return false;
        }
        return com.example.examplemod.client.ExampleModClient.playing(client);
    }

    public static boolean hotbarTaken() {
        return com.example.examplemod.client.ExampleModClient.instance.hands.eating() || com.example.examplemod.client.ExampleModClient.instance.invTotem.wantsHotbar();
    }

    public static void suppressUse(Minecraft client) {
        KeyMapping use = client.options.keyUse;
        
        while (use.consumeClick()) {
        }
    }

    public static boolean sprintMatches(LocalPlayer player) {
        return player.isSprinting() == ((LocalPlayerSprintAccessor) player).lonClient$wasSprinting();
    }

    public static void updateLoot(Minecraft client, LocalPlayer player) {
        if (player.getId() == lootPlayerId && player.tickCount == lootTick) {
            return;
        }
        lootPlayerId = player.getId();
        lootTick = player.tickCount;
        int now = ++lootClock;
        DEAD.entrySet().removeIf(entry -> {
            if (now - entry.getValue() <= LOOT_GRACE) {
                return false;
            }
            Entity entity = client.level.getEntity(entry.getKey());
            return !(entity instanceof Player other) || !other.isDeadOrDying();
        });
        boolean fresh = lootReported;
        lootReported = false;
        for (Player other : client.level.players()) {
            if (other == player || !other.isDeadOrDying() || DEAD.containsKey(other.getId())) {
                continue;
            }
            DEAD.put(other.getId(), now);
            if (other.distanceToSqr(player) <= LOOT_RANGE_SQR) {
                fresh = true;
            }
        }
        lootKilled = fresh;
        boolean down = client.options.keyUse.isDown();
        boolean pressed = clickPending(client.options.keyUse);
        if (fresh && down) {
            lootLatched = true;
        } else if (!down || (lootLatched && pressed)) {
            lootLatched = false;
        }
    }

    public static void noteDeathPacket(Player other, Player self) {
        if (other == null || other == self || DEAD.containsKey(other.getId())) {
            return;
        }
        DEAD.put(other.getId(), lootClock);
        if (self != null && other.distanceToSqr(self) <= LOOT_RANGE_SQR) {
            lootReported = true;
        }
    }

    public static boolean latched() {
        return lootLatched;
    }

    public static boolean killedNow() {
        return lootKilled;
    }

    public static void updateSpots(Minecraft client, LocalPlayer player) {
        if (player.getId() == spotPlayerId && player.tickCount == spotTick) {
            return;
        }
        spotPlayerId = player.getId();
        spotTick = player.tickCount;
        spotDimension = client.level.dimension();
        long now = System.currentTimeMillis();
        if (player.isDeadOrDying()) {
            if (!selfDead) {
                SPOTS.add(new LootSpot(spotDimension, player.position(), now, now + 300_000L));
            }
            selfDead = true;
        } else {
            selfDead = false;
        }
        SEEN.removeIf(id -> client.level.getEntity(id) == null);
        for (Player other : client.level.players()) {
            if (other != player && other.isDeadOrDying() && SEEN.add(other.getId()) && other.distanceTo(player) <= 16.0) {
                SPOTS.add(new LootSpot(spotDimension, other.position(), now, now + 60_000L));
            }
        }
        SPOTS.removeIf(spot -> now > spot.until
            || (spot.dimension.equals(spotDimension)
            && now - spot.since > 3_000L
            && spot.at.distanceTo(player.position()) <= 32.0
            && client.level.getEntitiesOfClass(ItemEntity.class, spot.box()).isEmpty()));
    }

    public static boolean lootNear(Vec3 center) {
        for (LootSpot spot : SPOTS) {
            if (spot.dimension.equals(spotDimension) && spot.box().contains(center)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isBase(BlockState state) {
        return state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK);
    }

    public static boolean hasCrystal(Level level, BlockPos base) {
        BlockPos above = base.above();
        for (EndCrystal crystal : level.getEntitiesOfClass(EndCrystal.class, new AABB(above))) {
            if (crystal.blockPosition().equals(above)) {
                return true;
            }
        }
        return false;
    }

    public static boolean canHost(Level level, BlockPos base) {
        BlockPos above = base.above();
        if (!level.isEmptyBlock(above)) {
            return false;
        }
        AABB space = new AABB(above.getX(), above.getY(), above.getZ(), above.getX() + 1.0, above.getY() + 2.0, above.getZ() + 1.0);
        for (Entity entity : level.getEntities((Entity) null, space, Entity::isAlive)) {
            if (entity.isAlive()) {
                return false;
            }
        }
        return true;
    }

    public static BlockPos obsidianTarget(ClientLevel level, LocalPlayer player, BlockHitResult hit, BlockState clicked) {
        BlockPos target = placedObsidian(level, player, hit, clicked);
        return target != null && canHost(level, target) ? target : null;
    }

    public static BlockPos placedObsidian(ClientLevel level, LocalPlayer player, BlockHitResult hit, BlockState clicked) {
        if (!player.isSecondaryUseActive() && reactsToUse(level, hit.getBlockPos(), clicked)) {
            return null;
        }
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(Items.OBSIDIAN), hit);
        if (!context.canPlace()) {
            return null;
        }
        BlockPos target = context.getClickedPos();
        if (level.isOutsideBuildHeight(target) || !level.getWorldBorder().isWithinBounds(target)) {
            return null;
        }
        return target;
    }

    private static boolean reactsToUse(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof BaseEntityBlock || USABLE.contains(block)) {
            return true;
        }
        if (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)
            || state.is(BlockTags.BUTTONS) || state.is(BlockTags.BEDS) || state.is(BlockTags.ALL_SIGNS)
            || state.is(BlockTags.CAMPFIRES)) {
            return true;
        }
        return state.getMenuProvider(level, pos) != null;
    }

    public static int route(LocalPlayer player, Item item, BlockState clicked, int preferredSlot) {
        ItemStack main = player.getMainHandItem();
        if (main.is(item)) {
            return READY;
        }
        boolean offhand = player.getOffhandItem().is(item);
        if (offhand && letsClickThrough(main, clicked)) {
            return READY;
        }
        int slot = hotbarSlot(player, item);
        if (slot != NO_ROUTE) {
            return slot;
        }
        if (!offhand) {
            return NO_ROUTE;
        }
        if (preferredSlot >= 0 && preferredSlot < 9 && letsClickThrough(player.getInventory().getItem(preferredSlot), clicked)) {
            return preferredSlot;
        }
        for (slot = 0; slot < 9; slot++) {
            if (letsClickThrough(player.getInventory().getItem(slot), clicked)) {
                return slot;
            }
        }
        return NO_ROUTE;
    }

    public static boolean letsClickThrough(ItemStack stack, BlockState clicked) {
        if (stack.isEmpty()) {
            return true;
        }
        if (stack.has(net.minecraft.core.component.DataComponents.FOOD)
            || stack.has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)
            || stack.has(net.minecraft.core.component.DataComponents.CONSUMABLE)) {
            return false;
        }
        var equippable = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.swappable()) {
            return false;
        }
        return stack.is(ItemTags.SWORDS) || stack.is(Items.MACE) || stack.is(Items.TOTEM_OF_UNDYING)
            || (stack.is(ItemTags.AXES) && isBase(clicked));
    }

    public static boolean isCombatItem(ItemStack stack) {
        return stack.isEmpty() || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
            || stack.is(Items.MACE) || stack.is(Items.TOTEM_OF_UNDYING);
    }

    public static int hotbarSlot(LocalPlayer player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return slot;
            }
        }
        return NO_ROUTE;
    }

    public static int countHotbar(LocalPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    public static boolean strike(Minecraft client, LocalPlayer player, Entity target) {
        if (client.gameMode == null || target == null || target.isRemoved() || player.isSpectator()) {
            return false;
        }
        if (actedThisTick(player) || !handsFree(client, player)) {
            return false;
        }
        client.gameMode.attack(player, target);
        player.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    public static boolean rightClick(Minecraft client, LocalPlayer player, BlockHitResult hit) {
        if (actedThisTick(player) || !handsFree(client, player)) {
            return false;
        }
        InteractionHand hand = letsClickThrough(player.getMainHandItem(), client.level.getBlockState(hit.getBlockPos()))
            ? InteractionHand.OFF_HAND
            : InteractionHand.MAIN_HAND;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.isItemEnabled(client.level.enabledFeatures())) {
            return false;
        }
        int before = stack.getCount();
        InteractionResult result = client.gameMode.useItemOn(player, hand, hit);
        if (result instanceof InteractionResult.Success success
            && success.swingSource() == InteractionResult.SwingSource.CLIENT) {
            player.swing(hand);
            if (!stack.isEmpty() && (stack.getCount() != before || player.hasInfiniteMaterials())) {
                client.gameRenderer.itemInHandRenderer.itemUsed(hand);
            }
        }
        return true;
    }

    public static int weaponRoute(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (swings(player, main) && (enchantsAddDamage(player, main) || dealsDamage(player, main))) {
            return READY;
        }
        int fallback = NO_ROUTE;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!swings(player, stack)) {
                continue;
            }
            if (enchantsAddDamage(player, stack)) {
                return slot;
            }
            if (fallback == NO_ROUTE && dealsDamage(player, stack)) {
                fallback = slot;
            }
        }
        return fallback;
    }

    private static boolean swings(LocalPlayer player, ItemStack stack) {
        return !player.cannotAttackWithItem(stack, 0)
            && (stack.isEmpty() || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.MACE));
    }

    public static boolean enchantsAddDamage(LocalPlayer player, ItemStack weapon) {
        return enchant(player, weapon, Enchantments.SHARPNESS) > 0
            || enchant(player, weapon, Enchantments.SMITE) > 0
            || enchant(player, weapon, Enchantments.BANE_OF_ARTHROPODS) > 0
            || enchant(player, weapon, Enchantments.IMPALING) > 0
            || enchant(player, weapon, Enchantments.DENSITY) > 0;
    }

    private static int enchant(LocalPlayer player, ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        try {
            var holder = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
            return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    public static boolean dealsDamage(LocalPlayer player, ItemStack mainHand) {
        double damage = player.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        var modifiers = mainHand.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            damage = modifiers.compute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, damage,
                net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        }
        var strength = player.getEffect(net.minecraft.world.effect.MobEffects.STRENGTH);
        if (strength != null) {
            damage += 3.0 * (strength.getAmplifier() + 1);
        }
        return damage > 0.0;
    }

    public static int confirmWindow(Minecraft client, LocalPlayer player) {
        int ping = 0;
        if (client.getConnection() != null) {
            var info = client.getConnection().getPlayerInfo(player.getUUID());
            if (info != null) {
                ping = Math.max(info.getLatency(), 0);
            }
        }
        return MthClamp(ping / 50 + 1 + 2, 4, 20);
    }

    public static int humanGap() {
        double roll = ThreadLocalRandom.current().nextDouble();
        return roll < 0.7 ? 2 : roll < 0.95 ? 3 : 4;
    }

    public static HitResult pick(Minecraft client, LocalPlayer player) {
        double range = Math.max(player.blockInteractionRange(), player.entityInteractionRange());
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(range));
        EntityHitResult entityHit = null;
        double best = range * range;
        AABB search = player.getBoundingBox().expandTowards(player.getViewVector(1.0F).scale(range)).inflate(1.0);
        for (Entity entity : client.level.getEntities(player, search, candidate -> !candidate.isSpectator() && candidate.isPickable())) {
            AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
            var point = box.clip(eye, end);
            if (point.isEmpty()) {
                continue;
            }
            double distance = eye.distanceToSqr(point.get());
            if (distance < best) {
                best = distance;
                entityHit = new EntityHitResult(entity, point.get());
            }
        }
        HitResult block = player.pick(range, 1.0F, false);
        if (entityHit != null && (block.getType() == HitResult.Type.MISS
            || eye.distanceToSqr(entityHit.getLocation()) < eye.distanceToSqr(block.getLocation()))) {
            return entityHit;
        }
        return block;
    }

    public static BlockHitResult blockLook(LocalPlayer player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null;
    }

    private static int MthClamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record LootSpot(ResourceKey<Level> dimension, Vec3 at, long since, long until) {
        private AABB box() {
            return new AABB(at.x - 8.0, at.y - 4.0, at.z - 8.0, at.x + 8.0, at.y + 4.0, at.z + 8.0);
        }
    }
}

