package com.example.examplemod.client.module;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/** Client-side name "lon" and the skin while this module is on. */
public final class NameMaskModule extends Module {
    public static final String MASKED_NAME = "lon";
    private static final Identifier SKIN_ID = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "textures/skin/triple_t");
    private static boolean skinReady;

    private static boolean registered;

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, type, time) -> {
            if (!rewrites(message)) {
                return true;
            }
            Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(rewrite(message));
            return false;
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay || !rewrites(message)) {
                return true;
            }
            Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(rewrite(message));
            return false;
        });
    }

    public NameMaskModule() {
        super("NAME MASK", -1, Category.MISC);
    }

    public static boolean isActive() {
        return ModuleManager.NAME_MASK.isEnabled();
    }

    public static boolean masks(Player player) {
        Minecraft client = Minecraft.getInstance();
        return isActive() && client.player != null && player != null && player.getUUID().equals(client.player.getUUID());
    }

    public static String realName() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.getGameProfile() == null) {
            return null;
        }
        return client.player.getGameProfile().name();
    }

    public static boolean rewrites(Component message) {
        if (!isActive() || message == null) {
            return false;
        }
        String real = realName();
        return real != null && !real.equals(MASKED_NAME) && message.getString().contains(real);
    }

    public static Component rewrite(Component message) {
        String real = realName();
        if (real == null || message == null) {
            return message;
        }
        return Component.literal(message.getString().replace(real, MASKED_NAME));
    }

    public static Identifier skinTexture() {
        if (!isActive()) {
            return null;
        }
        Minecraft client = Minecraft.getInstance();
        if (!skinReady && client != null) {
            upload(client);
        }
        return skinReady ? SKIN_ID : null;
    }

    private static void upload(Minecraft client) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, 64, 64, false);
        fill(image, 8, 8, 8, 8, 0xFFE39B2E);
        fill(image, 8, 0, 8, 8, 0xFFE39B2E);
        fill(image, 0, 8, 8, 8, 0xFFC9841E);
        fill(image, 16, 8, 8, 8, 0xFFC9841E);
        fill(image, 24, 8, 8, 8, 0xFFB87416);
        fill(image, 10, 11, 2, 2, 0xFF1A1A1A);
        fill(image, 13, 11, 2, 2, 0xFF1A1A1A);
        fill(image, 11, 14, 3, 1, 0xFF1A1A1A);
        fill(image, 20, 20, 8, 12, 0xFF8A5A32);
        fill(image, 16, 20, 4, 12, 0xFF6E4524);
        fill(image, 28, 20, 4, 12, 0xFF6E4524);
        fill(image, 20, 16, 8, 4, 0xFF6E4524);
        fill(image, 32, 20, 8, 12, 0xFF5C3A22);
        fill(image, 44, 20, 4, 12, 0xFFE39B2E);
        fill(image, 40, 20, 4, 12, 0xFFC9841E);
        fill(image, 36, 52, 4, 12, 0xFFE39B2E);
        fill(image, 40, 52, 4, 12, 0xFFC9841E);
        fill(image, 4, 20, 4, 12, 0xFF5C3A22);
        fill(image, 20, 52, 4, 12, 0xFF5C3A22);
        fill(image, 4, 16, 4, 4, 0xFF6E4524);
        fill(image, 20, 48, 4, 4, 0xFF6E4524);
        DynamicTexture texture = new DynamicTexture(() -> "Triple T skin", image);
        client.getTextureManager().register(SKIN_ID, texture);
        texture.upload();
        skinReady = true;
    }

    private static void fill(NativeImage image, int x, int y, int width, int height, int argb) {
        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                image.setPixel(x + px, y + py, argb);
            }
        }
    }
}
