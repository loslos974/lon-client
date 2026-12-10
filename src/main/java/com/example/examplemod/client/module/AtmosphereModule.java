package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/** Tints the world light to match a click-GUI style. Space and Retro also toggle their resource packs. */
public final class AtmosphereModule extends Module {
    public static final int ISRAEL = 0;
    public static final int MINECRAFT = 1;
    public static final int CRYSTAL = 2;
    public static final int RETRO = 3;
    public static final int SPACE = 4;
    public static final int AURORA = 5;
    public static final int SUNSET = 6;
    public static final int OCEAN = 7;
    public static final int NEBULA = 8;
    private static final String[] NAMES = {"ISRAEL", "MINECRAFT", "CRYSTAL", "RETRO", "SPACE",
        "AURORA", "SUNSET", "OCEAN", "NEBULA"};
    private static final Identifier SKY_PACK = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "space_sky");

    private int style = readStyle();
    private boolean oldTexturesApplied;
    private boolean spaceSkyApplied;
    private String oldTexturePackId;
    private String spaceSkyPackId;

    public AtmosphereModule() {
        super("ATMOSPHERE", -1, Category.VISUAL);
    }

    public static void registerSkyPack() {
        FabricLoader.getInstance().getModContainer(ExampleMod.MOD_ID).ifPresent(container ->
            ResourceLoader.registerBuiltinPack(SKY_PACK, container, Component.literal("Lon space sky"),
                PackActivationType.NORMAL));
    }

    public int getStyle() {
        return this.style;
    }

    public String getStyleName() {
        return NAMES[this.style];
    }

    public void cycleStyle(int direction) {
        this.style = Math.floorMod(this.style + direction, NAMES.length);
        saveSetting("atmosphere_style", Integer.toString(this.style));
        this.tick(Minecraft.getInstance());
    }

    public void tick(Minecraft client) {
        if (client == null || client.getResourcePackRepository() == null) {
            return;
        }
        boolean wantRetro = this.isEnabled() && this.style == RETRO;
        boolean wantSpace = this.isEnabled() && this.style == SPACE;
        if (wantRetro == this.oldTexturesApplied && wantSpace == this.spaceSkyApplied
            && this.oldTexturePackId != null && this.spaceSkyPackId != null) {
            return;
        }
        PackRepository repository = client.getResourcePackRepository();
        String retro = this.retroPack(repository);
        String space = this.spacePack(repository);
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        boolean changed = this.apply(selected, retro, wantRetro) | this.apply(selected, space, wantSpace);
        this.oldTexturesApplied = wantRetro;
        this.spaceSkyApplied = wantSpace;
        if (!changed) {
            return;
        }
        repository.setSelected(selected);
        client.options.updateResourcePacks(repository);
        client.options.save();
        client.reloadResourcePacks();
    }

    private boolean apply(List<String> selected, String id, boolean want) {
        if (id == null || id.isEmpty()) {
            return false;
        }
        if (want) {
            return !selected.contains(id) && selected.add(id);
        }
        return selected.remove(id);
    }

    private String retroPack(PackRepository repository) {
        if (this.oldTexturePackId == null) {
            this.oldTexturePackId = repository.getAvailablePacks().stream()
                .map(pack -> pack.getId())
                .filter(id -> id.toLowerCase(java.util.Locale.ROOT).contains("programmer_art")
                    || id.toLowerCase(java.util.Locale.ROOT).contains("programmer art"))
                .findFirst()
                .orElse("");
        }
        return this.oldTexturePackId;
    }

    private String spacePack(PackRepository repository) {
        if (this.spaceSkyPackId == null) {
            this.spaceSkyPackId = repository.getAvailablePacks().stream()
                .map(pack -> pack.getId())
                .filter(id -> id.contains("space_sky"))
                .findFirst()
                .orElse("");
        }
        return this.spaceSkyPackId;
    }

    public Vector3fc tintSky(Vector3fc color) {
        return this.tint(color, switch (this.style) {
            case ISRAEL -> new float[] {0.72F, 0.84F, 1.15F};
            case MINECRAFT -> new float[] {0.78F, 0.92F, 1.05F};
            case CRYSTAL -> new float[] {0.70F, 0.95F, 1.20F};
            case RETRO -> new float[] {1.08F, 0.96F, 0.72F};
            case AURORA -> new float[] {0.58F, 1.12F, 1.18F};
            case SUNSET -> new float[] {1.24F, 0.72F, 0.52F};
            case OCEAN -> new float[] {0.48F, 0.82F, 1.28F};
            case NEBULA -> new float[] {1.12F, 0.62F, 1.28F};
            default -> new float[] {0.35F, 0.28F, 0.85F};
        });
    }

    public Vector3fc tintBlock(Vector3fc color) {
        return this.tint(color, switch (this.style) {
            case ISRAEL -> new float[] {0.90F, 0.94F, 1.05F};
            case MINECRAFT -> new float[] {1.05F, 0.98F, 0.82F};
            case CRYSTAL -> new float[] {0.82F, 1.00F, 1.12F};
            case RETRO -> new float[] {1.10F, 0.92F, 0.70F};
            case AURORA -> new float[] {0.76F, 1.08F, 1.12F};
            case SUNSET -> new float[] {1.16F, 0.82F, 0.68F};
            case OCEAN -> new float[] {0.72F, 0.90F, 1.18F};
            case NEBULA -> new float[] {0.96F, 0.78F, 1.16F};
            default -> new float[] {0.55F, 0.48F, 0.95F};
        });
    }

    public float brightnessScale() {
        return switch (this.style) {
            case SPACE -> 0.72F;
            case CRYSTAL, AURORA -> 1.08F;
            case SUNSET -> 0.96F;
            case OCEAN -> 0.90F;
            case NEBULA -> 0.94F;
            default -> 1.0F;
        };
    }

    private Vector3fc tint(Vector3fc color, float[] scale) {
        float red = color == null ? scale[0] : color.x() * scale[0];
        float green = color == null ? scale[1] : color.y() * scale[1];
        float blue = color == null ? scale[2] : color.z() * scale[2];
        return new Vector3f(clamp(red), clamp(green), clamp(blue));
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(4.0F, value));
    }

    private static int readStyle() {
        try {
            String value = getSavedSetting("atmosphere_style");
            return value == null ? ISRAEL : Math.max(0, Math.min(NAMES.length - 1, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return ISRAEL;
        }
    }
}
