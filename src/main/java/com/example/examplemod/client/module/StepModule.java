package com.example.examplemod.client.module;

/** Raises the step height so a full block ledge does not need a jump. */
public final class StepModule extends Module {
    private float height = readHeight();

    public StepModule() {
        super("STEP", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.BETA);
    }

    public float getHeight() {
        return this.height;
    }

    public void setHeight(float height) {
        this.height = Math.max(1.0F, Math.min(3.0F, height));
        saveSetting("step_height", Float.toString(this.height));
    }

    @Override
    public String panelNote() {
        return "Walk up ledges of this height without jumping.";
    }

    private static float readHeight() {
        String value = getSavedSetting("step_height");
        if (value == null) {
            return 1.0F;
        }
        try {
            return Math.max(1.0F, Math.min(3.0F, Float.parseFloat(value)));
        } catch (NumberFormatException ignored) {
            return 1.0F;
        }
    }
}
