package com.example.examplemod.client.module;

import java.util.List;
import java.util.Locale;

/** Persistent, typed controls shared by the visual module pages. */
public interface VisualOptions {
    List<Option> visualOptions();

    default List<Option> allVisualOptions() { return this.visualOptions(); }

    final class Option {
        private final String key;
        private final String label;
        private final String[] choices;
        private final float min;
        private final float max;
        private final float step;
        private final float initial;
        private String legacyKey;
        private String[] legacyChannels;
        private boolean money;
        private float value;

        private Option(String key, String label, float min, float max, float step, float initial, String[] choices) {
            this.key = key;
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.initial = initial;
            this.choices = choices;
            this.reload();
        }

        public static Option slider(String key, String label, float min, float max, float step, float initial) {
            return new Option(key, label, min, max, step, initial, null);
        }

        /** Slider whose value can also be typed as {@code 1500}, {@code 1.5k}, {@code 2m}, or {@code 1b}. */
        public static Option moneySlider(String key, String label, float min, float max, float step, float initial) {
            Option option = slider(key, label, min, max, step, initial);
            option.money = true;
            return option;
        }

        public static Option choice(String key, String label, int initial, String... choices) {
            return new Option(key, label, 0, choices.length - 1, 1, initial, choices);
        }

        public static Option color(String key, String label, int rgb, String red, String green, String blue) {
            var option = new Option(key, label, 0, 0xFFFFFF, 1, rgb & 0xFFFFFF, null);
            option.legacyChannels = new String[] {red, green, blue};
            option.reload();
            return option;
        }

        public boolean isColor() { return this.legacyChannels != null; }
        public boolean isSlider() { return this.choices == null && !this.isColor(); }
        public boolean isMoney() { return this.money; }
        public int rgb() { return this.index(); }
        public void setRgb(int rgb) { this.value = rgb & 0xFFFFFF; }
        public float value() { return this.value; }
        public int index() { return Math.round(this.value); }
        public float fraction() { return (this.value - this.min) / (this.max - this.min); }

        public String caption() {
            if (this.isColor()) return this.label + " · " + String.format(Locale.ROOT, "#%06X", this.rgb());
            String shown = this.money ? this.moneyText()
                : this.isSlider()
                ? (this.step >= 1 ? Integer.toString(this.index()) : String.format(Locale.ROOT, "%.2f", this.value))
                : this.choices[this.index()];
            return this.label + " · " + shown;
        }

        public void step(int direction) {
            if (this.isSlider()) {
                this.set(this.value + this.step * direction);
            } else {
                this.value = Math.floorMod(this.index() + direction, this.choices.length);
            }
            this.save();
        }

        public void setFraction(float fraction) {
            this.set(this.min + (this.max - this.min) * fraction);
        }

        public String moneyText() {
            return "$" + compact(Math.max(0, this.index()));
        }

        /** Applies a typed amount. Suffixes: k thousand, m million, b billion. */
        public void setMoney(String typed) {
            Long parsed = parseMoney(typed);
            if (parsed == null) return;
            this.set(parsed);
            this.save();
        }

        public static Long parseMoney(String raw) {
            if (raw == null) return null;
            String text = raw.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("$", "").replace(" ", "");
            if (text.isEmpty()) return null;
            double scale = 1.0;
            char suffix = text.charAt(text.length() - 1);
            if (suffix == 'k' || suffix == 'm' || suffix == 'b') {
                scale = suffix == 'k' ? 1_000.0 : suffix == 'm' ? 1_000_000.0 : 1_000_000_000.0;
                text = text.substring(0, text.length() - 1);
            }
            if (text.isEmpty()) return null;
            try {
                double value = Double.parseDouble(text) * scale;
                if (!Double.isFinite(value) || value < 0) return null;
                return Math.round(value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        private static String compact(long amount) {
            if (amount >= 1_000_000_000L && amount % 100_000_000L == 0) return trim(amount / 1_000_000_000.0) + "b";
            if (amount >= 1_000_000L && amount % 100_000L == 0) return trim(amount / 1_000_000.0) + "m";
            if (amount >= 1_000L && amount % 100L == 0) return trim(amount / 1_000.0) + "k";
            return Long.toString(amount);
        }

        private static String trim(double value) {
            String text = String.format(Locale.ROOT, "%.2f", value);
            while (text.contains(".") && (text.endsWith("0") || text.endsWith("."))) {
                text = text.substring(0, text.length() - 1);
            }
            return text;
        }

        private void set(float value) {
            float snapped = this.min + Math.round((value - this.min) / this.step) * this.step;
            this.value = Float.isFinite(value) ? Math.max(this.min, Math.min(this.max, snapped)) : this.initial;
        }

        public void reset() {
            this.value = this.initial;
            this.save();
        }

        public void reload() {
            try {
                String saved = Module.getSavedSetting(this.key);
                if (this.isColor()) {
                    if (saved != null) {
                        this.setRgb(Integer.parseInt(saved, 16));
                    } else {
                        int defaults = (int) this.initial;
                        this.setRgb((readChannel(this.legacyChannels[0], defaults >> 16 & 255) << 16)
                            | (readChannel(this.legacyChannels[1], defaults >> 8 & 255) << 8)
                            | readChannel(this.legacyChannels[2], defaults & 255));
                    }
                    return;
                }
                if (saved == null && this.legacyKey != null) {
                    saved = Module.getSavedSetting(this.legacyKey);
                }
                this.set(saved == null ? this.initial : Float.parseFloat(saved));
            } catch (NumberFormatException ignored) {
                this.value = this.initial;
            }
        }

        public void save() {
            Module.saveSetting(this.key, this.isColor() ? Integer.toHexString(this.rgb()) : Float.toString(this.value));
        }

        private static int readChannel(String key, int fallback) {
            try {
                String saved = Module.getSavedSetting(key);
                if (saved == null) return fallback;
                float channel = Float.parseFloat(saved);
                return Float.isFinite(channel) ? Math.clamp(Math.round(channel), 0, 255) : fallback;
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }

        Option legacyKey(String key) {
            this.legacyKey = key;
            this.reload();
            return this;
        }
    }
}
