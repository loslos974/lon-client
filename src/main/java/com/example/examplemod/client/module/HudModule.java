package com.example.examplemod.client.module;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ClickGuiScreen;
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
import java.util.Deque;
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
    public static final int ELEMENT_COUNT = 18;
    public static final String[] CROSSHAIR_SHAPES = {"CROSS", "DOT", "CIRCLE", "SQUARE"};

    private static final String[] KEYS = {"ping", "tps", "armor", "fps", "food", "keys", "potions", "modules", "slot", "reach", "macro", "hotkeys", "rotation", "compass", "inventory", "region", "vitals", "session_clock"};
    private static final String[] LABELS = {"PING", "TPS", "ARMOR", "FPS", "FOOD", "KEYS", "POTIONS", "MODULES", "SLOT", "REACH", "MACRO", "HOTKEYS", "ROTATION", "COMPASS", "INVENTORY", "REGION MAP", "VITALS", "SESSION CLOCK"};
    private static final int[] DEFAULT_X = {12, 12, 12, 12, 430, 12, 12, 220, 12, 12, 220, 220, 360, 360, 320, 12, 12, 12};
    private static final int[] DEFAULT_Y = {12, 39, 66, 108, 390, 150, 230, 12, 280, 336, 120, 210, 12, 40, 230, 12, 200, 12};
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private final boolean[] elementEnabled = new boolean[ELEMENT_COUNT];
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
    }

    public void setElementScale(int element, float scale) {
        this.scale[element] = Float.isFinite(scale) ? Math.max(0.65F, Math.min(2.5F, scale)) : 1.0F;
    }

    public int getElementWidth(Minecraft client, int element) {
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
            int width = client.font.width("ACTIVE") + 16;
            for (String name : this.activeModuleNames()) {
                width = Math.max(width, client.font.width(name) + 16);
            }
            return width;
        }
        if (element == MACRO) {
            return this.lineWidth(client, "MACRO", this.macroLines());
        }
        if (element == HOTKEYS) {
            return this.lineWidth(client, "HOTKEYS", this.hotkeyLines());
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
        return client.font.width(this.getElementText(client, element)) + 16;
    }

    public int getElementHeight(Minecraft client, int element) {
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
            int effects = Math.max(1, this.visibleEffects(client).size());
            return 8 + effects * 20;
        }
        if (element == REACH) {
            return ReachDisplayModule.HEIGHT;
        }
        if (element == MODULES) {
            return 16 + this.activeModuleNames().size() * 11;
        }
        if (element == MACRO) {
            return 16 + this.macroLines().size() * 11;
        }
        if (element == HOTKEYS) {
            return 16 + this.hotkeyLines().size() * 11;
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
        return client.font.lineHeight + 10;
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
        if (client.gui.screen() == null) {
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
        }
        if (this.elementEnabled[REACH] && client.gui.screen() == null) {
            this.drawElement(graphics, client, REACH, false);
        }
        if (!this.isEnabled()) {
            if (client.gui.screen() == null) {
                com.example.examplemod.client.Notice.renderBanners(graphics);
            }
            return;
        }
        for (int element = 0; element < VITALS; element++) {
            if (element == SLOT || element == REACH || element == REGION) {
                continue;
            }
            if (this.elementEnabled[element]) {
                this.drawElement(graphics, client, element, false);
            }
        }
        if (this.crosshairEnabled && client.gui.screen() == null && this.crosshairAllowed(client)) {
            this.drawCrosshair(graphics, client);
        }
        if (client.gui.screen() == null) {
            com.example.examplemod.client.Notice.renderBanners(graphics);
        }
    }

    private boolean crosshairAllowed(Minecraft client) {
        if (client.options.getCameraType() != net.minecraft.client.CameraType.FIRST_PERSON) {
            return false;
        }
        return !ModuleManager.FREE_LOOK.isCameraOverrideActive();
    }

    public void drawElement(GuiGraphicsExtractor graphics, Minecraft client, int element, boolean preview) {
        VisualHudWidgets.Widget widget = widget(element);
        if (widget != null) {
            float widgetScale = this.scale[element];
            int boundedX = Math.min(this.x[element], Math.max(0, graphics.guiWidth() - Math.round(widget.width * widgetScale)));
            int boundedY = Math.min(this.y[element], Math.max(0, graphics.guiHeight() - Math.round(widget.height * widgetScale)));
            graphics.pose().pushMatrix();
            graphics.pose().translate(boundedX, boundedY);
            graphics.pose().scale(widgetScale, widgetScale);
            widget.draw(graphics, client, preview);
            graphics.pose().popMatrix();
            return;
        }
        if (element == REACH) {
            ModuleManager.REACH.render(graphics, preview);
            return;
        }
        if (element == FOOD) {
            ModuleManager.APPLE_SKIN.drawHudElement(graphics, client, this.x[FOOD], this.y[FOOD],
                this.scale[FOOD], preview);
            return;
        }
        if (element == ARMOR) {
            this.drawArmorElement(graphics, client, preview);
            return;
        }
        if (element == KEYS_ELEMENT) {
            this.drawKeystrokes(graphics, client);
            return;
        }
        if (element == POTIONS) {
            this.drawPotions(graphics, client, preview);
            return;
        }
        if (element == MODULES) {
            this.drawActiveModules(graphics, client);
            return;
        }
        if (element == MACRO) {
            this.drawLines(graphics, client, element, "MACRO", this.macroLines(), this.macroAccent());
            return;
        }
        if (element == HOTKEYS) {
            this.drawLines(graphics, client, element, "HOTKEYS", this.hotkeyLines(), -1);
            return;
        }
        if (element == COMPASS) {
            this.drawCompass(graphics, client);
            return;
        }
        if (element == INVENTORY) {
            this.drawInventory(graphics, client, preview);
            return;
        }
        if (element == REGION) {
            this.drawRegion(graphics, client);
            return;
        }
        String text = this.getElementText(client, element);
        float elementScale = this.scale[element];
        int width = client.font.width(text) + 16;
        int height = this.getElementHeight(client, element);

        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[element], this.y[element]);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, element, preview);
        graphics.text(client.font, text, 8, 5, ClickGuiScreen.hudTextColor(), true);
        graphics.pose().popMatrix();
    }

    private void drawArmorElement(GuiGraphicsExtractor graphics, Minecraft client, boolean preview) {
        float elementScale = this.scale[ARMOR];
        int width = this.getElementWidth(client, ARMOR);
        int height = this.getElementHeight(client, ARMOR);
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[ARMOR], this.y[ARMOR]);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, ARMOR, preview);

        for (int index = 0; index < ARMOR_SLOTS.length; index++) {
            int slotX = 5 + index * 22;
            ItemStack armor = client.player == null
                ? ItemStack.EMPTY
                : client.player.getItemBySlot(ARMOR_SLOTS[index]);
            graphics.fill(slotX - 1, 2, slotX + 17, 20, ClickGuiScreen.hudTextColor() == 0xFF1D1D1D ? 0x18000000 : 0x344E6170);
            if (!armor.isEmpty()) {
                graphics.item(armor, slotX, 3);
                if (armor.isDamageableItem()) {
                    float durability = Math.max(0.0F, (float) (armor.getMaxDamage() - armor.getDamageValue())
                        / armor.getMaxDamage());
                    int barColor = durability > 0.5F ? 0xFF65D99B : durability > 0.2F ? 0xFFFFC65E : 0xFFFF6574;
                    graphics.fill(slotX, 23, slotX + 18, 27, 0xFF26313A);
                    graphics.fill(slotX, 23, slotX + Math.round(18 * durability), 27, barColor);
                } else {
                    graphics.fill(slotX, 23, slotX + 18, 27, 0xFF8998A6);
                }
            }
        }
        graphics.pose().popMatrix();
    }

    private void drawKeystrokes(GuiGraphicsExtractor graphics, Minecraft client) {
        float elementScale = this.scale[KEYS_ELEMENT];
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[KEYS_ELEMENT], this.y[KEYS_ELEMENT]);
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
        ClickGuiScreen.drawStyledPlate(graphics, x, y, width, height, pressed ? 0xFF73DEC9 : 0xFF5C7183);
        if (pressed) {
            graphics.fill(x, y, x + width, y + height,
                ClickGuiScreen.isHackerStyleSelected() ? 0x663DFF78 : 0x6673DEC9);
        }
        int text = ClickGuiScreen.hudTextColor() == 0xFF1D1D1D ? 0xFF1D1D1D : pressed ? 0xFFF7FFFC : ClickGuiScreen.hudTextColor();
        graphics.centeredText(Minecraft.getInstance().font, label, x + width / 2, y + (height - 8) / 2, text);
    }

    private boolean down(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    private void drawPotions(GuiGraphicsExtractor graphics, Minecraft client, boolean preview) {
        float elementScale = this.scale[POTIONS];
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[POTIONS], this.y[POTIONS]);
        graphics.pose().scale(elementScale, elementScale);
        int width = this.getElementWidth(client, POTIONS);
        int height = this.getElementHeight(client, POTIONS);
        this.drawPlate(graphics, width, height, POTIONS, preview);
        java.util.List<MobEffectInstance> effects = this.visibleEffects(client);
        if (effects.isEmpty()) {
            graphics.text(client.font, "NO EFFECTS", 8, 6, ClickGuiScreen.hudTextColor(), false);
        } else {
            int row = 0;
            for (MobEffectInstance effect : effects) {
                int y = 4 + row * 20;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), 4, y + 2, 12, 12);
                String time = effect.isInfiniteDuration() ? "∞" : this.formatDuration(effect.getDuration());
                String name = this.effectName(effect);
                int timeWidth = client.font.width(time);
                graphics.text(client.font, name, 20, y + 4, ClickGuiScreen.hudTextColor(), false);
                graphics.text(client.font, time, width - 8 - timeWidth, y + 4,
                    ClickGuiScreen.isHackerStyleSelected() ? 0xFF3DFF78 : 0xFF86E2CC, false);
                row++;
            }
        }
        graphics.pose().popMatrix();
    }

    private void drawActiveModules(GuiGraphicsExtractor graphics, Minecraft client) {
        float elementScale = this.scale[MODULES];
        int width = this.getElementWidth(client, MODULES);
        int height = this.getElementHeight(client, MODULES);
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[MODULES], this.y[MODULES]);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, MODULES, false);
        graphics.text(client.font, "ACTIVE", 8, 4, ClickGuiScreen.hudTextColor(), true);
        int row = 0;
        for (String name : this.activeModuleNames()) {
            graphics.text(client.font, name, 8, 16 + row * 11, ClickGuiScreen.hudTextColor(), false);
            row++;
        }
        graphics.pose().popMatrix();
    }

    private java.util.List<String> activeModuleNames() {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (Module module : ModuleManager.MODULES) {
            if (module != this && module.isEnabled()) {
                names.add(module.getName());
            }
        }
        if (names.isEmpty()) {
            names.add("NONE");
        }
        return names;
    }

    private void drawLines(GuiGraphicsExtractor graphics, Minecraft client, int element, String title,
                           java.util.List<String> lines, int accentRow) {
        float elementScale = this.scale[element];
        int width = this.getElementWidth(client, element);
        int height = this.getElementHeight(client, element);
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[element], this.y[element]);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, element, false);
        graphics.text(client.font, title, 8, 4, ClickGuiScreen.hudTextColor(), true);
        for (int row = 0; row < lines.size(); row++) {
            int color = row == accentRow ? ClickGuiScreen.styleAccent() : ClickGuiScreen.hudTextColor();
            graphics.text(client.font, lines.get(row), 8, 16 + row * 11, color, false);
        }
        graphics.pose().popMatrix();
    }

    private int lineWidth(Minecraft client, String title, java.util.List<String> lines) {
        int width = client.font.width(title) + 16;
        for (String line : lines) {
            width = Math.max(width, client.font.width(line) + 16);
        }
        return width;
    }

    private java.util.List<String> macroLines() {
        java.util.List<String> lines = new java.util.ArrayList<>();
        com.example.examplemod.client.macro.SavedMacro macro = com.example.examplemod.client.macro.MacroLibrary.selected();
        if (macro == null || macro.keyCode == GLFW.GLFW_KEY_UNKNOWN) {
            lines.add("SELECT A BOUND MACRO");
            return lines;
        }
        if (macro.steps.isEmpty()) {
            lines.add("NO STEPS");
            return lines;
        }
        for (int index = 0; index < macro.steps.size(); index++) {
            com.example.examplemod.client.macro.MacroStep step = macro.steps.get(index);
            com.example.examplemod.client.macro.MacroKind kind = com.example.examplemod.client.macro.MacroKind.from(step.type);
            String summary = kind == null ? step.type : kind.summary(step);
            lines.add((index + 1) + "  " + summary);
        }
        return lines;
    }

    private int macroAccent() {
        com.example.examplemod.client.macro.SavedMacro macro = com.example.examplemod.client.macro.MacroLibrary.selected();
        int step = com.example.examplemod.client.macro.MacroRunner.stepIndex(macro);
        return step < 0 ? -1 : step;
    }

    private java.util.List<String> hotkeyLines() {
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (Module module : ModuleManager.MODULES) {
            if (module.getKeyCode() == GLFW.GLFW_KEY_UNKNOWN) {
                continue;
            }
            lines.add(module.getName() + "  " + module.getKeyName());
        }
        if (lines.isEmpty()) {
            lines.add("NONE");
        }
        return lines;
    }

    private int potionWidth(Minecraft client) {
        int width = client.font.width("NO EFFECTS") + 16;
        for (MobEffectInstance effect : this.visibleEffects(client)) {
            String time = effect.isInfiniteDuration() ? "∞" : this.formatDuration(effect.getDuration());
            int row = 20 + client.font.width(this.effectName(effect)) + 10 + client.font.width(time) + 8;
            width = Math.max(width, row);
        }
        return width;
    }

    private java.util.List<MobEffectInstance> visibleEffects(Minecraft client) {
        java.util.List<MobEffectInstance> effects = new java.util.ArrayList<>();
        if (client.player == null) {
            return effects;
        }
        for (MobEffectInstance effect : client.player.getActiveEffects()) {
            if (effect.showIcon()) {
                effects.add(effect);
            }
        }
        return effects;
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
        return seconds / 60 + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
    }

    private void drawCrosshair(GuiGraphicsExtractor graphics, Minecraft client) {
        int centerX = client.getWindow().getGuiScaledWidth() / 2;
        int centerY = client.getWindow().getGuiScaledHeight() / 2;
        if (this.crosshairDrawn) {
            this.drawPaintedCrosshair(graphics, centerX, centerY);
            this.drawAttackReload(graphics, client, centerX, centerY, 7, 2);
            return;
        }
        int size = this.crosshairSize;
        int gap = this.crosshairGap;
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

    private void drawPlate(GuiGraphicsExtractor graphics, int width, int height, int element, boolean preview) {
        ClickGuiScreen.drawStyledPlate(graphics, 0, 0, width, height, this.colorFor(element));
    }

    public void saveSettings() {
        Path file = this.settingsFile();
        Properties settings = this.readSettings();
        for (int element = 0; element < ELEMENT_COUNT; element++) {
            settings.setProperty("hud." + KEYS[element] + ".enabled", Boolean.toString(this.elementEnabled[element]));
            settings.setProperty("hud." + KEYS[element] + ".x", Integer.toString(this.x[element]));
            settings.setProperty("hud." + KEYS[element] + ".y", Integer.toString(this.y[element]));
            settings.setProperty("hud." + KEYS[element] + ".scale", Float.toString(this.scale[element]));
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
                settings.store(output, "Triple T Client settings");
            }
        } catch (IOException e) {
            // Keep live HUD settings available if config files cannot be written.
            ExampleMod.LOGGER.warn("Failed to save HUD settings to {}", file, e);
        }
    }

    private String rotationText(Minecraft client) {
        if (client.player == null) {
            return "YAW --  PITCH --";
        }
        float yaw = net.minecraft.util.Mth.wrapDegrees(client.player.getYRot());
        float pitch = client.player.getXRot();
        return String.format(java.util.Locale.ROOT, "YAW %.0f  PITCH %.0f", yaw, pitch);
    }

    private void drawCompass(GuiGraphicsExtractor graphics, Minecraft client) {
        float elementScale = this.scale[COMPASS];
        int width = 148;
        int height = 28;
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[COMPASS], this.y[COMPASS]);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, COMPASS, false);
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
            int ink = names[index].length() == 1 ? ClickGuiScreen.styleAccent() : ClickGuiScreen.hudTextColor();
            graphics.text(client.font, names[index], mark - client.font.width(names[index]) / 2, 10, ink, false);
        }
        graphics.fill(center, 4, center + 1, 8, ClickGuiScreen.styleAccent());
        graphics.pose().popMatrix();
    }

    private void drawInventory(GuiGraphicsExtractor graphics, Minecraft client, boolean preview) {
        float elementScale = this.scale[INVENTORY];
        int width = this.getElementWidth(client, INVENTORY);
        int height = this.getElementHeight(client, INVENTORY);
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x[INVENTORY], this.y[INVENTORY]);
        graphics.pose().scale(elementScale, elementScale);
        this.drawPlate(graphics, width, height, INVENTORY, preview);
        graphics.text(client.font, "INVENTORY", 6, 4, ClickGuiScreen.hudTextColor(), true);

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
            case TPS -> LABELS[TPS] + "  " + String.format(java.util.Locale.ROOT, "%.1f", this.measuredTps);
            case ARMOR -> LABELS[ARMOR] + "  " + this.getArmorDurability(client);
            case FPS -> LABELS[FPS] + "  " + client.getFps();
            case FOOD -> ModuleManager.APPLE_SKIN.getHudText(client, true);
            case SLOT -> SlotHint.text(client);
            case ROTATION -> this.rotationText(client);
            default -> "";
        };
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
        StringBuilder result = new StringBuilder();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!result.isEmpty()) {
                result.append(" / ");
            }
            ItemStack armor = client.player.getItemBySlot(slot);
            if (armor.isEmpty() || !armor.isDamageableItem()) {
                result.append("--");
            } else {
                int remaining = armor.getMaxDamage() - armor.getDamageValue();
                result.append(Math.max(0, remaining * 100 / armor.getMaxDamage())).append('%');
            }
        }
        return result.toString();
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
            String enabledDefault = element == REACH || element >= REGION ? "false" : "true";
            this.elementEnabled[element] = Boolean.parseBoolean(settings.getProperty(key + "enabled", enabledDefault));
            this.x[element] = this.parseInt(settings.getProperty(key + "x"), this.defaultX(element), 0, 10000);
            this.y[element] = this.parseInt(settings.getProperty(key + "y"), this.defaultY(element), 0, 10000);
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

    private void drawRegion(GuiGraphicsExtractor graphics, Minecraft client) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float elementScale = this.displayScale(client, REGION, width, height);
        int drawX = Math.min(this.x[REGION], Math.max(0, width - Math.round(RegionMapHud.width(client.font) * elementScale)));
        int drawY = Math.min(this.y[REGION], Math.max(0, height - Math.round(RegionMapHud.height(client.font) * elementScale)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(elementScale, elementScale);
        RegionMapHud.draw(graphics, client.font, client, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        graphics.pose().popMatrix();
    }

    private int defaultX(int element) {
        if (element == VITALS || element == SESSION_CLOCK) {
            Minecraft client = Minecraft.getInstance();
            return client.getWindow() == null ? DEFAULT_X[element]
                : Math.max(8, client.getWindow().getGuiScaledWidth() / 2 - 54);
        }
        if (element == REGION) {
            Minecraft client = Minecraft.getInstance();
            int screen = client.getWindow() == null ? 854 : client.getWindow().getGuiScaledWidth();
            return Math.max(8, screen - RegionMapHud.width(client.font) - 8);
        }
        if (element == FOOD) {
            Minecraft client = Minecraft.getInstance();
            return client.getWindow() == null ? DEFAULT_X[element] : client.getWindow().getGuiScaledWidth() / 2 + 93;
        }
        return DEFAULT_X[element];
    }

    private int defaultY(int element) {
        if (element == VITALS) {
            Minecraft client = Minecraft.getInstance();
            return client.getWindow() == null ? DEFAULT_Y[element]
                : Math.max(8, client.getWindow().getGuiScaledHeight() - 96);
        }
        if (element == FOOD) {
            Minecraft client = Minecraft.getInstance();
            return client.getWindow() == null ? DEFAULT_Y[element] : client.getWindow().getGuiScaledHeight() - 74;
        }
        return DEFAULT_Y[element];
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
        return FabricLoader.getInstance().getConfigDir().resolve("triple-t-client.properties");
    }

    private static VisualHudWidgets.Widget widget(int element) {
        return switch (element) {
            case VITALS -> ModuleManager.VITALS;
            case SESSION_CLOCK -> ModuleManager.SESSION_CLOCK;
            default -> null;
        };
    }
}
