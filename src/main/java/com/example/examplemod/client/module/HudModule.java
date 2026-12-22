package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.HudLayout;
import com.example.examplemod.client.SlotHint;
import com.example.examplemod.client.donut.RegionMapHud;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Properties;

public final class HudModule extends Module {

    public static final int PING = 0;
    public static final int TPS = 1;
    public static final int ARMOR = 2;
    public static final int FPS = 3;
    public static final int FOOD = 4;
    public static final int KEYS_ELEMENT = 5;
    public static final int POTIONS = 6;
    public static final int MODULES = 7;
    public static final int SLOT = 8;
    public static final int REACH = 9;
    public static final int MACRO = 10;
    public static final int HOTKEYS = 11;
    public static final int ROTATION = 12;
    public static final int COMPASS = 13;
    public static final int INVENTORY = 14;
    public static final int REGION = 15;
    public static final int VITALS = 16;
    public static final int SESSION_CLOCK = 17;
    public static final int ITEM_COUNTER = 18;
    public static final int ELEMENT_COUNT = 19;
    public static final String[] CROSSHAIR_SHAPES = {"CROSS", "DOT", "CIRCLE", "SQUARE"};

    private static final String[] KEYS = {"ping", "tps", "armor", "fps", "food", "keys", "potions", "modules", "slot", "reach", "macro", "hotkeys", "rotation", "compass", "inventory", "region", "vitals", "session_clock", "item_counter"};
    private static final String[] LABELS = {"PING", "TPS", "ARMOR", "FPS", "FOOD", "KEYS", "POTIONS", "MODULES", "SLOT", "REACH", "MACRO", "HOTKEYS", "ROTATION", "COMPASS", "INVENTORY", "REGION MAP", "VITALS", "SESSION CLOCK", "ITEM COUNTER"};
    /**
     * Clean non-overlapping grid used as the seed for fresh installs and as the "still at default" fingerprint.
     * Runtime placement of unplaced elements is owned by {@link HudLayout}; these numbers stay on-screen at 854x480.
     */
    private static final int[] DEFAULT_X = {
        12, 12, 12, 12, 373, 12, 12, 12, 12, 360, 12, 12, 12, 353, 12, 710, 373, 12, 664
    };
    private static final int[] DEFAULT_Y = {
        12, 34, 122, 56, 406, 160, 238, 316, 286, 36, 350, 384, 100, 12, 420, 12, 362, 78, 414
    };
    /** Previous defaults, kept so legacy saves that never moved still auto-layout. */
    private static final int[] LEGACY_X = {12, 12, 12, 12, 430, 12, 12, 220, 12, 12, 220, 220, 360, 360, 320, 12, 12, 12, 664};
    private static final int[] LEGACY_Y = {12, 39, 66, 108, 390, 150, 230, 12, 280, 336, 120, 210, 12, 40, 230, 12, 200, 12, 414};
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String[] DURATION_PAD = {
        "00", "01", "02", "03", "04", "05", "06", "07", "08", "09"
    };

    private final boolean[] elementEnabled = new boolean[ELEMENT_COUNT];
    private final boolean[] placed = new boolean[ELEMENT_COUNT];
    private final int[] x = DEFAULT_X.clone();
    private final int[] y = DEFAULT_Y.clone();
    private final float[] scale = new float[ELEMENT_COUNT];
    private boolean crosshairEnabled = true;
    private int crosshairShape;
    private int crosshairSize = 6;
    private int crosshairGap = 2;
    private int crosshairColor = 0xFFFFFFFF;
    private boolean crosshairOutline = true;
    public static final int CROSSHAIR_GRID = 15;
    private final int[] crosshairPixels = new int[CROSSHAIR_GRID * CROSSHAIR_GRID];
    private boolean crosshairDrawn;
    private int crosshairPixelScale = 1;
    private final Deque<Long> tickTimes = new ArrayDeque<>();
    private double measuredTps = 20.0;

    // Per-frame caches so width/height/draw share one measurement pass.
    private int cacheFrame = -1;
    private final List<String> cachedModules = new ArrayList<>(16);
    private final java.util.Map<String,ModuleRow> moduleRows = new java.util.HashMap<>();
    private static final class ModuleRow {
        float shown;
    }
    private final List<String> cachedMacros = new ArrayList<>(16);
    private final List<String> cachedHotkeys = new ArrayList<>(16);
    private final List<MobEffectInstance> cachedEffects = new ArrayList<>(8);
    private final String[] cachedText = new String[ELEMENT_COUNT];
    private final int[] cachedTextWidth = new int[ELEMENT_COUNT];
    private final int[] cachedWidth = new int[ELEMENT_COUNT];
    private final int[] cachedHeight = new int[ELEMENT_COUNT];
    private final boolean[] sizeReady = new boolean[ELEMENT_COUNT];
    private String rotationCache = "";
    private int rotationYaw = Integer.MIN_VALUE;
    private int rotationPitch = Integer.MIN_VALUE;
    private String tpsCache = "TPS  20.0";
    private int tpsBucket = Integer.MIN_VALUE;
    private final StringBuilder armorBuilder = new StringBuilder(32);

    public HudModule() {
        super("HUD");
        this.loadSettings();
    }

    public boolean isCrosshairEnabled() { return this.crosshairEnabled; }
    public int getCrosshairShape() { return this.crosshairShape; }
    public String getCrosshairShapeName() { return CROSSHAIR_SHAPES[this.crosshairShape]; }
    public int getCrosshairSize() { return this.crosshairSize; }
    public int getCrosshairGap() { return this.crosshairGap; }
    public int getCrosshairColor() { return this.crosshairColor; }
    public boolean hasCrosshairOutline() { return this.crosshairOutline; }
    public int[] crosshairPixels() { return this.crosshairPixels; }
    public boolean usesDrawnCrosshair() { return this.crosshairDrawn; }
    public int getCrosshairPixelScale() { return this.crosshairPixelScale; }

    public void toggleCrosshair() {
        this.crosshairEnabled = !this.crosshairEnabled;
        this.saveSettings();
    }

    public void cycleCrosshairShape() {
        this.crosshairShape = (this.crosshairShape + 1) % CROSSHAIR_SHAPES.length;
        this.saveSettings();
    }

