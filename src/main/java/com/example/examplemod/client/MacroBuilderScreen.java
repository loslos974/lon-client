package com.example.examplemod.client;

import com.example.examplemod.client.macro.BlockStates;
import com.example.examplemod.client.macro.MacroKind;
import com.example.examplemod.client.macro.MacroLibrary;
import com.example.examplemod.client.macro.MacroRunner;
import com.example.examplemod.client.macro.MacroStep;
import com.example.examplemod.client.macro.SavedMacro;
import com.example.examplemod.client.module.Module;
import com.example.examplemod.client.render.BlurManager;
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

/** Full-screen macro menu. Each saved macro is a row, and the open one is edited beside it. */
public final class MacroBuilderScreen extends Screen {
    private final Screen parent;
    private SavedMacro macro;
    private int selected = -1;
    private int stepScroll;
    private int dragIndex = -1;
    private double dragMouseY;
    private final java.util.ArrayDeque<java.util.List<MacroStep>> elseParents = new java.util.ArrayDeque<>();
    private java.util.List<MacroStep> elseSteps;
    private String branchTitle = "STEPS";
    private long lastFrameNanos;
    private float reveal;
    private float frameDt = 0.016F;
    private final java.util.Map<String, Float> spotHover = new java.util.HashMap<>();
    private String folder = "MOVE";
    private boolean binding;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int headerY;
    private int nameX;
    private int nameW;
    private int bodyY;
    private int bodyH;
    private int stepsX;
    private int stepsW;
    private int stepsH;
    private int rightX;
    private int rightW;
    private int paletteY;
    private int paletteH;
    private int inspectY;
    private int inspectH;
    private int visibleRows;
    private int controlY;
    private int textBoxY;
    private int text2BoxY;
    private boolean showTextBox;
    private boolean showText2Box;
    private boolean showCycle;
    private boolean showCycle2;
    private boolean showAmount;
    private boolean showAmount2;
    private boolean showFlag;
    private int amountY = -1;
    private int amount2Y = -1;
    private int amount3Y = -1;
    private int amount4Y = -1;

    private EditBox nameBox;
    private EditBox textBox;
    private EditBox text2Box;
    private EditBox amountBox;
    private EditBox amount2Box;
    private EditBox amount3Box;
    private EditBox amount4Box;

    public MacroBuilderScreen(Screen parent, SavedMacro macro) {
        super(Component.literal("Macro Editor"));
        this.parent = parent;
        this.macro = macro;
        MacroLibrary.select(macro);
        if (macro != null && !macro.steps.isEmpty()) {
            this.selected = 0;
        }
    }

    @Override
    public void added() {
        this.lastFrameNanos = 0L;
        this.reveal = 0.0F;
        GuiSounds.open();
        super.added();
    }

    @Override
    protected void init() {
        this.measure();
        if (this.macro == null) {
            return;
        }
        this.nameBox = this.addRenderableWidget(new EditBox(this.font, this.nameX, this.headerY, this.nameW, 21,
            Component.literal("Name")));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue(this.macro.name);
        this.nameBox.setResponder(value -> {
            this.macro.name = value == null || value.isBlank() ? "Macro" : value.strip();
            MacroLibrary.save();
        });
        this.nameBox.setTextColor(ClickGuiScreen.hudTextColor());
        MacroStep step = this.selectedStep();
        if (this.showTextBox && step != null) {
            this.textBox = this.addRenderableWidget(new EditBox(this.font, this.rightX + 8, this.textBoxY,
                this.rightW - 16, 16, Component.literal("Value")));
            this.textBox.setMaxLength(128);
            this.textBox.setValue(step.text == null ? "" : step.text);
            MacroKind kind = MacroKind.from(step.type);
            if (kind != null) {
                this.textBox.setHint(Component.literal(kind.textHint()));
            }
            this.textBox.setResponder(value -> {
                step.text = value == null ? "" : value;
                MacroLibrary.save();
            });
            this.textBox.setTextColor(ClickGuiScreen.hudTextColor());
        }
        if (this.showText2Box && step != null) {
            this.text2Box = this.addRenderableWidget(new EditBox(this.font, this.rightX + 8, this.text2BoxY,
                this.rightW - 16, 16, Component.literal("Value 2")));
            this.text2Box.setMaxLength(64);
            this.text2Box.setValue(step.text2 == null ? "" : step.text2);
            this.text2Box.setHint(Component.literal(switch (MacroKind.from(step.type)) {
                case ROTATE -> "pitch";
                case SWAP_SLOTS -> "to slot";
                default -> "value";
            }));
            this.text2Box.setResponder(value -> {
                step.text2 = value == null ? "" : value;
                MacroLibrary.save();
            });
            this.text2Box.setTextColor(ClickGuiScreen.hudTextColor());
        }
        if (this.amountY >= 0 && step != null) {
            this.amountBox = this.numberBox(step, this.amountY, step.amount, value -> step.amount = value);
        }
        if (this.amount2Y >= 0 && step != null) {
            this.amount2Box = this.numberBox(step, this.amount2Y, step.amount2, value -> step.amount2 = value);
        }
        if (this.amount3Y >= 0 && step != null) {
            this.amount3Box = this.numberBox(step, this.amount3Y, step.amount3, value -> step.amount3 = value);
        }
        if (this.amount4Y >= 0 && step != null) {
            this.amount4Box = this.numberBox(step, this.amount4Y, step.amount4, value -> step.amount4 = value);
        }
    }

