package com.example.examplemod.client.module;

import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.GuiMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.util.Mth;

import java.util.List;

/** Cosmetic settings sampled by the client renderer, never written to the level. */
public final class CinematicVisuals {
    private CinematicVisuals() {}

    abstract static class Visual extends Module implements VisualOptions {
        private final String description;

        Visual(String name, String description) {
            this(name, description, Category.VISUAL);
        }

        Visual(String name, String description, Category category) {
            super(name, -1, category);
            this.description = description;
        }

        @Override public final String panelNote() { return this.description; }
    }

    public static final class Fog extends Visual {
        private final Option preset = Option.choice("cinema_fog_preset", "Look", 0,
            "END DUSK", "MORNING MIST", "SUNSET", "CUSTOM");
        private final Option start = Option.slider("cinema_fog_start", "Start m", 0, 192, 1, 16);
        private final Option end = Option.slider("cinema_fog_end", "End m", 8, 320, 1, 96);
        private final Option density = Option.slider("cinema_fog_density", "Density %", 10, 100, 1, 75);
        private final Option tint = Option.color("cinema_fog_rgb", "Fog color", 0x6D4CAA,
            "cinema_fog_red", "cinema_fog_green", "cinema_fog_blue");
        private final List<Option> quick = List.of(preset, density);
        private final List<Option> custom = List.of(preset, tint, density, start, end);

        Fog() { super("CUSTOM FOG", "Choose Custom to set color and distances.", Category.AMBIENCE); }
        @Override public List<Option> visualOptions() { return this.preset.index() == 3 ? this.custom : this.quick; }
        @Override public List<Option> allVisualOptions() { return this.custom; }

        public void apply(FogData fog) {
            if (!this.isEnabled() || fog.color == null) return;
            int presetIndex = this.preset.index();
            float start = switch (presetIndex) { case 0 -> 9; case 1 -> 2; case 2 -> 24; default -> this.start.value(); };
            float end = switch (presetIndex) { case 0 -> 74; case 1 -> 36; case 2 -> 132; default -> this.end.value(); };
            int color = switch (presetIndex) {
                case 0 -> 0x35224F; case 1 -> 0xDCE6ED; case 2 -> 0xE08E68;
                default -> this.tint.rgb();
            };
            float strength = this.density.value() / 100.0F;
            start = Math.min(start, end - 1);
            float vanillaEnd = Math.min(fog.renderDistanceEnd, fog.environmentalEnd);
            float limit = Math.max(2.0F, Math.min(vanillaEnd, end));
            fog.renderDistanceEnd = Mth.lerp(strength, fog.renderDistanceEnd, Math.min(fog.renderDistanceEnd, limit));
            fog.renderDistanceStart = Math.min(fog.renderDistanceEnd - 0.1F,
                Mth.lerp(strength, fog.renderDistanceStart, Math.min(start, limit - 1.0F)));
            fog.color.set(Mth.lerp(strength, fog.color.x, ((color >> 16) & 255) / 255.0F),
                Mth.lerp(strength, fog.color.y, ((color >> 8) & 255) / 255.0F),
                Mth.lerp(strength, fog.color.z, (color & 255) / 255.0F), fog.color.w);
        }
    }

    public static final class Time extends Visual {
        private final Option preset = Option.choice("cinema_time", "Time", 0, "SUNSET", "MIDNIGHT", "SUNRISE", "MIDDAY", "CUSTOM");
        private final Option hour = Option.slider("cinema_hour", "Hour (24h)", 0, 23, 1, 18);
        private final Option minute = Option.slider("cinema_minute", "Minute", 0, 55, 5, 0);
        private final List<Option> options = List.of(preset, hour, minute);
        private final List<Option> quick = List.of(preset);

        Time() { super("TIME CHANGER", "Pick a preset or set an exact time for your sky.", Category.AMBIENCE); }
        @Override public List<Option> visualOptions() { return preset.index() == 4 ? options : quick; }
        @Override public List<Option> allVisualOptions() { return options; }

        private float clock() {
            return switch (preset.index()) {
                case 1 -> 0;
                case 2 -> 6;
                case 3 -> 12;
                case 4 -> hour.value() + minute.value() / 60;
                default -> 18;
            };
        }

