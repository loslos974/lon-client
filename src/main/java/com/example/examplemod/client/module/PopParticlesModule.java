package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.List;

public final class PopParticlesModule extends Module implements VisualOptions {
    private final Option look = Option.choice("pop_look", "Effect", 0, "CONFETTI", "SOUL SPIRAL", "LIGHTNING", "NOVA");
    private final Option scope = Option.choice("pop_scope", "Show for", 0, "NEARBY", "SELF ONLY");
    private final Option range = Option.slider("pop_range", "Range m", 8, 48, 1, 24);
    private final List<Option> options = List.of(look, scope, range);

    PopParticlesModule() { super("POP PARTICLES"); }
    @Override public List<Option> visualOptions() { return this.options; }
    @Override public String panelNote() { return "Plays an extra cosmetic burst when a totem activates."; }

    public void onPop(Entity entity) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || entity == null || client.player == null || entity.level() != client.level
            || (this.scope.index() == 1 && entity != client.player)
            || client.player.distanceToSqr(entity) > this.range.value() * this.range.value()) {
            return;
        }
        int design = switch (this.look.index()) { case 1 -> 9; case 2 -> 8; case 3 -> 1; default -> 16; };
        KillEffectModule.enqueue(entity, design, true);
    }
}
