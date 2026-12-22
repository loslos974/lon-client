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

    /** Like {@link #damp} but lands exactly on the target so settled widgets stop changing. */
    static float chase(float current, float target, float dt, float smoothSeconds) {
        if (current == target) {
            return target;
        }
        float next = damp(current, target, dt, smoothSeconds);
        return Math.abs(next - target) < 0.004F ? target : next;
    }

    /** Hover blend that respects the "hover" animation switch. */
    static float hover(float current, boolean hot, float dt) {
        float target = hot ? 1.0F : 0.0F;
        return ClientPreferences.anim("hover") ? chase(current, target, dt, 0.075F) : target;
    }

    /** On/off blend that respects the "blend" animation switch. */
    static float blend(float current, boolean on, float dt) {
        float target = on ? 1.0F : 0.0F;
        return ClientPreferences.anim("blend") ? chase(current, target, dt, 0.09F) : target;
    }

    /**
     * Frame-rate independent clock for screens. One {@link #tick()} per rendered frame.
     * The step is clamped so a stall (window drag, resource reload) never makes motion jump.
     */
    static final class Clock {
        private long last;
        private float dt = 1.0F / 60.0F;

        float tick() {
            long now = System.nanoTime();
            if (this.last == 0L) {
                this.dt = 1.0F / 60.0F;
            } else {
                this.dt = Math.max(0.0005F, Math.min(0.05F, (now - this.last) / 1_000_000_000.0F));
            }
            this.last = now;
            return this.dt;
        }

        float dt() {
            return this.dt;
        }

        void reset() {
            this.last = 0L;
        }
    }

    public static int lerpArgb(int from, int to, float t) {
        t = clamp01(t);
        int alpha = Math.round(((from >>> 24) & 255) + (((to >>> 24) & 255) - ((from >>> 24) & 255)) * t);
        int red = Math.round(((from >>> 16) & 255) + (((to >>> 16) & 255) - ((from >>> 16) & 255)) * t);
        int green = Math.round(((from >>> 8) & 255) + (((to >>> 8) & 255) - ((from >>> 8) & 255)) * t);
        int blue = Math.round((from & 255) + ((to & 255) - (from & 255)) * t);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }
}
