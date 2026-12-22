package com.example.examplemod.client.module;

import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.GuiMotion;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Client-side world palettes. The settings never change world time, weather, or gamma. */
public final class WorldMoodModule extends Module {
    public enum Style {
        GLOOM("AMBIENCE GLOOM", "Blue-gray distance fog and softer daylight.", 0xFF92A8E8),
        LANTERN("LANTERN GLOW", "Amber block light and visible halos around torches and lanterns.", 0xFFFFC38A);

        private final String label;
        private final String description;
        private final int accent;

        Style(String label, String description, int accent) {
            this.label = label;
            this.description = description;
            this.accent = accent;
        }
    }

    private static final String[] INTENSITIES = {"SOFT", "BALANCED", "DEEP"};
    private final Style style;
    private final String setting;
    private int intensity;
    private float from;
    private float to;
    private long changedAt;
    private ClientLevel haloLevel;
    private int scanCooldown;
    private List<Lamp> lamps = List.of();
    private static final int HALO_SEGMENTS = 20;
    private static final double[] HALO_COS = new double[HALO_SEGMENTS + 1];
    private static final double[] HALO_SIN = new double[HALO_SEGMENTS + 1];
    static {
        for (int i = 0; i <= HALO_SEGMENTS; i++) {
            double angle = i * (Math.PI * 2 / HALO_SEGMENTS);
            HALO_COS[i] = Math.cos(angle);
            HALO_SIN[i] = Math.sin(angle);
        }
    }

    WorldMoodModule(Style style) {
        super(style.label, -1, Category.AMBIENCE);
        this.style = style;
        this.setting = "world_mood_" + style.name().toLowerCase(java.util.Locale.ROOT);
        this.reloadOptions();
    }

    @Override
    public String panelNote() {
        return this.style.description;
    }

    public int accent() {
        return this.style.accent;
    }

    public String intensityName() {
        return INTENSITIES[this.intensity];
    }

    public void cycleIntensity() {
        this.intensity = (this.intensity + 1) % INTENSITIES.length;
        if (this.isEnabled()) {
            this.transitionTo(this.strength());
        }
        saveSetting(this.setting, Integer.toString(this.intensity));
    }

