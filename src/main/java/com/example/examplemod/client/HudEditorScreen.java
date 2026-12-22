package com.example.examplemod.client;

import com.example.examplemod.client.module.HudModule;
import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.module.ShieldStatusModule;
import com.example.examplemod.client.module.TextStuffModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class HudEditorScreen extends Screen {

    private final HudModule hud;
    private final Screen parent;
    private final boolean regionOnly;
    private static final int SHIELD = -2;
    private static final int TEXT = -3;
    private int selectedElement = -1;
    private int dragOffsetX;
    private int dragOffsetY;
    private boolean resizing;
    private boolean dragging;
    private int guideX = -1, guideY = -1;

    private int snap(int value, int size, boolean horizontal) {
        int axis = horizontal ? width : height;
        int result = Math.round(value / 4f) * 4, guide = -1, best = 5;
        for (int i = -1; i < HudModule.ELEMENT_COUNT; i++) {
            if (i >= 0 && (i == selectedElement || !includes(i) || !hud.isElementEnabled(i))) continue;
            int start = i < 0 ? 0 : horizontal ? hud.getElementX(i) : hud.getElementY(i);
            int length = i < 0 ? axis : horizontal ? elementWidth(i) : elementHeight(i);
            for (int target : new int[]{start,start+(length-size)/2,start+length-size,start-size-6,start+length+6}) {
                int distance = Math.abs(target-value);
                if (distance < best && target>=0 && target+size<=axis) {
                    best = distance;
                    result = target;
                    guide = target == start+(length-size)/2 ? target+size/2 : target == start+length-size || target<start ? target+size : target;
                }
            }
        }
        if (horizontal) guideX = guide; else guideY = guide;
        return result;
    }
    private int doneX;
    private int doneY;

    public HudEditorScreen(HudModule hud, Screen parent) {
        this(hud, parent, false);
    }

    public HudEditorScreen(HudModule hud, Screen parent, boolean regionOnly) {
        super(Component.literal(regionOnly ? "Region Map Layout" : "HUD Layout Editor"));
        this.hud = hud;
        this.parent = parent;
        this.regionOnly = regionOnly;
    }

    @Override
    protected void init() {
        this.doneX = this.regionOnly ? 12 : this.width - 78;
        this.doneY = 12;
        this.hud.seedEditorLayout(this.width, this.height);
        for (int element = 0; element < HudModule.ELEMENT_COUNT; element++) {
            if (!this.includes(element) || !this.hud.isElementPlaced(element)) {
                continue;
            }
            int maxX = Math.max(0, this.width - this.elementWidth(element));
            int maxY = Math.max(0, this.height - this.elementHeight(element));
            this.hud.setElementPosition(element,
                Math.min(this.hud.getElementX(element), maxX),
                Math.min(this.hud.getElementY(element), maxY));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x8A0B111B);
        if (this.dragging) {
            if (!resizing && guideX >= 0) graphics.fill(guideX,0,guideX+1,height,0xff77deff);
            if (!resizing && guideY >= 0) graphics.fill(0,guideY,width,guideY+1,0xff77deff);
            graphics.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x3A8CDBEC);
            graphics.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x3A8CDBEC);
        }

        Minecraft client = Minecraft.getInstance();
        for (int element = 0; element < HudModule.ELEMENT_COUNT; element++) {
            if (!this.includes(element)) {
                continue;
            }
            this.hud.drawElement(graphics, client, element, true);
            int x = this.hud.getElementX(element);
            int y = this.hud.getElementY(element);
            int width = this.elementWidth(element);
            int height = this.elementHeight(element);
            this.outline(graphics, x, y, width, height, element == this.selectedElement);
            this.handle(graphics, x, y, width, height, element == this.selectedElement);
            if (!this.hud.isElementEnabled(element)) {
                graphics.text(this.font, "OFF", x + width + 6, y + 5, 0xFFE6B87D, false);
            }
        }

        if (!this.regionOnly) {
            TextStuffModule text = ModuleManager.TEXT_STUFF;
            text.render(graphics, true);
            int textX = text.getX();
            int textY = text.getY();
            int textWidth = text.getScaledWidth(this.font);
            int textHeight = text.getScaledHeight(this.font);
            this.outline(graphics, textX, textY, textWidth, textHeight, this.selectedElement == TEXT);
            this.handle(graphics, textX, textY, textWidth, textHeight, this.selectedElement == TEXT);
            if (!text.isEnabled()) {
                graphics.text(this.font, "OFF", textX + textWidth + 6, textY + 5, 0xFFE6B87D, false);
            }
            ShieldStatusModule shield = ModuleManager.SHIELD_STATUS;
            shield.render(graphics, true);
            this.outline(graphics, shield.getX(client), shield.getY(client),
                shield.getScaledWidth(), shield.getScaledHeight(), this.selectedElement == SHIELD);
            this.handle(graphics, shield.getX(client), shield.getY(client),
                shield.getScaledWidth(), shield.getScaledHeight(), this.selectedElement == SHIELD);
        }

        String title = this.regionOnly ? "Region Map Layout" : "HUD Layout";
        String hint = this.font.plainSubstrByWidth(
            "Drag to place · 4 px grid · 6 px spacing · Corner resizes",
            Math.max(0, this.width - 44));
        int helpWidth = Math.max(this.font.width(title), this.font.width(hint)) + 20;
        int helpY = Math.max(0, this.height - 40);
        if (!this.dragging && !inside(mouseX, mouseY, 12, helpY, helpWidth, 32)) {
            StudioUi.hud(graphics, 12, helpY, helpWidth, 32, StudioUi.ACCENT);
            graphics.text(this.font, title, 22, helpY + 6, StudioUi.TEXT, false);
            graphics.text(this.font, hint, 22, helpY + 18, StudioUi.MUTED, false);
        }
        boolean hover = inside(mouseX, mouseY, this.doneX, this.doneY, 62, 23);
        StudioUi.control(graphics, this.doneX, this.doneY, 62, 23, 1.0F, hover ? 1.0F : 0.0F, false);
        graphics.centeredText(this.font, "Done", this.doneX + 31, this.doneY + 8, StudioUi.TEXT);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }
        if (inside(event.x(), event.y(), this.doneX, this.doneY, 62, 23)) {
            this.finishEditing();
            return true;
        }
        guideX = guideY = -1;
        this.dragging = true;
        if (!this.regionOnly && this.pickExtra(event)) {
            return true;
        }

        for (int element = HudModule.ELEMENT_COUNT - 1; element >= 0; element--) {
            if (!this.includes(element)) {
                continue;
            }
            int x = this.hud.getElementX(element);
            int y = this.hud.getElementY(element);
            int width = this.elementWidth(element);
            int height = this.elementHeight(element);
            if (inside(event.x(), event.y(), x + width - 9, y + height - 9, 12, 12)) {
                this.selectedElement = element;
                this.resizing = true;
                return true;
            }
            if (inside(event.x(), event.y(), x, y, width, height)) {
                this.selectedElement = element;
                this.resizing = false;
                this.dragOffsetX = (int) event.x() - x;
                this.dragOffsetY = (int) event.y() - y;
                return true;
            }
        }
        this.dragging = false;
        this.selectedElement = -1;
        return super.mouseClicked(event, doubleClick);
    }

    private boolean pickExtra(MouseButtonEvent event) {
        ShieldStatusModule shield = ModuleManager.SHIELD_STATUS;
        int shieldX = shield.getX(Minecraft.getInstance());
        int shieldY = shield.getY(Minecraft.getInstance());
        int shieldWidth = shield.getScaledWidth();
        int shieldHeight = shield.getScaledHeight();
        if (inside(event.x(), event.y(), shieldX + shieldWidth - 9, shieldY + shieldHeight - 9, 12, 12)) {
            this.selectedElement = SHIELD;
            this.resizing = true;
            return true;
        }
        if (inside(event.x(), event.y(), shieldX, shieldY, shieldWidth, shieldHeight)) {
            this.selectedElement = SHIELD;
            this.resizing = false;
            this.dragOffsetX = (int) event.x() - shieldX;
            this.dragOffsetY = (int) event.y() - shieldY;
            return true;
        }

        TextStuffModule text = ModuleManager.TEXT_STUFF;
        int textX = text.getX();
        int textY = text.getY();
        int textWidth = text.getScaledWidth(this.font);
        int textHeight = text.getScaledHeight(this.font);
        if (inside(event.x(), event.y(), textX + textWidth - 9, textY + textHeight - 9, 12, 12)) {
            this.selectedElement = TEXT;
            this.resizing = true;
            return true;
        }
        if (inside(event.x(), event.y(), textX, textY, textWidth, textHeight)) {
            this.selectedElement = TEXT;
            this.resizing = false;
            this.dragOffsetX = (int) event.x() - textX;
            this.dragOffsetY = (int) event.y() - textY;
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!this.dragging || event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseDragged(event, dragX, dragY);
        }
        if (this.selectedElement == SHIELD) {
            ShieldStatusModule shield = ModuleManager.SHIELD_STATUS;
            if (this.resizing) {
                float widthScale = (float) (event.x() - shield.getX(Minecraft.getInstance())) / ShieldStatusModule.WIDTH;
                float heightScale = (float) (event.y() - shield.getY(Minecraft.getInstance())) / ShieldStatusModule.HEIGHT;
                shield.setScale(Math.max(widthScale, heightScale));
            } else {
                int x = (int) event.x() - this.dragOffsetX;
                int y = (int) event.y() - this.dragOffsetY;
                shield.setPosition(
                    Math.min(Math.max(0, snap(x, shield.getScaledWidth(), true)), Math.max(0, this.width - shield.getScaledWidth())),
                    Math.min(Math.max(0, snap(y, shield.getScaledHeight(), false)), Math.max(0, this.height - shield.getScaledHeight())));
            }
            return true;
        }
        if (this.selectedElement == TEXT) {
            TextStuffModule text = ModuleManager.TEXT_STUFF;
            if (this.resizing) {
                float widthScale = (float) (event.x() - text.getX()) / Math.max(1, text.getScaledWidth(this.font) / text.getScale());
                float heightScale = (float) (event.y() - text.getY()) / Math.max(1, text.getScaledHeight(this.font) / text.getScale());
                text.setScale(Math.max(widthScale, heightScale));
            } else {
                int x = (int) event.x() - this.dragOffsetX;
                int y = (int) event.y() - this.dragOffsetY;
                text.setPosition(
                    Math.min(Math.max(0, snap(x, text.getScaledWidth(this.font), true)), Math.max(0, this.width - text.getScaledWidth(this.font))),
                    Math.min(Math.max(0, snap(y, text.getScaledHeight(this.font), false)), Math.max(0, this.height - text.getScaledHeight(this.font))));
            }
            return true;
        }
        if (this.selectedElement < 0) {
            return super.mouseDragged(event, dragX, dragY);
        }
        int element = this.selectedElement;
        if (this.resizing) {
            Minecraft client = Minecraft.getInstance();
            int x = this.hud.getElementX(element);
            int y = this.hud.getElementY(element);
            int width = Math.max(1, this.hud.getElementWidth(client, element));
            int height = Math.max(1, this.hud.getElementHeight(client, element));
            float intended = Math.max((float) (event.x() - x) / width, (float) (event.y() - y) / height);
            float available = Math.min((this.width - x) / (float) width, (this.height - y) / (float) height);
            this.hud.setElementScale(element, Math.min(intended, available));
        } else {
            int x = (int) event.x() - this.dragOffsetX;
            int y = (int) event.y() - this.dragOffsetY;
            this.hud.setElementPosition(element,
                Math.min(Math.max(0, snap(x, this.elementWidth(element), true)), Math.max(0, this.width - this.elementWidth(element))),
                Math.min(Math.max(0, snap(y, this.elementHeight(element), false)), Math.max(0, this.height - this.elementHeight(element))));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && this.dragging) {
            this.dragging = false;
            this.resizing = false;
            this.saveLayout();
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_RIGHT_ALT) {
            this.finishEditing();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void finishEditing() {
        this.saveLayout();
        this.minecraft.gui.setScreen(this.parent);
    }

    private void saveLayout() {
        this.hud.saveSettings();
        if (!this.regionOnly) {
            ModuleManager.SHIELD_STATUS.saveLayout();
            ModuleManager.TEXT_STUFF.saveLayout();
        }
    }

    private boolean includes(int element) {
        return this.regionOnly == (element == HudModule.REGION);
    }

    private int elementWidth(int element) {
        Minecraft client = Minecraft.getInstance();
        return Math.round(this.hud.getElementWidth(client, element)
            * this.hud.displayScale(client, element, this.width, this.height));
    }

    private int elementHeight(int element) {
        Minecraft client = Minecraft.getInstance();
        return Math.round(this.hud.getElementHeight(client, element)
            * this.hud.displayScale(client, element, this.width, this.height));
    }

    private void outline(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean selected) {
        if (selected) {
            graphics.outline(x - 2, y - 2, width + 4, height + 4, StudioUi.ACCENT);
        } else {
            graphics.outline(x - 1, y - 1, width + 2, height + 2, 0x586C839D);
        }
    }

    private void handle(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean selected) {
        StudioUi.round(graphics, x + width - 5, y + height - 5, 7, 7, 2,
            selected ? StudioUi.ACCENT : 0xFF7086A0);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
