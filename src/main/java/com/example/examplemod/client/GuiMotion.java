package com.example.examplemod.client;

/** Soft, non-bouncy motion used by the click GUI. */
public final class GuiMotion {

    private GuiMotion() {
    }

    public static float clamp01(float t) {
        if (t < 0.0F) {
            return 0.0F;
        }
        return Math.min(1.0F, t);
    }

    /** Long ease with a flat start and a long settle. */
    static float cream(float t) {
        t = clamp01(t);
        float remaining = 1.0F - t;
        float quint = 1.0F - remaining * remaining * remaining * remaining * remaining;
        float smooth = t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
        return quint * 0.28F + smooth * 0.72F;
    }

    static float easeOut(float t) {
        float remaining = 1.0F - clamp01(t);
        return 1.0F - remaining * remaining * remaining;
    }

    /** Exponential follow with no overshoot. */
    public static float damp(float current, float target, float dt, float smoothSeconds) {
        if (dt <= 0.0F) {
            return current;
        }
        float blend = 1.0F - (float) Math.exp(-dt / Math.max(0.0001F, smoothSeconds));
        return current + (target - current) * blend;
    }

    static int lerpArgb(int from, int to, float t) {
        t = clamp01(t);
        int alpha = Math.round(((from >>> 24) & 255) + (((to >>> 24) & 255) - ((from >>> 24) & 255)) * t);
        int red = Math.round(((from >>> 16) & 255) + (((to >>> 16) & 255) - ((from >>> 16) & 255)) * t);
        int green = Math.round(((from >>> 8) & 255) + (((to >>> 8) & 255) - ((from >>> 8) & 255)) * t);
        int blue = Math.round((from & 255) + ((to & 255) - (from & 255)) * t);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
