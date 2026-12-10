package com.example.examplemod.client.module;

import com.example.examplemod.mixin.ClientInputAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/**
 * The AUTISM auto totem: Switch, Smart, and PickUp swaps, health and hole thresholds,
 * explosion and fall prediction, and a short movement pause while the hand is busy.
 */
public final class AutoTotemModule extends Module {
    private static final String[] MODES = {"Switch", "Smart", "PickUp"};

    private final autismclient.modules.AutoTotemModule engine = new autismclient.modules.AutoTotemModule();
    private int mode = readChoice("totem_mode", 0);
    private boolean health = readBool("totem_health", true);
    private int threshold = readBound("totem_threshold", 14, 0, 20);
    private boolean safety = readBool("totem_safety", true);
    private int safeThreshold = readBound("totem_safe", 10, 0, 20);
    private boolean switchBack = readBool("totem_switch_back", true);
    private boolean pauseMovement = readBool("totem_pause", true);
    private boolean noRender = readBool("totem_no_render", true);
    private boolean predictExplosions = readBool("totem_explosions", true);
    private boolean predictFall = readBool("totem_fall", true);
    private boolean missingArmor = readBool("totem_armor", true);

    public AutoTotemModule() {
        super("AUTO TOTEM", -1, Category.BETA);
    }

    public void tick(Minecraft client) {
        this.pushSettings();
        this.engine.setEnabled(this.isEnabled());
        if (this.isEnabled()) {
            this.engine.preMovementTick();
        }
    }

    public void applyInput(ClientInput input) {
        Input original = ((ClientInputAccessor) input).examplemod$getKeyPresses();
        Input next = autismclient.modules.AutoTotemModule.modifyMovementInput(input, original);
        if (next == original) {
            return;
        }
        ClientInputAccessor accessor = (ClientInputAccessor) input;
        accessor.examplemod$setKeyPresses(next);
        accessor.examplemod$setMoveVector(new Vec2(0.0F, 0.0F));
    }

    public boolean operationActive() {
        return autismclient.modules.AutoTotemModule.operationActive();
    }

    public boolean movementPaused() {
        return autismclient.modules.AutoTotemModule.movementInputPaused();
    }

    public boolean hidesTotemAnimation() {
        return this.isEnabled() && this.noRender && autismclient.modules.AutoTotemModule.hidesTotemAnimation();
    }

    public String getModeName() {
        return MODES[this.mode];
    }

    public boolean usesHealth() {
        return this.health;
    }

    public int getThreshold() {
        return this.threshold;
    }

    public boolean usesSafety() {
        return this.safety;
    }

    public int getSafeThreshold() {
        return this.safeThreshold;
    }

    public boolean switchesBack() {
        return this.switchBack;
    }

    public boolean pausesMovement() {
        return this.pauseMovement;
    }

    public boolean hidesPop() {
        return this.noRender;
    }

    public boolean predictsExplosions() {
        return this.predictExplosions;
    }

    public boolean predictsFall() {
        return this.predictFall;
    }

    public boolean wantsArmor() {
        return this.missingArmor;
    }

    public String getHoleLabel() {
        return this.safety ? "HOLE  " + this.safeThreshold : "HOLE OFF";
    }

    public void cycleMode() {
        this.mode = (this.mode + 1) % MODES.length;
        saveSetting("totem_mode", Integer.toString(this.mode));
    }

    public void toggleHealth() {
        this.health = !this.health;
        saveSetting("totem_health", Boolean.toString(this.health));
    }

    public void cycleThreshold() {
        this.threshold = this.threshold >= 20 ? 0 : this.threshold + 1;
        saveSetting("totem_threshold", Integer.toString(this.threshold));
    }

    public void clickHole() {
        if (!this.safety) {
            this.safety = true;
        } else if (this.safeThreshold >= 20) {
            this.safety = false;
            this.safeThreshold = 0;
        } else {
            this.safeThreshold++;
        }
        saveSetting("totem_safety", Boolean.toString(this.safety));
        saveSetting("totem_safe", Integer.toString(this.safeThreshold));
    }

    public void toggleSwitchBack() {
        this.switchBack = !this.switchBack;
        saveSetting("totem_switch_back", Boolean.toString(this.switchBack));
    }

    public void togglePause() {
        this.pauseMovement = !this.pauseMovement;
        saveSetting("totem_pause", Boolean.toString(this.pauseMovement));
    }

    public void toggleNoRender() {
        this.noRender = !this.noRender;
        saveSetting("totem_no_render", Boolean.toString(this.noRender));
    }

    public void toggleExplosions() {
        this.predictExplosions = !this.predictExplosions;
        saveSetting("totem_explosions", Boolean.toString(this.predictExplosions));
    }

    public void toggleFall() {
        this.predictFall = !this.predictFall;
        saveSetting("totem_fall", Boolean.toString(this.predictFall));
    }

    public void toggleArmor() {
        this.missingArmor = !this.missingArmor;
        saveSetting("totem_armor", Boolean.toString(this.missingArmor));
    }

    private void pushSettings() {
        this.engine.setValue("switch-mode", MODES[this.mode]);
        this.engine.setValue("health", Boolean.toString(this.health));
        this.engine.setValue("health-threshold", Integer.toString(this.threshold));
        this.engine.setValue("safety", Boolean.toString(this.safety));
        this.engine.setValue("safe-health-threshold", Integer.toString(this.safeThreshold));
        this.engine.setValue("switch-back", Boolean.toString(this.switchBack));
        this.engine.setValue("pause-movement", Boolean.toString(this.pauseMovement));
        this.engine.setValue("no-render", Boolean.toString(this.noRender));
        this.engine.setValue("predict-explosions", Boolean.toString(this.predictExplosions));
        this.engine.setValue("predict-fall-damage", Boolean.toString(this.predictFall));
        this.engine.setValue("missing-armor", Boolean.toString(this.missingArmor));
    }

    private static int readChoice(String key, int fallback) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 0 && parsed < MODES.length ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int readBound(String key, int fallback, int min, int max) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= min && parsed <= max ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