    public void reloadOptions() {
        String saved = getSavedSetting(this.setting);
        this.intensity = "0".equals(saved) ? 0 : "2".equals(saved) ? 2 : 1;
        if (this.isEnabled()) {
            this.transitionTo(this.strength());
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (enabled != this.isEnabled()) {
            this.transitionTo(enabled ? this.strength() : 0.0F);
            super.setEnabled(enabled);
        }
    }

    @Override
    public void toggle() {
        this.setEnabled(!this.isEnabled());
        this.announceToggle();
    }

    private float strength() {
        return switch (this.intensity) {
            case 0 -> 0.36F;
            case 2 -> 1.0F;
            default -> 0.68F;
        };
    }

    private void transitionTo(float target) {
        long now = System.nanoTime();
        this.from = this.amount(now);
        this.to = target;
        this.changedAt = now;
    }

    private float amount(long now) {
        if (this.from == this.to || !ClientPreferences.anim("blend")) {
            return this.to;
        }
        float progress = GuiMotion.clamp01((now - this.changedAt) / 550_000_000.0F);
        float eased = progress * progress * (3.0F - 2.0F * progress);
        return this.from + (this.to - this.from) * eased;
    }

    public void applyLight(LightmapRenderState state) {
        float amount = this.amount(System.nanoTime());
        if (amount <= 0.0F) {
            return;
        }
        if (this.style == Style.GLOOM) {
            state.skyLightColor = multiply(state.skyLightColor, 0.67F, 0.76F, 0.91F, amount);
            state.ambientColor = multiply(state.ambientColor, 0.75F, 0.83F, 1.02F, amount);
        } else {
            state.blockLightTint = multiply(state.blockLightTint, 1.55F, 0.82F, 0.28F, amount);
            state.blockFactor *= 1.0F + 0.34F * amount;
        }
    }

    public void tickLantern(Minecraft client) {
        if (this.style != Style.LANTERN) return;
        if (this.haloLevel != client.level) {
            this.haloLevel = client.level;
            this.scanCooldown = 0;
            this.lamps = List.of();
        }
        if (!this.isEnabled() || client.player == null || client.level == null) {
            this.scanCooldown = 0;
            if (this.amount(System.nanoTime()) <= 0) this.lamps = List.of();
            return;
        }
        if (this.scanCooldown-- > 0) return;
        this.scanCooldown = 7;

        BlockPos anchor = client.player.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        var matches = new ArrayList<Lamp>();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx * dx + dz * dz > 64) continue;
                for (int dy = -4; dy <= 4; dy++) {
                    pos.set(anchor.getX() + dx, anchor.getY() + dy, anchor.getZ() + dz);
                    var state = client.level.getBlockState(pos);
                    if (state.is(Blocks.LANTERN)) {
                        matches.add(new Lamp(Vec3.atCenterOf(pos).add(0, -0.12, 0), 0.69F));
                    } else if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)) {
                        matches.add(new Lamp(Vec3.atCenterOf(pos).add(0, 0.15, 0), 0.49F));
                    }
                }
            }
        }
        Vec3 player = client.player.position();
        matches.sort(Comparator.comparingDouble(lamp -> lamp.center.distanceToSqr(player)));
        this.lamps = List.copyOf(matches.subList(0, Math.min(8, matches.size())));
    }

    @Override
    public void render(LevelRenderContext context) {
        if (this.style != Style.LANTERN || this.lamps.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        if (this.haloLevel != client.level || client.player == null) return;
        long now = System.nanoTime();
        float amount = this.amount(now);
        if (amount <= 0) return;
        var camera = client.gameRenderer.mainCamera();
        var left = camera.leftVector();
        var up = camera.upVector();
        var forward = camera.forwardVector();
        float pulse = ClientPreferences.anim("blend") ? 0.96F + 0.04F * (float) Math.sin(now / 310_000_000.0) : 1;
        for (Lamp lamp : this.lamps) {
            double distance = lamp.center.distanceToSqr(camera.position());
            if (distance > 100 || distance < 0.12) continue;
            float visibility = 1 - GuiMotion.clamp01((float) ((distance - 60) / 40.0));
            for (int ring = 0; ring < 5; ring++) {
                int opacity = Math.round((9 + ring * ring * 3) * amount * pulse * visibility);
                if (opacity <= 0) continue;
                float radius = lamp.radius * (1.0F - ring * 0.16F) * pulse;
                Vec3[] fan = new Vec3[HALO_SEGMENTS + 2];
                Vec3 center = lamp.center.add(-forward.x() * 0.035, -forward.y() * 0.035, -forward.z() * 0.035);
                fan[0] = center;
                for (int i = 0; i <= HALO_SEGMENTS; i++) {
                    double x = HALO_COS[i] * radius, y = -HALO_SIN[i] * radius;
                    fan[i + 1] = center.add(left.x() * x + up.x() * y, left.y() * x + up.y() * y, left.z() * x + up.z() * y);
                }
                int color = (opacity << 24) | (ring < 3 ? 0xFF9B42 : 0xFFD590);
                Gizmos.addGizmo((primitives, alpha) -> primitives.addTriangleFan(fan, ARGB.multiplyAlpha(color, alpha)));
            }
        }
    }

    private record Lamp(Vec3 center, float radius) {}

    public void applyFog(FogData fog) {
        float amount = this.amount(System.nanoTime());
        if (this.style != Style.GLOOM || amount <= 0.0F || fog.color == null) {
            return;
        }
        float luminance = 0.2126F * fog.color.x + 0.7152F * fog.color.y + 0.0722F * fog.color.z;
        float mix = 0.78F * amount;
        fog.color.set(
            fog.color.x + (luminance * 0.49F + 0.018F - fog.color.x) * mix,
            fog.color.y + (luminance * 0.64F + 0.025F - fog.color.y) * mix,
            fog.color.z + (luminance * 0.90F + 0.036F - fog.color.z) * mix,
            fog.color.w);
        fog.renderDistanceStart *= 1.0F - 0.52F * amount;
        fog.renderDistanceEnd *= 1.0F - 0.25F * amount;
    }

    private static Vector3fc multiply(Vector3fc color, float r, float g, float b, float amount) {
        if (color == null) {
            return null;
        }
        return new Vector3f(
            color.x() * (1.0F + (r - 1.0F) * amount),
            color.y() * (1.0F + (g - 1.0F) * amount),
            color.z() * (1.0F + (b - 1.0F) * amount));
    }
}