        private int palette(int night, int dawn, int noon, int dusk) {
            float h = clock();
            if (h < 4 || h >= 20) return night;
            if (h < 6) return blendRgb(night, dawn, (h - 4) / 2);
            if (h < 9) return blendRgb(dawn, noon, (h - 6) / 3);
            if (h < 15) return noon;
            if (h < 18) return blendRgb(noon, dusk, (h - 15) / 3);
            return blendRgb(dusk, night, (h - 18) / 2);
        }

        public void apply(SkyRenderState state) {
            if (!this.isEnabled()) return;
            float h = clock();
            state.sunAngle = (float) Math.toRadians((h + 12) % 24 * 15);
            state.moonAngle = state.sunAngle + (float) Math.PI;
            state.starAngle = state.sunAngle;
            float night = Math.clamp((Math.abs(h - 12) - 5.25F) / 3, 0, 1);
            state.starBrightness = night * 0.86F;
            state.skyColor = palette(0xFF0F1733, 0xFF7C89C4, 0xFF78A9F6, 0xFF645987);
            float twilight = Math.max(0, 1 - Math.abs(Math.abs(h - 12) - 6) / 1.6F);
            int alpha = Math.round(twilight * (h < 12 ? 174 : 220));
            state.sunriseAndSunsetColor = alpha == 0 ? 0 : (alpha << 24) | (h < 12 ? 0xFFB094 : 0xFF895B);
        }

        public void applyHorizon(FogData fog) {
            if (!this.isEnabled() || fog.color == null) return;
            int tint = palette(0xFF111C38, 0xFFC19FC1, 0xFFB4CFFF, 0xFFCE856C);
            fog.color.set(Mth.lerp(0.75F, fog.color.x, ((tint >> 16) & 255) / 255.0F),
                Mth.lerp(0.75F, fog.color.y, ((tint >> 8) & 255) / 255.0F),
                Mth.lerp(0.75F, fog.color.z, (tint & 255) / 255.0F), fog.color.w);
        }
    }

    public static final class Weather extends Visual {
        private final Option preset = Option.choice("cinema_weather", "Weather", 0, "CLEAR", "RAIN", "THUNDER", "SNOW");
        private final Option amount = Option.slider("cinema_weather_amount", "Intensity %", 0, 100, 1, 100);
        private final Option density = Option.slider("cinema_density", "Column density %", 0, 100, 5, 100);
        private final List<Option> options = List.of(preset, amount, density);
        public net.minecraft.world.level.biome.Biome.Precipitation type(net.minecraft.world.level.biome.Biome.Precipitation original, net.minecraft.core.BlockPos pos) {
            if (!isEnabled()) return original;
            int hash = pos.getX()*73428767 ^ pos.getZ()*912931;
            if (Math.floorMod(hash ^ (hash >>> 16), 100) >= density.index()) return net.minecraft.world.level.biome.Biome.Precipitation.NONE;
            return preset.index()==3 ? net.minecraft.world.level.biome.Biome.Precipitation.SNOW : net.minecraft.world.level.biome.Biome.Precipitation.RAIN;
        }
        private final List<Option> clear = List.of(preset);

        Weather() { super("WEATHER CHANGER", "Change the visible weather and storm cloud cover.", Category.AMBIENCE); }
        @Override public List<Option> visualOptions() { return preset.index() == 0 ? clear : options; }
        @Override public List<Option> allVisualOptions() { return options; }
        public float rain(float original) {
            if (!isEnabled()) return original;
            return amount.value() / 100 * switch (preset.index()) { case 1 -> 0.7F; case 2, 3 -> 1.0F; default -> 0.0F; };
        }
        public void apply(SkyRenderState state) {
            if (!this.isEnabled()) return;
            int mode = this.preset.index();
            state.rainBrightness = 1.0F - this.rain(0);
            if (mode > 0) state.skyColor = blendRgb(state.skyColor, 0xFF25293A, amount.value() / 100 * (mode == 1 ? 0.33F : 0.68F));
        }
    }

