package com.example.examplemod.client.module;

import com.example.examplemod.client.HudLayout;
import com.example.examplemod.client.Notice;
import com.example.examplemod.client.WinCapture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Warns when Medal's capture hook is actually inside the game, and can keep client visuals
 * out of that capture.
 */
public final class MedalWarnModule extends Module {

    private static final Identifier LOGO_ID = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "medal/logo");
    private static final long JOLT_NANOS = 2_000_000_000L;

    private static int logoWidth = 1;
    private static int logoHeight = 1;
    private static boolean logoReady;
    private static boolean logoFailed;

    private boolean hideVisuals = Boolean.parseBoolean(
        getSavedSetting("medal_hide_visuals") == null ? "false" : getSavedSetting("medal_hide_visuals"));
    private boolean injected;
    private int pollWait;
    private boolean affinityApplied;
    private long joltStart = -1L;
    private int warnWidth;

    public MedalWarnModule() {
        super("MEDAL WARN", -1, Category.STREAMING);
        this.setEnabled(true);
    }

    public boolean hidesVisuals() {
        return this.hideVisuals;
    }

    /** Client HUD, ESP, and chat notes should stay out of the frame Medal is capturing. */
    public boolean hidesFromCapture() {
        return this.isEnabled() && this.hideVisuals && this.injected;
    }

    public void toggleHideVisuals() {
        this.hideVisuals = !this.hideVisuals;
        saveSetting("medal_hide_visuals", Boolean.toString(this.hideVisuals));
        if (!this.hidesFromCapture()) {
            this.clearAffinity();
        }
    }

    public void tick(Minecraft client) {
        // Scanning the process modules is native work; once a second is plenty (every 5 s while the module is off).
        if (this.pollWait > 19 && this.isEnabled()) {
            this.pollWait = 0;
        }
        if (this.pollWait-- > 0) {
            this.updateAffinity(client);
            return;
        }
        this.pollWait = this.isEnabled() ? 19 : 99;
        boolean now = WinCapture.medalInjected();
        if (now && !this.injected && this.isEnabled()) {
            this.joltStart = System.nanoTime();
            if (client.getSoundManager() != null) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F));
            }
            Notice.show("Medal can record");
        }
        this.injected = now;
        this.updateAffinity(client);
    }

    public void render(GuiGraphicsExtractor graphics) {
        if (!this.isEnabled()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.font == null) {
            return;
        }
        this.renderJolt(graphics);
        if (!this.injected) {
            return;
        }
        String text = "MEDAL CAN RECORD";
        if (this.warnWidth == 0) {
            this.warnWidth = client.font.width(text);
        }
        int width = HudLayout.panelWidth(this.warnWidth);
        int height = HudLayout.singleHeight(client.font);
        if (!HudLayout.claim(HudLayout.MEDAL, width, height)) {
            return;
        }
        int x = HudLayout.x(HudLayout.MEDAL);
        int y = HudLayout.y(HudLayout.MEDAL);
        HudLayout.plate(graphics, x, y, width, height, 0xFFFF5555);
        graphics.text(client.font, text, x + HudLayout.PAD, y + HudLayout.SINGLE_Y, 0xFFFF5555, true);
    }

    public void renderJolt(GuiGraphicsExtractor graphics) {
        if (!this.isEnabled() || this.joltStart < 0L || graphics == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.font == null) {
            return;
        }
        float t = (System.nanoTime() - this.joltStart) / (float) JOLT_NANOS;
        if (t >= 1.0F) {
            this.joltStart = -1L;
            return;
        }
        float hump = (float) Math.sin(t * Math.PI);
        hump = Math.max(hump, t < 0.12F ? t / 0.12F : 0.0F);
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        graphics.fill(0, 0, screenWidth, screenHeight, ((int) (hump * 170.0F) << 24) | 0x00101840);
        this.ensureLogo(client);
        int size = Math.max(64, (int) (Math.min(screenWidth, screenHeight) * (0.22F + 0.55F * hump)));
        int x = screenWidth / 2 - size / 2;
        int y = screenHeight / 2 - size / 2;
        if (logoReady) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO_ID, x, y, 0.0F, 0.0F,
                size, size, logoWidth, logoHeight);
        } else {
            graphics.fill(x, y, x + size, y + size, 0xFF1A1C2E);
            graphics.outline(x, y, size, size, 0xFFFFD15C);
            graphics.centeredText(client.font, "MEDAL", screenWidth / 2, y + size / 2 - 4, 0xFFFFD15C);
        }
    }

    private void updateAffinity(Minecraft client) {
        boolean want = this.hidesFromCapture() && clientScreen(client.gui.screen());
        if (want == this.affinityApplied) {
            return;
        }
        WinCapture.setExcluded(client.getWindow().handle(), want);
        this.affinityApplied = want;
    }

    private void clearAffinity() {
        if (!this.affinityApplied) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getWindow() != null) {
            WinCapture.setExcluded(client.getWindow().handle(), false);
        }
        this.affinityApplied = false;
    }

    private static boolean clientScreen(Screen screen) {
        if (screen == null) {
            return false;
        }
        String name = screen.getClass().getName();
        return name.startsWith("com.example.examplemod.client") || name.startsWith("aurick.opsec");
    }

    private void ensureLogo(Minecraft client) {
        if (logoReady || logoFailed) {
            return;
        }
        String local = System.getenv("LOCALAPPDATA");
        if (local == null) {
            logoFailed = true;
            return;
        }
        Path file = Path.of(local, "Medal", "current", "resources", "app.asar.unpacked",
            "src", "assets", "titlebar", "logo.png");
        if (!Files.isRegularFile(file)) {
            logoFailed = true;
            return;
        }
        try (InputStream input = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(input);
            logoWidth = Math.max(1, image.getWidth());
            logoHeight = Math.max(1, image.getHeight());
            DynamicTexture texture = new DynamicTexture(() -> "Medal logo", image);
            client.getTextureManager().register(LOGO_ID, texture);
            texture.upload();
            logoReady = true;
        } catch (Exception ignored) {
            logoFailed = true;
        }
    }
}
