package com.example.examplemod.client;

import java.util.Random;

/**
 * Spaces clicks inside a CPS band. Each few seconds it picks a rate in that band, wobbles
 * every click, and sometimes inserts a one-to-three tick pause. A full window of clicks is refused
 * when the top of the band is 12 CPS or less.
 */
public final class ClickPacer {
    private static final double UNARMED_CPS = 12.0;
    private static final long PHASE_MIN_NANOS = 2_500_000_000L;
    private static final long PHASE_SPAN_NANOS = 3_000_000_000L;
    private static final double MAX_TICK_CPS = 20.0;
    private static final double TICK_SECONDS = 0.05;
    private static final int MIN_HESITATION_TICKS = 1;
    private static final int HESITATION_TICK_SPAN = 3;
    private static final double MEAN_HESITATION_TICKS = MIN_HESITATION_TICKS + (HESITATION_TICK_SPAN - 1) / 2.0;
    private static final double MAX_BANKED_CLICKS = 2.0;
    private static final int WINDOW_GAPS = 49;
    private static final long WINDOW_NANOS = 4_000_000_000L;

    private final Random rng = new Random();
    private double budget;
    private double scheduledCps;
    private long lastNanos;
    private long phaseEndNanos;
    private double phaseCps;
    private double phaseRoughness;
    private double phaseHesitationChance;
    private int hesitationTicks;
    private final long[] recentClicks = new long[WINDOW_GAPS];
    private int recentIndex;
    private int recentCount;

    public void reset() {
        this.budget = 0.0;
        this.scheduledCps = 0.0;
        this.lastNanos = 0L;
        this.phaseEndNanos = 0L;
        this.phaseCps = 0.0;
        this.phaseRoughness = 0.0;
        this.phaseHesitationChance = 0.0;
        this.hesitationTicks = 0;
    }

    public boolean shouldClick(double minCps, double maxCps) {
        double high = Math.max(0.5, Math.max(minCps, maxCps));
        double low = Math.max(0.5, Math.min(minCps, maxCps));
        long now = System.nanoTime();
        long elapsed;
        if (this.lastNanos == 0L) {
            this.hesitationTicks = 0;
            this.rollPhase(now, low, high);
            this.scheduledCps = this.rollClickCps();
            this.budget = 1.0;
            elapsed = 0L;
        } else {
            elapsed = Math.max(0L, Math.min(200_000_000L, now - this.lastNanos));
        }
        this.lastNanos = now;
        if (now >= this.phaseEndNanos) {
            this.rollPhase(now, low, high);
        }
        if (this.hesitationTicks > 0) {
            this.hesitationTicks--;
            return false;
        }
        this.budget = Math.min(MAX_BANKED_CLICKS, this.budget + elapsed * this.scheduledCps / 1_000_000_000.0);
        if (this.budget < 1.0) {
            return false;
        }
        if (high <= UNARMED_CPS && this.wouldFillWindow(now)) {
            return false;
        }
        this.recordClick(now);
        this.budget -= 1.0;
        this.scheduledCps = this.rollClickCps();
        if (this.phaseHesitationChance > 0.0 && this.rng.nextDouble() < this.phaseHesitationChance) {
            this.hesitationTicks = MIN_HESITATION_TICKS + this.rng.nextInt(HESITATION_TICK_SPAN);
        }
        return true;
    }

    private void rollPhase(long now, double low, double high) {
        this.phaseEndNanos = now + PHASE_MIN_NANOS + (long) (this.rng.nextDouble() * PHASE_SPAN_NANOS);
        boolean ragged = this.phaseRoughness < 0.3 ? this.rng.nextDouble() < 0.8 : this.rng.nextDouble() < 0.2;
        this.phaseRoughness = ragged ? 0.4 + this.rng.nextDouble() * 0.6 : this.rng.nextDouble() * 0.15;
        double placeInBand = 0.05 + 0.9 * this.phaseRoughness + this.rng.nextGaussian() * 0.18;
        double target = low + (high - low) * Math.max(0.0, Math.min(1.0, placeInBand));
        double wanted = ragged ? 0.02 + this.rng.nextDouble() * 0.12 : 0.0;
        double affordablePause = 1.0 / target - 1.0 / MAX_TICK_CPS;
        double affordableChance = affordablePause / (MEAN_HESITATION_TICKS * TICK_SECONDS);
        this.phaseHesitationChance = Math.max(0.0, Math.min(wanted, affordableChance));
        double spentOnPauses = this.phaseHesitationChance * MEAN_HESITATION_TICKS * TICK_SECONDS;
        double perClick = 1.0 / target - spentOnPauses;
        this.phaseCps = perClick > 0 ? Math.min(MAX_TICK_CPS, 1.0 / perClick) : MAX_TICK_CPS;
    }

    private boolean wouldFillWindow(long now) {
        if (this.recentCount < WINDOW_GAPS) {
            return false;
        }
        return now - this.recentClicks[this.recentIndex] < WINDOW_NANOS;
    }

    private void recordClick(long now) {
        this.recentClicks[this.recentIndex] = now;
        this.recentIndex = (this.recentIndex + 1) % WINDOW_GAPS;
        if (this.recentCount < WINDOW_GAPS) {
            this.recentCount++;
        }
    }

    private double rollClickCps() {
        double room = Math.min(0.3, Math.max(0.0, 1.0 - this.phaseCps / MAX_TICK_CPS));
        double wobble = this.rng.nextGaussian() * (0.01 + 0.12 * this.phaseRoughness);
        double period = (1.0 / this.phaseCps) * (1.0 + Math.max(-room, Math.min(room, wobble)));
        if (period <= 0) {
            return Math.min(MAX_TICK_CPS, this.phaseCps);
        }
        return Math.max(0.5, Math.min(MAX_TICK_CPS, 1.0 / period));
    }
}