    public static final class Camera extends Visual {
        private final Option aspect = Option.choice("cinema_aspect", "Aspect", 0, "NATIVE", "4:3", "16:10", "16:9", "21:9");
        private final Option tilt = Option.slider("cinema_tilt", "Strafe roll °", 0, 6, 0.25F, 2.5F);
        private final List<Option> options = List.of(aspect, tilt);
        private float roll;
        private long frame;

        Camera() { super("ASPECT RATIO / CAMERA TILT", "Stretch the world view or add smooth strafe roll."); }
        @Override public List<Option> visualOptions() { return this.options; }
        public float width(float width, float height) {
            if (!this.isEnabled()) return width;
            return switch (this.aspect.index()) {
                case 1 -> height * 4 / 3; case 2 -> height * 16 / 10;
                case 3 -> height * 16 / 9; case 4 -> height * 21 / 9; default -> width;
            };
        }
        public float roll(net.minecraft.client.Camera camera) {
            Minecraft client = Minecraft.getInstance();
            long now = System.nanoTime();
            float dt = this.frame == 0 ? 1 / 60.0F : Math.min(0.05F, (now - this.frame) / 1e9F);
            this.frame = now;
            if (client.player == null || camera.entity() != client.player || camera.isPanoramicMode()) {
                this.roll = 0;
                return 0;
            }
            float target = this.isEnabled() && client.gui.screen() == null
                ? (float) Math.toRadians(-client.player.input.getMoveVector().x * this.tilt.value()) : 0;
            this.roll = ClientPreferences.anim("blend") ? GuiMotion.damp(this.roll, target, dt, 0.13F) : target;
            return Math.abs(this.roll) < 0.00005F ? 0 : this.roll;
        }
    }

    public static final class HitColor extends Visual {
        private final Option color = Option.color("cinema_hit_rgb", "Hit color", 0x72D9FF,
            "cinema_hit_r", "cinema_hit_g", "cinema_hit_b");
        private final Option alpha = Option.slider("cinema_hit_a", "Opacity %", 0, 100, 1, 85);
        private final Option curve = Option.choice("cinema_hit_curve", "Fade", 0, "SOFT", "LINEAR", "QUICK");
        private final List<Option> options = List.of(color, alpha, curve);

        HitColor() { super("HIT COLOR", "Custom RGBA damage flash. Leaves hit timing alone."); }
        @Override public List<Option> visualOptions() { return this.options; }
        public int tint(int current, float remaining) {
            float t = GuiMotion.clamp01(remaining);
            t = switch (this.curve.index()) { case 0 -> t * t * (3 - 2 * t); case 2 -> t * t; default -> t; };
            return blendRgb(current, this.color.rgb(), t * this.alpha.value() / 100.0F);
        }
    }

    public static final class SelfShade extends Visual {
        private final Option style = Option.choice("cinema_shade_style", "Finish", 1, "FLAT TINT", "PULSE");
        private final Option palette = Option.choice("cinema_shade_palette", "Palette", 0, "AURORA", "MAGMA", "AMETHYST");
        private final Option alpha = Option.slider("cinema_shade_strength", "Strength %", 0, 100, 1, 65);
        private final List<Option> options = List.of(style, palette, alpha);

        SelfShade() { super("SELF SHADER", "Tints only your own visible player model in third person."); }
        @Override public List<Option> visualOptions() { return this.options; }
        public int tint(int current, float age) {
            int a = switch (this.palette.index()) { case 1 -> 0xFFFF9970; case 2 -> 0xFFE0A6FF; default -> 0xFF84F1CB; };
            int b = switch (this.palette.index()) { case 1 -> 0xFFFF527A; case 2 -> 0xFF8186FF; default -> 0xFF75B9FF; };
            float pulse = this.style.index() == 0 ? 0 : 0.5F + 0.5F * Mth.sin(age * 0.11F);
            return blendRgb(current, blendRgb(a, b, pulse), this.alpha.value() / 100.0F);
        }
    }

    private static int blendRgb(int from, int to, float t) {
        return (from & 0xFF000000)
            | (Math.round(Mth.lerp(t, (from >> 16) & 255, (to >> 16) & 255)) << 16)
            | (Math.round(Mth.lerp(t, (from >> 8) & 255, (to >> 8) & 255)) << 8)
            | Math.round(Mth.lerp(t, from & 255, to & 255));
    }
}
