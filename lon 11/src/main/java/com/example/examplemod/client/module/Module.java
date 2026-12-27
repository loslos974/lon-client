package com.example.examplemod.client.module;

import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/** Lon's toggle, favorite and key binding model. Held binds never latch on focus loss. */
public final class Module {
    public enum Category {
        COMBAT("Combat"), KIT("Items"), MOVEMENT("Movement"), VISUAL("Visuals"), HUD("HUD"), SETTINGS("Interface"),
        BUILDING("Building"), UTILITY("Utility");
        public final String title;
        Category(String title) { this.title = title; }
    }

    public enum Mode { TOGGLE, HOLD, ACTION }
    public static final int MOUSE_BIND_BASE = 1000;

    public final String id, name, description;
    public final Category category;
    public final Mode mode;
    public final boolean defaultOn;
    public final int defaultKey;
    public final List<Setting> settings;
    private volatile boolean enabled;
    private boolean favorite, held;
    private int keyCode;

    Module(Category category, String name, String description, boolean enabled, Mode mode, int key, Setting... settings) {
        this.category = category;
        this.name = name;
        this.id = name.toLowerCase(Locale.ROOT).replace(' ', '_');
        this.description = description;
        this.enabled = defaultOn = enabled;
        this.mode = mode;
        this.keyCode = defaultKey = key;
        this.settings = List.of(settings);
    }

    public boolean isEnabled() { return enabled; }
    public boolean isActive() { return enabled && (mode == Mode.TOGGLE || held); }
    public void setEnabled(boolean value) {
        enabled = value;
        if (!value) held = false;
    }
    public void setHeld(boolean value) { held = enabled && value; }
    public void toggle() { setEnabled(!enabled); }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean value) { favorite = value; }
    public void toggleFavorite() { favorite = !favorite; }
    public int getKeyCode() { return keyCode; }
    public void setKeyCode(int key) {
        keyCode = validKey(key) ? key : GLFW.GLFW_KEY_UNKNOWN;
        held = false;
    }

    public Setting setting(String label) {
        for (int i = 0; i < settings.size(); i++) {
            Setting setting = settings.get(i);
            if (setting.label.equals(label)) return setting;
        }
        throw new IllegalArgumentException(name + " / " + label);
    }
    public int value(String label) { return setting(label).get(); }
    public boolean on(String label) { return setting(label).on(); }

    public static int mouseBind(int button) { return MOUSE_BIND_BASE + button; }
    public static boolean isMouseBind(int code) { return code >= MOUSE_BIND_BASE && code <= mouseBind(GLFW.GLFW_MOUSE_BUTTON_LAST); }
    public static boolean validKey(int key) {
        return key == GLFW.GLFW_KEY_UNKNOWN || isMouseBind(key)
            || (key >= GLFW.GLFW_KEY_SPACE && key <= GLFW.GLFW_KEY_LAST && key != GLFW.GLFW_KEY_RIGHT_ALT
                && key != GLFW.GLFW_KEY_ESCAPE);
    }
    public boolean isKeyDown(com.mojang.blaze3d.platform.Window window) {
        if (keyCode < 0) return false;
        return isMouseBind(keyCode)
                ? GLFW.glfwGetMouseButton(window.handle(), keyCode - MOUSE_BIND_BASE) == GLFW.GLFW_PRESS
                : com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, keyCode);
    }

    public String getKeyName() { return keyName(keyCode); }
    public static String keyName(int key) {
        if (isMouseBind(key)) return "M" + (key - MOUSE_BIND_BASE + 1);
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z || key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9)
            return Character.toString((char) key);
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) return "Num " + (key - GLFW.GLFW_KEY_KP_0);
        return switch (key) {
            case -1 -> "None";
            case GLFW.GLFW_KEY_SPACE -> "Space";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L Alt";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L Shift";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R Shift";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L Ctrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R Ctrl";
            case GLFW.GLFW_KEY_INSERT -> "Ins";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_UP -> "Up";
            case GLFW.GLFW_KEY_DOWN -> "Down";
            case GLFW.GLFW_KEY_LEFT -> "Left";
            case GLFW.GLFW_KEY_RIGHT -> "Right";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_PAGE_UP -> "PgUp";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
            default -> key >= 33 && key <= 96 ? Character.toString((char) key) : "Key " + key;
        };
    }
}
