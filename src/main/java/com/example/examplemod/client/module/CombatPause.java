package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;

/** Shared stand-down used by the auto clicker and trigger bot. */
final class CombatPause {
    private CombatPause() {
    }

    static boolean blocks(Minecraft client) {
        if (ModuleManager.SCAFFOLD.blocksCombat()) {
            return true;
        }
        if (ModuleManager.AUTO_TOTEM.operationActive()) {
            return true;
        }
        if (ModuleManager.PEARL_CATCH.silentRotation() != null
            || ModuleManager.INSTA_CHARGE.silentRotation() != null
            || ModuleManager.AUTO_POT.silentRotation() != null
            || ModuleManager.CRYSTAL_AURA.silentRotation() != null) {
            return true;
        }
        return ModuleManager.KILL_AURA.silentPacketRotation() != null;
    }
}
