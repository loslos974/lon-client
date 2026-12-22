package com.example.examplemod.mixin;

import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Keep loaded terrain sections visible while the detached camera moves. */
@Mixin(SectionOcclusionGraph.class)
public abstract class FreecamChunkOcclusionMixin {
    @ModifyVariable(method = "runUpdates", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean lonClient$disableChunkOcclusionWhileFreecam(boolean smartCull) {
        return ModuleManager.FREECAM.isFreecamActive() ? false : smartCull;
    }
}
