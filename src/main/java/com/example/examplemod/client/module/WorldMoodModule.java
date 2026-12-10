package com.example.examplemod.client.module;

import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.GuiMotion;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Client-side world palettes. The settings never change world time, weather, or gamma. */
public final class WorldMoodModule extends Module {
    public enum Style {
        GLOOM("AMBIENCE GLOOM", "Blue-gray distance fog and softer daylight.", 0xFF92A8E8),
        LANTERN("LANTERN GLOW", "Warm, brighter torchlight without raising daylight.", 0xFFFFC38A);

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

    WorldMoodModule(Style style) {
        super(style.label);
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
            state.blockLightTint = multiply(state.blockLightTint, 1.34F, 1.02F, 0.62F, amount);
            state.blockFactor *= 1.0F + 0.17F * amount;
        }
    }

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
