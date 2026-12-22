package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.PerformanceModule;
import net.minecraft.client.Minecraft;

/**
 * Tiny helpers for hot paths: skip work when a module is off, when the client is
 * not in a world, or when Performance wants scans to wait longer.
 */
public final class PerfGate {

    private PerfGate() {
    }

    /** True when the client has a live world and player to work against. */
    public static boolean inWorld(Minecraft client) {
        return client != null && client.player != null && client.level != null;
    }

    /** True when {@code module} is on and the client is in a world. */
    public static boolean active(Module module, Minecraft client) {
        return module != null && module.isEnabled() && inWorld(client);
    }

    /**
     * Squared distance beyond which entity-side scanners can stop looking while
     * Performance Optimize is on. Falls back to {@code baseRange} when Optimize is off.
     */
    public static double entityRangeSq(double baseRange) {
        double range = baseRange;
        if (PerformanceModule.optimizationsEnabled()) {
            range = Math.min(range, 48.0D);
        }
        return range * range;
    }
}
