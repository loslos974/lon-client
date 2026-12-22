package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import static com.example.examplemod.client.module.ModuleManager.AUTO_TOOL;

final class Mining {
    private int prior = -1, selected = -1;
    private boolean override;
    void clear() { prior = selected = -1; override = false; }

    boolean tick(Minecraft mc, boolean allowed) {
        var inv = mc.player.getInventory();
        if (prior >= 0 && inv.getSelectedSlot() != selected) { clear(); override = true; }
        if (!allowed || !AUTO_TOOL.isEnabled() || !mc.options.keyAttack.isDown()) {
            if (prior >= 0 && AUTO_TOOL.on("Switch back")) inv.setSelectedSlot(prior);
            clear();
            return false;
        }
        if (override) return false;
        if (!(mc.hitResult instanceof BlockHitResult h) || h.getType()!=HitResult.Type.BLOCK) return prior >= 0;
        var state = mc.level.getBlockState(h.getBlockPos());
        int best = inv.getSelectedSlot();
        float speed = inv.getItem(best).getDestroySpeed(state);
        for (int i=0;i<9;i++) {
            var stack = inv.getItem(i);
            if (stack.isEmpty() || AUTO_TOOL.on("Protect tools") && stack.isDamageableItem()
                    && stack.getMaxDamage()-stack.getDamageValue() <= 2) continue;
            float next = stack.getDestroySpeed(state);
            if (next > speed) { speed = next; best = i; }
        }
        if (best != inv.getSelectedSlot()) {
            if (prior < 0) prior = inv.getSelectedSlot();
            inv.setSelectedSlot(selected = best);
        }
        return prior >= 0;
    }
}
