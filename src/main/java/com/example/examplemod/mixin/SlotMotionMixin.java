package com.example.examplemod.mixin;

import com.example.examplemod.client.MotionHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.IdentityHashMap;

@Mixin(AbstractContainerScreen.class)
public abstract class SlotMotionMixin {
    @Unique private final IdentityHashMap<Slot, ItemStack> lon$items = new IdentityHashMap<>();
    @Unique private final IdentityHashMap<Slot, Long> lon$changes = new IdentityHashMap<>();
    @Unique private boolean lon$shift;
    @Unique private final IdentityHashMap<Slot, Slot> lon$origin = new IdentityHashMap<>();
    @Unique private Slot lon$removed;
    @Unique private ItemStack lon$removedStack = ItemStack.EMPTY;
    @Unique private long lon$removedAt;

    @Inject(method="extractSlot", at=@At("HEAD"))
    private void lon$slide(GuiGraphicsExtractor g, Slot slot, int x, int y, CallbackInfo ci) {
        if (!MotionHud.slots()) return;
        ItemStack stack = slot.getItem();
        long now = System.nanoTime();
        ItemStack old = lon$items.get(slot);
        if (old == null || !ItemStack.matches(old,stack)) {
            lon$origin.remove(slot);
            if (old!=null && !stack.isEmpty()) {
                if (now-lon$removedAt<150000000L && ItemStack.matches(lon$removedStack,stack)) {
                    lon$origin.put(slot,lon$removed);
                } else {
                    for (var source:lon$items.entrySet()) {
                        if (source.getKey()!=slot && ItemStack.matches(source.getValue(),stack)
                            && !ItemStack.matches(source.getKey().getItem(),stack)) {
                            lon$origin.put(slot,source.getKey());
                            break;
                        }
                    }
                }
            }
            if (old!=null && !old.isEmpty()) {
                lon$removed=slot;
                lon$removedStack=old;
                lon$removedAt=now;
            }
            lon$items.put(slot,stack.copy());
            lon$changes.put(slot,now);
        }
        float t = (now-lon$changes.get(slot))/180000000f;
        if (t>=1 || stack.isEmpty()) return;
        lon$shift = true;
        g.pose().pushMatrix();
        Slot origin=lon$origin.get(slot);
        float weight=(1-t)*(1-t)*(1-t);
        g.pose().translate(origin==null?0:(origin.x-slot.x)*weight, (origin==null?7:origin.y-slot.y)*weight);
    }

    @Inject(method="extractSlot", at=@At("RETURN"))
    private void lon$restore(GuiGraphicsExtractor g, Slot slot, int x, int y, CallbackInfo ci) {
        if (lon$shift) g.pose().popMatrix();
        lon$shift=false;
    }
}
