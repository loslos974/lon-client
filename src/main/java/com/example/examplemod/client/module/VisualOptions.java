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

        public static Option choice(String key, String label, int initial, String... choices) {
            return new Option(key, label, 0, choices.length - 1, 1, initial, choices);
        }

        public boolean isSlider() { return this.choices == null; }
        public float value() { return this.value; }
        public int index() { return Math.round(this.value); }
        public float fraction() { return (this.value - this.min) / (this.max - this.min); }

        public String caption() {
            String shown = this.isSlider()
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
                if (saved == null && this.legacyKey != null) {
                    saved = Module.getSavedSetting(this.legacyKey);
                }
                this.set(saved == null ? this.initial : Float.parseFloat(saved));
            } catch (NumberFormatException ignored) {
                this.value = this.initial;
            }
        }

        public void save() {
            Module.saveSetting(this.key, Float.toString(this.value));
        }

        Option legacyKey(String key) {
            this.legacyKey = key;
            this.reload();
            return this;
        }
    }
}
