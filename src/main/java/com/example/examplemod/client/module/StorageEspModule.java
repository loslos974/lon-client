package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class StorageEspModule extends Module {

    private static final int CHUNK_RADIUS = 8;
    private static final long SCAN_INTERVAL_NANOS = 250_000_000L;
    private static final String[] STORAGE_NAMES = {"Chests", "Shulker boxes", "Barrels", "Hoppers"};
    private static final int[] DEFAULT_COLORS = {0xFFFF9B55, 0xFFFF73C7, 0xFFFFD45E, 0xFFB7D7FF};

    private final int[] colors = DEFAULT_COLORS.clone();
    private float outlineWidth = 2.0F;

    private final List<StorageBox> storageBoxes = new ArrayList<>();
    private long lastScanNanos;
    private boolean hasScanned;
    private ClientLevel scannedLevel;
    private GizmoStyle[] styles;
    private float stylesWidth = -1.0F;
    private int[] stylesColors;

    public StorageEspModule() {
        super("Storage ESP");
        this.loadSettings();
    }

    public int getStorageTypeCount() {
        return STORAGE_NAMES.length;
    }

    public String getStorageTypeName(int index) {
        return STORAGE_NAMES[index];
    }

    public int getColor(int index) {
        return this.colors[index];
    }

    public void setColor(int index, int color) {
        this.colors[index] = 0xFF000000 | (color & 0x00FFFFFF);
    }

    public float getOutlineWidth() {
        return this.outlineWidth;
    }

    public void setOutlineWidth(float outlineWidth) {
        this.outlineWidth = Math.max(0.5F, Math.min(6.0F, outlineWidth));
    }

    public void saveSettings() {
        Path settingsFile = this.settingsFile();
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(settingsFile)) {
            settings.load(input);
        } catch (IOException ignored) {
            // Create the shared settings file if it does not exist yet.
        }
        for (int index = 0; index < this.colors.length; index++) {
            settings.setProperty("color." + index, Integer.toHexString(this.colors[index]));
        }
        settings.setProperty("outline-width", Float.toString(this.outlineWidth));
        try {
            Files.createDirectories(settingsFile.getParent());
            try (OutputStream output = Files.newOutputStream(settingsFile)) {
                settings.store(output, "Lon settings");
            }
        } catch (IOException e) {
            // Keep the live settings usable if the config directory is unavailable.
            ExampleMod.LOGGER.warn("Failed to save storage ESP settings to {}", settingsFile, e);
        }
    }

    private void loadSettings() {
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(this.settingsFile())) {
            settings.load(input);
        } catch (IOException ignored) {
            return;
        }

        for (int index = 0; index < this.colors.length; index++) {
            String color = settings.getProperty("color." + index);
            if (color != null) {
                try {
                    this.colors[index] = 0xFF000000 | (int) Long.parseLong(color, 16) & 0x00FFFFFF;
                } catch (NumberFormatException ignored) {
                    // Retain the default for malformed user config values.
                }
            }
        }
        try {
            this.setOutlineWidth(Float.parseFloat(settings.getProperty("outline-width", "2.0")));
        } catch (NumberFormatException ignored) {
            this.outlineWidth = 2.0F;
        }
    }

    private Path settingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon.properties");
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (!this.isEnabled() || level == null || client.player == null) {
            this.resetScan();
            return;
        }

        if (this.scannedLevel != level) {
            this.resetScan();
            this.scannedLevel = level;
        }

        long now = System.nanoTime();
        if (!this.hasScanned || now - this.lastScanNanos >= PerformanceModule.scanIntervalNanos(SCAN_INTERVAL_NANOS)) {
            this.scanLoadedChunks(client, level);
            this.lastScanNanos = now;
            this.hasScanned = true;
        }

        GizmoStyle[] styles = this.styles;
        if (styles == null || this.stylesWidth != this.outlineWidth
            || !java.util.Arrays.equals(this.stylesColors, this.colors)) {
            styles = new GizmoStyle[this.colors.length];
            for (int index = 0; index < styles.length; index++) {
                styles[index] = GizmoStyle.stroke(this.colors[index], this.outlineWidth);
            }
            this.styles = styles;
            this.stylesWidth = this.outlineWidth;
            this.stylesColors = this.colors.clone();
        }
        for (StorageBox box : this.storageBoxes) {
            Gizmos.cuboid(box.pos(), styles[box.colorIndex()]).setAlwaysOnTop();
        }
    }

    private void scanLoadedChunks(Minecraft client, ClientLevel level) {
        this.storageBoxes.clear();
        int centerChunkX = client.player.getBlockX() >> 4;
        int centerChunkZ = client.player.getBlockZ() >> 4;

        for (int chunkX = centerChunkX - CHUNK_RADIUS; chunkX <= centerChunkX + CHUNK_RADIUS; chunkX++) {
            for (int chunkZ = centerChunkZ - CHUNK_RADIUS; chunkZ <= centerChunkZ + CHUNK_RADIUS; chunkZ++) {
                // Never force chunks to load from a render callback; only inspect chunks already in memory.
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    BlockPos pos = blockEntity.getBlockPos();
                    Block block = blockEntity.getBlockState().getBlock();
                    if (block instanceof ChestBlock) {
                        this.storageBoxes.add(new StorageBox(pos, 0));
                    } else if (block instanceof ShulkerBoxBlock) {
                        this.storageBoxes.add(new StorageBox(pos, 1));
                    } else if (block instanceof BarrelBlock) {
                        this.storageBoxes.add(new StorageBox(pos, 2));
                    } else if (block instanceof HopperBlock) {
                        this.storageBoxes.add(new StorageBox(pos, 3));
                    }
                }
            }
        }
    }

    private void resetScan() {
        this.storageBoxes.clear();
        this.lastScanNanos = 0L;
        this.hasScanned = false;
        this.scannedLevel = null;
    }

    private record StorageBox(BlockPos pos, int colorIndex) {
    }
}