    public void setCrosshairSize(int size) {
        this.crosshairSize = Math.max(2, Math.min(16, size));
        this.saveSettings();
    }

    public void setCrosshairGap(int gap) {
        this.crosshairGap = Math.max(0, Math.min(10, gap));
        this.saveSettings();
    }

    public void setCrosshairColor(int color) {
        this.crosshairColor = 0xFF000000 | (color & 0x00FFFFFF);
        this.saveSettings();
    }

    public void toggleCrosshairOutline() {
        this.crosshairOutline = !this.crosshairOutline;
        this.saveSettings();
    }

    public void setCrosshairPixel(int index, int color) {
        if (index < 0 || index >= this.crosshairPixels.length) {
            return;
        }
        this.crosshairPixels[index] = color == 0 ? 0 : (0xFF000000 | (color & 0x00FFFFFF));
        this.crosshairDrawn = this.hasDrawnPixel();
    }

    public void clearCrosshairDrawing() {
        java.util.Arrays.fill(this.crosshairPixels, 0);
        this.crosshairDrawn = false;
    }

    public void setCrosshairPixelScale(int scale) {
        this.crosshairPixelScale = Math.max(1, Math.min(4, scale));
    }

    public boolean hasDrawnPixel() {
        for (int color : this.crosshairPixels) {
            if ((color >>> 24) != 0) {
                return true;
            }
        }
        return false;
    }

    public boolean isElementEnabled(int element) {
        return this.elementEnabled[element];
    }

    public void toggleElement(int element) {
        this.elementEnabled[element] = !this.elementEnabled[element];
    }

    public String getElementLabel(int element) {
        return LABELS[element];
    }

    public int getElementX(int element) {
        return this.x[element];
    }

    public int getElementY(int element) {
        return this.y[element];
    }

    public boolean isElementPlaced(int element) {
        return this.placed[element];
    }

    public float getElementScale(int element) {
        return this.scale[element];
    }

    public float displayScale(Minecraft client, int element, int viewportWidth, int viewportHeight) {
        if (element != REGION) {
            return this.scale[element];
        }
        float maxX = Math.max(1, viewportWidth - 8) / (float) RegionMapHud.width(client.font);
        float maxY = Math.max(1, viewportHeight - 8) / (float) RegionMapHud.height(client.font);
        return Math.min(this.scale[element], Math.min(maxX, maxY));
    }

    public void setElementPosition(int element, int x, int y) {
        this.x[element] = Math.max(0, x);
        this.y[element] = Math.max(0, y);
        this.placed[element] = true;
    }

    /** Restores the clean default grid for one element and returns it to auto layout. */
    public void resetElementPosition(int element) {
        this.x[element] = DEFAULT_X[element];
        this.y[element] = DEFAULT_Y[element];
        this.placed[element] = false;
    }

    /**
     * Fills {@code x}/{@code y} for unplaced elements from {@link HudLayout} so the editor
     * matches the in-game stack without pinning them as user-placed.
     */
    public void seedEditorLayout(int screenW, int screenH) {
        Minecraft client = Minecraft.getInstance();
        this.ensureFrameCache(client);
        for (int pass = 0; pass < 2; pass++) {
            HudLayout.beginFrame(screenW, screenH);
            for (int element = 0; element < ELEMENT_COUNT; element++) {
                float elementScale = this.displayScale(client, element, screenW, screenH);
                int claimW = Math.max(1, Math.round(this.getElementWidth(client, element) * elementScale));
                int claimH = Math.max(1, Math.round(this.getElementHeight(client, element) * elementScale));
                if (this.placed[element]) {
                    int drawX = Math.min(this.x[element], Math.max(0, screenW - claimW));
                    int drawY = Math.min(this.y[element], Math.max(0, screenH - claimH));
                    HudLayout.obstacle(drawX, drawY, claimW, claimH);
                    continue;
                }
                HudLayout.claim(element, claimW, claimH);
            }
        }
        for (int element = 0; element < ELEMENT_COUNT; element++) {
            if (this.placed[element]) {
                continue;
            }
            this.x[element] = HudLayout.x(element);
            this.y[element] = HudLayout.y(element);
        }
    }

    public void setElementScale(int element, float scale) {
        this.scale[element] = Float.isFinite(scale) ? Math.max(0.65F, Math.min(2.5F, scale)) : 1.0F;
    }

    public int getElementWidth(Minecraft client, int element) {
        this.ensureFrameCache(client);
        if (this.sizeReady[element]) {
            return this.cachedWidth[element];
        }
        return this.measureWidth(client, element);
    }

    public int getElementHeight(Minecraft client, int element) {
        this.ensureFrameCache(client);
        if (this.sizeReady[element]) {
            return this.cachedHeight[element];
        }
        return this.measureHeight(client, element);
    }

    private int measureWidth(Minecraft client, int element) {
        VisualHudWidgets.Widget widget = widget(element);
        if (widget != null) {
            return widget.width;
        }
        if (element == FOOD) {
            return ModuleManager.APPLE_SKIN.getHudWidth(client, true);
        }
        if (element == ARMOR) {
            return 98;
        }
        if (element == KEYS_ELEMENT) {
            return 54;
        }
        if (element == POTIONS) {
            return this.potionWidth(client);
        }
        if (element == REACH) {
            return ModuleManager.REACH.width(client);
        }
        if (element == MODULES) {
            return this.lineWidth(client, "ACTIVE", this.cachedModules);
        }
        if (element == MACRO) {
            return this.lineWidth(client, "MACRO", this.cachedMacros);
        }
        if (element == HOTKEYS) {
            return this.lineWidth(client, "HOTKEYS", this.cachedHotkeys);
        }
        if (element == COMPASS) {
            return 148;
        }
        if (element == INVENTORY) {
            return 190;
        }
        if (element == REGION) {
            return RegionMapHud.width(client.font);
        }
        return HudLayout.panelWidth(this.textWidth(client, element));
    }

