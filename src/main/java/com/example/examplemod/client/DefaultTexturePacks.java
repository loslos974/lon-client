package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;

/** Bundled Lon item textures and the menu screen. Each one is a switch in Settings. */
public final class DefaultTexturePacks {

    private static final Identifier TEXTURES = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "lon_default");
    private static final Identifier LOADING = Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "lon_loading");
    private static boolean registered;
    private static String texturesId;
    private static String loadingId;

    private DefaultTexturePacks() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        FabricLoader.getInstance().getModContainer(ExampleMod.MOD_ID).ifPresent(container -> {
            ResourceLoader.registerBuiltinPack(TEXTURES, container, Component.literal("Lon default textures"),
                PackActivationType.DEFAULT_ENABLED);
            ResourceLoader.registerBuiltinPack(LOADING, container, Component.literal("Lon menu"),
                PackActivationType.DEFAULT_ENABLED);
        });
        registered = true;
    }

    public static void setTextures(boolean enabled) {
        set(true, enabled);
    }

    public static void setLoading(boolean enabled) {
        set(false, enabled);
    }

    private static void set(boolean textures, boolean enabled) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) {
            return;
        }
        PackRepository repository = client.getResourcePackRepository();
        String id = textures ? texturesId(repository) : loadingId(repository);
        if (id == null) {
            return;
        }
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        boolean present = selected.contains(id);
        if (enabled == present) {
            return;
        }
        if (enabled) {
            selected.add(id);
        } else {
            selected.remove(id);
        }
        repository.setSelected(selected);
        client.options.updateResourcePacks(repository);
        client.options.save();
        client.reloadResourcePacks();
    }

    private static String texturesId(PackRepository repository) {
        if (texturesId == null) {
            texturesId = find(repository, "lon_default");
        }
        return texturesId;
    }

    private static String loadingId(PackRepository repository) {
        if (loadingId == null) {
            loadingId = find(repository, "lon_loading");
        }
        return loadingId;
    }

    private static String find(PackRepository repository, String fragment) {
        return repository.getAvailablePacks().stream()
            .map(pack -> pack.getId())
            .filter(id -> id.contains(fragment))
            .findFirst()
            .orElse(null);
    }
}