    private EditBox numberBox(MacroStep step, int y, int value, java.util.function.IntConsumer apply) {
        EditBox box = this.addRenderableWidget(new EditBox(this.font, this.rightX + 74, y, 40, 16, Component.literal("Number")));
        box.setMaxLength(6);
        box.setValue(Integer.toString(Math.max(0, value)));
        box.setResponder(text -> {
            String digits = text == null ? "" : text.replaceAll("\\D", "");
            if (text != null && !text.equals(digits)) {
                box.setValue(digits);
                return;
            }
            apply.accept(this.parseNumber(digits));
            MacroLibrary.save();
        });
        box.setTextColor(ClickGuiScreen.hudTextColor());
        return box;
    }

    /** Keeps the typed fields on their own rows, and hides any that this step does not use. */
    private void placeFields() {
        this.place(this.textBox, this.showTextBox ? this.textBoxY : -1, this.rightX + 8, Math.max(40, this.rightW - 16));
        this.place(this.text2Box, this.showText2Box ? this.text2BoxY : -1, this.rightX + 8, Math.max(40, this.rightW - 16));
        this.place(this.amountBox, this.amountY, this.rightX + 74, 40);
        this.place(this.amount2Box, this.amount2Y, this.rightX + 74, 40);
        this.place(this.amount3Box, this.amount3Y, this.rightX + 74, 40);
        this.place(this.amount4Box, this.amount4Y, this.rightX + 74, 40);
    }

    private void place(EditBox box, int y, int x, int width) {
        if (box == null) {
            return;
        }
        boolean show = y >= 0;
        box.setVisible(show);
        if (!show) {
            box.setFocused(false);
            return;
        }
        box.setX(x);
        box.setY(y);
        box.setWidth(width);
    }

    private int parseNumber(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(text));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private void nudgeNumber(String id, MacroStep step, MacroKind kind) {
        int direction = id.startsWith("inc") ? 1 : -1;
        int delta = kind == MacroKind.DELAY && !step.flag ? 10 * direction
            : kind == MacroKind.AIM ? 5 * direction : direction;
        EditBox box;
        int next;
        if (id.endsWith("4")) {
            step.amount4 = Math.max(0, step.amount4 + delta);
            next = step.amount4;
            box = this.amount4Box;
        } else if (id.endsWith("3")) {
            step.amount3 = Math.max(0, step.amount3 + delta);
            next = step.amount3;
            box = this.amount3Box;
        } else if (id.endsWith("2")) {
            step.amount2 = Math.max(0, step.amount2 + delta);
            next = step.amount2;
            box = this.amount2Box;
        } else {
            step.amount = Math.max(0, step.amount + delta);
            next = step.amount;
            box = this.amountBox;
        }
        if (box != null) {
            box.setValue(Integer.toString(next));
        }
        MacroLibrary.save();
    }

