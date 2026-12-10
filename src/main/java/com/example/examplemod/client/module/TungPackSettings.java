package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;

/** ClickGUI setting for the bundled Tung Tung sounds and totem textures. */
public final class TungPackSettings extends Module {

    private static final Identifier PACK_ID = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "tung_tung_pack");
    private static final String PACK_ID_FRAGMENT = "tung_tung_pack";
    private static boolean registered;
    private static String repositoryPackId;

    public TungPackSettings() {
        super("TUNG PACK");
        this.setEnabled(true);
    }

    public static void register() {
        if (registered) {
            return;
        }
        FabricLoader.getInstance().getModContainer(com.example.examplemod.ExampleMod.MOD_ID).ifPresent(container ->
            ResourceLoader.registerBuiltinPack(PACK_ID, container,
                Component.literal("Tung Tung Sounds + Totems"), PackActivationType.DEFAULT_ENABLED));
        registered = true;
    }

    /** Synchronize the setting with Minecraft's saved resource-pack selection. */
    public static void sync(Minecraft client) {
        PackRepository repository = client.getResourcePackRepository();
        if (repositoryPackId == null) {
            repositoryPackId = repository.getAvailablePacks().stream()
                .map(pack -> pack.getId())
                .filter(id -> id.contains(PACK_ID_FRAGMENT))
                .findFirst().orElse(null);
        }
        if (repositoryPackId != null) {
            ModuleManager.TUNG_PACK.setEnabled(repository.getSelectedIds().contains(repositoryPackId));
        }
    }

    @Override
    public void toggle() {
        Minecraft client = Minecraft.getInstance();
        sync(client);
        if (repositoryPackId == null) {
            return;
        }

        boolean enable = !this.isEnabled();
        PackRepository repository = client.getResourcePackRepository();
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        if (enable) {
            if (!selected.contains(repositoryPackId)) {
                selected.add(repositoryPackId);
            }
        } else {
            selected.remove(repositoryPackId);
        }
        repository.setSelected(selected);
        client.options.updateResourcePacks(repository);
        client.options.save();
        this.setEnabled(enable);
        this.announceToggle();
        client.reloadResourcePacks();
    }
}
