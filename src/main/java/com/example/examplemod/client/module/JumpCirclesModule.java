package com.example.examplemod.client.module;

import java.util.ArrayDeque;
import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/** Depth-tested rings at the player's last grounded positions. */
public final class JumpCirclesModule extends Module implements VisualOptions {
    private final Option when = Option.choice("jump_rings_when", "Trigger", 2, "Takeoff", "Landing", "Both");
    private final Option style = Option.choice("jump_rings_style", "Shape", 1, "Ring", "Ripple", "Sparks");
    private final Option color = Option.color("jump_rings_color", "Color", 0x73D5FF,
        "jump_rings_red", "jump_rings_green", "jump_rings_blue");
    private final Option radius = Option.slider("jump_rings_radius", "Radius", 0.5F, 3, 0.1F, 1.5F);
    private final Option duration = Option.slider("jump_rings_length", "Lifetime (s)", 0.3F, 2, 0.1F, 0.9F);
    private final List<Option> options = List.of(when, style, color, radius, duration);
    private final ArrayDeque<Ring> rings = new ArrayDeque<>();
    private LocalPlayer actor;
    private boolean grounded;
    private Vec3 previous;
    private double peak;

    private record Ring(Vec3 center, int start, float lifetime) {}

    public JumpCirclesModule() { super("JUMP CIRCLES", -1, Category.AMBIENCE); }

    @Override public List<Option> visualOptions() { return options; }
    @Override public String panelNote() { return "Choose a takeoff or landing effect at your feet."; }

    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (!isEnabled() || player == null || !player.isAlive() || player.isInWater() || player.isPassenger()
            || player.getAbilities().flying || player.isFallFlying()) {
            rings.clear();
            actor = null;
            return;
        }
        if (player != actor || previous.distanceToSqr(player.position()) > 25) {
            actor = player;
            previous = player.position();
            peak = previous.y;
            grounded = player.onGround();
            rings.clear();
        }
        int tick = player.tickCount;
        while (!rings.isEmpty() && tick - rings.getFirst().start >= rings.getFirst().lifetime) rings.removeFirst();
        if (grounded && !player.onGround() && player.getDeltaMovement().y > 0.1 && when.index() != 1) {
            add(previous, tick);
        }
        if (!grounded && player.onGround() && peak - player.getY() > 0.5 && when.index() != 0) {
            add(player.position(), tick);
        }
        previous = player.position();
        grounded = player.onGround();
        peak = grounded ? previous.y : Math.max(peak, previous.y);
    }

    private void add(Vec3 center, int tick) {
        if (rings.size() == 6) rings.removeFirst();
        rings.addLast(new Ring(center.add(0, 0.035, 0), tick, duration.value() * 20));
    }

    @Override public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!isEnabled() || actor == null || client.player != actor || rings.isEmpty()) return;
        float now = actor.tickCount + client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        for (Ring ring : rings) {
            float t = Math.clamp((now - ring.start) / ring.lifetime, 0, 1);
            circle(ring.center, t);
            if (style.index() == 1 && t > 0.19F) circle(ring.center, (t - 0.19F) / 0.81F);
        }
    }

    private void circle(Vec3 center, float t) {
        double r = radius.value() * (1 - Math.pow(1 - t, 3));
        int alpha = Math.round(224 * (1 - t) * Math.min(1, t * 9));
        if (alpha < 2) return;
        int argb = alpha << 24 | color.rgb();
        boolean sparks = style.index() == 2;
        Vec3 prev = center.add(r, 0, 0);
        for (int i = 1; i <= 40; i++) {
            double a = i * Math.TAU / 40;
            double x = Math.cos(a) * r, z = Math.sin(a) * r;
            Vec3 next = center.add(x, 0, z);
            if (!sparks || i % 2 == 0) Gizmos.line(prev, next, argb, 2.3F - t);
            if (sparks && i % 4 == 0) {
                double y = Math.sin(Math.PI * t) * 0.47;
                Gizmos.line(center.add(x, y, z), center.add(1.05 * x, y + 0.12, 1.05 * z), argb, 1.7F);
            }
            prev = next;
        }
    }
}
