package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A burst drawn where something you killed just died. Fifteen different looks. */
public final class KillEffectModule extends Module {
    public static final String[] NAMES = {
        "RANDOM", "NOVA", "PILLAR", "HELIX", "SLASH", "SHATTER", "CROWN", "SHOCK",
        "LIGHTNING", "ORBIT", "PRISM", "RAIN", "BLOOM", "GATE", "PULSE", "COMET", "CONFETTI"
    };
    private static final long LIFE_MS = 1100L;
    private static final int MAX_BURSTS = 12;
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static int lastKillId = Integer.MIN_VALUE;
    private static long lastKillAt;
    private static Level burstLevel;
    private static final Map<Integer, Long> RECENT_HITS = new ConcurrentHashMap<>();
    private int design;
    private boolean nearby = Boolean.parseBoolean(getSavedSetting("kill_effect_nearby"));

    public KillEffectModule() {
        super("KILL EFFECT", -1, Category.VISUAL);
        try {
            String saved = getSavedSetting("kill_effect");
            if (saved != null) {
                this.design = Math.max(0, Math.min(NAMES.length - 1, Integer.parseInt(saved)));
            }
        } catch (NumberFormatException ignored) {
        }
    }

    public String designName() {
        return NAMES[this.design];
    }

    public void cycleDesign() {
        this.cycleDesign(1);
    }

    public void cycleDesign(int direction) {
        this.design = Math.floorMod(this.design + direction, NAMES.length);
        saveSetting("kill_effect", Integer.toString(this.design));
    }

    public boolean showsNearby() { return this.nearby; }
    public void toggleNearby() {
        this.nearby = !this.nearby;
        saveSetting("kill_effect_nearby", Boolean.toString(this.nearby));
    }

    public static void noteAttack(LivingEntity entity) {
        if (entity != null) {
            RECENT_HITS.put(entity.getId(), System.currentTimeMillis());
        }
    }

    /** Called on the first client death tick, including kills whose die() never runs here. */
    public static void onDying(LivingEntity entity) {
        if (entity == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || entity.level() != client.level || entity == client.player) return;
        Long hit = RECENT_HITS.remove(entity.getId());
        boolean yours = hit != null && System.currentTimeMillis() - hit < 12_000L;
        if (!yours && client.player != null && entity.getLastHurtByPlayer() == client.player) {
            yours = true;
        }
        if (yours || ModuleManager.KILL_EFFECT.nearby && client.player.distanceToSqr(entity) <= 1024) {
            onKill(entity);
        }
    }

    public void tick(Minecraft client) {
        syncLevel(client.level);
        if (client.level == null) return;
        if (BURSTS.isEmpty() && RECENT_HITS.isEmpty()
            && !this.isEnabled() && !ModuleManager.POP_PARTICLES.isEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!RECENT_HITS.isEmpty()) {
            RECENT_HITS.entrySet().removeIf(entry -> now - entry.getValue() > 15_000L);
        }
        if (!BURSTS.isEmpty()) {
            BURSTS.removeIf(burst -> now - burst.at >= LIFE_MS || !burstEnabled(burst));
        }
        for (Burst burst : BURSTS) {
            float age = (now - burst.at) / (float) LIFE_MS;
            long spacing = burst.design == 16 ? 210L : 125L;
            if (age < 1.0F && now - burst.lastEmit >= spacing) {
                burst.lastEmit = now;
                this.emit(client, burst, age);
            }
        }
    }

    public static void onKill(LivingEntity entity) {
        KillEffectModule module = ModuleManager.KILL_EFFECT;
        Minecraft client = Minecraft.getInstance();
        if (module == null || !module.isEnabled() || entity == null || client.player == null
            || entity.level() != client.level || entity == client.player || client.player.distanceToSqr(entity) > 1024) {
            return;
        }
        syncLevel(client.level);
        long now = System.currentTimeMillis();
        if (entity.getId() == lastKillId && now - lastKillAt < 700L) {
            return;
        }
        lastKillId = entity.getId();
        lastKillAt = now;
        int design = module.design == 0 ? 1 + (int) (Math.abs(entity.getId() * 17L + now) % (NAMES.length - 1)) : module.design;
        enqueue(entity, design, false);
    }

