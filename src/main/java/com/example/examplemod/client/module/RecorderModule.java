package com.example.examplemod.client.module;

import com.example.examplemod.client.media.GameRecorder;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** One key starts or stops a recording. Another key pauses it. */
public final class RecorderModule extends Module {
    private int pauseKey = readPauseKey();
    private boolean pauseWasDown;

    public RecorderModule() {
        super("RECORDER", -1, Category.STREAMING);
        this.setEnabled(true);
    }

    @Override
    public boolean isActionBind() {
        return true;
    }

    @Override
    public void runKeyAction() {
        if (GameRecorder.isActive()) {
            GameRecorder.stop();
        } else {
            GameRecorder.start();
        }
    }

    @Override
    public void toggle() {
        this.setEnabled(true);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(true);
    }

    public void togglePause() {
        GameRecorder.togglePause();
    }

    public int getPauseKey() {
        return this.pauseKey;
    }

    public void setPauseKey(int key) {
        this.pauseKey = key;
        saveSetting("recorder_pause_key", Integer.toString(key));
    }

    public String pauseKeyName() {
        if (this.pauseKey == GLFW.GLFW_KEY_UNKNOWN || this.pauseKey < 0) {
            return "NONE";
        }
        if (Module.isMouseBind(this.pauseKey)) {
            return "M" + (this.pauseKey - Module.MOUSE_BIND_BASE + 1);
        }
        String name = GLFW.glfwGetKeyName(this.pauseKey, 0);
        return name == null ? "KEY " + this.pauseKey : name.toUpperCase(java.util.Locale.ROOT);
    }

    public void tick(Minecraft client) {
        if (client.getWindow() == null || client.gui.screen() != null || this.pauseKey < 0) {
            this.pauseWasDown = false;
            return;
        }
        long window = client.getWindow().handle();
        boolean down = Module.isMouseBind(this.pauseKey)
            ? GLFW.glfwGetMouseButton(window, this.pauseKey - Module.MOUSE_BIND_BASE) == GLFW.GLFW_PRESS
            : GLFW.glfwGetKey(window, this.pauseKey) == GLFW.GLFW_PRESS;
        if (down && !this.pauseWasDown && this.pauseKey != this.getKeyCode()) {
            this.togglePause();
        }
        this.pauseWasDown = down;
    }

    private static int readPauseKey() {
        String value = getSavedSetting("recorder_pause_key");
        if (value == null) {
            return GLFW.GLFW_KEY_UNKNOWN;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return GLFW.GLFW_KEY_UNKNOWN;
        }
    }

    public String status() {
        if (!GameRecorder.isActive()) {
            return "IDLE";
        }
        return GameRecorder.isPaused() ? "PAUSED" : "RECORDING";
    }
}
