package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.Notice;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Map;

public class Module {

    public enum Category {
        VISUAL,
        MISC,
        DONUT,
        COMBAT,
        BETA,
        STREAMING,
        MACROS,
        FAVORITES,
        KEYBOARD,
        SETTINGS
    }

    private final String name;
    private final Category category;
    private volatile boolean enabled;
    private int keyCode;
    private boolean favorite;
    private static final Properties SETTINGS = loadSettings();

    public Module(String name) {
        this(name, GLFW.GLFW_KEY_UNKNOWN);
    }

    public Module(String name, int defaultKeyCode) {
        this(name, defaultKeyCode, Category.VISUAL);
    }

    public Module(String name, int defaultKeyCode, Category category) {
        this.name = name;
        this.category = category;
        this.keyCode = parseKeyCode(SETTINGS.getProperty("key." + this.name), defaultKeyCode);
        this.favorite = Boolean.parseBoolean(getSavedSetting("favorite_" + this.name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_')));
    }

    public String getName() {
        return this.name;
    }

    public Category getCategory() {
        return this.category;
    }

    public boolean isFavorite() { return this.favorite; }

    public void toggleFavorite() {
        this.favorite = !this.favorite;
        saveSetting("favorite_" + this.name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_'), Boolean.toString(this.favorite));
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void toggle() {
        this.enabled = !this.enabled;
        this.announceToggle();
    }

    /** Extra text shown in brackets after the toggle chat message, or null for none. */
    protected String getToggleNote() {
        return null;
    }

    /** One line shown on the module page when it has no custom editor. */
    public String panelNote() {
        return null;
    }

    /** Prints a client-only chat line such as "[Lon] KILL AURA enabled". */
    protected void announceToggle() {
        boolean on = this.isEnabled();
        String text = this.name + (on ? " enabled" : " disabled");
        String note = this.getToggleNote();
        if (note != null) {
            text += " (" + note + ")";
        }
        Notice.show(text);
    }

    /** Key codes at or above this value are GLFW mouse buttons, not keyboard keys. */
    public static final int MOUSE_BIND_BASE = 1000;

    public static int mouseBind(int button) {
        return MOUSE_BIND_BASE + button;
    }

    public static boolean isMouseBind(int keyCode) {
        return keyCode >= MOUSE_BIND_BASE;
    }

    /** True when the assigned key should run an action instead of toggling the module. */
    public boolean isActionBind() {
        return false;
    }

    public void runKeyAction() {
    }

    public int getKeyCode() {
        return this.keyCode;
    }

    public boolean isKeyDown(long window) {
        if (this.keyCode == GLFW.GLFW_KEY_UNKNOWN) {
            return false;
        }
        if (isMouseBind(this.keyCode)) {
            int button = this.keyCode - MOUSE_BIND_BASE;
            if (button < 0 || button > GLFW.GLFW_MOUSE_BUTTON_LAST) {
                return false;
            }
            return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
        }
        if (this.keyCode < 0 || this.keyCode > GLFW.GLFW_KEY_LAST) {
            return false;
        }
        return GLFW.glfwGetKey(window, this.keyCode) == GLFW.GLFW_PRESS;
    }

    public String getKeyName() {
        if (this.keyCode == GLFW.GLFW_KEY_UNKNOWN) {
            return "NONE";
        }
        if (isMouseBind(this.keyCode)) {
            int button = this.keyCode - MOUSE_BIND_BASE;
            return switch (button) {
                case GLFW.GLFW_MOUSE_BUTTON_4 -> "M4";
                case GLFW.GLFW_MOUSE_BUTTON_5 -> "M5";
                default -> "M" + (button + 1);
            };
        }
        String name = GLFW.glfwGetKeyName(this.keyCode, 0);
        if (name != null) {
            return name.toUpperCase(java.util.Locale.ROOT);
        }
        return switch (this.keyCode) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            default -> "KEY " + this.keyCode;
        };
    }

    public void applySavedKeybind() {
        String saved = SETTINGS.getProperty("key." + this.name);
        if (saved != null) {
            this.keyCode = parseKeyCode(saved, this.keyCode);
        }
    }

    public static Path configFile() {
        return settingsPath();
    }

    public static void saveSettingsFile() {
        writeSettingsFile();
    }

    public static void importConfig(Path source) throws IOException {
        Properties incoming = new Properties();
        try (InputStream input = Files.newInputStream(source)) {
            incoming.load(input);
        }
        SETTINGS.clear();
        SETTINGS.putAll(incoming);
        writeSettingsFile();
    }

    public void setKeyCode(int keyCode) {
        this.keyCode = keyCode;
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN) {
            SETTINGS.remove("key." + this.name);
        } else {
            SETTINGS.setProperty("key." + this.name, Integer.toString(keyCode));
        }
        saveSettingsFile();
        if (keyCode != GLFW.GLFW_KEY_UNKNOWN) {
            for (Module other : ModuleManager.MODULES) {
                if (other != this && other.getKeyCode() == keyCode) {
                    Notice.show("Bind also used by " + other.getName());
                    break;
                }
            }
        }
    }

    public void render(LevelRenderContext context) {
    }

    private static int parseKeyCode(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public static String getSavedSetting(String key) {
        return SETTINGS.getProperty("setting." + key);
    }

    static String getSavedKeybind(String moduleName) {
        return SETTINGS.getProperty("key." + moduleName);
    }

    static void clearSavedKeybind(String moduleName) {
        if (SETTINGS.remove("key." + moduleName) != null) {
            writeSettingsFile();
        }
    }

    public static void saveSetting(String key, String value) {
        SETTINGS.setProperty("setting." + key, value);
        writeSettingsFile();
    }

    public static void saveSettings(Map<String, String> settings) {
        for (Map.Entry<String, String> entry : settings.entrySet()) {
            SETTINGS.setProperty("setting." + entry.getKey(), entry.getValue());
        }
        writeSettingsFile();
    }

    private static Properties loadSettings() {
        Properties properties = new Properties();
        Path path = settingsPath();
        if (Files.isRegularFile(path)) {
            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
            } catch (IOException e) {
                ExampleMod.LOGGER.warn("Failed to load settings from {}", path, e);
            }
        }
        return properties;
    }

    private static void writeSettingsFile() {
        Path path = settingsPath();
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream output = Files.newOutputStream(path)) {
                SETTINGS.store(output, "Triple T Client settings and module keybinds");
            }
        } catch (IOException e) {
            ExampleMod.LOGGER.warn("Failed to save settings to {}", path, e);
        }
    }

    private static Path settingsPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("triple_t_client.properties");
    }
}