    static void enqueue(Entity entity, int design, boolean pop) {
        syncLevel(entity.level());
        if (BURSTS.size() >= MAX_BURSTS) BURSTS.removeFirst();
        BURSTS.add(new Burst(entity.getX(), entity.getY() + entity.getBbHeight() * 0.55, entity.getZ(),
            System.currentTimeMillis(), design, pop));
    }

    private static void syncLevel(Level level) {
        if (burstLevel != level) {
            burstLevel = level;
            BURSTS.clear();
            RECENT_HITS.clear();
            lastKillId = Integer.MIN_VALUE;
        }
    }

    private static boolean burstEnabled(Burst burst) {
        return burst.pop ? ModuleManager.POP_PARTICLES.isEnabled() : ModuleManager.KILL_EFFECT.isEnabled();
    }

    @Override
    public void render(LevelRenderContext context) {
        if (BURSTS.isEmpty()) {
            return;
        }
        syncLevel(Minecraft.getInstance().level);
        long now = System.currentTimeMillis();
        Iterator<Burst> iterator = BURSTS.iterator();
        while (iterator.hasNext()) {
            Burst burst = iterator.next();
            float age = (now - burst.at) / (float) LIFE_MS;
            if (age >= 1.0F || !burstEnabled(burst)) {
                iterator.remove();
                continue;
            }
            this.draw(burst, age);
        }
    }

