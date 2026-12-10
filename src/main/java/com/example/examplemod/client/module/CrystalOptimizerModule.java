package com.example.examplemod.client.module;

import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/** Removes a locally attacked crystal immediately while the server confirms the hit. */
public final class CrystalOptimizerModule extends Module {

    public CrystalOptimizerModule() {
        super("CRYSTAL OPTIMIZER", -1, Category.COMBAT);
    }

    public void afterLocalAttack(EndCrystal crystal) {
        if (this.isEnabled() && crystal != null && crystal.isAlive() && crystal.level().isClientSide()) {
            crystal.discard();
        }
    }

    @Override
    public String panelNote() {
        return "Removes an attacked crystal on your client immediately. The server still confirms the hit.";
    }
}