    private int measureHeight(Minecraft client, int element) {
        VisualHudWidgets.Widget widget = widget(element);
        if (widget != null) {
            return widget.height;
        }
        if (element == FOOD) {
            return ModuleManager.APPLE_SKIN.getHudHeight();
        }
        if (element == ARMOR) {
            return 34;
        }
        if (element == KEYS_ELEMENT) {
            return 74;
        }
        if (element == POTIONS) {
            int effects = Math.max(1, this.cachedEffects.size());
            return 8 + effects * 20;
        }
        if (element == REACH) {
            return ReachDisplayModule.HEIGHT;
        }
        if (element == MODULES) {
            return HudLayout.titledHeight(this.cachedModules.size());
        }
        if (element == MACRO) {
            return HudLayout.titledHeight(this.cachedMacros.size());
        }
        if (element == HOTKEYS) {
            return HudLayout.titledHeight(this.cachedHotkeys.size());
        }
        if (element == COMPASS) {
            return 28;
        }
        if (element == INVENTORY) {
            return 84;
        }
        if (element == REGION) {
            return RegionMapHud.height(client.font);
        }
        return HudLayout.singleHeight(client.font);
    }

    private void ensureFrameCache(Minecraft client) {
        int frame = HudLayout.frame();
        if (frame == this.cacheFrame) {
            return;
        }
        this.cacheFrame = frame;
        java.util.Arrays.fill(this.sizeReady, false);
        java.util.Arrays.fill(this.cachedText, null);
        this.rebuildModuleNames();
        this.rebuildMacroLines();
        this.rebuildHotkeyLines();
        this.rebuildEffects(client);
        for (int element = 0; element < ELEMENT_COUNT; element++) {
            if (!this.elementEnabled[element] && element != FOOD && element != ARMOR) {
                continue;
            }
            this.cachedWidth[element] = this.measureWidth(client, element);
            this.cachedHeight[element] = this.measureHeight(client, element);
            this.sizeReady[element] = true;
        }
    }

    public void recordClientTick(long nowNanos) {
        this.tickTimes.addLast(nowNanos);
        while (!this.tickTimes.isEmpty() && nowNanos - this.tickTimes.peekFirst() > 1_500_000_000L) {
            this.tickTimes.removeFirst();
        }
        if (this.tickTimes.size() >= 2) {
            long duration = nowNanos - this.tickTimes.peekFirst();
            this.measuredTps = Math.min(20.0, (this.tickTimes.size() - 1) * 1_000_000_000.0 / duration);
        }
    }

    public void render(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        HudLayout.beginFrame(graphics.guiWidth(), graphics.guiHeight());
        this.ensureFrameCache(client);
        this.clampAll(client, graphics.guiWidth(), graphics.guiHeight());
        boolean world = client.gui.screen() == null;
        if (world) {
            // Notices claim the top-right column before other panels draw.
            com.example.examplemod.client.Notice.render(graphics);
            if (client.level != null && client.player != null) {
                if (this.elementEnabled[REGION]) {
                    this.drawElement(graphics, client, REGION, false);
                }
                if (this.elementEnabled[VITALS] && !client.player.isSpectator()) {
                    this.drawElement(graphics, client, VITALS, false);
                }
                if (this.elementEnabled[SESSION_CLOCK]) {
                    this.drawElement(graphics, client, SESSION_CLOCK, false);
                }
            }
            if (this.elementEnabled[REACH]) {
                this.drawElement(graphics, client, REACH, false);
            }
        }
        if (!this.isEnabled()) {
            if (world) {
                com.example.examplemod.client.Notice.renderBanners(graphics);
            }
            return;
        }
        if (world && client.level != null && client.player != null && !client.player.isSpectator()
            && this.elementEnabled[ITEM_COUNTER]) {
            this.drawElement(graphics, client, ITEM_COUNTER, false);
        }
        for (int element = 0; element < VITALS; element++) {
            if (element == SLOT || element == REACH || element == REGION) {
                continue;
            }
            if (this.elementEnabled[element]) {
                this.drawElement(graphics, client, element, false);
            }
        }
        if (this.crosshairEnabled && world && this.crosshairAllowed(client)) {
            this.drawCrosshair(graphics, client);
        }
        if (world) {
            com.example.examplemod.client.Notice.renderBanners(graphics);
        }
    }

    /** Keeps every placed element fully on screen for the current GUI scale. */
    private void clampAll(Minecraft client, int screenW, int screenH) {
        for (int element = 0; element < ELEMENT_COUNT; element++) {
            if (!this.placed[element]) {
                continue;
            }
            float elementScale = this.displayScale(client, element, screenW, screenH);
            int width = Math.max(1, Math.round(this.getElementWidth(client, element) * elementScale));
            int height = Math.max(1, Math.round(this.getElementHeight(client, element) * elementScale));
            this.x[element] = Math.max(0, Math.min(this.x[element], Math.max(0, screenW - width)));
            this.y[element] = Math.max(0, Math.min(this.y[element], Math.max(0, screenH - height)));
        }
    }

    private boolean crosshairAllowed(Minecraft client) {
        if (client.options.getCameraType() != net.minecraft.client.CameraType.FIRST_PERSON) {
            return false;
        }
        return !ModuleManager.FREE_LOOK.isCameraOverrideActive();
    }

