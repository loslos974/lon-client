package com.example.examplemod.client;

import com.example.examplemod.client.module.HudModule;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Named snapshots of the client config and the HUD layout. */
public final class ClientProfiles {

    private static String active = readActive();

    private ClientProfiles() {
    }

    public static String active() {
        return active;
    }

    public static List<String> names() {
        List<String> found = new ArrayList<>();
        Path folder = folder();
        if (!Files.isDirectory(folder)) {
            return found;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder, "*.properties")) {
            for (Path file : stream) {
                String name = file.getFileName().toString();
                if (name.endsWith(".hud.properties")) {
                    continue;
                }
                found.add(name.substring(0, name.length() - ".properties".length()));
            }
        } catch (IOException ignored) {
            return found;
        }
        found.sort(Comparator.naturalOrder());
        return found;
    }

    public static boolean save(String rawName) {
        String name = clean(rawName);
        if (name.isEmpty()) {
            return false;
        }
        try {
            Files.createDirectories(folder());
            Module.saveSettingsFile();
            ModuleManager.HUD.saveSettings();
            Files.copy(Module.configFile(), folder().resolve(name + ".properties"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.copy(ModuleManager.HUD.hudConfigFile(), folder().resolve(name + ".hud.properties"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            remember(name);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    public static boolean load(String rawName) {
        String name = clean(rawName);
        Path moduleFile = folder().resolve(name + ".properties");
        Path hudFile = folder().resolve(name + ".hud.properties");
        if (name.isEmpty() || !Files.isRegularFile(moduleFile)) {
            return false;
        }
        try {
            Module.importConfig(moduleFile);
            if (Files.isRegularFile(hudFile)) {
                Files.copy(hudFile, ModuleManager.HUD.hudConfigFile(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                ModuleManager.HUD.reloadFromDisk();
            }
            ClientPreferences.reload();
            DeskScreen.reload();
            ClientStudio.FX.reload();
            ClickGuiScreen.reloadStyle();
            ModuleManager.COSMETICS.reloadFromSettings();
            ModuleManager.HACKER_SHADERS.reloadStyle();
            ModuleManager.REGION_MAP.reloadOptions();
            ModuleManager.AMBIENCE_GLOOM.reloadOptions();
            ModuleManager.LANTERN_GLOW.reloadOptions();
            for (Module module : ModuleManager.MODULES) {
                module.applySavedKeybind();
                if (module instanceof com.example.examplemod.client.module.VisualOptions visual) {
                    visual.allVisualOptions().forEach(com.example.examplemod.client.module.VisualOptions.Option::reload);
                }
            }
            remember(name);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    public static boolean delete(String rawName) {
        String name = clean(rawName);
        if (name.isEmpty()) {
            return false;
        }
        try {
            Files.deleteIfExists(folder().resolve(name + ".properties"));
            Files.deleteIfExists(folder().resolve(name + ".hud.properties"));
            if (name.equals(active)) {
                remember("");
            }
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    public static String clean(String rawName) {
        if (rawName == null) {
            return "";
        }
        StringBuilder cleaned = new StringBuilder();
        for (int index = 0; index < rawName.length() && cleaned.length() < 24; index++) {
            char character = rawName.charAt(index);
            if (Character.isLetterOrDigit(character) || character == ' ' || character == '-' || character == '_') {
                cleaned.append(character);
            }
        }
        return cleaned.toString().trim().toLowerCase(Locale.ROOT);
    }

    private static void remember(String name) {
        active = name;
        Module.saveSetting("pref_profile", name);
    }

    private static String readActive() {
        String saved = Module.getSavedSetting("pref_profile");
        return saved == null ? "" : saved;
    }

    private static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon_profiles");
    }
}
