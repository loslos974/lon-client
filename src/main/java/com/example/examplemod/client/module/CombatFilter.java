package com.example.examplemod.client.module;

import net.minecraft.world.entity.Entity;

/** Shared skip used by combat modules that pick a living target. */
public final class CombatFilter {
    private CombatFilter() {
    }

    public static boolean skip(Entity entity) {
        return ModuleManager.ANTI_BOT.ignores(entity)
            || ModuleManager.TEAMS.isTeammate(entity)
            || ModuleManager.FRIEND_GUARD.protects(entity);
    }
}
