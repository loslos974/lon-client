package com.example.examplemod.client.module;

import java.util.Locale;

/** Single source of truth for values, GUI controls and config bounds. */
public final class Setting {
    public enum Kind { SWITCH, SLIDER, CHOICE }

    public final String label;
    public final Kind kind;
    public final int min, max, step, initial;
    private final String[] choices;
    private final String unit;
    private int value;

    private Setting(String label, Kind kind, int initial, int min, int max, int step, String unit, String... choices) {
        if (min >= max || step < 1 || (max - min) % step != 0 || initial < min || initial > max
                || (initial - min) % step != 0) throw new IllegalArgumentException(label);
        this.label = label;
        this.kind = kind;
        this.initial = value = initial;
        this.min = min;
        this.max = max;
        this.step = step;
        this.unit = unit;
        this.choices = choices;
    }

    public static Setting flag(String label, boolean initial) {
        return new Setting(label, Kind.SWITCH, initial ? 1 : 0, 0, 1, 1, "");
    }

    public static Setting range(String label, int initial, int min, int max, int step, String unit) {
        return new Setting(label, Kind.SLIDER, initial, min, max, step, unit);
    }

    public static Setting choice(String label, int initial, String... choices) {
        return new Setting(label, Kind.CHOICE, initial, 0, choices.length - 1, 1, "", choices.clone());
    }

    public int get() { return value; }
    public boolean on() { return value != 0; }
    public float fraction() { return (float) (value - min) / (max - min); }

    public void set(int next) {
        value = min + Math.round((Math.clamp(next, min, max) - min) / (float) step) * step;
    }

    public void setFraction(float position) { set(min + Math.round((max - min) * Math.clamp(position, 0f, 1f))); }
    public void advance(int direction) {
        int next = value + direction * step;
        if (kind != Kind.SLIDER) next = next < min ? max : next > max ? min : next;
        set(next);
    }

    public String display() {
        return switch (kind) {
            case CHOICE -> choices[value];
            case SWITCH -> on() ? "On" : "Off";
            case SLIDER -> unit.equals("dm") ? String.format(Locale.ROOT, "%.1f m", value * .1f) : value + unit;
        };
    }
}
