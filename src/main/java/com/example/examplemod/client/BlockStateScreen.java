package com.example.examplemod.client;

import com.example.examplemod.client.macro.BlockStates;
import com.example.examplemod.client.macro.MacroLibrary;
import com.example.examplemod.client.macro.MacroStep;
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

/** Searchable list of every block state. Picking one stores it on the If step. */
public final class BlockStateScreen extends Screen {

    private static final int ROW = 16;
    private static final int VISIBLE = 12;

    private final Screen parent;
    private final MacroStep step;
    private EditBox search;
    private String query = "";
    private int scroll;
    private final List<String> matches = new ArrayList<>();
    private int listX;
    private int listY;
    private int listW;

    public BlockStateScreen(Screen parent, MacroStep step) {
        super(Component.literal("Block states"));
        this.parent = parent;
        this.step = step;
        this.query = step.text2 == null ? "" : step.text2;
    }

    @Override
    protected void init() {
        this.layout();
        this.search = this.addRenderableWidget(new EditBox(this.font, this.listX, this.listY, this.listW, 16,
            Component.literal("Search")));
        this.search.setMaxLength(96);
        this.search.setHint(Component.literal("Search block states"));
        this.search.setValue(this.query);
        this.search.setResponder(value -> {
            this.query = value == null ? "" : value;
            this.scroll = 0;
            this.refresh();
        });
        this.search.setTextColor(ClickGuiScreen.hudTextColor());
        this.refresh();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.layout();
        graphics.fill(0, 0, this.width, this.height, 0xC0101824);
        int accent = ClickGuiScreen.styleAccent();
        ClickGuiScreen.drawStyledPlate(graphics, this.listX - 8, this.listY - 28, this.listW + 16, 28 + VISIBLE * (ROW + 2) + 36, accent);
        graphics.text(this.font, "BLOCK STATES", this.listX, this.listY - 20, accent, false);
        int y = this.listY + 22;
        int end = Math.min(this.matches.size(), this.scroll + VISIBLE);
        for (int index = this.scroll; index < end; index++) {
            String id = this.matches.get(index);
            boolean current = id.equals(this.step.text2);
            ClickGuiScreen.paintMenuPlate(graphics, this.listX, y, this.listW, ROW, current);
            graphics.text(this.font, this.fit(id), this.listX + 4, y + 4, ClickGuiScreen.menuInk(current), false);
            y += ROW + 2;
        }
        if (this.matches.isEmpty()) {
            graphics.text(this.font, "No block states match.", this.listX, this.listY + 28, ClickGuiScreen.hudTextColor(), false);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int y = this.listY + 22;
            int end = Math.min(this.matches.size(), this.scroll + VISIBLE);
            for (int index = this.scroll; index < end; index++) {
                if (event.x() >= this.listX && event.x() < this.listX + this.listW
                    && event.y() >= y && event.y() < y + ROW) {
                    this.step.text = "LOOKING";
                    this.step.text2 = this.matches.get(index);
                    MacroLibrary.save();
                    this.minecraft.gui.setScreen(this.parent);
                    return true;
                }
                y += ROW + 2;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = Math.max(0, this.matches.size() - VISIBLE);
        this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.minecraft.gui.setScreen(this.parent);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void refresh() {
        String filter = this.query.trim().toLowerCase(Locale.ROOT);
        this.matches.clear();
        for (String id : BlockStates.all()) {
            if (filter.isEmpty() || id.toLowerCase(Locale.ROOT).contains(filter)) {
                this.matches.add(id);
                if (this.matches.size() >= 400) {
                    break;
                }
            }
        }
    }

    private void layout() {
        this.listW = Math.min(420, Math.max(240, this.width - 40));
        this.listX = Math.max(8, (this.width - this.listW) / 2);
        this.listY = Math.max(24, (this.height - (28 + VISIBLE * (ROW + 2))) / 2);
    }

    private String fit(String text) {
        if (this.font.width(text) <= this.listW - 8) {
            return text;
        }
        String trimmed = text;
        while (trimmed.length() > 1 && this.font.width(trimmed + "...") > this.listW - 8) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "...";
    }
}
