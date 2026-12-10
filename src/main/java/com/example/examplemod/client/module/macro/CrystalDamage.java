package com.example.examplemod.client.module.macro;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Crystal and anchor self-damage from Anubis, including armor, blast protection, and exposure. */
public final class CrystalDamage {
    private static final double REACH = 12.0;
    private static final float SELF_SCALE = 1.15F;
    private static final float SELF_MARGIN = 2.0F;
    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private CrystalDamage() {
    }

    public static float estimate(Vec3 center, LivingEntity entity) {
        return new Victim(entity).damage(center);
    }

    public static float estimate(Vec3 center, LivingEntity entity, float power, BlockPos ignored) {
        return new Victim(entity).damage(center, power, ignored);
    }

    public static float health(LivingEntity entity) {
        return entity.getHealth() + entity.getAbsorptionAmount();
    }

    public static boolean endangers(Player self, float damage) {
        return !self.getAbilities().invulnerable && damage * SELF_SCALE + SELF_MARGIN >= health(self);
    }

    private static float falloff(double exposure) {
        return falloff(exposure, REACH);
    }

    private static float falloff(double exposure, double diameter) {
        return (float) ((exposure * exposure + exposure) / 2.0 * 7.0 * diameter + 1.0);
    }

    private static float protection(LivingEntity entity) {
        int total = 0;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            total += level(entity, Enchantments.PROTECTION, stack) + 2 * level(entity, Enchantments.BLAST_PROTECTION, stack);
        }
        return total;
    }

    private static int level(LivingEntity entity, net.minecraft.resources.ResourceKey<Enchantment> key, ItemStack stack) {
        try {
            Holder<Enchantment> holder = entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
            return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    private static final class Victim {
        private final LivingEntity entity;
        private final Vec3 position;
        private final AABB box;
        private final DamageSource source;
        private final float armor;
        private final float toughness;
        private final float protection;
        private final float resistance;
        private final BlocksAttacks shield;

        private Victim(LivingEntity entity) {
            this.entity = entity;
            this.position = entity.position();
            this.box = entity.getBoundingBox();
            this.source = entity.level().damageSources().explosion(null, null);
            this.armor = entity.getArmorValue();
            this.toughness = (float) entity.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
            this.protection = CrystalDamage.protection(entity);
            var effect = entity.getEffect(MobEffects.RESISTANCE);
            this.resistance = effect == null ? 1.0F : Math.max(25 - (effect.getAmplifier() + 1) * 5, 0) / 25.0F;
            ItemStack blocking = entity.getItemBlockingWith();
            this.shield = blocking == null ? null : blocking.get(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS);
        }

        private float damage(Vec3 center) {
            return reduce(raw(center));
        }

        private float raw(Vec3 center) {
            double distance = Math.sqrt(this.position.distanceToSqr(center)) / REACH;
            if (distance > 1.0) {
                return 0.0F;
            }
            float damage = scaled(CrystalDamage.falloff((1.0 - distance) * exposure(center)));
            return damage - blocked(center, damage);
        }

        private float reduce(float raw) {
            float damage = CombatRules.getDamageAfterAbsorb(this.entity, raw, this.source, this.armor, this.toughness);
            return CombatRules.getDamageAfterMagicAbsorb(damage * this.resistance, this.protection);
        }

        private float damage(Vec3 center, float power, BlockPos ignored) {
            return reduce(raw(center, power, ignored));
        }

        private float raw(Vec3 center, float power, BlockPos ignored) {
            double diameter = power * 2.0;
            double distance = Math.sqrt(this.position.distanceToSqr(center)) / diameter;
            if (distance > 1.0) {
                return 0.0F;
            }
            float damage = scaled(CrystalDamage.falloff((1.0 - distance) * blastExposure(center, ignored), diameter));
            return damage - blocked(center, damage);
        }

        private float blocked(Vec3 center, float damage) {
            if (this.shield == null || damage <= 0.0F) {
                return 0.0F;
            }
            Vec3 facing = this.entity.calculateViewVector(0.0F, this.entity.getYHeadRot());
            Vec3 toward = center.subtract(this.position);
            Vec3 flat = new Vec3(toward.x, 0.0, toward.z);
            if (flat.lengthSqr() < 1.0E-6) {
                return 0.0F;
            }
            flat = flat.normalize();
            double angle = Math.acos(Mth.clamp(flat.dot(facing), -1.0, 1.0));
            return this.shield.resolveBlockedDamage(this.source, damage, angle);
        }

        private float exposure(Vec3 center) {
            return openAir(center, null) ? 1.0F : seenPercent(center, null);
        }

        private float blastExposure(Vec3 center, BlockPos ignored) {
            return openAir(center, ignored) ? 1.0F : seenPercent(center, ignored);
        }

        private boolean openAir(Vec3 center, BlockPos ignored) {
            var level = this.entity.level();
            CollisionContext context = CollisionContext.of(this.entity);
            int minX = Mth.floor(Math.min(this.box.minX, center.x));
            int minY = Mth.floor(Math.min(this.box.minY, center.y));
            int minZ = Mth.floor(Math.min(this.box.minZ, center.z));
            int maxX = Mth.floor(Math.max(this.box.maxX, center.x));
            int maxY = Mth.floor(Math.max(this.box.maxY, center.y));
            int maxZ = Mth.floor(Math.max(this.box.maxZ, center.z));
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        pos.set(x, y, z);
                        if (pos.equals(ignored)) {
                            continue;
                        }
                        if (!level.getBlockState(pos).getCollisionShape(level, pos, context).isEmpty()) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }

        private float seenPercent(Vec3 center, BlockPos ignored) {
            double stepX = 1.0 / ((this.box.maxX - this.box.minX) * 2.0 + 1.0);
            double stepY = 1.0 / ((this.box.maxY - this.box.minY) * 2.0 + 1.0);
            double stepZ = 1.0 / ((this.box.maxZ - this.box.minZ) * 2.0 + 1.0);
            double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
            double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
            if (stepX < 0.0 || stepY < 0.0 || stepZ < 0.0) {
                return 0.0F;
            }
            var level = this.entity.level();
            int seen = 0;
            int total = 0;
            for (double fx = 0.0; fx <= 1.0; fx += stepX) {
                for (double fy = 0.0; fy <= 1.0; fy += stepY) {
                    for (double fz = 0.0; fz <= 1.0; fz += stepZ) {
                        Vec3 from = new Vec3(
                            Mth.lerp(fx, this.box.minX, this.box.maxX) + offsetX,
                            Mth.lerp(fy, this.box.minY, this.box.maxY),
                            Mth.lerp(fz, this.box.minZ, this.box.maxZ) + offsetZ);
                        BlockHitResult hit = level.clip(new ClipContext(from, center, ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, this.entity));
                        if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(ignored)) {
                            seen++;
                        }
                        total++;
                    }
                }
            }
            return total == 0 ? 0.0F : (float) seen / (float) total;
        }

        private float scaled(float damage) {
            if (!(this.entity instanceof Player)) {
                return damage;
            }
            return switch (this.entity.level().getDifficulty()) {
                case PEACEFUL -> 0.0F;
                case EASY -> Math.min(damage / 2.0F + 1.0F, damage);
                case NORMAL -> damage;
                case HARD -> damage * 1.5F;
            };
        }
    }
}