    private boolean numberFocused() {
        return this.focused(this.amountBox) || this.focused(this.amount2Box)
            || this.focused(this.amount3Box) || this.focused(this.amount4Box);
    }

    private boolean focused(EditBox box) {
        return box != null && box.isFocused();
    }

    private void clearNumberFocus() {
        if (this.amountBox != null) {
            this.amountBox.setFocused(false);
        }
        if (this.amount2Box != null) {
            this.amount2Box.setFocused(false);
        }
        if (this.amount3Box != null) {
            this.amount3Box.setFocused(false);
        }
        if (this.amount4Box != null) {
            this.amount4Box.setFocused(false);
        }
    }

    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        this.frameDt = this.lastFrameNanos == 0L ? 0.016F : (now - this.lastFrameNanos) / 1_000_000_000.0F;
        this.lastFrameNanos = now;
        this.reveal = GuiMotion.damp(this.reveal, 1.0F, this.frameDt, 0.28F);
        this.measure();
        BlurManager.blurBeforeGlassLayer(graphics);
        float shown = ClientPreferences.anim("fade") ? GuiMotion.cream(this.reveal) : 1.0F;
        int dim = Math.round(32.0F * shown);
        graphics.fill(0, 0, this.width, this.height, (dim << 24) | 0x040A14);
        int accent = ClickGuiScreen.styleAccent();
        int ink = ClickGuiScreen.hudTextColor();
        ClickGuiScreen.drawStyledPlate(graphics, this.panelX, this.panelY, this.panelW, this.panelH, accent);
        ClickGuiScreen.drawStyledPlate(graphics, this.stepsX, this.bodyY, this.stepsW, this.stepsH, accent);
        ClickGuiScreen.drawStyledPlate(graphics, this.rightX, this.paletteY, this.rightW, this.paletteH, accent);
        ClickGuiScreen.drawStyledPlate(graphics, this.rightX, this.inspectY, this.rightW, this.inspectH, accent);
        graphics.text(this.font, this.macro == null ? "MACRO" : this.macro.name, this.panelX + 14, this.panelY + 6, accent, false);
        graphics.text(this.font, this.elseSteps == null ? "STEPS" : this.branchTitle, this.stepsX + 8, this.bodyY + 6, ink, false);
        graphics.text(this.font, "ADD", this.rightX + 8, this.paletteY + 6, ink, false);
        MacroStep selectedStep = this.selectedStep();
        MacroKind selectedKind = selectedStep == null ? null : MacroKind.from(selectedStep.type);
        graphics.text(this.font, selectedKind == null ? "Select a step" : selectedKind.title, this.rightX + 8, this.inspectY + 6, ink, false);
        for (Spot spot : this.buildSpots()) {
            boolean inside = spot.id.startsWith("step:")
                && mouseX >= spot.x && mouseX < spot.x + spot.w && mouseY >= spot.y && mouseY < spot.y + spot.h;
            float hover = this.spotHover.getOrDefault(spot.id, 0.0F);
            hover = ClientPreferences.anim("hover")
                ? GuiMotion.damp(hover, inside ? 1.0F : 0.0F, this.frameDt, 0.12F) : (inside ? 1.0F : 0.0F);
            this.spotHover.put(spot.id, hover);
            boolean lifted = this.dragIndex >= 0 && spot.id.equals("step:" + this.dragIndex);
            if (lifted || hover > 0.01F) {
                float slide = lifted ? (float) (this.dragMouseY - (spot.y + spot.h / 2.0)) : -hover * 2.0F;
                graphics.pose().pushMatrix();
                graphics.pose().translate(0.0F, slide);
            }
            boolean active = this.active(spot);
            ClickGuiScreen.paintMenuPlate(graphics, spot.x, spot.y, spot.w, spot.h, active);
            int color = spot.id.startsWith("step:") && this.stepIndex(spot) == this.selected
                ? ClickGuiScreen.styleAccent() : ClickGuiScreen.menuInk(active);
            if (spot.id.startsWith("step:")) {
                graphics.text(this.font, this.fit(spot.label, spot.w - 12), spot.x + 8, spot.y + 5, color, false);
            } else {
                graphics.centeredText(this.font, spot.label, spot.x + spot.w / 2, spot.y + 5, ClickGuiScreen.menuInk(active));
            }
            if (lifted || hover > 0.01F) {
                graphics.pose().popMatrix();
            }
        }
        this.drawNumberLabels(graphics, selectedKind, selectedStep);
        this.placeFields();
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void drawNumberLabels(GuiGraphicsExtractor graphics, MacroKind kind, MacroStep step) {
        if (kind == null || step == null) {
            return;
        }
        int ink = ClickGuiScreen.hudTextColor();
        if (this.amountY >= 0) {
            graphics.text(this.font, kind == MacroKind.AIM ? "FWD" : kind.amountLabel(step),
                this.rightX + 8, this.amountY + 5, ink, false);
        }
        if (kind == MacroKind.AIM) {
            graphics.text(this.font, "BACK", this.rightX + 8, this.amount2Y + 5, ink, false);
            graphics.text(this.font, "LEFT", this.rightX + 8, this.amount3Y + 5, ink, false);
            graphics.text(this.font, "RIGHT", this.rightX + 8, this.amount4Y + 5, ink, false);
        } else if (this.amount2Y >= 0) {
            graphics.text(this.font, kind.amount2Label(), this.rightX + 8, this.amount2Y + 5, ink, false);
        }
    }

