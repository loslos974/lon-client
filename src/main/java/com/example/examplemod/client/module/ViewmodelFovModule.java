package com.example.examplemod.client.module;

import com.example.examplemod.client.ClientPreferences;
import com.example.examplemod.client.GuiMotion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Per-hand first-person transforms. Swing remapping only affects the submitted model pose. */
public final class ViewmodelFovModule extends Module implements VisualOptions {
    private final Option side = Option.choice("viewmodel_which_arm", "Hand", 0, "RIGHT", "LEFT");
    private final Option swingSpeed = Option.slider("viewmodel_swing_speed", "Swing speed ×", 0.4F, 2.0F, 0.05F, 1.0F);
    private final Option swingAngle = Option.slider("viewmodel_swing_angle", "Extra swing roll °", -45, 45, 1, 0);
    private final Hand right = new Hand("r");
    private final Hand left = new Hand("l");
    private final List<Option> all;
    private final List<Option> rightPage;
    private final List<Option> leftPage;
    private long frame;

    public ViewmodelFovModule() {
        super("VIEWMODEL", GLFW.GLFW_KEY_UNKNOWN, Category.VISUAL);
        this.setEnabled(true);
        this.leftPage = this.page(this.left);
        this.rightPage = this.page(this.right);
        var options = new ArrayList<>(this.rightPage);
        options.addAll(this.left.options);
        this.all = List.copyOf(options);
    }

    private List<Option> page(Hand hand) {
        var options = new ArrayList<Option>();
        options.add(this.side);
        options.addAll(hand.options);
        options.add(this.swingSpeed);
        options.add(this.swingAngle);
        return List.copyOf(options);
    }

    @Override public List<Option> visualOptions() { return this.side.index() == 0 ? this.rightPage : this.leftPage; }
    @Override public List<Option> allVisualOptions() { return this.all; }
    @Override public String panelNote() { return "Independent hand poses; swing speed is visual only."; }

    public float remapSwing(float progress) {
        if (!this.isEnabled() || progress <= 0 || progress >= 1.0F || Math.abs(this.swingSpeed.value() - 1) < 0.001F) {
            return progress;
        }
        return (float) Math.pow(progress, 1.0F / this.swingSpeed.value());
    }

    public void apply(PoseStack pose, boolean leftHand, float swingProgress) {
        long now = System.nanoTime();
        float dt = this.frame == 0 ? 1 / 60.0F : Math.min(0.05F, (now - this.frame) / 1e9F);
        this.frame = now;
        float timeConstant = ClientPreferences.anim("blend") ? 0.075F : 0;
        this.right.follow(this.isEnabled(), dt, timeConstant);
        this.left.follow(this.isEnabled(), dt, timeConstant);
        float[] v = (leftHand ? this.left : this.right).shown;
        float swing = this.isEnabled() ? (float) Math.sin(Math.PI * GuiMotion.clamp01(swingProgress)) * this.swingAngle.value() : 0;
        pose.translate(v[0], v[1], v[2]);
        if (v[4] != 0) pose.mulPose(Axis.XP.rotationDegrees(v[4]));
        if (v[5] != 0) pose.mulPose(Axis.YP.rotationDegrees(v[5]));
        if (v[6] != 0 || swing != 0) pose.mulPose(Axis.ZP.rotationDegrees(v[6] + (leftHand ? -swing : swing)));
        pose.scale(v[3], v[3], v[3]);
    }

    private static final class Hand {
        private final List<Option> options;
        private final float[] shown = new float[7];

        Hand(String hand) {
            String prefix = "viewmodel_" + hand + "_";
            this.options = List.of(
                position(prefix, "x"), position(prefix, "y"), position(prefix, "z"),
                Option.slider(prefix + "size", "Scale ×", 0.2F, 2.0F, 0.01F, 1).legacyKey("viewmodel_size"),
                Option.slider(prefix + "pitch", "Pitch °", -90, 90, 1, 0),
                Option.slider(prefix + "yaw", "Yaw °", -90, 90, 1, 0),
                Option.slider(prefix + "roll", "Roll °", -90, 90, 1, 0));
            for (int i = 0; i < this.shown.length; i++) this.shown[i] = this.options.get(i).value();
        }

        private static Option position(String prefix, String axis) {
            return Option.slider(prefix + axis, axis.toUpperCase(java.util.Locale.ROOT) + " offset", -2, 2, 0.01F, 0)
                .legacyKey("viewmodel_" + axis);
        }

        void follow(boolean enabled, float dt, float timeConstant) {
            for (int i = 0; i < this.shown.length; i++) {
                float target = enabled ? this.options.get(i).value() : i == 3 ? 1 : 0;
                this.shown[i] = timeConstant == 0 || Math.abs(target - this.shown[i]) < 0.0001F
                    ? target : GuiMotion.damp(this.shown[i], target, dt, timeConstant);
            }
        }
    }
}
