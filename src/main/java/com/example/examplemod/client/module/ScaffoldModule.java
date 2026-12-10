package com.example.examplemod.client.module;

import autismclient.util.AutismScaffoldPlaceRenderer;
import com.example.examplemod.mixin.ClientInputAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;

/**
 * The AUTISM scaffold: Legit places with a silent grim aim, Rage builds ahead,
 * and Telly jumps the bridge. This module keeps the menu and drives that engine.
 */
public final class ScaffoldModule extends Module {
    private static final String[] MODES = {"Legit", "Rage", "Telly"};

    private final autismclient.modules.ScaffoldModule engine = new autismclient.modules.ScaffoldModule();
    private int mode = readChoice("scaffold_mode", 0);
    private boolean switchBack = readBool("scaffold_switch_back", true);
    private boolean removeLimits = readBool("scaffold_remove_limits", false);
    private int blocksAhead = readAhead("scaffold_ahead", 0);
    private boolean animation = readBool("scaffold_animation", true);

    public ScaffoldModule() {
        super("SCAFFOLD", -1, Category.BETA);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled()) {
            if (this.engine.isEnabled()) {
                this.engine.setEnabled(false);
            }
            return;
        }
        this.pushSettings();
        if (!this.engine.isEnabled()) {
            this.engine.setEnabled(true);
        }
        this.engine.preMovementTick();
        this.engine.tick();
    }

    public void flushPlace(LocalPlayer player) {
    }

    public void applyInput(ClientInput input) {
        if (!this.isEnabled()) {
            return;
        }
        Input original = ((ClientInputAccessor) input).examplemod$getKeyPresses();
        Input next = autismclient.modules.ScaffoldModule.modifyMovementInput(input, original);
        if (next == original) {
            return;
        }
        ClientInputAccessor accessor = (ClientInputAccessor) input;
        accessor.examplemod$setKeyPresses(next);
        float forward = (next.forward() ? 1.0F : 0.0F) - (next.backward() ? 1.0F : 0.0F);
        float strafe = (next.left() ? 1.0F : 0.0F) - (next.right() ? 1.0F : 0.0F);
        accessor.examplemod$setMoveVector(new Vec2(strafe, forward));
    }

    public void noteCamera(float yaw) {
    }

    public void clearCameraNote() {
    }

    public KillAuraRotations.Rotation silentRotation() {
        if (!this.isEnabled()) {
            return null;
        }
        autismclient.util.AutismRotationUtil.Rotation rotation =
            autismclient.modules.ScaffoldModule.activeOutgoingRotation();
        return rotation == null ? null : new KillAuraRotations.Rotation(rotation.yaw(), rotation.pitch());
    }

    public static float correctedMovementYaw(Entity entity, float vanillaYaw) {
        if (!ModuleManager.SCAFFOLD.isEnabled()) {
            return vanillaYaw;
        }
        return autismclient.modules.ScaffoldModule.correctedMovementYaw(entity, vanillaYaw);
    }

    public boolean blocksCombat() {
        if (!this.isEnabled()) {
            return false;
        }
        return autismclient.modules.ScaffoldModule.ownsTellyInput()
            || autismclient.modules.ScaffoldModule.reservesRageInput()
            || autismclient.modules.ScaffoldModule.hasActiveSilentMovementRotation();
    }

    @Override
    public void render(LevelRenderContext context) {
        if (!this.isEnabled() || !this.animation) {
            return;
        }
        long[] age = new long[1];
        BlockPos placed = AutismScaffoldPlaceRenderer.newest(age);
        if (placed == null || age[0] > 320_000_000L) {
            return;
        }
        double fade = 1.0 - age[0] / 320_000_000.0;
        int alpha = (int) (0x88 * fade);
        double scale = 0.15 + 0.85 * (1.0 - fade * fade);
        double pad = (1.0 - scale) * 0.5;
        AABB box = new AABB(placed.getX() + pad, placed.getY() + pad, placed.getZ() + pad,
            placed.getX() + 1 - pad, placed.getY() + 1 - pad, placed.getZ() + 1 - pad);
        Gizmos.cuboid(box, GizmoStyle.fill((alpha << 24) | 0xFF3B3B)).setAlwaysOnTop();
    }

    @Override
    protected String getToggleNote() {
        return MODES[this.mode];
    }

    public String getModeName() {
        return MODES[this.mode];
    }

    public boolean switchesBack() {
        return this.switchBack;
    }

    public boolean removesLimits() {
        return this.removeLimits;
    }

    public int getBlocksAhead() {
        return this.blocksAhead;
    }

    public boolean showsAnimation() {
        return this.animation;
    }

    public void cycleMode() {
        this.mode = (this.mode + 1) % MODES.length;
        saveSetting("scaffold_mode", Integer.toString(this.mode));
    }

    public void toggleSwitchBack() {
        this.switchBack = !this.switchBack;
        saveSetting("scaffold_switch_back", Boolean.toString(this.switchBack));
    }

    public void toggleRemoveLimits() {
        this.removeLimits = !this.removeLimits;
        saveSetting("scaffold_remove_limits", Boolean.toString(this.removeLimits));
    }

    public void cycleBlocksAhead() {
        this.blocksAhead = this.blocksAhead >= 4 ? 0 : this.blocksAhead + 1;
        saveSetting("scaffold_ahead", Integer.toString(this.blocksAhead));
    }

    public void toggleAnimation() {
        this.animation = !this.animation;
        saveSetting("scaffold_animation", Boolean.toString(this.animation));
    }

    private void pushSettings() {
        this.engine.setValue("mode", MODES[this.mode]);
        this.engine.setValue("switch-back", Boolean.toString(this.switchBack));
        this.engine.setValue("remove-limits", Boolean.toString(this.removeLimits));
        this.engine.setValue("rage-blocks", Integer.toString(this.blocksAhead));
        this.engine.setValue("place-animation", Boolean.toString(this.animation));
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

    private static int readAhead(String key, int fallback) {
        String value = getSavedSetting(key);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed >= 0 && parsed <= 4 ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
