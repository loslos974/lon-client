package com.example.examplemod.mixin;

import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface HoveredSlotAccessor {
    @Accessor("hoveredSlot")
    Slot lonClient$hoveredSlot();
}
