package com.example.examplemod.client.module;

import java.util.List;
import com.example.examplemod.client.render.KnifeModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/** First-person cosmetics. All animation phases follow the rendered player tick. */
public final class CsKnivesModule extends Module implements VisualOptions {
    private final Option blade = Option.choice("cs_knives_blade", "Sword model", 0,
        "Karambit", "Butterfly", "Katana", "Bayonet", "Sun guard", "Prism staff", "Original");
    private final Option tools = Option.choice("cs_knives_tools","Compass scanner & rod hook",0,"Off","On");
    private final Option axe = Option.choice("cs_knives_axe", "Axe model", 1, "Original", "Chainsaw");
    private final Option finish = Option.choice("cs_knives_finish", "Finish", 0,
        "Glacier", "Ember", "Amethyst", "Jade", "Gold");
    private final Option size = Option.slider("cs_knives_size", "Scale", 0.65F, 1.35F, 0.05F, 1);
    private final Option motion = Option.slider("cs_knives_motion", "Swing strength", 0, 1.4F, 0.05F, 1);
    private final Option flourish = Option.choice("cs_knives_inspect", "Idle flourish", 1, "Off", "On");
    private final Option interval = Option.slider("cs_knives_interval", "Flourish interval (s)", 3, 20, 1, 8);
    private final List<Option> options = List.of(blade, axe, tools, finish, size, motion, flourish, interval);

    public CsKnivesModule() {
        super("CS KNIVES", -1, Category.VISUAL);
    }

    @Override public List<Option> visualOptions() { return options; }

    private static float ease(float t, float from, float to) {
        float u = Math.clamp((t-from)/(to-from),0,1);
        return u*u*(3-2*u);
    }

    public boolean submit(ItemStack stack, boolean left, float time, float swing, float equip,
                          PoseStack pose, SubmitNodeCollector collector, int light) {
        if (!isEnabled() || stack.isEmpty()) return false;
        int model;
        if (stack.is(ItemTags.SWORDS) && blade.index()!=6) model = blade.index()<4 ? blade.index() : blade.index()+1;
        else if (axe.index() == 1 && stack.is(ItemTags.AXES)) model = KnifeModels.SAW;
        else if (tools.index()==1 && stack.is(net.minecraft.world.item.Items.COMPASS)) model = KnifeModels.SCANNER;
        else if (tools.index()==1 && stack.is(net.minecraft.world.item.Items.FISHING_ROD)) model = KnifeModels.HOOK;
        else return false;

        float side = left ? -1 : 1;
        float phase = time % (interval.value() * 20) / 28;
        float inspect = flourish.index() == 1 && phase < 1 ? phase * phase * (3 - 2 * phase) : 0;
        float lift = (float) Math.sin(Math.PI * inspect);
        float slash = (float) Math.pow(Math.sin(Math.PI * swing), 2) * motion.value();
        // Each stroke accelerates through the centre, then eases back to the grip.
        float wind = ease(swing,0,.19f);
        float cut = ease(swing,.15f,.58f);
        float recover = 1-ease(swing,.58f,1);
        float arc = (float)Math.sin(Math.PI*cut)*motion.value();
        float reach = (wind*.15f-cut*.79f)*recover*motion.value();
        float scissors = (ease(swing,0,.23f)-ease(swing,.23f,.44f)
            +.68f*(ease(swing,.44f,.62f)-ease(swing,.62f,.82f)))*motion.value();
        float idle = (float) Math.sin(time * 0.105);
        float draw = Math.clamp(equip, 0, 1);
        float roll = switch (model) {
            case 0 -> 18 + 360 * inspect + 78 * slash;
            case 1 -> 31 - 22 * lift + 56 * slash;
            case 2 -> 32 + 33 * lift + 68 * slash;
            case 3 -> 27 + 21 * lift + 16 * slash;
            case KnifeModels.SCANNER -> 9 - 12 * lift + 11 * slash;
            default -> 38 - 20 * lift + 26 * slash;
        };
        pose.pushPose();
        pose.translate(side * (0.42F - 0.24F * slash - 0.08F * lift),
            -0.29F + idle * 0.008F - 0.62F * draw + 0.11F * lift + 0.09F * slash,
            -0.84F - (model == 3 ? 0.32F : 0.09F) * slash);
        if (model == KnifeModels.SAW) {
            pose.translate(side*(reach+.17f*slash), .24f*wind*recover-.42f*cut*recover-.08f*slash, .08f*arc);
            roll += (-48*wind+81*cut)*recover*motion.value();
            pose.mulPose(Axis.YP.rotationDegrees(-side*24*arc));
        } else if (model == 0) {
            pose.translate(side*(reach*.92f+.11f*slash), .22f*arc-.13f*cut*recover, .11f*arc);
            roll += (-62*wind+128*cut)*recover*motion.value();
            pose.mulPose(Axis.XP.rotationDegrees(32*arc-23*slash));
        } else if (model == 1) {
            pose.translate(-side*.19f*slash,.10f*scissors,.09f*slash);
            roll += 38*slash-42*scissors;
        }
        pose.mulPose(Axis.ZP.rotationDegrees(side * (roll - 34 * draw)));
        pose.mulPose(Axis.XP.rotationDegrees(-17 - 22 * draw - (model == 3 ? 48 : 10) * slash));
        pose.mulPose(Axis.YP.rotationDegrees(side * (17 + 25 * lift + 2.4F * idle)));
        float scale = size.value() * (model == 2 ? 0.030F : 0.035F);
        // A half turn swaps sides while keeping the outward winding of these two-sided models.
        if (left) pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(scale, scale, scale);
        KnifeModels.submit(model, finish.index(), time, inspect, model==1 ? scissors : slash, draw, pose, collector, light);
        pose.popPose();
        return true;
    }
}
