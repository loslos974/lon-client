package com.example.examplemod.client;

/** Lon motion curves, driven by elapsed seconds rather than FPS. */
public final class GuiMotion {
    private GuiMotion() {}

    public static float damp(float current, float target, float dt, float seconds) {
        if (seconds <= 0 || current == target) return target;
        float next = current + (target - current) * (1f - (float) Math.exp(-Math.max(0, dt) / seconds));
        return Math.abs(next - target) < .001f ? target : next;
    }

    public static float easeOut(float t) {
        float remaining = 1f - Math.clamp(t, 0f, 1f);
        return 1f - remaining * remaining * remaining;
    }

    public static final class Clock {
        private long last;
        public float tick() {
            long now = System.nanoTime();
            float dt = last == 0 ? 1f / 60f : Math.clamp((now - last) * 1e-9f, 0f, .05f);
            last = now;
            return dt;
        }
        public void reset() { last = 0; }
    }

    public static int lerpArgb(int from, int to, float t) {
        t = Math.clamp(t, 0f, 1f);
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 255;
            int b = to >>> shift & 255;
            out |= Math.round(a + (b - a) * t) << shift;
        }
        return out;
    }
}
