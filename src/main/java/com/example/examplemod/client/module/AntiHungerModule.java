package com.example.examplemod.client.module;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps food and saturation from dropping in private singleplayer worlds. */
public final class AntiHungerModule extends Module {

    private final Map<UUID, Baseline> baselines = new HashMap<>();
    private volatile boolean activeLastTick;

    public AntiHungerModule() {
        super("ANTI HUNGER", -1, Category.MISC);
    }

    /** True while the module is enabled and the current world is a singleplayer world not opened to LAN. */
    public boolean isActive() {
        return this.activeLastTick;
    }

    /** Runs on the integrated server thread at the end of every server tick. */
    public void serverTick(MinecraftServer server) {
        if (!this.isEnabled() || server.isPublished()) {
            this.baselines.clear();
            this.activeLastTick = false;
            return;
        }
        this.activeLastTick = true;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            FoodData food = player.getFoodData();
            Baseline baseline = this.baselines.computeIfAbsent(player.getUUID(),
                uuid -> new Baseline(food.getFoodLevel(), food.getSaturationLevel()));

            if (food.getFoodLevel() < baseline.food) {
                food.setFoodLevel(baseline.food);
            } else {
                baseline.food = food.getFoodLevel();
            }
            if (food.getSaturationLevel() < baseline.saturation) {
                food.setSaturation(baseline.saturation);
            } else {
                baseline.saturation = food.getSaturationLevel();
            }
        }
    }

    private static final class Baseline {
        private int food;
        private float saturation;

        private Baseline(int food, float saturation) {
            this.food = food;
            this.saturation = saturation;
        }
    }
}
