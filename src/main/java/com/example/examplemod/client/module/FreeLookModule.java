package com.example.examplemod.client.module;

import net.minecraft.client.CameraType;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Freelook controls inspired by Celibistrial's Freelook project. */
public final class FreeLookModule extends Module {
    private volatile boolean heldByKey;
    private volatile boolean silentAimActive;
    private volatile boolean initialized;
    private volatile float yaw;
    private volatile float pitch;
    private float anchorYaw;
    private boolean toggleMode = readBoolean("freelook_toggle_mode", false);
    private float maxYaw = readMaxYaw();
    private int perspective = readPerspective();
    private boolean previousKeyDown;
    private boolean perspectiveChanged;
    private CameraType previousPerspective;
    private CameraType activePerspective;

    public FreeLookModule() {
        super("FREE LOOK", GLFW.GLFW_KEY_G, Category.VISUAL);
    }

    @Override
    public boolean isEnabled() {
        return super.isEnabled() || this.heldByKey;
    }

    public boolean isCameraOverrideActive() {
        return this.initialized && (this.isEnabled() || this.silentAimActive);
    }

    public float getYaw() { return this.yaw; }
    public float getPitch() { return this.pitch; }
    public float getMaxYaw() { return this.maxYaw; }
    public boolean isToggleMode() { return this.toggleMode; }

    /** Sets the camera yaw/pitch directly. Internally driven by silent aim, freelook, and freecam. */
    public void setCameraRotation(float yaw, float pitch) {
        if (!this.initialized) this.captureCamera(Minecraft.getInstance());
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public String getPerspectiveName() {
        return switch (this.perspective) {
            case 1 -> "FIRST PERSON";
            case 2 -> "THIRD PERSON FRONT";
            default -> "THIRD PERSON BACK";
        };
    }

    public void setToggleMode(boolean toggleMode) {
        this.toggleMode = toggleMode;
        this.heldByKey = false;
        saveSetting("freelook_toggle_mode", Boolean.toString(toggleMode));
    }

    public void cyclePerspective() {
        this.perspective = this.perspective == 3 ? 1 : this.perspective + 1;
        saveSetting("freelook_perspective", Integer.toString(this.perspective));
    }

    public void setMaxYaw(float maxYaw) {
        this.maxYaw = Math.max(5.0F, Math.min(360.0F, maxYaw));
        saveSetting("freelook_max_yaw", Float.toString(this.maxYaw));
    }

    /** The module key acts as hold-to-look by default; toggle mode can be selected in the GUI. */
    public void updateKeyState(boolean down) {
        boolean pressed = down && !this.previousKeyDown;
        this.previousKeyDown = down;
        if (this.toggleMode) {
            if (pressed) super.toggle();
        } else {
            this.heldByKey = down;
        }
    }

    public void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            this.initialized = false;
            this.perspectiveChanged = false;
            return;
        }

        boolean userActive = this.isEnabled();
        boolean cameraNeeded = userActive || this.silentAimActive;
        if (cameraNeeded && !this.initialized) {
            this.captureCamera(client);
        }

        if (userActive && !this.perspectiveChanged) {
            this.previousPerspective = client.options.getCameraType();
            this.activePerspective = this.getConfiguredPerspective();
            if (this.previousPerspective == CameraType.FIRST_PERSON) {
                client.options.setCameraType(this.activePerspective);
            }
            this.perspectiveChanged = true;
        } else if (!userActive && !this.silentAimActive && this.perspectiveChanged) {
            client.options.setCameraType(this.previousPerspective);
            this.perspectiveChanged = false;
            this.activePerspective = null;
        }

        if (!cameraNeeded) this.initialized = false;
    }

    public void turn(double mouseX, double mouseY) {
        if (!this.isCameraOverrideActive()) return;
        this.pitch = Mth.clamp(this.pitch + (float) (mouseY * 0.15), -90.0F, 90.0F);
        float nextYaw = this.yaw + (float) (mouseX * 0.15);
        if (this.maxYaw < 360.0F) {
            float relative = Mth.clamp(Mth.wrapDegrees(nextYaw - this.anchorYaw), -this.maxYaw, this.maxYaw);
            nextYaw = this.anchorYaw + relative;
        }
        this.yaw = nextYaw;
    }

    public void beginSilentAim(Minecraft client) {
        if (!this.initialized) this.captureCamera(client);
        this.silentAimActive = true;
    }

    public void endSilentAim() {
        this.silentAimActive = false;
    }

    private CameraType getConfiguredPerspective() {
        return switch (this.perspective) {
            case 1 -> CameraType.FIRST_PERSON;
            case 2 -> CameraType.THIRD_PERSON_FRONT;
            default -> CameraType.THIRD_PERSON_BACK;
        };
    }

    private void captureCamera(Minecraft client) {
        if (client.gameRenderer == null) return;
        this.yaw = client.gameRenderer.mainCamera().yaw();
        this.pitch = client.gameRenderer.mainCamera().xRot();
        this.anchorYaw = this.yaw;
        this.initialized = true;
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static float readMaxYaw() {
        try {
            String value = getSavedSetting("freelook_max_yaw");
            return value == null ? 360.0F : Math.max(5.0F, Math.min(360.0F, Float.parseFloat(value)));
        } catch (NumberFormatException ignored) {
            return 360.0F;
        }
    }

    private static int readPerspective() {
        try {
            String value = getSavedSetting("freelook_perspective");
            return value == null ? 3 : Math.max(1, Math.min(3, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return 3;
        }
    }
}
