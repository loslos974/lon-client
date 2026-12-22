package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

public final class SpawnerEspModule extends Module {

    private static final long SCAN_INTERVAL_NANOS = 250_000_000L;
    private static final int[] OUTLINE_COLORS = {0xFFFF3046, 0xFFFFA33B, 0xFFB36BFF, 0xFF56D5FF};
    private int outlineColor = OUTLINE_COLORS[0];
    private float outlineWidth = 5.0F;
    private float tracerWidth = 2.5F;
    private boolean tracersEnabled = true;
    private static final SystemToast.SystemToastId SPAWNER_TOAST_ID = new SystemToast.SystemToastId();

    private final Set<BlockPos> visibleSpawners = new HashSet<>();
    private long lastScanNanos;
    private boolean hasScanned;
    private Object scannedLevel;

    public SpawnerEspModule() {
        super("Spawner ESP");
        this.loadSettings();
    }

    public int getOutlineColor() {
        return this.outlineColor;
    }

    public void setOutlineColor(int color) {
        this.outlineColor = 0xFF000000 | (color & 0x00FFFFFF);
        this.saveSettings();
    }

    public void cycleOutlineColor() {
        int current = 0;
        for (int i = 0; i < OUTLINE_COLORS.length; i++) {
            if (OUTLINE_COLORS[i] == this.outlineColor) {
                current = i;
                break;
            }
        }
        this.outlineColor = OUTLINE_COLORS[(current + 1) % OUTLINE_COLORS.length];
    }

    public float getOutlineWidth() {
        return this.outlineWidth;
    }

    public void setOutlineWidth(float width) {
        this.outlineWidth = Math.max(1.0F, Math.min(10.0F, width));
    }

    public float getTracerWidth() {
        return this.tracerWidth;
    }

    public void setTracerWidth(float width) {
        this.tracerWidth = Math.max(0.5F, Math.min(6.0F, width));
    }

    public boolean areTracersEnabled() {
        return this.tracersEnabled;
    }

    public void toggleTracers() {
        this.tracersEnabled = !this.tracersEnabled;
    }

    public void saveSettings() {
        Path file = this.settingsFile();
        Properties settings = this.readSettings();
        settings.setProperty("spawner.color", Integer.toHexString(this.outlineColor));
        settings.setProperty("spawner.outline-width", Float.toString(this.outlineWidth));
        settings.setProperty("spawner.tracer-width", Float.toString(this.tracerWidth));
        settings.setProperty("spawner.tracers", Boolean.toString(this.tracersEnabled));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                settings.store(output, "Lon settings");
            }
        } catch (IOException e) {
            // Keep live settings available if the config directory cannot be written.
            ExampleMod.LOGGER.warn("Failed to save spawner ESP settings to {}", file, e);
        }
    }

    private void loadSettings() {
        Properties settings = this.readSettings();
        try {
            this.outlineColor = (int) Long.parseLong(settings.getProperty("spawner.color", "ffff3046"), 16);
        } catch (NumberFormatException ignored) {
            this.outlineColor = OUTLINE_COLORS[0];
        }
        try {
            this.setOutlineWidth(Float.parseFloat(settings.getProperty("spawner.outline-width", "5.0")));
            this.setTracerWidth(Float.parseFloat(settings.getProperty("spawner.tracer-width", "2.5")));
        } catch (NumberFormatException ignored) {
            this.setOutlineWidth(5.0F);
            this.setTracerWidth(2.5F);
        }
        this.tracersEnabled = Boolean.parseBoolean(settings.getProperty("spawner.tracers", "true"));
    }

    private Properties readSettings() {
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(this.settingsFile())) {
            settings.load(input);
        } catch (IOException ignored) {
            // Missing settings use module defaults.
        }
        return settings;
    }

    private Path settingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon.properties");
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.level == null || client.player == null) {
            this.resetScan();
            return;
        }

        if (this.scannedLevel != client.level) {
            this.resetScan();
            this.scannedLevel = client.level;
        }

        long now = System.nanoTime();
        if (!this.hasScanned || now - this.lastScanNanos >= PerformanceModule.scanIntervalNanos(SCAN_INTERVAL_NANOS)) {
            this.scanLoadedChunks(client);
            this.lastScanNanos = now;
            this.hasScanned = true;
        }

        boolean underwater = client.player.isEyeInFluid(FluidTags.WATER);
        int outlineColor = underwater ? (this.outlineColor & 0x00FFFFFF) | 0xC0000000 : this.outlineColor;
        int tracerColor = underwater ? (this.outlineColor & 0x00FFFFFF) | 0xA0000000 : this.outlineColor;
        Vec3 start = client.player.getEyePosition();
        GizmoStyle outline = GizmoStyle.stroke(outlineColor, this.outlineWidth);
        for (BlockPos pos : this.visibleSpawners) {
            Gizmos.cuboid(pos, outline).setAlwaysOnTop();
            if (this.tracersEnabled) {
                Gizmos.line(start, Vec3.atCenterOf(pos), tracerColor,
                    underwater ? Math.max(0.75F, this.tracerWidth * 0.65F) : this.tracerWidth).setAlwaysOnTop();
            }
        }
    }

    private void scanLoadedChunks(Minecraft client) {
        int centerChunkX = client.player.getBlockX() >> 4;
        int centerChunkZ = client.player.getBlockZ() >> 4;
        int chunkRadius = Math.max(2, client.options.getEffectiveRenderDistance());
        Set<BlockPos> current = new HashSet<>();

        for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
            for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
                int deltaX = chunkX - centerChunkX;
                int deltaZ = chunkZ - centerChunkZ;
                if (deltaX * deltaX + deltaZ * deltaZ > chunkRadius * chunkRadius) {
                    continue;
                }
                // This module is client-side and only inspects chunks the server/client already loaded.
                if (!client.level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                LevelChunk chunk = client.level.getChunk(chunkX, chunkZ);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof SpawnerBlockEntity) {
                        BlockPos pos = blockEntity.getBlockPos();
                        current.add(new BlockPos(pos.getX(), pos.getY(), pos.getZ()));
                    }
                }
            }
        }

        int discovered = 0;
        if (this.hasScanned) {
            for (BlockPos pos : current) {
                if (!this.visibleSpawners.contains(pos)) {
                    discovered++;
                }
            }
        } else {
            discovered = current.size();
        }

        this.visibleSpawners.clear();
        this.visibleSpawners.addAll(current);
        if (discovered > 0) {
            String noun = discovered == 1 ? "spawner" : "spawners";
            SystemToast.addOrUpdate(client.gui.toastManager(), SPAWNER_TOAST_ID,
                Component.literal("Spawner ESP"),
                Component.literal(discovered + " " + noun + " in render range"));
        }
    }

    private void resetScan() {
        this.visibleSpawners.clear();
        this.lastScanNanos = 0L;
        this.hasScanned = false;
        this.scannedLevel = null;
    }
}
