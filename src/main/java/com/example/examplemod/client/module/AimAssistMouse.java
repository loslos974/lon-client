package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;

/** Spreads one tick of aim-assist mouse counts across the frames that follow, then the mouse handler applies them. */
public final class AimAssistMouse {
    private static final double TICK_SECONDS = 1.0 / 20.0;
    private static final SmoothedMouse SMOOTH = new SmoothedMouse();
    private static long lastConsumeNanos;

    private AimAssistMouse() {
    }

    public record Delta(double x, double y) {
        public boolean isZero() {
            return Math.abs(x) < 1.0E-7 && Math.abs(y) < 1.0E-7;
        }
    }

    public static void queueCounts(long yawCounts, long pitchCounts) {
        queueRaw(yawCounts, pitchCounts);
    }

    public static void queueDegrees(float yawDelta, float pitchDelta) {
        double gcd = KillAuraRotations.mouseGcd();
        if (gcd <= 1.0E-8 || !Double.isFinite(gcd)) {
            return;
        }
        queueRaw(yawDelta / gcd, pitchDelta / gcd);
    }

    public static Delta consume() {
        Minecraft client = Minecraft.getInstance();
        if (!usable(client)) {
            clear();
            return new Delta(0.0, 0.0);
        }
        long now = System.nanoTime();
        double elapsed = lastConsumeNanos == 0L
            ? 1.0 / 60.0
            : Math.clamp((now - lastConsumeNanos) / 1_000_000_000.0, 1.0 / 1000.0, 0.05);
        lastConsumeNanos = now;
        Counts counts = SMOOTH.consume(elapsed);
        return new Delta(counts.x(), counts.y());
    }

    public static void clear() {
        SMOOTH.clear();
    }

    /** Keep the player's mouse when it fights the assist. Same-direction movement still adds. */
    public static double additive(double realInput, double assistInput) {
        if (Math.abs(assistInput) < 1.0E-7) {
            return 0.0;
        }
        if (Math.abs(realInput) < 1.0E-4) {
            return assistInput;
        }
        return Math.signum(realInput) == Math.signum(assistInput) ? assistInput : 0.0;
    }

    private static void queueRaw(double rawX, double rawY) {
        Minecraft client = Minecraft.getInstance();
        if (!usable(client)) {
            clear();
            return;
        }
        if (!Double.isFinite(rawX) || !Double.isFinite(rawY)) {
            return;
        }
        if (Boolean.TRUE.equals(client.options.invertMouseX().get())) {
            rawX = -rawX;
        }
        if (Boolean.TRUE.equals(client.options.invertMouseY().get())) {
            rawY = -rawY;
        }
        SMOOTH.replace(rawX, rawY, TICK_SECONDS);
    }

    private static boolean usable(Minecraft client) {
        return client != null
            && client.player != null
            && client.level != null
            && client.options != null
            && client.mouseHandler != null
            && client.mouseHandler.isMouseGrabbed()
            && client.gui.screen() == null
            && !ModuleManager.FREECAM.isFreecamActive();
    }

    private record Counts(long x, long y) {
    }

    private static final class SmoothedMouse {
        private static final double EPSILON = 1.0E-9;

        private double remainingX;
        private double remainingY;
        private double carryX;
        private double carryY;
        private double remainingSeconds;
        private long previousX;
        private long previousY;
        private boolean varyX;
        private boolean varyY = true;

        void replace(double x, double y, double durationSeconds) {
            carryX = compatibleCarry(carryX, remainingX, x);
            carryY = compatibleCarry(carryY, remainingY, y);
            remainingX = x;
            remainingY = y;
            remainingSeconds = Math.max(0.001, durationSeconds);
        }

        Counts consume(double elapsedSeconds) {
            if (!Double.isFinite(elapsedSeconds) || elapsedSeconds <= 0.0 || remainingSeconds <= 0.0) {
                return new Counts(0L, 0L);
            }
            double fraction = elapsedSeconds + EPSILON >= remainingSeconds
                ? 1.0
                : Math.min(1.0, elapsedSeconds / remainingSeconds);
            double sliceX = remainingX * fraction;
            double sliceY = remainingY * fraction;
            remainingX -= sliceX;
            remainingY -= sliceY;
            remainingSeconds = Math.max(0.0, remainingSeconds - elapsedSeconds);
            if (remainingSeconds == 0.0) {
                remainingX = 0.0;
                remainingY = 0.0;
            }
            double totalX = carryX + sliceX;
            double totalY = carryY + sliceY;
            long wholeX = wholeCounts(totalX);
            long wholeY = wholeCounts(totalY);
            if (remainingSeconds > EPSILON) {
                wholeX = varyRepeated(wholeX, previousX, remainingX, varyX);
                wholeY = varyRepeated(wholeY, previousY, remainingY, varyY);
                if (wholeX == previousX && wholeX != 0L) varyX = !varyX;
                if (wholeY == previousY && wholeY != 0L) varyY = !varyY;
            }
            carryX = totalX - wholeX;
            carryY = totalY - wholeY;
            previousX = wholeX;
            previousY = wholeY;
            return new Counts(wholeX, wholeY);
        }

        void clear() {
            remainingX = 0.0;
            remainingY = 0.0;
            carryX = 0.0;
            carryY = 0.0;
            remainingSeconds = 0.0;
            previousX = 0L;
            previousY = 0L;
            varyX = false;
            varyY = true;
        }

        private static double compatibleCarry(double carry, double previous, double next) {
            if (Math.abs(next) < EPSILON) return 0.0;
            double direction = Math.abs(previous) >= EPSILON ? previous : carry;
            return Math.abs(direction) >= EPSILON && Math.signum(direction) != Math.signum(next) ? 0.0 : carry;
        }

        private static long wholeCounts(double value) {
            if (!Double.isFinite(value) || Math.abs(value) < 1.0) return 0L;
            double nearest = Math.rint(value);
            if (Math.abs(value - nearest) < 1.0E-7) value = nearest;
            return value > 0.0 ? (long) Math.floor(value) : (long) Math.ceil(value);
        }

        private static long varyRepeated(long value, long previous, double future, boolean increase) {
            if (value == 0L || value != previous || Math.abs(future) < 1.0) return value;
            long direction = Long.signum(value);
            long varied = value + (increase ? direction : -direction);
            return Long.signum(varied) == direction ? varied : value;
        }
    }
}
