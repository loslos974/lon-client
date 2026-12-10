package com.example.examplemod.client.macro;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.module.Module;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Loads and saves macro folders. Inventory-audit steps are dropped on load. */
public final class MacroLibrary {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<SavedMacro> MACROS = new ArrayList<>();
    private static String systemPasswordHash;
    private static boolean loaded;
    private static SavedMacro selected;

    private MacroLibrary() {
    }

    public static void select(SavedMacro macro) {
        selected = macro;
    }

    /** The macro open in the editor. The steps HUD uses it when it has a keybind. */
    public static SavedMacro selected() {
        return selected;
    }

    public static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path path = path();
        if (!Files.isRegularFile(path)) {
            ensureLungeMacro();
            return;
        }
        try {
            FileData data = GSON.fromJson(Files.readString(path), FileData.class);
            if (data == null || data.macros == null) {
                ensureLungeMacro();
                return;
            }
            boolean droppedAudit = false;
            systemPasswordHash = data.systemPasswordHash;
            for (SavedMacro macro : data.macros) {
                if (macro == null) {
                    continue;
                }
                if (macro.name == null || macro.name.isBlank()) {
                    macro.name = "Macro";
                }
                if (macro.steps == null) {
                    macro.steps = new ArrayList<>();
                }
                int before = macro.steps.size();
                macro.steps.removeIf(step -> step == null || step.type == null || "INVENTORY_AUDIT".equals(step.type));
                droppedAudit |= macro.steps.size() != before;
                for (MacroStep step : macro.steps) {
                    if (step.text == null) {
                        step.text = "";
                    }
                    if (step.text2 == null) {
                        step.text2 = "";
                    }
                }
                MACROS.add(macro);
            }
            if (droppedAudit) {
                save();
            }
            ensureLungeMacro();
        } catch (IOException | RuntimeException e) {
            ExampleMod.LOGGER.warn("Failed to load macros from {}", path, e);
            ensureLungeMacro();
        }
    }

    public static void save() {
        Path path = path();
        FileData data = new FileData();
        data.macros = MACROS;
        data.systemPasswordHash = systemPasswordHash;
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(data));
        } catch (IOException e) {
            ExampleMod.LOGGER.warn("Failed to save macros to {}", path, e);
        }
    }

    public static List<SavedMacro> all() {
        load();
        return MACROS;
    }

    public static List<SavedMacro> userMacros() {
        List<SavedMacro> user = new ArrayList<>();
        for (SavedMacro macro : all()) {
            if (!macro.system) {
                user.add(macro);
            }
        }
        return user;
    }

    public static List<SavedMacro> systemMacros() {
        List<SavedMacro> system = new ArrayList<>();
        for (SavedMacro macro : all()) {
            if (macro.system) {
                system.add(macro);
            }
        }
        return system;
    }

    public static SavedMacro system(String systemId) {
        if (systemId == null) {
            return null;
        }
        for (SavedMacro macro : all()) {
            if (systemId.equals(macro.systemId)) {
                return macro;
            }
        }
        return null;
    }

    public static boolean hasSystemPassword() {
        load();
        return systemPasswordHash != null && !systemPasswordHash.isBlank();
    }

    public static void setSystemPassword(String password) {
        load();
        systemPasswordHash = sha256(password);
        save();
    }

    public static boolean checkSystemPassword(String password) {
        load();
        return systemPasswordHash != null && systemPasswordHash.equals(sha256(password));
    }

    public static void delete(SavedMacro macro) {
        if (macro != null && macro.system) {
            return;
        }
        MACROS.remove(macro);
        save();
    }

    public static SavedMacro create() {
        load();
        SavedMacro macro = new SavedMacro();
        int count = 1;
        for (SavedMacro existing : MACROS) {
            if (!existing.system) {
                count++;
            }
        }
        macro.name = "Macro " + count;
        MACROS.add(macro);
        save();
        return macro;
    }

    private static void ensureLungeMacro() {
        for (SavedMacro macro : MACROS) {
            if ("lunge-spear".equals(macro.systemId)) {
                macro.system = true;
                return;
            }
        }
        SavedMacro found = null;
        for (SavedMacro macro : MACROS) {
            if (isLungeMacro(macro)) {
                found = macro;
                break;
            }
        }
        if (found == null) {
            found = new SavedMacro();
            found.name = "Macro 1";
            found.steps.add(selectStep("0"));
            found.steps.add(clickStep());
            found.steps.add(selectStep("9"));
            found.steps.add(selectStep("0"));
            MACROS.add(found);
        }
        found.system = true;
        found.systemId = "lunge-spear";
        found.keyCode = -1;
        save();
    }

    private static boolean isLungeMacro(SavedMacro macro) {
        if (macro.system || macro.steps.size() != 4) {
            return false;
        }
        return "SELECT_SLOT".equals(macro.steps.get(0).type) && "0".equals(macro.steps.get(0).text)
            && "CLICK".equals(macro.steps.get(1).type)
            && "SELECT_SLOT".equals(macro.steps.get(2).type) && "9".equals(macro.steps.get(2).text)
            && "SELECT_SLOT".equals(macro.steps.get(3).type) && "0".equals(macro.steps.get(3).text);
    }

    private static MacroStep selectStep(String slot) {
        MacroStep step = new MacroStep();
        step.type = "SELECT_SLOT";
        step.text = slot;
        return step;
    }

    private static MacroStep clickStep() {
        MacroStep step = new MacroStep();
        step.type = "CLICK";
        step.text = "LEFT";
        step.amount = 1;
        return step;
    }

    private static String sha256(String password) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest((password == null ? "" : password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte piece : digest) {
                hex.append(String.format(java.util.Locale.ROOT, "%02x", piece));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return Integer.toHexString(password == null ? 0 : password.hashCode());
        }
    }

    public static SavedMacro byName(String name) {
        if (name == null) {
            return null;
        }
        for (SavedMacro macro : all()) {
            if (name.equalsIgnoreCase(macro.name)) {
                return macro;
            }
        }
        return null;
    }

    public static boolean isKeyDown(int keyCode, long window) {
        if (keyCode < 0) {
            return false;
        }
        if (Module.isMouseBind(keyCode)) {
            int button = keyCode - Module.MOUSE_BIND_BASE;
            if (button < 0 || button > GLFW.GLFW_MOUSE_BUTTON_LAST) {
                return false;
            }
            return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
        }
        if (keyCode > GLFW.GLFW_KEY_LAST) {
            return false;
        }
        return GLFW.glfwGetKey(window, keyCode) == GLFW.GLFW_PRESS;
    }

    public static String keyName(int keyCode) {
        if (keyCode < 0) {
            return "NONE";
        }
        if (Module.isMouseBind(keyCode)) {
            int button = keyCode - Module.MOUSE_BIND_BASE;
            return switch (button) {
                case GLFW.GLFW_MOUSE_BUTTON_4 -> "M4";
                case GLFW.GLFW_MOUSE_BUTTON_5 -> "M5";
                default -> "M" + (button + 1);
            };
        }
        String name = GLFW.glfwGetKeyName(keyCode, 0);
        if (name != null) {
            return name.toUpperCase(java.util.Locale.ROOT);
        }
        return switch (keyCode) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            default -> "KEY " + keyCode;
        };
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("triple-t-macros.json");
    }

    private static final class FileData {
        private List<SavedMacro> macros = new ArrayList<>();
        private String systemPasswordHash;
    }
}
