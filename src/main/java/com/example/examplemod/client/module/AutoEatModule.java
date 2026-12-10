package com.example.examplemod.client.module;

import com.example.examplemod.client.RealInput;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;

/** Eats safe food when hunger or health reaches the configured threshold. */
public final class AutoEatModule extends Module {
    private int hungerThreshold = 16;
    private int healthThreshold = 10;
    private int foodSlot = -1;
    private int originalSlot = -1;
    private boolean eating;
    private boolean useWasAlreadyDown;

    public AutoEatModule() {
        super("AUTO EAT", -1, Category.MISC);
        this.hungerThreshold = read("auto_eat_hunger", 16, 0, 20);
        this.healthThreshold = read("auto_eat_health", 10, 0, 20);
    }

    public void tick(Minecraft client) {
        if (!isEnabled() || client.player == null || client.level == null || client.gui.screen() != null
            || client.gameMode == null) {
            stop(client);
            return;
        }
        var player = client.player;
        if (!shouldEat(player)) {
            stop(client);
            return;
        }
        if (this.eating && player.getInventory().getSelectedSlot() != this.foodSlot) {
            // The player changed slots manually. Respect that and leave their new selection alone.
            stop(client);
            return;
        }
        if (!this.eating) {
            int best = findFood(player);
            if (best < 0) return;
            this.originalSlot = player.getInventory().getSelectedSlot();
            this.foodSlot = best;
            if (best != this.originalSlot) RealInput.hotbar(client, best);
            this.useWasAlreadyDown = client.options.keyUse.isDown();
            this.eating = true;
            RealInput.use(client);
        }
        client.options.keyUse.setDown(true);
    }

    private boolean shouldEat(net.minecraft.client.player.LocalPlayer player) {
        boolean hurt = this.healthThreshold > 0 && player.getHealth() <= this.healthThreshold;
        return player.getFoodData().getFoodLevel() <= this.hungerThreshold || hurt;
    }

    private int findFood(net.minecraft.client.player.LocalPlayer player) {
        int bestSlot = -1;
        float bestScore = -1.0F;
        boolean healing = player.getHealth() <= this.healthThreshold;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null || harmful(stack) || (player.getFoodData().getFoodLevel() >= 20 && !food.canAlwaysEat())) continue;
            float score = food.nutrition() + food.saturation() * 2.0F;
            if (healing && stack.is(Items.GOLDEN_APPLE)) score += 100.0F;
            if (score > bestScore) { bestScore = score; bestSlot = slot; }
        }
        return bestSlot;
    }

    private static boolean harmful(ItemStack stack) {
        return stack.is(Items.ROTTEN_FLESH) || stack.is(Items.SPIDER_EYE) || stack.is(Items.PUFFERFISH)
            || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.CHORUS_FRUIT);
    }

    private void stop(Minecraft client) {
        if (!this.eating) return;
        this.eating = false;
        if (client.player != null && this.foodSlot >= 0
            && client.player.getInventory().getSelectedSlot() == this.foodSlot) {
            if (this.originalSlot >= 0 && this.originalSlot != this.foodSlot) {
                RealInput.hotbar(client, this.originalSlot);
            }
        }
        if (client.options != null && client.options.keyUse != null) {
            client.options.keyUse.setDown(this.useWasAlreadyDown);
        }
        this.useWasAlreadyDown = false;
        this.foodSlot = -1;
        this.originalSlot = -1;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) stop(Minecraft.getInstance());
    }

    public boolean isEating() { return this.eating; }
    public int hungerThreshold() { return this.hungerThreshold; }
    public int healthThreshold() { return this.healthThreshold; }
    public void changeHungerThreshold(int delta) {
        this.hungerThreshold = Math.max(0, Math.min(20, this.hungerThreshold + delta));
        saveSetting("auto_eat_hunger", Integer.toString(this.hungerThreshold));
    }
    public void changeHealthThreshold(int delta) {
        this.healthThreshold = Math.max(0, Math.min(20, this.healthThreshold + delta));
        saveSetting("auto_eat_health", Integer.toString(this.healthThreshold));
    }

    private static int read(String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(getSavedSetting(key)))); }
        catch (RuntimeException ignored) { return fallback; }
    }
}
