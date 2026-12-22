package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.client.render.Canvas;
import com.example.examplemod.client.render.UiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiScreen extends Screen {
    private final ExampleModClient lon;
    private final Menu menu;
    private final GuiMotion.Clock clock = new GuiMotion.Clock();
    private float progress;
    private boolean closing;

    public ClickGuiScreen(ExampleModClient lon) {
        super(Component.literal("Lon 11"));
        this.lon = lon;
        menu = new Menu(lon.config, () -> minecraft.setScreen(new HudEditorScreen(lon, this)), this::onClose);
    }

    @Override protected void init() { progress = 0; closing = false; clock.reset();
        menu.clearKeys();
        for(var mapping:minecraft.options.keyMappings) {
            var key=net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(mapping);
            if(key.getValue()<0)continue;
            int code=key.getType()==com.mojang.blaze3d.platform.InputConstants.Type.MOUSE?
                com.example.examplemod.client.module.Module.mouseBind(key.getValue()):key.getValue();
            menu.gameKey(code,Component.translatable(mapping.getName()).getString());
        }
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}
    @Override public void removed() { super.removed(); menu.release(); lon.config.flush(); }
    @Override public void onClose() { closing = true; }

    private float scale() { return UiRenderer.scale(width, height, lon.config.guiScale(), true); }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float dt = clock.tick();
        float speed = ModuleManager.MOTION.isEnabled() ? ModuleManager.MOTION.value("Speed") / 100f : 1000;
        progress = Math.clamp(progress + (closing ? -9f : 5.5f) * speed * dt, 0f, 1f);
        if (closing && progress <= 0) { minecraft.setScreen(null); return; }
        float scale = scale();
        Canvas c = lon.ui().begin(width, height, scale);
        menu.draw(c, mouseX / scale, mouseY / scale, dt, GuiMotion.easeOut(progress));
        lon.ui().submit(graphics, c, scale);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (!closing) menu.click((float) e.x() / scale(), (float) e.y() / scale(), e.button());
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!closing) menu.drag((float) e.x() / scale(), (float) e.y() / scale());
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { menu.release(); return true; }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        long window = minecraft.getWindow().handle();
        boolean ctrl = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == 1
            || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == 1;
        if (!closing && vertical != 0) menu.wheel((float) x / scale(), (float) y / scale(), vertical, ctrl);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) { if (!closing) menu.key(e.key(), e.modifiers()); return true; }
    @Override public boolean charTyped(CharacterEvent e) { if (!closing) menu.type(e.codepoint()); return true; }
}
