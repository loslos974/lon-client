package com.example.examplemod.client;

import com.example.examplemod.client.macro.MacroLibrary;
import com.example.examplemod.client.macro.MacroRunner;
import com.example.examplemod.client.macro.MacroStep;
import com.example.examplemod.client.macro.SavedMacro;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Compact macro library, laid out like Autism Client's list:
 * a search row, one short row per macro, and Create underneath.
 */
public final class MacroLibraryScreen extends Screen {
    private static final int ROW = 18;
    private static final int VISIBLE = 6;

    private enum View { LIBRARY, SET_PASSWORD, ENTER_PASSWORD, SYSTEM }

    private final Screen parent;
    private EditBox search;
    private String query = "";
    private int scroll;
    private View view = View.LIBRARY;
    private String passwordMessage = "";
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private final List<Spot> spots = new ArrayList<>();

    public MacroLibraryScreen(Screen parent) {
        super(Component.literal("Macro Library"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.layout();
        this.search = this.addRenderableWidget(new EditBox(this.font, this.panelX + 8, this.panelY + 22,
            this.panelW - 16, 16, Component.literal("Search")));
        this.search.setMaxLength(48);
        this.search.setHint(Component.literal(this.view == View.LIBRARY ? "Search macros..." : "Password"));
        this.search.setValue(this.view == View.LIBRARY ? this.query : "");
        this.search.setResponder(value -> {
            if (this.view == View.LIBRARY) {
                this.query = value == null ? "" : value;
            }
        });
        this.search.setTextColor(ClickGuiScreen.hudTextColor());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.layout();
        graphics.fill(0, 0, this.width, this.height, 0x66040A14);
        int accent = ClickGuiScreen.styleAccent();
        ClickGuiScreen.drawStyledPlate(graphics, this.panelX, this.panelY, this.panelW, this.panelH, accent);
        List<SavedMacro> shown = this.shown();
        String title = this.view == View.SYSTEM ? "System Level Macros" : "Macro Library [" + MacroLibrary.userMacros().size() + "]";
        graphics.text(this.font, title, this.panelX + 8, this.panelY + 6, accent, false);
        this.spots.clear();
        if (this.view == View.SET_PASSWORD || this.view == View.ENTER_PASSWORD) {
            this.drawPassword(graphics);
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            return;
        }
        int y = this.panelY + 44;
        if (this.view == View.LIBRARY) {
            ClickGuiScreen.paintMenuPlate(graphics, this.panelX + 8, y, this.panelW - 16, ROW, true);
            graphics.text(this.font, "SYSTEM LEVEL MACROS", this.panelX + 14, y + 5, ClickGuiScreen.menuInk(true), false);
            this.spots.add(new Spot(this.panelX + 8, y, this.panelW - 16, ROW, "folder"));
            y += ROW + 4;
        } else {
            graphics.text(this.font, "Modules run these. Do not change them.", this.panelX + 8, y, 0xFFFFB4A8, false);
            y += 14;
        }
        int end = Math.min(shown.size(), this.scroll + VISIBLE);
        for (int index = this.scroll; index < end; index++) {
            SavedMacro macro = shown.get(index);
            boolean running = MacroRunner.isRunning(macro);
            ClickGuiScreen.paintMenuPlate(graphics, this.panelX + 8, y, this.panelW - 16, ROW, running);
            graphics.text(this.font, this.fit(macro.name, this.panelW - 150), this.panelX + 14, y + 5,
                ClickGuiScreen.menuInk(running), false);
            int buttonX = this.panelX + this.panelW - 12;
            if (this.view != View.SYSTEM) {
                buttonX = this.button(graphics, buttonX, y + 2, 14, "X", "del:" + index);
                buttonX = this.button(graphics, buttonX, y + 2, 36, "COPY", "copy:" + index);
            }
            buttonX = this.button(graphics, buttonX, y + 2, 32, "EDIT", "edit:" + index);
            if (this.view != View.SYSTEM) {
                this.button(graphics, buttonX, y + 2, 32, running ? "STOP" : "RUN", "run:" + index);
            }
            y += ROW + 2;
        }
        if (shown.isEmpty()) {
            graphics.text(this.font, "No macros match.", this.panelX + 10, this.panelY + 48, ClickGuiScreen.hudTextColor(), false);
        }
        if (this.view == View.LIBRARY) {
            this.button(graphics, this.panelX + this.panelW - 8, this.panelY + this.panelH - 24, 88, "CREATE", "create");
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void drawPassword(GuiGraphicsExtractor graphics) {
        int ink = ClickGuiScreen.hudTextColor();
        graphics.text(this.font, "SYSTEM LEVEL MACROS", this.panelX + 8, this.panelY + 46, ClickGuiScreen.styleAccent(), false);
        graphics.text(this.font, "These macros are used by modules.", this.panelX + 8, this.panelY + 64, 0xFFFFB4A8, false);
        graphics.text(this.font, "Do not edit or delete them.", this.panelX + 8, this.panelY + 76, 0xFFFFB4A8, false);
        graphics.text(this.font, "Changing one can break the module that runs it.", this.panelX + 8, this.panelY + 88, ink, false);
        graphics.text(this.font, "You should not touch anything in this folder.", this.panelX + 8, this.panelY + 100, ink, false);
        String prompt = this.view == View.SET_PASSWORD ? "Make a password to open it." : "Enter the folder password.";
        graphics.text(this.font, prompt, this.panelX + 8, this.panelY + 120, ink, false);
        if (!this.passwordMessage.isEmpty()) {
            graphics.text(this.font, this.passwordMessage, this.panelX + 8, this.panelY + 146, 0xFFFFB4A8, false);
        }
        this.button(graphics, this.panelX + this.panelW - 8, this.panelY + this.panelH - 24, 88,
            this.view == View.SET_PASSWORD ? "SET" : "OPEN", "confirm");
        this.button(graphics, this.panelX + 96, this.panelY + this.panelH - 24, 52, "BACK", "back");
    }

    private int button(GuiGraphicsExtractor graphics, int right, int y, int width, String label, String id) {
        int x = right - width;
        ClickGuiScreen.paintMenuPlate(graphics, x, y, width, 14, false);
        graphics.centeredText(this.font, label, x + width / 2, y + 3, ClickGuiScreen.menuInk(false));
        this.spots.add(new Spot(x, y, width, 14, id));
        return x - 3;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (Spot spot : this.spots) {
                if (event.x() >= spot.x && event.x() < spot.x + spot.w && event.y() >= spot.y && event.y() < spot.y + spot.h) {
                    this.activate(spot.id);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, this.shown().size() - VISIBLE);
        this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (this.view == View.LIBRARY) {
                this.minecraft.gui.setScreen(this.parent);
            } else {
                this.view = View.LIBRARY;
                this.passwordMessage = "";
                this.rebuild();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void activate(String id) {
        if (id.equals("back")) {
            this.view = View.LIBRARY;
            this.passwordMessage = "";
            this.rebuild();
            return;
        }
        if (id.equals("folder")) {
            this.view = MacroLibrary.hasSystemPassword() ? View.ENTER_PASSWORD : View.SET_PASSWORD;
            this.passwordMessage = "";
            this.rebuild();
            return;
        }
        if (id.equals("confirm")) {
            String typed = this.search == null ? "" : this.search.getValue();
            if (this.view == View.SET_PASSWORD) {
                if (typed.length() < 4) {
                    this.passwordMessage = "Use at least 4 characters.";
                    return;
                }
                MacroLibrary.setSystemPassword(typed);
                this.view = View.SYSTEM;
                this.scroll = 0;
                this.rebuild();
                return;
            }
            if (MacroLibrary.checkSystemPassword(typed)) {
                this.view = View.SYSTEM;
                this.scroll = 0;
                this.rebuild();
            } else {
                this.passwordMessage = "Wrong password.";
            }
            return;
        }
        if (id.equals("create")) {
            this.minecraft.gui.setScreen(new MacroBuilderScreen(this, MacroLibrary.create()));
            return;
        }
        int split = id.indexOf(':');
        if (split < 0) {
            return;
        }
        List<SavedMacro> shown = this.shown();
        int index = Integer.parseInt(id.substring(split + 1));
        if (index < 0 || index >= shown.size()) {
            return;
        }
        SavedMacro macro = shown.get(index);
        switch (id.substring(0, split)) {
            case "run" -> {
                MacroLibrary.select(macro);
                if (MacroRunner.isRunning(macro)) {
                    MacroRunner.stop(macro);
                } else {
                    MacroRunner.start(macro);
                }
            }
            case "edit" -> {
                MacroLibrary.select(macro);
                this.minecraft.gui.setScreen(new MacroBuilderScreen(this, macro));
            }
            case "copy" -> this.copy(macro);
            case "del" -> {
                MacroRunner.stop(macro);
                MacroLibrary.delete(macro);
            }
            default -> {
            }
        }
    }

    private void copy(SavedMacro source) {
        SavedMacro copy = MacroLibrary.create();
        copy.name = source.name + " copy";
        copy.loop = source.loop;
        copy.loopCount = source.loopCount;
        copy.keyCode = -1;
        copy.steps.clear();
        for (MacroStep step : source.steps) {
            MacroStep clone = new MacroStep();
            clone.type = step.type;
            clone.text = step.text;
            clone.text2 = step.text2;
            clone.amount = step.amount;
            clone.amount2 = step.amount2;
            clone.flag = step.flag;
            copy.steps.add(clone);
        }
        MacroLibrary.save();
    }

    private List<SavedMacro> shown() {
        if (this.view == View.SYSTEM) {
            return MacroLibrary.systemMacros();
        }
        String filter = this.query.trim().toLowerCase(Locale.ROOT);
        List<SavedMacro> shown = new ArrayList<>();
        for (SavedMacro macro : MacroLibrary.userMacros()) {
            if (filter.isEmpty() || macro.name.toLowerCase(Locale.ROOT).contains(filter)) {
                shown.add(macro);
            }
        }
        return shown;
    }

    private void layout() {
        this.panelW = Math.min(380, Math.max(280, this.width - 40));
        if (this.view == View.SET_PASSWORD || this.view == View.ENTER_PASSWORD) {
            this.panelH = 196;
        } else {
            int rows = Math.min(VISIBLE, Math.max(3, this.shown().size() + (this.view == View.LIBRARY ? 1 : 0)));
            this.panelH = 78 + rows * (ROW + 2);
        }
        this.panelX = Math.max(0, (this.width - this.panelW) / 2);
        this.panelY = Math.max(0, (this.height - this.panelH) / 2);
    }

    private void rebuild() {
        this.clearWidgets();
        this.init();
    }

    private String fit(String text, int width) {
        if (text == null) {
            return "";
        }
        if (this.font.width(text) <= width) {
            return text;
        }
        String trimmed = text;
        while (trimmed.length() > 1 && this.font.width(trimmed + "...") > width) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "...";
    }

    private record Spot(int x, int y, int w, int h, String id) {
    }
}
