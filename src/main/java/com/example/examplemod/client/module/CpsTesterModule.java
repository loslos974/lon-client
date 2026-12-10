package com.example.examplemod.client.module;

import java.util.ArrayDeque;
import java.util.Deque;

/** Timed, separate left and right mouse CPS test. */
public final class CpsTesterModule extends Module {
    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private int durationSeconds = 5;
    private long startedAt;
    private long lastLeftClick;
    private long lastRightClick;
    private boolean running;

    public CpsTesterModule() {
        super("CPS TESTER", -1, Category.MISC);
    }

    public void setDurationSeconds(int seconds) {
        if (seconds != 5 && seconds != 10 && seconds != 60) return;
        this.durationSeconds = seconds;
        this.reset();
    }

    public int getDurationSeconds() { return this.durationSeconds; }

    public void recordClick(boolean left) {
        long now = System.nanoTime();
        if (!this.running) {
            this.reset();
            this.startedAt = now;
            this.running = true;
        }
        if (left) {
            this.leftClicks.addLast(now);
            this.lastLeftClick = now;
        } else {
            this.rightClicks.addLast(now);
            this.lastRightClick = now;
        }
        if (now - this.startedAt >= this.durationSeconds * 1_000_000_000L) this.running = false;
    }

    public int getClicks(boolean left) {
        this.update();
        return (left ? this.leftClicks : this.rightClicks).size();
    }

    public float getCps(boolean left) {
        this.update();
        long elapsed = this.running ? System.nanoTime() - this.startedAt : this.durationSeconds * 1_000_000_000L;
        if (elapsed <= 0L) return 0.0F;
        return (left ? this.leftClicks.size() : this.rightClicks.size()) / (elapsed / 1_000_000_000.0F);
    }

    public float getSecondsLeft() {
        this.update();
        if (!this.running) return 0.0F;
        return Math.max(0.0F, this.durationSeconds - (System.nanoTime() - this.startedAt) / 1_000_000_000.0F);
    }

    public boolean isRunning() { this.update(); return this.running; }

    public float clickPulse(boolean left) {
        long last = left ? this.lastLeftClick : this.lastRightClick;
        if (last == 0L) return 0.0F;
        return Math.max(0.0F, 1.0F - (System.nanoTime() - last) / 420_000_000.0F);
    }

    public void reset() {
        this.leftClicks.clear();
        this.rightClicks.clear();
        this.startedAt = 0L;
        this.lastLeftClick = 0L;
        this.lastRightClick = 0L;
        this.running = false;
    }

    private void update() {
        if (this.running && System.nanoTime() - this.startedAt >= this.durationSeconds * 1_000_000_000L) {
            this.running = false;
        }
    }
}
