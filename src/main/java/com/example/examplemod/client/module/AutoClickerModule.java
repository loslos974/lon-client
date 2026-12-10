package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickPacer;
import com.example.examplemod.client.ClickQueue;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Clicks or holds the attack or use key. Stands down while scaffold, silent aim, or auto totem owns the hand. */
public final class AutoClickerModule extends Module {
    private static final String[] MODES = {"Constant", "Hold Down", "Hold"};
    private static final String[] BUTTONS = {"Left", "Right"};

    private int mode = readInt("autoclick_mode", 0, MODES.length);
    private int button = readInt("autoclick_button", 0, BUTTONS.length);
    private int minCps = readRange("autoclick_min", 6);
    private int maxCps = readRange("autoclick_max", 11);
    private final ClickPacer pacer = new ClickPacer();

    public AutoClickerModule() {
        super("AUTO CLICKER", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        ClickQueue.holdAttack(false);
        ClickQueue.holdUse(false);
        if (!this.isEnabled() || client.player == null || client.level == null || client.gui.screen() != null
            || CombatPause.blocks(client)) {
            this.pacer.reset();
            return;
        }
        if (this.mode == 2) {
            this.pacer.reset();
            this.hold();
            return;
        }
        if (this.mode == 1 && !this.physicalDown(client)) {
            this.pacer.reset();
            return;
        }
        int low = Math.min(this.minCps, this.maxCps);
        int high = Math.max(this.minCps, this.maxCps);
        if (this.pacer.shouldClick(low, high)) {
            if (this.button == 1) {
                ClickQueue.requestUse();
            } else {
                ClickQueue.requestAttack();
            }
        }
    }

    private void hold() {
        if (this.button == 1) {
            ClickQueue.holdUse(true);
        } else {
            ClickQueue.holdAttack(true);
        }
    }

    private boolean physicalDown(Minecraft client) {
        long window = client.getWindow().handle();
        int glfw = this.button == 1 ? GLFW.GLFW_MOUSE_BUTTON_RIGHT : GLFW.GLFW_MOUSE_BUTTON_LEFT;
        return GLFW.glfwGetMouseButton(window, glfw) == GLFW.GLFW_PRESS;
    }

    @Override
    protected String getToggleNote() {
        return this.getModeName() + " " + this.getButtonName();
    }

    public String getModeName() {
        return MODES[this.mode];
    }

    public String getButtonName() {
        return BUTTONS[this.button];
    }

    public int getMinCps() {
        return this.minCps;
    }

    public int getMaxCps() {
        return this.maxCps;
    }

    public void cycleMode() {
        this.mode = (this.mode + 1) % MODES.length;
        this.pacer.reset();
        saveSetting("autoclick_mode", Integer.toString(this.mode));
    }

    public void cycleButton() {
        this.button = (this.button + 1) % BUTTONS.length;
        saveSetting("autoclick_button", Integer.toString(this.button));
    }

    public void cycleMin() {
        this.minCps = this.minCps >= 20 ? 1 : this.minCps + 1;
        if (this.minCps > this.maxCps) {
            this.maxCps = this.minCps;
            saveSetting("autoclick_max", Integer.toString(this.maxCps));
        }
        saveSetting("autoclick_min", Integer.toString(this.minCps));
    }

    public void cycleMax() {
        this.maxCps = this.maxCps >= 20 ? 1 : this.maxCps + 1;
        if (this.maxCps < this.minCps) {
            this.minCps = this.maxCps;
            saveSetting("autoclick_min", Integer.toString(this.minCps));
        }
        saveSetting("autoclick_max", Integer.toString(this.maxCps));
    }

    private static int readInt(String key, int fallback, int length) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 0 && parsed < length ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readRange(String key, int fallback) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Math.max(1, Math.min(20, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
