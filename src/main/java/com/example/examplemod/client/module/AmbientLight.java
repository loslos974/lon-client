package com.example.examplemod.client.module;

import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.Mth;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

/** Ambience controls are sampled on the renderer's extracted state. */
public final class AmbientLight {
    private AmbientLight() {}

    public static final class Sky extends Module implements VisualOptions {
        private final Option scene = Option.choice("sky_scene", "Scene", 0, "Custom", "Aurora", "Galaxy", "Sunset");
        private final Option tint = Option.color("ambient_sky_color", "Sky color", 0x6486CA,
            "ambient_sky_r", "ambient_sky_g", "ambient_sky_b");
        private final Option strength = Option.slider("ambient_sky_strength", "Sky tint %", 0, 100, 1, 46);
        private final Option stars = Option.slider("ambient_sky_stars", "Star brightness %", 0, 100, 1, 87);
        private final Option visible = Option.choice("ambient_sky_visibility", "Stars", 0, "Night only", "All day", "Hidden");
        private final Option spin = Option.slider("ambient_sky_spin", "Star rotation °/s", -6, 6, 0.25F, 0);
        private final List<Option> options = List.of(scene, tint, strength, visible, stars, spin);
        private final List<Option> noStars = List.of(scene, tint, strength, visible);
        private double lastTick = Double.NaN;
        private double rotation;

        public int sceneIndex() { return isEnabled() ? scene.index() : 0; }
        public Sky() { super("SKY STUDIO", -1, Category.AMBIENCE); }
        @Override public List<Option> visualOptions() { return visible.index() == 2 ? noStars : options; }
        @Override public List<Option> allVisualOptions() { return options; }
        @Override public String panelNote() { return "Recolor the sky and tune the moving star field."; }

        public void apply(SkyRenderState state, long tick, float partial) {
            if (!isEnabled()) {
                lastTick = Double.NaN;
                rotation = 0;
                return;
            }
            float mix = strength.value() / 100;
            float wave = .5f + .5f * (float)Math.sin((tick + partial) * .012);
            int rgb = switch (scene.index()) {
                case 1 -> com.example.examplemod.client.GuiMotion.lerpArgb(0xff124262, 0xff26e0a4, wave);
                case 2 -> com.example.examplemod.client.GuiMotion.lerpArgb(0xff171043, 0xff733fa4, wave);
                case 3 -> com.example.examplemod.client.GuiMotion.lerpArgb(0xfff28153, 0xff9f467f, wave);
                default -> tint.rgb();
            };
            // Retain the change in luminance between midday and midnight.
            float day = 1 - Math.clamp(state.starBrightness * 1.4F, 0, 1);
            float light = 0.28F + day * 0.72F;
            int sky = state.skyColor;
            state.skyColor = 0xFF000000
                | channel(sky, rgb, 16, mix, light) << 16
                | channel(sky, rgb, 8, mix, light) << 8
                | channel(sky, rgb, 0, mix, light);
            float intensity = stars.value() / 100;
            state.starBrightness = switch (visible.index()) {
                case 1 -> intensity;
                case 2 -> 0;
                default -> Math.min(1, 2 * state.starBrightness) * intensity;
            };
            // Integrate partial ticks so changing speed never jumps to a new position.
            double now = tick + (double) partial;
            double elapsed = now - lastTick;
            if (elapsed >= 0 && elapsed < 40) rotation = (rotation + elapsed * spin.value() / 20.0) % 360;
            lastTick = now;
            if (scene.index() == 2 && visible.index() != 2) {
                state.starBrightness = intensity;
                state.starAngle += (float)((tick + partial) * .0004);
            }
            state.starAngle += (float) Math.toRadians(rotation);
        }

        private static int channel(int sky, int tint, int shift, float mix, float light) {
            return Math.round(Mth.lerp(mix, (sky >> shift) & 255, ((tint >> shift) & 255) * light));
        }
    }

    public static final class Lighting extends Module implements VisualOptions {
        private final Option warmth = Option.slider("ambient_light_warmth", "Warmth", -100, 100, 1, 12);
        private final Option exposure = Option.slider("ambient_light_exposure", "Exposure %", -50, 50, 1, 6);
        private final Option daylight = Option.slider("ambient_light_day", "Daylight %", 30, 150, 1, 100);
        private final Option lamps = Option.slider("ambient_light_lamps", "Block light %", 30, 180, 1, 110);
        private final Option shadows = Option.slider("ambient_light_shadows", "Shadow lift %", 0, 50, 1, 0);
        private final List<Option> options = List.of(warmth, exposure, daylight, lamps, shadows);

        public Lighting() { super("LIGHTING", -1, Category.AMBIENCE); }
        @Override public List<Option> visualOptions() { return options; }
        @Override public String panelNote() { return "Adjust daylight, local lights, and shadow detail."; }

        public void apply(LightmapRenderState state) {
            if (!isEnabled()) return;
            float gain = 1 + exposure.value() / 100;
            float heat = warmth.value() / 100;
            state.skyLightColor = balance(state.skyLightColor, gain * daylight.value() / 100, heat);
            state.blockLightTint = balance(state.blockLightTint, gain * lamps.value() / 100, heat);
            state.ambientColor = balance(state.ambientColor, gain, heat);
            state.brightness += shadows.value() / 100;
        }

        private static Vector3fc balance(Vector3fc input, float gain, float heat) {
            if (input == null) return null;
            return new Vector3f(
                Math.min(4, input.x() * gain * (1 + heat * 0.32F)),
                Math.min(4, input.y() * gain * (1 - Math.abs(heat) * 0.045F)),
                Math.min(4, input.z() * gain * (1 - heat * 0.36F)));
        }
    }
}
