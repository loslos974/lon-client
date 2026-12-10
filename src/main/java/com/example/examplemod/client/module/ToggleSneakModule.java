package com.example.examplemod.client.module;

/** The sneak key latches until you tap it again. */
public final class ToggleSneakModule extends Module {
    private boolean held;
    private boolean latched;

    public ToggleSneakModule() {
        super("TOGGLE SNEAK", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    public boolean sneak(boolean keyDown) {
        if (!this.isEnabled()) {
            this.latched = false;
            this.held = keyDown;
            return keyDown;
        }
        if (keyDown && !this.held) {
            this.latched = !this.latched;
        }
        this.held = keyDown;
        return keyDown || this.latched;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) {
            this.latched = false;
        }
    }

    @Override
    public String panelNote() {
        return "Tap sneak to stay crouched. Tap it again to stand up.";
    }
}