    private void emit(Minecraft client, Burst burst, float age) {
        double x = burst.x;
        double y = burst.y;
        double z = burst.z;
        switch (burst.design) {
            case 1 -> this.burst(client, ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 14, 0.45, 0.35);
            case 2 -> {
                for (int step = 0; step < 8; step++) {
                    client.level.addParticle(ParticleTypes.END_ROD, x, y - 0.6 + step * 0.28 + age, z, 0.0, 0.08, 0.0);
                }
            }
            case 3 -> this.spiral(client, ParticleTypes.ENCHANT, x, y, z, age, 0.7);
            case 4 -> this.burst(client, ParticleTypes.CRIT, x, y, z, 16, 0.7, 0.05);
            case 5 -> this.burst(client, ParticleTypes.WAX_OFF, x, y, z, 12, 0.55, 0.2);
            case 6 -> this.ring(client, ParticleTypes.END_ROD, x, y + 0.6, z, 0.8, 10);
            case 7 -> this.ring(client, ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.4 + age * 1.6, 16);
            case 8 -> {
                for (int step = 0; step < 10; step++) {
                    client.level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + Math.sin(step + age * 8) * 0.2,
                        y + 1.2 - step * 0.22, z + Math.cos(step) * 0.2, 0.0, -0.02, 0.0);
                }
            }
            case 9 -> this.spiral(client, ParticleTypes.SOUL_FIRE_FLAME, x, y, z, age * 2.0F, 0.9);
            case 10 -> this.burst(client, ParticleTypes.WITCH, x, y, z, 18, 0.35, 0.15);
            case 11 -> {
                for (int drop = 0; drop < 10; drop++) {
                    client.level.addParticle(ParticleTypes.SPLASH, x + (drop - 5) * 0.15, y + 1.4, z + ((drop * 3) % 5 - 2) * 0.15,
                        0.0, -0.2, 0.0);
                }
            }
            case 12 -> this.burst(client, ParticleTypes.CHERRY_LEAVES, x, y, z, 14, 0.4, 0.05);
            case 13 -> {
                client.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x - 0.6, y, z, 0.0, 0.05, 0.0);
                client.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + 0.6, y, z, 0.0, 0.05, 0.0);
                this.burst(client, ParticleTypes.FLAME, x, y + 1.2, z, 6, 0.15, 0.02);
            }
            case 14 -> {
                client.level.addParticle(ParticleTypes.SONIC_BOOM, x, y, z, 0.0, 0.0, 0.0);
                this.ring(client, ParticleTypes.GLOW, x, y, z, age * 2.0, 18);
            }
            case 16 -> {
                this.burst(client, ParticleTypes.CHERRY_LEAVES, x, y, z, 7, 0.75, 0.23);
                this.burst(client, ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 9, 0.68, 0.16);
                this.burst(client, ParticleTypes.ELECTRIC_SPARK, x, y, z, 5, 0.72, 0.30);
            }
            default -> {
                this.burst(client, ParticleTypes.FLAME, x, y + age * 1.5, z, 8, 0.2, 0.12);
                client.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + age * 2.0, z, 0.0, 0.15, 0.0);
            }
        }
    }

    private void burst(Minecraft client, ParticleOptions type, double x, double y, double z, int count, double spread, double up) {
        for (int index = 0; index < count; index++) {
            double vx = (Math.random() - 0.5) * spread;
            double vy = Math.random() * spread * 0.6 + up;
            double vz = (Math.random() - 0.5) * spread;
            client.level.addParticle(type, x, y, z, vx, vy, vz);
        }
    }

    private void ring(Minecraft client, ParticleOptions type, double x, double y, double z, double radius, int count) {
        for (int index = 0; index < count; index++) {
            double angle = index / (double) count * Math.PI * 2.0;
            client.level.addParticle(type, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius, 0.0, 0.02, 0.0);
        }
    }

    private void spiral(Minecraft client, ParticleOptions type, double x, double y, double z, float age, double radius) {
        for (int index = 0; index < 8; index++) {
            double angle = age * Math.PI * 4.0 + index;
            client.level.addParticle(type, x + Math.cos(angle) * radius, y + index * 0.12 - 0.4, z + Math.sin(angle) * radius,
                0.0, 0.04, 0.0);
        }
    }

    private void draw(Burst burst, float age) {
        Vec3 origin = new Vec3(burst.x, burst.y, burst.z);
        switch (burst.design) {
            case 1 -> this.nova(origin, age);
            case 2 -> this.pillar(origin, age);
            case 3 -> this.helix(origin, age);
            case 4 -> this.slash(origin, age);
            case 5 -> this.shatter(origin, age);
            case 6 -> this.crown(origin, age);
            case 7 -> this.shock(origin, age);
            case 8 -> this.lightning(origin, age);
            case 9 -> this.orbit(origin, age);
            case 10 -> this.prism(origin, age);
            case 11 -> this.rain(origin, age);
            case 12 -> this.bloom(origin, age);
            case 13 -> this.gate(origin, age);
            case 14 -> this.pulse(origin, age);
            case 16 -> this.ring(origin, 0.25F + age * 1.8F, 16,
                (Math.round(190 * (1 - age)) << 24) | 0x9DEBFC, 1.8F);
            default -> this.comet(origin, age);
        }
    }

    private void nova(Vec3 origin, float age) {
        float radius = 0.3F + age * 2.4F;
        this.ring(origin, radius, 18, 0xFFFFD56A, 2.2F);
        for (int spark = 0; spark < 8; spark++) {
            double angle = spark / 8.0 * Math.PI * 2.0;
            Vec3 from = origin.add(Math.cos(angle) * radius * 0.4, 0.1, Math.sin(angle) * radius * 0.4);
            Vec3 to = from.add(0.0, 0.4 + age * 1.6, 0.0);
            Gizmos.line(from, to, 0xFFFFF1C9, 1.6F);
        }
    }

    private void pillar(Vec3 origin, float age) {
        int blocks = 6;
        for (int step = 0; step < blocks; step++) {
            float rise = Mth.clamp(age * 1.4F - step * 0.08F, 0.0F, 1.0F);
            double y = origin.y - 0.8 + step * 0.45 * rise;
            double size = 0.18 + (1.0F - rise) * 0.12;
            this.cube(new Vec3(origin.x, y, origin.z), size, 0x66FFF4D2);
        }
    }

    private void helix(Vec3 origin, float age) {
        Vec3 previousA = null;
        Vec3 previousB = null;
        int steps = 16;
        for (int step = 0; step <= steps; step++) {
            float t = step / (float) steps;
            if (t > age) {
                break;
            }
            double angle = t * Math.PI * 4.0;
            double y = (t - 0.5) * 2.2;
            Vec3 a = origin.add(Math.cos(angle) * 0.7, y, Math.sin(angle) * 0.7);
            Vec3 b = origin.add(Math.cos(angle + Math.PI) * 0.7, y, Math.sin(angle + Math.PI) * 0.7);
            if (previousA != null) {
                Gizmos.line(previousA, a, 0xFF7EE0FF, 1.8F);
                Gizmos.line(previousB, b, 0xFFFF7AD1, 1.8F);
            }
            previousA = a;
            previousB = b;
        }
    }

    private void slash(Vec3 origin, float age) {
        float reach = 0.2F + age * 1.8F;
        int[] colors = {0xFFFF5A6A, 0xFFFFF1C9, 0xFF7EE0FF, 0xFFFF9B55};
        for (int cut = 0; cut < 4; cut++) {
            double angle = cut * Math.PI / 2.0 + 0.4;
            Vec3 from = origin.add(Math.cos(angle) * 0.15, Math.sin(cut) * 0.2, Math.sin(angle) * 0.15);
            Vec3 to = origin.add(Math.cos(angle) * reach, 0.3 - cut * 0.15, Math.sin(angle) * reach);
            Gizmos.line(from, to, colors[cut], 2.4F);
        }
    }

    private void shatter(Vec3 origin, float age) {
        for (int piece = 0; piece < 10; piece++) {
            double angle = piece * 0.9;
            double fly = age * (0.6 + (piece % 3) * 0.35);
            Vec3 at = origin.add(Math.cos(angle) * fly, age * 0.8 + (piece % 4) * 0.15, Math.sin(angle) * fly);
            this.cube(at, 0.12, piece % 2 == 0 ? 0x88FFFFFF : 0x88FFD56A);
        }
    }

    private void crown(Vec3 origin, float age) {
        float radius = 0.55F + age * 0.2F;
        this.ring(origin.add(0.0, 0.7, 0.0), radius, 14, 0xFFFFE08A, 1.7F);
        for (int point = 0; point < 6; point++) {
            double angle = point / 6.0 * Math.PI * 2.0;
            Vec3 base = origin.add(Math.cos(angle) * radius, 0.7, Math.sin(angle) * radius);
            Gizmos.line(base, base.add(0.0, 0.35 + age * 0.4, 0.0), 0xFFFFF6D8, 1.8F);
        }
    }

    private void shock(Vec3 origin, float age) {
        int[] colors = {0xFFFFFFFF, 0xFF7EE0FF, 0xFF8B7DFF};
        for (int ring = 0; ring < 3; ring++) {
            float local = Mth.clamp(age * 1.3F - ring * 0.18F, 0.0F, 1.0F);
            this.ring(origin.add(0.0, 0.02, 0.0), 0.2F + local * (1.2F + ring * 0.7F), 20, colors[ring], 1.5F);
        }
    }

    private void lightning(Vec3 origin, float age) {
        Vec3 at = origin.add(0.0, 1.4, 0.0);
        for (int bolt = 0; bolt < 3; bolt++) {
            Vec3 from = at;
            for (int step = 0; step < 6; step++) {
                if (step / 6.0F > age) {
                    break;
                }
                double jag = Math.sin(step * 3.1 + bolt) * 0.28;
                Vec3 to = from.add(jag, -0.32, Math.cos(step * 2.3 + bolt) * 0.28);
                Gizmos.line(from, to, bolt == 1 ? 0xFF7EE0FF : 0xFFF4F7FB, 2.0F);
                from = to;
            }
        }
    }

    private void orbit(Vec3 origin, float age) {
        for (int orb = 0; orb < 5; orb++) {
            double angle = age * Math.PI * 4.0 + orb / 5.0 * Math.PI * 2.0;
            double y = Math.sin(angle) * 0.45;
            Vec3 at = origin.add(Math.cos(angle) * 0.9, y, Math.sin(angle) * 0.9);
            this.cube(at, 0.14, orb % 2 == 0 ? 0xAA7EE0FF : 0xAAFF7AD1);
        }
    }

    private void prism(Vec3 origin, float age) {
        float span = 0.25F + age * 1.1F;
        Vec3 top = origin.add(0.0, span, 0.0);
        Vec3 bottom = origin.add(0.0, -span * 0.6, 0.0);
        Vec3 east = origin.add(span, 0.0, 0.0);
        Vec3 west = origin.add(-span, 0.0, 0.0);
        Vec3 south = origin.add(0.0, 0.0, span);
        Vec3 north = origin.add(0.0, 0.0, -span);
        this.edge(top, east, 0xFF8B7DFF);
        this.edge(top, west, 0xFF8B7DFF);
        this.edge(top, south, 0xFF8B7DFF);
        this.edge(top, north, 0xFF8B7DFF);
        this.edge(bottom, east, 0xFF7EE0FF);
        this.edge(bottom, west, 0xFF7EE0FF);
        this.edge(bottom, south, 0xFF7EE0FF);
        this.edge(bottom, north, 0xFF7EE0FF);
        this.edge(east, south, 0xFFF4F7FB);
        this.edge(south, west, 0xFFF4F7FB);
        this.edge(west, north, 0xFFF4F7FB);
        this.edge(north, east, 0xFFF4F7FB);
    }

    private void rain(Vec3 origin, float age) {
        for (int drop = 0; drop < 12; drop++) {
            double angle = drop * 0.7;
            double x = Math.cos(angle) * (0.3 + (drop % 4) * 0.22);
            double z = Math.sin(angle) * (0.3 + (drop % 3) * 0.25);
            double fall = ((age * 1.4 + drop * 0.08) % 1.0) * 1.8;
            Vec3 from = origin.add(x, 1.5 - fall, z);
            Gizmos.line(from, from.add(0.0, -0.28, 0.0), 0xFF7EE0FF, 1.5F);
        }
    }

    private void bloom(Vec3 origin, float age) {
        float open = 0.2F + age * 1.3F;
        for (int petal = 0; petal < 8; petal++) {
            double angle = petal / 8.0 * Math.PI * 2.0;
            Vec3 mid = origin.add(Math.cos(angle) * open * 0.45, 0.15, Math.sin(angle) * open * 0.45);
            Vec3 tip = origin.add(Math.cos(angle) * open, 0.35, Math.sin(angle) * open);
            Gizmos.line(origin, mid, 0xFFFF7AD1, 1.8F);
            Gizmos.line(mid, tip, 0xFFFFF1C9, 1.8F);
        }
    }

    private void gate(Vec3 origin, float age) {
        float height = 1.6F * Mth.clamp(age * 1.6F, 0.0F, 1.0F);
        Vec3 left = origin.add(-0.7, 0.0, 0.0);
        Vec3 right = origin.add(0.7, 0.0, 0.0);
        Gizmos.line(left, left.add(0.0, height, 0.0), 0xFFFFE08A, 2.2F);
        Gizmos.line(right, right.add(0.0, height, 0.0), 0xFFFFE08A, 2.2F);
        if (age > 0.35F) {
            Gizmos.line(left.add(0.0, height, 0.0), right.add(0.0, height, 0.0), 0xFFFFF6D8, 2.2F);
        }
    }

    private void pulse(Vec3 origin, float age) {
        double size = 0.85 - age * 0.7;
        this.cube(origin, Math.max(0.08, size), 0x66FF5A6A);
        this.ring(origin, (float) (0.2 + age * 1.8), 16, 0xFFFF8A98, 1.6F);
    }

    private void comet(Vec3 origin, float age) {
        double rise = age * 2.2;
        Vec3 head = origin.add(Math.cos(age * 9.0) * 0.35, rise, Math.sin(age * 9.0) * 0.35);
        this.cube(head, 0.16, 0xFFFFF6D8);
        Gizmos.line(origin, head, 0xFFFF9B55, 2.0F);
    }

    private void ring(Vec3 center, float radius, int points, int color, float width) {
        Vec3 previous = null;
        Vec3 first = null;
        for (int point = 0; point <= points; point++) {
            double angle = point / (double) points * Math.PI * 2.0;
            Vec3 at = center.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
            if (point == 0) {
                first = at;
            }
            if (previous != null) {
                Gizmos.line(previous, at, color, width);
            }
            previous = at;
        }
        if (previous != null && first != null) {
            Gizmos.line(previous, first, color, width);
        }
    }

    private void cube(Vec3 center, double size, int color) {
        AABB box = new AABB(center.x - size, center.y - size, center.z - size,
            center.x + size, center.y + size, center.z + size);
        Gizmos.cuboid(box, GizmoStyle.fill(color));
    }

    private void edge(Vec3 from, Vec3 to, int color) {
        Gizmos.line(from, to, color, 1.7F);
    }

    private static final class Burst {
        private final double x;
        private final double y;
        private final double z;
        private final long at;
        private final int design;
        private final boolean pop;
        private long lastEmit;

        private Burst(double x, double y, double z, long at, int design, boolean pop) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.at = at;
            this.design = design;
            this.pop = pop;
        }
    }
}