    private boolean active(Spot spot) {
        if (spot.id.equals("loop")) {
            return this.macro != null && this.macro.loop;
        }
        if (spot.id.startsWith("macro:")) {
            int index = Integer.parseInt(spot.id.substring(6));
            List<SavedMacro> macros = MacroLibrary.all();
            return index >= 0 && index < macros.size() && macros.get(index) == this.macro;
        }
        if (spot.id.equals("bind")) {
            return this.binding;
        }
        if (spot.id.startsWith("folder:")) {
            return spot.id.substring(7).equals(this.folder);
        }
        if (spot.id.startsWith("step:")) {
            return this.stepIndex(spot) == this.selected;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.binding && this.macro != null && event.button() >= GLFW.GLFW_MOUSE_BUTTON_4) {
            this.macro.keyCode = Module.mouseBind(event.button());
            this.binding = false;
            MacroLibrary.save();
            return true;
        }
        for (Spot spot : this.buildSpots()) {
            if (event.x() >= spot.x && event.x() < spot.x + spot.w && event.y() >= spot.y && event.y() < spot.y + spot.h) {
                if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && spot.id.startsWith("step:")) {
                    int index = this.stepIndex(spot);
                    if (doubleClick && index >= 0 && index < this.steps().size()) {
                        MacroStep chosen = this.steps().get(index);
                        if ("ELSE".equals(chosen.type) || "IF_ELSE".equals(chosen.type)) {
                            this.openBranch(chosen, false);
                            return true;
                        }
                    }
                    if (index != this.selected) {
                        this.selected = index;
                        this.dragIndex = -1;
                        GuiSounds.click();
                        this.rebuild();
                        return true;
                    }
                    this.selected = index;
                    this.dragIndex = this.selected;
                    this.dragMouseY = event.y();
                    return true;
                }
                if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    this.activate(spot.id);
                    if (spot.id.startsWith("add:")) {
                        GuiSounds.pop();
                    } else {
                        GuiSounds.click();
                    }
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragIndex < 0 || this.macro == null) {
            return super.mouseDragged(event, dragX, dragY);
        }
        this.dragMouseY = event.y();
        int target = this.rowAt(event.y());
        if (target >= 0 && target < this.steps().size() && target != this.dragIndex) {
            MacroStep step = this.steps().remove(this.dragIndex);
            this.steps().add(target, step);
            this.dragIndex = target;
            this.selected = target;
            int max = Math.max(0, this.steps().size() - this.visibleRows);
            if (target < this.stepScroll) {
                this.stepScroll = target;
            } else if (target >= this.stepScroll + this.visibleRows) {
                this.stepScroll = Math.min(max, target - this.visibleRows + 1);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragIndex >= 0) {
            this.dragIndex = -1;
            MacroLibrary.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.measure();
        if (this.macro != null && mouseX >= this.stepsX && mouseX < this.stepsX + this.stepsW
            && mouseY >= this.bodyY && mouseY < this.bodyY + this.stepsH) {
            int max = Math.max(0, this.steps().size() - this.visibleRows);
            this.stepScroll = Math.max(0, Math.min(max, this.stepScroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE && this.numberFocused()) {
            this.clearNumberFocus();
            return true;
        }
        if (this.binding && this.macro != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                this.macro.keyCode = -1;
            } else {
                this.macro.keyCode = event.key();
            }
            this.binding = false;
            MacroLibrary.save();
            return true;
        }
        if (super.keyPressed(event)) {
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.back();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        BlurManager.clearRequest();
        super.onClose();
    }

    @Override
    public void removed() {
        BlurManager.clearRequest();
        super.removed();
    }

    private void activate(String id) {
        if (id.equals("back")) {
            this.back();
            return;
        }
        if (id.equals("new")) {
            this.macro = MacroLibrary.create();
            this.selected = -1;
            this.stepScroll = 0;
            this.rebuild();
            return;
        }
        if (id.startsWith("macro:")) {
            int index = Integer.parseInt(id.substring(6));
            List<SavedMacro> macros = MacroLibrary.all();
            if (index >= 0 && index < macros.size()) {
                this.macro = macros.get(index);
                this.selected = this.steps().isEmpty() ? -1 : 0;
                this.stepScroll = 0;
                this.binding = false;
                this.rebuild();
            }
            return;
        }
        if (this.macro == null) {
            return;
        }
        if (id.equals("bind")) {
            this.binding = !this.binding;
            return;
        }
        if (id.equals("loop")) {
            this.macro.loop = !this.macro.loop;
            MacroLibrary.save();
            return;
        }
        if (id.equals("run")) {
            MacroRunner.start(this.macro);
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(null);
            }
            return;
        }
        if (id.equals("delete")) {
            MacroRunner.stop(this.macro);
            MacroLibrary.delete(this.macro);
            this.back();
            return;
        }
        if (id.startsWith("folder:")) {
            this.folder = id.substring(7);
            return;
        }
        if (id.startsWith("add:")) {
            MacroKind kind = MacroKind.from(id.substring(4));
            if (kind == null) {
                return;
            }
            this.steps().add(kind.create());
            this.selected = this.steps().size() - 1;
            this.stepScroll = Math.max(0, this.selected - this.visibleRows + 1);
            MacroLibrary.save();
            this.rebuild();
            return;
        }
        if (id.startsWith("step:")) {
            int index = Integer.parseInt(id.substring(5));
            if (index != this.selected) {
                this.selected = index;
                this.rebuild();
            }
            return;
        }
        MacroStep step = this.selectedStep();
        if (step == null) {
            return;
        }
        MacroKind kind = MacroKind.from(step.type);
        switch (id) {
            case "up" -> {
                if (this.selected > 0) {
                    this.steps().remove(this.selected);
                    this.selected--;
                    this.steps().add(this.selected, step);
                    MacroLibrary.save();
                }
            }
            case "down" -> {
                if (this.selected + 1 < this.steps().size()) {
                    this.steps().remove(this.selected);
                    this.selected++;
                    this.steps().add(this.selected, step);
                    MacroLibrary.save();
                }
            }
            case "remove" -> {
                this.steps().remove(this.selected);
                this.selected = this.steps().isEmpty() ? -1 : Math.min(this.selected, this.steps().size() - 1);
                MacroLibrary.save();
                this.rebuild();
            }
            case "flag" -> {
                step.flag = !step.flag;
                MacroLibrary.save();
            }
            case "cycle" -> {
                if (kind != null) {
                    step.text = next(kind.textOptions(), step.text);
                    if ((kind == MacroKind.IF || kind == MacroKind.IF_ELSE) && "LOOKING".equals(step.text)
                        && (step.text2 == null || !step.text2.contains(":"))) {
                        step.text2 = "";
                    }
                    MacroLibrary.save();
                    this.rebuild();
                }
            }
            case "cycle2" -> {
                String[] options = kind == MacroKind.AIM ? new String[] {"LEFT", "RIGHT"} : new String[] {"ABOVE", "BELOW"};
                step.text2 = next(options, step.text2);
                MacroLibrary.save();
            }
            case "dec", "inc", "dec2", "inc2", "dec3", "inc3", "dec4", "inc4" -> this.nudgeNumber(id, step, kind);
            case "pick" -> {
                if (this.minecraft != null) {
                    this.minecraft.gui.setScreen(new BlockStateScreen(this, step));
                }
            }
            case "ifsteps" -> this.openBranch(step, false);
            case "elsesteps" -> this.openBranch(step, true);
            default -> {
            }
        }
    }

    private void back() {
        if (!this.elseParents.isEmpty()) {
            java.util.List<MacroStep> parent = this.elseParents.pop();
            this.elseSteps = parent == this.macro.steps ? null : parent;
            if (this.elseSteps == null) {
                this.branchTitle = "STEPS";
            }
            this.selected = this.steps().isEmpty() ? -1 : 0;
            this.stepScroll = 0;
            this.dragIndex = -1;
            this.rebuild();
            return;
        }
        if (this.minecraft != null) {
            GuiSounds.close();
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private java.util.List<MacroStep> steps() {
        if (this.macro == null) {
            return java.util.List.of();
        }
        return this.elseSteps != null ? this.elseSteps : this.macro.steps;
    }

    private void openElse(MacroStep step) {
        this.openBranch(step, false);
    }

    private void openBranch(MacroStep step, boolean otherwise) {
        java.util.List<MacroStep> branch = otherwise ? step.otherwise : step.children;
        if (branch == null) {
            branch = new java.util.ArrayList<>();
            if (otherwise) {
                step.otherwise = branch;
            } else {
                step.children = branch;
            }
        }
        this.elseParents.push(this.steps());
        this.elseSteps = branch;
        this.branchTitle = otherwise ? "ELSE" : "IF_ELSE".equals(step.type) ? "IF" : "ELSE";
        this.selected = this.elseSteps.isEmpty() ? -1 : 0;
        this.stepScroll = 0;
        this.dragIndex = -1;
        GuiSounds.snap();
        MacroLibrary.save();
        this.rebuild();
    }

    private void rebuild() {
        this.clearWidgets();
        this.init();
    }

    private MacroStep selectedStep() {
        if (this.macro == null || this.selected < 0 || this.selected >= this.steps().size()) {
            return null;
        }
        return this.steps().get(this.selected);
    }

    private void measure() {
        int margin = 8;
        this.panelW = Math.max(1, Math.min(720, this.width - margin * 2));
        this.panelH = Math.max(1, Math.min(460, this.height - margin * 2));
        this.panelX = Math.max(0, (this.width - this.panelW) / 2);
        this.panelY = Math.max(0, (this.height - this.panelH) / 2);
        this.headerY = this.panelY + 22;
        this.nameX = this.panelX + 64;
        this.nameW = Math.max(80, Math.min(180, this.panelW / 4));
        this.bodyY = this.panelY + 52;
        this.bodyH = Math.max(80, this.panelH - 64);
        int gap = 8;
        this.stepsX = this.panelX + 12;
        this.stepsW = Math.max(180, (this.panelW - 32 - gap) / 2);
        this.stepsH = this.bodyH;
        this.rightX = this.stepsX + this.stepsW + gap;
        this.rightW = Math.max(140, this.panelX + this.panelW - 12 - this.rightX);
        this.paletteH = Math.max(70, this.bodyH * 58 / 100);
        this.paletteY = this.bodyY;
        this.inspectY = this.paletteY + this.paletteH + 6;
        this.inspectH = Math.max(36, this.bodyY + this.bodyH - this.inspectY);
        this.visibleRows = Math.max(1, (this.stepsH - 28) / 22);
        MacroStep step = this.selectedStep();
        MacroKind kind = step == null ? null : MacroKind.from(step.type);
        boolean condition = kind == MacroKind.IF || kind == MacroKind.IF_ELSE;
        this.showTextBox = kind != null && kind.hasText() && !kind.cyclesText();
        this.showText2Box = kind == MacroKind.ROTATE || kind == MacroKind.SWAP_SLOTS
            || (condition && step != null && ("HOLDING".equals(step.text) || "GUI".equals(step.text)));
        this.showCycle = kind != null && kind.cyclesText();
        this.showCycle2 = condition && step != null && "HEALTH".equals(step.text);
        this.showAmount = kind != null && kind.hasAmount() && !(condition && step != null && !"HEALTH".equals(step.text));
        this.showAmount2 = kind != null && kind.hasAmount2();
        this.showFlag = kind != null && kind.hasFlag();
        int row = this.inspectY + 22;
        this.textBoxY = -1;
        this.text2BoxY = -1;
        if (this.showTextBox) {
            this.textBoxY = row;
            row += 24;
        }
        if (this.showText2Box) {
            this.text2BoxY = row;
            row += 24;
        }
        this.controlY = row;
        this.amountY = -1;
        this.amount2Y = -1;
        this.amount3Y = -1;
        this.amount4Y = -1;
        if (this.showCycle) {
            row += 24;
        }
        if (this.showCycle2) {
            row += 24;
        }
        if (this.showFlag) {
            row += 24;
        }
        if (condition && step != null && "LOOKING".equals(step.text)) {
            row += 24;
        }
        if (this.showAmount) {
            this.amountY = row;
            row += 24;
        }
        if (kind == MacroKind.AIM) {
            this.amount2Y = row;
            row += 24;
            this.amount3Y = row;
            row += 24;
            this.amount4Y = row;
        } else if (this.showAmount2) {
            this.amount2Y = row;
        }
    }

    private List<Spot> buildSpots() {
        this.measure();
        List<Spot> spots = new ArrayList<>();
        int x = this.panelX + 12;
        spots.add(new Spot(x, this.headerY, 46, 21, "back", "BACK"));
        if (this.macro != null) {
            x = this.nameX + this.nameW + 6;
            String bind = this.binding ? "PRESS" : MacroLibrary.keyName(this.macro.keyCode);
            spots.add(new Spot(x, this.headerY, 72, 21, "bind", bind));
            x += 78;
            spots.add(new Spot(x, this.headerY, 52, 21, "loop", this.macro.loop ? "LOOP" : "ONCE"));
            x += 58;
            spots.add(new Spot(x, this.headerY, 40, 21, "run", "RUN"));
            spots.add(new Spot(this.panelX + this.panelW - 64, this.headerY, 52, 21, "delete", "DELETE"));
        }

        if (this.macro == null) {
            return spots;
        }

        int rowY = this.bodyY + 20;
        int end = Math.min(this.steps().size(), this.stepScroll + this.visibleRows);
        for (int index = this.stepScroll; index < end; index++) {
            MacroStep step = this.steps().get(index);
            MacroKind kind = MacroKind.from(step.type);
            String label = (index + 1) + "  " + (kind == null ? step.type : kind.summary(step));
            spots.add(new Spot(this.stepsX + 6, rowY, this.stepsW - 12, 20, "step:" + index, label));
            rowY += 22;
        }

        int folders = MacroKind.FOLDERS.length;
        int folderW = Math.max(24, (this.rightW - 16 - (folders - 1) * 3) / folders);
        int folderX = this.rightX + 8;
        int folderY = this.paletteY + 18;
        for (String name : MacroKind.FOLDERS) {
            String label = switch (name) {
                case "ITEMS" -> "ITEM";
                case "COMBAT" -> "HIT";
                default -> name;
            };
            spots.add(new Spot(folderX, folderY, folderW, 20, "folder:" + name, label));
            folderX += folderW + 3;
        }
        List<MacroKind> kinds = new ArrayList<>();
        for (MacroKind kind : MacroKind.values()) {
            if (kind.folder.equals(this.folder)) {
                kinds.add(kind);
            }
        }
        int columns = 2;
        int buttonW = Math.max(30, (this.rightW - 16 - 4) / columns);
        int buttonX = this.rightX + 8;
        int buttonY = folderY + 24;
        int column = 0;
        for (MacroKind kind : kinds) {
            spots.add(new Spot(buttonX, buttonY, buttonW, 20, "add:" + kind.name(), kind.title.toUpperCase(Locale.ROOT)));
            column++;
            if (column == columns) {
                column = 0;
                buttonX = this.rightX + 8;
                buttonY += 22;
            } else {
                buttonX += buttonW + 4;
            }
        }

        MacroStep step = this.selectedStep();
        MacroKind kind = step == null ? null : MacroKind.from(step.type);
        int cx = this.rightX + 8;
        int cy = this.controlY;
        if (this.showCycle && kind != null) {
            spots.add(new Spot(cx, cy, Math.min(140, this.rightW - 16), 20, "cycle", step.text == null || step.text.isBlank() ? "SET" : step.text));
            cy += 24;
        }
        if (this.showCycle2) {
            String fallback = kind == MacroKind.AIM ? "RIGHT" : "BELOW";
            spots.add(new Spot(cx, cy, 84, 20, "cycle2", step.text2 == null || step.text2.isBlank() ? fallback : step.text2));
            cy += 24;
        }
        if (this.showFlag && kind != null) {
            spots.add(new Spot(cx, cy, Math.min(150, this.rightW - 16), 20, "flag", kind.flagLabel(step)));
            cy += 24;
        }
        if (kind == MacroKind.IF && step != null && "LOOKING".equals(step.text)
            || kind == MacroKind.IF_ELSE && step != null && "LOOKING".equals(step.text)) {
            String picked = step.text2 == null || step.text2.isBlank() ? "PICK BLOCK" : BlockStates.shortName(step.text2);
            spots.add(new Spot(cx, cy, Math.min(180, this.rightW - 16), 20, "pick", picked));
            cy += 24;
        }
        if (this.showAmount && kind != null) {
            this.addNumberRow(spots, this.amountY, "dec", "inc");
        }
        if (kind == MacroKind.AIM) {
            this.addNumberRow(spots, this.amount2Y, "dec2", "inc2");
            this.addNumberRow(spots, this.amount3Y, "dec3", "inc3");
            this.addNumberRow(spots, this.amount4Y, "dec4", "inc4");
            cy = this.amount4Y + 24;
        } else if (this.showAmount2 && kind != null) {
            this.addNumberRow(spots, this.amount2Y, "dec2", "inc2");
            cy = this.amount2Y + 24;
        } else if (this.amountY >= 0) {
            cy = this.amountY + 24;
        }
        if (kind == MacroKind.IF_ELSE && step != null) {
            spots.add(new Spot(cx, cy, 72, 20, "ifsteps", "IF"));
            spots.add(new Spot(cx + 76, cy, 72, 20, "elsesteps", "ELSE"));
            cy += 24;
        }
        if (step != null) {
            spots.add(new Spot(cx, cy, 36, 20, "up", "UP"));
            spots.add(new Spot(cx + 40, cy, 48, 20, "down", "DOWN"));
            spots.add(new Spot(cx + 92, cy, 64, 20, "remove", "REMOVE"));
        }
        return spots;
    }

    private void addNumberRow(List<Spot> spots, int y, String decrease, String increase) {
        if (y < 0) {
            return;
        }
        spots.add(new Spot(this.rightX + 52, y, 18, 20, decrease, "-"));
        spots.add(new Spot(this.rightX + 118, y, 18, 20, increase, "+"));
    }

    private int rowAt(double mouseY) {
        if (this.macro == null) {
            return -1;
        }
        int local = (int) mouseY - (this.bodyY + 20);
        if (local < 0) {
            return this.stepScroll;
        }
        int row = this.stepScroll + local / 22;
        return Math.max(0, Math.min(this.steps().size() - 1, row));
    }

    private int stepIndex(Spot spot) {
        try {
            return Integer.parseInt(spot.id.substring(5));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static String next(String[] options, String current) {
        if (options.length == 0) {
            return current == null ? "" : current;
        }
        for (int index = 0; index < options.length; index++) {
            if (options[index].equalsIgnoreCase(current)) {
                return options[(index + 1) % options.length];
            }
        }
        return options[0];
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

    private static final class Spot {
        private final int x;
        private final int y;
        private final int w;
        private final int h;
        private final String id;
        private final String label;

        private Spot(int x, int y, int w, int h, String id, String label) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.id = id;
            this.label = label;
        }
    }
}
