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
public final class AtmosphereModule extends Module implements VisualOptions {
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

    private final Option style = Option.choice("atmosphere_style", "Palette", CRYSTAL, NAMES);
    private final Option intensity = Option.slider("atmosphere_intensity", "Tint strength %", 0, 100, 1, 75);
    private final Option texturePacks = Option.choice("atmosphere_textures", "Space / Retro packs", 1, "Off", "On");
    private final List<Option> options = List.of(style, intensity, texturePacks);
    private boolean addedRetro;
    private boolean addedSpace;
    private boolean oldTexturesApplied;
    private boolean spaceSkyApplied;
    private String oldTexturePackId;
    private String spaceSkyPackId;

    public AtmosphereModule() {
        super("ATMOSPHERE", -1, Category.AMBIENCE);
    }

    @Override public List<Option> visualOptions() { return options; }
    @Override public String panelNote() { return "Light palettes with optional textures for Space and Retro."; }

    public static void registerSkyPack() {
        FabricLoader.getInstance().getModContainer(ExampleMod.MOD_ID)
            .filter(container -> container.findPath("resourcepacks/space_sky/pack.mcmeta").isPresent())
            .ifPresent(container ->
            ResourceLoader.registerBuiltinPack(SKY_PACK, container, Component.literal("Lon space sky"),
                PackActivationType.NORMAL));
    }

    public int getStyle() {
        return this.style.index();
    }

    public void tick(Minecraft client) {
        if (client == null || client.getResourcePackRepository() == null) {
            return;
        }
        boolean usePacks = this.isEnabled() && texturePacks.index() == 1;
        boolean wantRetro = usePacks && this.style.index() == RETRO;
        boolean wantSpace = usePacks && this.style.index() == SPACE;
        if (wantRetro == this.oldTexturesApplied && wantSpace == this.spaceSkyApplied
            && this.oldTexturePackId != null && this.spaceSkyPackId != null) {
            return;
        }
        PackRepository repository = client.getResourcePackRepository();
        String retro = this.retroPack(repository);
        String space = this.spacePack(repository);
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        List<String> before = List.copyOf(selected);
        this.addedRetro = apply(selected, retro, wantRetro, this.addedRetro);
        this.addedSpace = apply(selected, space, wantSpace, this.addedSpace);
        this.oldTexturesApplied = wantRetro;
        this.spaceSkyApplied = wantSpace;
        if (before.equals(selected)) {
            return;
        }
        repository.setSelected(selected);
        client.options.updateResourcePacks(repository);
        client.options.save();
        client.reloadResourcePacks();
    }

    /** Leave user-selected packs alone when switching palettes. */
    private static boolean apply(List<String> selected, String id, boolean want, boolean added) {
        if (id == null || id.isEmpty()) return false;
        if (want && !selected.contains(id)) return selected.add(id);
        if (want) return added;
        if (added) selected.remove(id);
        return false;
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
        return this.tint(color, switch (this.style.index()) {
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
        return this.tint(color, switch (this.style.index()) {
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
        float scale = switch (this.style.index()) {
            case SPACE -> 0.72F;
            case CRYSTAL, AURORA -> 1.08F;
            case SUNSET -> 0.96F;
            case OCEAN -> 0.90F;
            case NEBULA -> 0.94F;
            default -> 1.0F;
        };
        return 1 + (scale - 1) * intensity.value() / 100;
    }

    private Vector3fc tint(Vector3fc color, float[] scale) {
        if (color == null || intensity.value() == 0) return color;
        float mix = intensity.value() / 100;
        float red = color.x() * (1 + (scale[0] - 1) * mix);
        float green = color.y() * (1 + (scale[1] - 1) * mix);
        float blue = color.z() * (1 + (scale[2] - 1) * mix);
        return new Vector3f(clamp(red), clamp(green), clamp(blue));
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(4.0F, value));
    }

}
