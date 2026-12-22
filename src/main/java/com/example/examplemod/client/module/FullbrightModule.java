package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class FullbrightModule extends Module {

    private int brightnessPercent = 100;

    public FullbrightModule() {
        super("Fullbright", -1, Category.AMBIENCE);
        this.loadSettings();
    }

    public int getBrightnessPercent() {
        return this.brightnessPercent;
    }

    public void setBrightnessPercent(int brightnessPercent) {
        this.brightnessPercent = Math.max(-100, Math.min(1500, brightnessPercent));
    }

    public void saveSettings() {
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(this.settingsFile())) {
            settings.load(input);
        } catch (IOException ignored) {
            // Create the shared settings file if it does not exist yet.
        }
        settings.setProperty("brightness-percent", Integer.toString(this.brightnessPercent));
        Path settingsFile = this.settingsFile();
        try {
            Files.createDirectories(settingsFile.getParent());
            try (OutputStream output = Files.newOutputStream(settingsFile)) {
                settings.store(output, "Lon fullbright settings");
            }
        } catch (IOException e) {
            // Keep the live setting available when config files cannot be written.
            ExampleMod.LOGGER.warn("Failed to save fullbright settings to {}", settingsFile, e);
        }
    }

    private void loadSettings() {
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(this.settingsFile())) {
            settings.load(input);
            this.setBrightnessPercent(Integer.parseInt(settings.getProperty("brightness-percent", "100")));
        } catch (IOException | NumberFormatException ignored) {
            // Use the default brightness when the config is missing or invalid.
        }
    }

    private Path settingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon.properties");
    }
}