    public void drawElement(GuiGraphicsExtractor graphics, Minecraft client, int element, boolean preview) {
        this.ensureFrameCache(client);
        int panelW = this.getElementWidth(client, element);
        int panelH = this.getElementHeight(client, element);
        float elementScale = preview
            ? this.scale[element]
            : this.displayScale(client, element, graphics.guiWidth(), graphics.guiHeight());
        int drawX;
        int drawY;
        if (!preview && !this.placeElement(element, panelW, panelH, elementScale)) {
            return;
        }
        if (preview || this.placed[element]) {
            drawX = Math.min(this.x[element], Math.max(0, graphics.guiWidth() - Math.round(panelW * elementScale)));
            drawY = Math.min(this.y[element], Math.max(0, graphics.guiHeight() - Math.round(panelH * elementScale)));
            if (!preview && this.placed[element]) {
                HudLayout.obstacle(drawX, drawY, Math.round(panelW * elementScale), Math.round(panelH * elementScale));
            }
        } else {
            drawX = HudLayout.x(element);
            drawY = HudLayout.y(element);
        }
        // Mirror the solved position into the stored arrays so getElementX/Y stay consistent mid-frame.
        if (!this.placed[element] && !preview) {
            this.x[element] = drawX;
            this.y[element] = drawY;
        }

        VisualHudWidgets.Widget widget = widget(element);
        if (widget != null) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(drawX, drawY);
            graphics.pose().scale(elementScale, elementScale);
            widget.draw(graphics, client, preview);
            graphics.pose().popMatrix();
            return;
        }
        if (element == REACH) {
            ModuleManager.REACH.render(graphics, preview);
            return;
        }
        if (element == FOOD) {
            ModuleManager.APPLE_SKIN.drawHudElement(graphics, client, drawX, drawY, elementScale, preview);
            return;
        }
        if (element == ARMOR) {
            this.drawArmorElement(graphics, client, preview, drawX, drawY);
            return;
        }
        if (element == KEYS_ELEMENT) {
            this.drawKeystrokes(graphics, client, drawX, drawY);
            return;
        }
        if (element == POTIONS) {
            this.drawPotions(graphics, client, preview, drawX, drawY);
            return;
        }
        if (element == MODULES) {
            this.drawActiveModules(graphics, client, drawX, drawY);
            return;
        }
        if (element == MACRO) {
            this.drawLines(graphics, client, element, "MACRO", this.cachedMacros, this.macroAccent(), drawX, drawY);
            return;
        }
        if (element == HOTKEYS) {
            this.drawLines(graphics, client, element, "HOTKEYS", this.cachedHotkeys, -1, drawX, drawY);
            return;
        }
        if (element == COMPASS) {
            this.drawCompass(graphics, client, drawX, drawY);
            return;
        }
        if (element == INVENTORY) {
            this.drawInventory(graphics, client, preview, drawX, drawY);
            return;
        }
        if (element == REGION) {
            this.drawRegion(graphics, client, drawX, drawY, elementScale);
            return;
        }
        String text = this.elementText(client, element);
        int width = HudLayout.panelWidth(this.textWidth(client, element));
        int height = this.getElementHeight(client, element);
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, element);
        graphics.text(client.font, text, HudLayout.PAD, HudLayout.SINGLE_Y, HudLayout.textColor(), true);
        graphics.pose().popMatrix();
    }

    /**
     * Claims an auto-anchored element. Returns false when the panel has not been solved yet this frame
     * (the next frame will have a position). Placed elements always draw.
     */
    private boolean placeElement(int element, int panelW, int panelH, float elementScale) {
        // Slot hinter is only drawn over containers; keep its stored/default spot.
        if (this.placed[element] || element == SLOT) {
            return true;
        }
        int claimW = Math.max(1, Math.round(panelW * elementScale));
        int claimH = Math.max(1, Math.round(panelH * elementScale));
        return HudLayout.claim(element, claimW, claimH);
    }

    private void drawArmorElement(GuiGraphicsExtractor graphics, Minecraft client, boolean preview, int drawX, int drawY) {
        float elementScale = this.scale[ARMOR];
        int width = this.getElementWidth(client, ARMOR);
        int height = this.getElementHeight(client, ARMOR);
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, ARMOR);

        for (int index = 0; index < ARMOR_SLOTS.length; index++) {
            int slotX = 5 + index * 22;
            ItemStack armor = client.player == null
                ? ItemStack.EMPTY
                : client.player.getItemBySlot(ARMOR_SLOTS[index]);
            graphics.fill(slotX - 1, 2, slotX + 17, 20, HudLayout.trackColor());
            if (!armor.isEmpty()) {
                graphics.item(armor, slotX, 3);
                if (armor.isDamageableItem()) {
                    float durability = Math.max(0.0F, (float) (armor.getMaxDamage() - armor.getDamageValue())
                        / armor.getMaxDamage());
                    int barColor = durability > 0.5F ? 0xFF65D99B : durability > 0.2F ? 0xFFFFC65E : 0xFFFF6574;
                    graphics.fill(slotX, 23, slotX + 18, 27, HudLayout.trackColor());
                    graphics.fill(slotX, 23, slotX + Math.round(18 * durability), 27, barColor);
                } else {
                    graphics.fill(slotX, 23, slotX + 18, 27, 0xFF8998A6);
                }
            }
        }
        graphics.pose().popMatrix();
    }

    private void drawKeystrokes(GuiGraphicsExtractor graphics, Minecraft client, int drawX, int drawY) {
        float elementScale = this.scale[KEYS_ELEMENT];
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        long window = client.getWindow().handle();
        this.key(graphics, 18, 0, 16, 16, "W", this.down(window, GLFW.GLFW_KEY_W));
        this.key(graphics, 0, 18, 16, 16, "A", this.down(window, GLFW.GLFW_KEY_A));
        this.key(graphics, 18, 18, 16, 16, "S", this.down(window, GLFW.GLFW_KEY_S));
        this.key(graphics, 36, 18, 16, 16, "D", this.down(window, GLFW.GLFW_KEY_D));
        this.key(graphics, 0, 36, 52, 14, "SPACE", this.down(window, GLFW.GLFW_KEY_SPACE));
        boolean sprint = this.down(window, GLFW.GLFW_KEY_LEFT_CONTROL)
            || (client.player != null && client.player.isSprinting());
        this.key(graphics, 0, 52, 16, 16, "R", sprint);
        this.key(graphics, 18, 52, 16, 16, "L",
            GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS);
        this.key(graphics, 36, 52, 16, 16, "M",
            GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS);
        graphics.pose().popMatrix();
    }

    private void key(GuiGraphicsExtractor graphics, int x, int y, int width, int height, String label, boolean pressed) {
        HudLayout.plate(graphics, x, y, width, height, pressed ? 0xFF73DEC9 : 0xFF5C7183);
        if (pressed) {
            graphics.fill(x, y, x + width, y + height,
                ClickGuiScreen.isHackerStyleSelected() ? 0x663DFF78 : 0x6673DEC9);
        }
        int text = HudLayout.textColor() == 0xFF1D1D1D ? 0xFF1D1D1D : pressed ? 0xFFF7FFFC : HudLayout.textColor();
        graphics.centeredText(Minecraft.getInstance().font, label, x + width / 2, y + (height - 8) / 2, text);
    }

    private boolean down(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    private void drawPotions(GuiGraphicsExtractor graphics, Minecraft client, boolean preview, int drawX, int drawY) {
        float elementScale = this.scale[POTIONS];
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        int width = this.getElementWidth(client, POTIONS);
        int height = this.getElementHeight(client, POTIONS);
        this.drawPlate(graphics, width, height, POTIONS);
        if (this.cachedEffects.isEmpty()) {
            graphics.text(client.font, "NO EFFECTS", HudLayout.PAD, 6, HudLayout.textColor(), false);
        } else {
            int row = 0;
            for (MobEffectInstance effect : this.cachedEffects) {
                int y = 4 + row * 20;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), 4, y + 2, 12, 12);
                String time = effect.isInfiniteDuration() ? "∞" : this.formatDuration(effect.getDuration());
                String name = this.effectName(effect);
                int timeWidth = client.font.width(time);
                graphics.text(client.font, name, 20, y + 4, HudLayout.textColor(), false);
                graphics.text(client.font, time, width - HudLayout.PAD - timeWidth, y + 4,
                    ClickGuiScreen.isHackerStyleSelected() ? 0xFF3DFF78 : 0xFF86E2CC, false);
                row++;
            }
        }
        graphics.pose().popMatrix();
    }

    private void drawActiveModules(GuiGraphicsExtractor graphics, Minecraft client, int drawX, int drawY) {
        float elementScale = this.scale[MODULES];
        int width = this.getElementWidth(client, MODULES);
        int height = this.getElementHeight(client, MODULES);
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        HudLayout.titledPlate(graphics, client.font, 0, 0, width, height, "ACTIVE", this.colorFor(MODULES));
        for (int row = 0; row < this.cachedModules.size(); row++) {
            String name = cachedModules.get(row);
            ModuleRow motion = moduleRows.get(name);
            float shown = motion==null ? 1 : motion.shown;
            if (shown<.025f) continue;
            int color = (HudLayout.textColor() & 0xffffff) | (Math.round(255*shown)<<24);
            HudLayout.line(graphics, client.font, name, Math.round(-5*(1-shown)), 0, row, color);
        }
        graphics.pose().popMatrix();
    }

    private void rebuildModuleNames() {
        this.cachedModules.clear();
        boolean animate = com.example.examplemod.client.ClientPreferences.anim("fade");
        float dt = HudLayout.deltaSeconds();
        for (Module module : ModuleManager.MODULES) {
            if (module==this) continue;
            String name = module.getName();
            boolean on = module.isEnabled();
            ModuleRow row = moduleRows.get(name);
            if (row==null) {
                if (!on) continue;
                row = new ModuleRow();
                moduleRows.put(name,row);
            }
            float target = on ? 1 : 0;
            row.shown = animate ? com.example.examplemod.client.GuiMotion.damp(row.shown,target,dt,.064f) : target;
            if (!on && row.shown<.025f) moduleRows.remove(name);
            else this.cachedModules.add(name);
        }
        if (this.cachedModules.isEmpty()) {
            this.cachedModules.add("NONE");
        }
    }

    private void drawLines(GuiGraphicsExtractor graphics, Minecraft client, int element, String title,
                           List<String> lines, int accentRow, int drawX, int drawY) {
        float elementScale = this.scale[element];
        int width = this.getElementWidth(client, element);
        int height = this.getElementHeight(client, element);
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        HudLayout.titledPlate(graphics, client.font, 0, 0, width, height, title, this.colorFor(element));
        for (int row = 0; row < lines.size(); row++) {
            int color = row == accentRow ? HudLayout.accentColor() : HudLayout.textColor();
            HudLayout.line(graphics, client.font, lines.get(row), 0, 0, row, color);
        }
        graphics.pose().popMatrix();
    }

    private int lineWidth(Minecraft client, String title, List<String> lines) {
        int width = HudLayout.panelWidth(client.font.width(title));
        for (int index = 0; index < lines.size(); index++) {
            width = Math.max(width, HudLayout.panelWidth(client.font.width(lines.get(index))));
        }
        return width;
    }

    private void rebuildMacroLines() {
        this.cachedMacros.clear();
        com.example.examplemod.client.macro.SavedMacro macro = com.example.examplemod.client.macro.MacroLibrary.selected();
        if (macro == null || macro.keyCode == GLFW.GLFW_KEY_UNKNOWN) {
            this.cachedMacros.add("SELECT A BOUND MACRO");
            return;
        }
        if (macro.steps.isEmpty()) {
            this.cachedMacros.add("NO STEPS");
            return;
        }
        for (int index = 0; index < macro.steps.size(); index++) {
            com.example.examplemod.client.macro.MacroStep step = macro.steps.get(index);
            com.example.examplemod.client.macro.MacroKind kind = com.example.examplemod.client.macro.MacroKind.from(step.type);
            String summary = kind == null ? step.type : kind.summary(step);
            this.cachedMacros.add((index + 1) + "  " + summary);
        }
    }

    private int macroAccent() {
        com.example.examplemod.client.macro.SavedMacro macro = com.example.examplemod.client.macro.MacroLibrary.selected();
        int step = com.example.examplemod.client.macro.MacroRunner.stepIndex(macro);
        return step < 0 ? -1 : step;
    }

    private void rebuildHotkeyLines() {
        this.cachedHotkeys.clear();
        for (Module module : ModuleManager.MODULES) {
            if (module.getKeyCode() == GLFW.GLFW_KEY_UNKNOWN) {
                continue;
            }
            this.cachedHotkeys.add(module.getName() + "  " + module.getKeyName());
        }
        if (this.cachedHotkeys.isEmpty()) {
            this.cachedHotkeys.add("NONE");
        }
    }

    private void rebuildEffects(Minecraft client) {
        this.cachedEffects.clear();
        if (client.player == null) {
            return;
        }
        for (MobEffectInstance effect : client.player.getActiveEffects()) {
            if (effect.showIcon()) {
                this.cachedEffects.add(effect);
            }
        }
    }

    private int potionWidth(Minecraft client) {
        int width = HudLayout.panelWidth(client.font.width("NO EFFECTS"));
        for (int index = 0; index < this.cachedEffects.size(); index++) {
            MobEffectInstance effect = this.cachedEffects.get(index);
            String time = effect.isInfiniteDuration() ? "∞" : this.formatDuration(effect.getDuration());
            int row = 20 + client.font.width(this.effectName(effect)) + 10 + client.font.width(time) + HudLayout.PAD;
            width = Math.max(width, row);
        }
        return width;
    }

    private String effectName(MobEffectInstance effect) {
        String name = Component.translatable(effect.getDescriptionId()).getString();
        if (effect.getAmplifier() > 0) {
            name = name + " " + (effect.getAmplifier() + 1);
        }
        return name;
    }

    private String formatDuration(int ticks) {
        int seconds = Math.max(0, ticks / 20);
        int minutes = seconds / 60;
        int rem = seconds % 60;
        return minutes + ":" + (rem < 10 ? DURATION_PAD[rem] : Integer.toString(rem));
    }

    private String elementText(Minecraft client, int element) {
        if (this.cachedText[element] != null && this.cacheFrame == HudLayout.frame()) {
            return this.cachedText[element];
        }
        String text = this.getElementText(client, element);
        this.cachedText[element] = text;
        this.cachedTextWidth[element] = client.font.width(text);
        return text;
    }

    private int textWidth(Minecraft client, int element) {
        this.elementText(client, element);
        return this.cachedTextWidth[element];
    }

    private void drawCrosshair(GuiGraphicsExtractor graphics, Minecraft client) {
        int centerX = client.getWindow().getGuiScaledWidth() / 2;
        int centerY = client.getWindow().getGuiScaledHeight() / 2;
        int spread = com.example.examplemod.client.MotionHud.spread(client);
        if (this.crosshairDrawn) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(centerX, centerY);
            graphics.pose().scale(1 + spread * .045f);
            this.drawPaintedCrosshair(graphics, 0, 0);
            graphics.pose().popMatrix();
            this.drawAttackReload(graphics, client, centerX, centerY, 7, 2);
            return;
        }
        int size = this.crosshairSize + (this.crosshairShape == 0 ? 0 : spread);
        int gap = this.crosshairGap + spread;
        int color = this.crosshairColor;
        if (this.crosshairOutline) {
            this.drawCrosshairShape(graphics, centerX, centerY, size + 1, gap, 0xFF000000, true);
        }
        this.drawCrosshairShape(graphics, centerX, centerY, size, gap, color, false);
        this.drawAttackReload(graphics, client, centerX, centerY, size, gap);
    }

    /** A short bar under the crosshair that fills as the weapon swing recharges. */
    private void drawAttackReload(GuiGraphicsExtractor graphics, Minecraft client, int centerX, int centerY,
                                  int size, int gap) {
        if (client.player == null) {
            return;
        }
        float charge = Math.max(0.0F, Math.min(1.0F, client.player.getAttackStrengthScale(0.0F)));
        int width = Math.max(16, (size + gap) * 2);
        int height = 3;
        int x = centerX - width / 2;
        int y = centerY + size + gap + 3;
        graphics.fill(x, y, x + width, y + height, 0xC0141C24);
        int filled = Math.round(width * charge);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + height, ClickGuiScreen.styleAccent());
        }
        graphics.outline(x, y, width, height, 0xFF5C7183);
    }

    private void drawPaintedCrosshair(GuiGraphicsExtractor graphics, int centerX, int centerY) {
        int scale = this.crosshairPixelScale;
        int origin = CROSSHAIR_GRID / 2;
        for (int y = 0; y < CROSSHAIR_GRID; y++) {
            for (int x = 0; x < CROSSHAIR_GRID; x++) {
                int color = this.crosshairPixels[y * CROSSHAIR_GRID + x];
                if ((color >>> 24) == 0) {
                    continue;
                }
                int left = centerX + (x - origin) * scale;
                int top = centerY + (y - origin) * scale;
                graphics.fill(left, top, left + scale, top + scale, color | 0xFF000000);
            }
        }
    }

    private void drawCrosshairShape(GuiGraphicsExtractor graphics, int centerX, int centerY, int size, int gap,
                                    int color, boolean outline) {
        int thickness = outline ? 3 : 1;
        int offset = thickness / 2;
        switch (this.crosshairShape) {
            case 1 -> graphics.fill(centerX - size / 2, centerY - size / 2, centerX + size / 2 + 1, centerY + size / 2 + 1, color);
            case 2 -> {
                int radius = Math.max(2, size);
                for (int y = -radius; y <= radius; y++) {
                    for (int x = -radius; x <= radius; x++) {
                        int dist = x * x + y * y;
                        if (dist <= radius * radius && dist >= (radius - thickness) * (radius - thickness)) {
                            graphics.fill(centerX + x, centerY + y, centerX + x + 1, centerY + y + 1, color);
                        }
                    }
                }
            }
            case 3 -> graphics.outline(centerX - size, centerY - size, size * 2, size * 2, color);
            default -> {
                graphics.fill(centerX - offset, centerY - size - gap, centerX - offset + thickness, centerY - gap, color);
                graphics.fill(centerX - offset, centerY + gap, centerX - offset + thickness, centerY + gap + size, color);
                graphics.fill(centerX - size - gap, centerY - offset, centerX - gap, centerY - offset + thickness, color);
                graphics.fill(centerX + gap, centerY - offset, centerX + gap + size, centerY - offset + thickness, color);
            }
        }
    }

    private void drawPlate(GuiGraphicsExtractor graphics, int width, int height, int element) {
        HudLayout.plate(graphics, 0, 0, width, height, this.colorFor(element));
    }

    public void saveSettings() {
        Path file = this.settingsFile();
        Properties settings = this.readSettings();
        for (int element = 0; element < ELEMENT_COUNT; element++) {
            settings.setProperty("hud." + KEYS[element] + ".enabled", Boolean.toString(this.elementEnabled[element]));
            // Unplaced elements keep the seed defaults so reloads still auto-layout.
            int saveX = this.placed[element] ? this.x[element] : DEFAULT_X[element];
            int saveY = this.placed[element] ? this.y[element] : DEFAULT_Y[element];
            settings.setProperty("hud." + KEYS[element] + ".x", Integer.toString(saveX));
            settings.setProperty("hud." + KEYS[element] + ".y", Integer.toString(saveY));
            settings.setProperty("hud." + KEYS[element] + ".scale", Float.toString(this.scale[element]));
            settings.setProperty("hud." + KEYS[element] + ".placed", Boolean.toString(this.placed[element]));
        }
        settings.setProperty("hud.crosshair.enabled", Boolean.toString(this.crosshairEnabled));
        settings.setProperty("hud.crosshair.shape", Integer.toString(this.crosshairShape));
        settings.setProperty("hud.crosshair.size", Integer.toString(this.crosshairSize));
        settings.setProperty("hud.crosshair.gap", Integer.toString(this.crosshairGap));
        settings.setProperty("hud.crosshair.color", Integer.toHexString(this.crosshairColor));
        settings.setProperty("hud.crosshair.outline", Boolean.toString(this.crosshairOutline));
        settings.setProperty("hud.crosshair.drawn", Boolean.toString(this.crosshairDrawn));
        settings.setProperty("hud.crosshair.pixelScale", Integer.toString(this.crosshairPixelScale));
        settings.setProperty("hud.crosshair.pixels", this.packPixels());
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                settings.store(output, "Lon settings");
            }
        } catch (IOException e) {
            // Keep live HUD settings available if config files cannot be written.
            ExampleMod.LOGGER.warn("Failed to save HUD settings to {}", file, e);
        }
    }

    private String rotationText(Minecraft client) {
        if (client.player == null) {
            this.rotationYaw = Integer.MIN_VALUE;
            this.rotationCache = "YAW --  PITCH --";
            return this.rotationCache;
        }
        int yaw = Math.round(net.minecraft.util.Mth.wrapDegrees(client.player.getYRot()));
        int pitch = Math.round(client.player.getXRot());
        if (yaw == this.rotationYaw && pitch == this.rotationPitch && !this.rotationCache.isEmpty()) {
            return this.rotationCache;
        }
        this.rotationYaw = yaw;
        this.rotationPitch = pitch;
        this.rotationCache = "YAW " + yaw + "  PITCH " + pitch;
        return this.rotationCache;
    }

    private void drawCompass(GuiGraphicsExtractor graphics, Minecraft client, int drawX, int drawY) {
        float elementScale = this.scale[COMPASS];
        int width = 148;
        int height = 28;
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, COMPASS);
        float yaw = client.player == null ? 0.0F : net.minecraft.util.Mth.wrapDegrees(client.player.getYRot());
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        float[] angles = {0.0F, 45.0F, 90.0F, 135.0F, 180.0F, -135.0F, -90.0F, -45.0F};
        int center = width / 2;
        for (int index = 0; index < names.length; index++) {
            float delta = net.minecraft.util.Mth.wrapDegrees(angles[index] - yaw);
            int mark = center + Math.round(delta * 1.15F);
            if (mark < 8 || mark > width - 8) {
                continue;
            }
            int ink = names[index].length() == 1 ? HudLayout.accentColor() : HudLayout.textColor();
            graphics.text(client.font, names[index], mark - client.font.width(names[index]) / 2, 10, ink, false);
        }
        graphics.fill(center, 4, center + 1, 8, HudLayout.accentColor());
        graphics.pose().popMatrix();
    }

    private void drawInventory(GuiGraphicsExtractor graphics, Minecraft client, boolean preview, int drawX, int drawY) {
        float elementScale = this.scale[INVENTORY];
        int width = this.getElementWidth(client, INVENTORY);
        int height = this.getElementHeight(client, INVENTORY);
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        HudLayout.titledPlate(graphics, client.font, 0, 0, width, height, "INVENTORY", this.colorFor(INVENTORY));

        for (int slot = 0; slot < 27; slot++) {
            int column = slot % 9;
            int row = slot / 9;
            int slotX = 5 + column * 20;
            int slotY = 18 + row * 20;
            graphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0x70414E5A);
            graphics.outline(slotX, slotY, 18, 18, 0x66596B79);
            if (client.player != null) {
                ItemStack stack = client.player.getInventory().getItem(slot + 9);
                if (!stack.isEmpty()) {
                    graphics.item(stack, slotX + 1, slotY + 1);
                    graphics.itemDecorations(client.font, stack, slotX + 1, slotY + 1);
                }
            }
        }
        graphics.pose().popMatrix();
    }

    private String getElementText(Minecraft client, int element) {
        return switch (element) {
            case PING -> LABELS[PING] + "  " + this.getPing(client);
            case TPS -> this.tpsText();
            case ARMOR -> LABELS[ARMOR] + "  " + this.getArmorDurability(client);
            case FPS -> LABELS[FPS] + "  " + client.getFps();
            case FOOD -> ModuleManager.APPLE_SKIN.getHudText(client, true);
            case SLOT -> SlotHint.text(client);
            case ROTATION -> this.rotationText(client);
            default -> "";
        };
    }

    private String tpsText() {
        int bucket = (int) Math.round(this.measuredTps * 10.0);
        if (bucket == this.tpsBucket && this.tpsCache != null) {
            return this.tpsCache;
        }
        this.tpsBucket = bucket;
        int whole = bucket / 10;
        int frac = Math.floorMod(bucket, 10);
        this.tpsCache = LABELS[TPS] + "  " + whole + "." + frac;
        return this.tpsCache;
    }

    private String getPing(Minecraft client) {
        if (client.player == null || client.getConnection() == null) {
            return "-- ms";
        }
        var playerInfo = client.getConnection().getPlayerInfo(client.player.getUUID());
        return playerInfo == null ? "-- ms" : playerInfo.getLatency() + " ms";
    }

    private String getArmorDurability(Minecraft client) {
        if (client.player == null) {
            return "-- / -- / -- / --";
        }
        this.armorBuilder.setLength(0);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!this.armorBuilder.isEmpty()) {
                this.armorBuilder.append(" / ");
            }
            ItemStack armor = client.player.getItemBySlot(slot);
            if (armor.isEmpty() || !armor.isDamageableItem()) {
                this.armorBuilder.append("--");
            } else {
                int remaining = armor.getMaxDamage() - armor.getDamageValue();
                this.armorBuilder.append(Math.max(0, remaining * 100 / armor.getMaxDamage())).append('%');
            }
        }
        return this.armorBuilder.toString();
    }

    private int colorFor(int element) {
        return switch (element) {
            case PING -> 0xFF79D7F2;
            case TPS -> 0xFF77E0BD;
            case ARMOR -> 0xFFFFC875;
            case FPS -> 0xFFB7A0FF;
            case FOOD -> 0xFFB9DD77;
            case KEYS_ELEMENT -> 0xFF73DEC9;
            case POTIONS -> 0xFFD98BFF;
            case MODULES -> 0xFF7DFFC3;
            case SLOT -> 0xFF73DDEC;
            case REACH -> 0xFF73DDEC;
            case MACRO -> 0xFF7DFFC3;
            case HOTKEYS -> 0xFFFFC875;
            case ROTATION -> 0xFF79D7F2;
            case COMPASS -> 0xFFE0CD88;
            case INVENTORY -> 0xFF8FE2E7;
            case REGION -> 0xFFE7C07A;
            default -> 0xFFFFFFFF;
        };
    }

    private String packPixels() {
        StringBuilder packed = new StringBuilder(this.crosshairPixels.length * 8);
        for (int color : this.crosshairPixels) {
            packed.append(String.format(java.util.Locale.ROOT, "%08X", color));
        }
        return packed.toString();
    }

    private void unpackPixels(String packed) {
        java.util.Arrays.fill(this.crosshairPixels, 0);
        if (packed == null || packed.length() != this.crosshairPixels.length * 8) {
            return;
        }
        for (int index = 0; index < this.crosshairPixels.length; index++) {
            try {
                this.crosshairPixels[index] = (int) Long.parseLong(packed.substring(index * 8, index * 8 + 8), 16);
            } catch (NumberFormatException ignored) {
                this.crosshairPixels[index] = 0;
            }
        }
    }

    private void loadSettings() {
        Properties settings = this.readSettings();
        for (int element = 0; element < ELEMENT_COUNT; element++) {
            String key = "hud." + KEYS[element] + ".";
            // Lean defaults: stats + modules stay on; bulky panels stay opt-in so the HUD stays clear.
            String enabledDefault = switch (element) {
                case PING, TPS, FPS, ARMOR, FOOD, MODULES, ROTATION -> "true";
                default -> "false";
            };
            this.elementEnabled[element] = Boolean.parseBoolean(settings.getProperty(key + "enabled", enabledDefault));
            boolean hadX = settings.getProperty(key + "x") != null;
            boolean hadY = settings.getProperty(key + "y") != null;
            this.x[element] = this.parseInt(settings.getProperty(key + "x"), DEFAULT_X[element], 0, 10000);
            this.y[element] = this.parseInt(settings.getProperty(key + "y"), DEFAULT_Y[element], 0, 10000);
            String placedFlag = settings.getProperty(key + "placed");
            if (placedFlag != null) {
                this.placed[element] = Boolean.parseBoolean(placedFlag);
            } else if (!hadX || !hadY) {
                this.placed[element] = false;
            } else {
                // Legacy save: stay auto-anchored when still on the old or new seed.
                this.placed[element] = !(this.x[element] == DEFAULT_X[element] && this.y[element] == DEFAULT_Y[element])
                    && !(this.x[element] == LEGACY_X[element] && this.y[element] == LEGACY_Y[element]);
            }
            if (!this.placed[element]) {
                this.x[element] = DEFAULT_X[element];
                this.y[element] = DEFAULT_Y[element];
            }
            try {
                this.setElementScale(element, Float.parseFloat(settings.getProperty(key + "scale", "1.0")));
            } catch (NumberFormatException ignored) {
                this.scale[element] = 1.0F;
            }
        }
        this.crosshairEnabled = this.readBool(settings, "hud.crosshair.enabled", true);
        this.crosshairShape = this.parseInt(settings.getProperty("hud.crosshair.shape"), 0, 0, CROSSHAIR_SHAPES.length - 1);
        this.crosshairSize = this.parseInt(settings.getProperty("hud.crosshair.size"), 6, 2, 16);
        this.crosshairGap = this.parseInt(settings.getProperty("hud.crosshair.gap"), 2, 0, 10);
        this.crosshairColor = this.parseColor(settings.getProperty("hud.crosshair.color"), 0xFFFFFFFF);
        this.crosshairOutline = this.readBool(settings, "hud.crosshair.outline", true);
        this.crosshairPixelScale = this.parseInt(settings.getProperty("hud.crosshair.pixelScale"), 1, 1, 4);
        this.unpackPixels(settings.getProperty("hud.crosshair.pixels"));
        this.crosshairDrawn = this.readBool(settings, "hud.crosshair.drawn", false) && this.hasDrawnPixel();
    }

    private boolean readBool(Properties settings, String key, boolean fallback) {
        String value = settings.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private int parseColor(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return 0xFF000000 | (int) Long.parseLong(value, 16);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private void drawRegion(GuiGraphicsExtractor graphics, Minecraft client, int drawX, int drawY, float elementScale) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        RegionMapHud.draw(graphics, client.font, client, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        graphics.pose().popMatrix();
    }

    private Properties readSettings() {
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(this.settingsFile())) {
            settings.load(input);
        } catch (IOException ignored) {
            // Missing settings use the module defaults.
        }
        return settings;
    }

    private int parseInt(String value, int fallback, int minimum, int maximum) {
        try {
            return Math.max(minimum, Math.min(maximum, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    public Path hudConfigFile() {
        return this.settingsFile();
    }

    public void reloadFromDisk() {
        this.loadSettings();
    }

    private Path settingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon.properties");
    }

    private static VisualHudWidgets.Widget widget(int element) {
        return switch (element) {
            case VITALS -> ModuleManager.VITALS;
            case SESSION_CLOCK -> ModuleManager.SESSION_CLOCK;
            case ITEM_COUNTER -> ModuleManager.ITEM_COUNTER;
            default -> null;
        };
    }
}
