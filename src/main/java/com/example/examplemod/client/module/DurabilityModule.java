package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** A banner when armor or the item in your hand drops under 15% durability. */
public final class DurabilityModule extends Module {
    private final boolean[] warned = new boolean[5];

    public DurabilityModule() {
        super("DURABILITY", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null) {
            return;
        }
        this.check(0, client.player.getItemBySlot(EquipmentSlot.HEAD), "Helmet");
        this.check(1, client.player.getItemBySlot(EquipmentSlot.CHEST), "Chestplate");
        this.check(2, client.player.getItemBySlot(EquipmentSlot.LEGS), "Leggings");
        this.check(3, client.player.getItemBySlot(EquipmentSlot.FEET), "Boots");
        this.check(4, client.player.getMainHandItem(), "Held item");
    }

    private void check(int index, ItemStack stack, String label) {
        if (stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            this.warned[index] = false;
            return;
        }
        int percent = Math.round((1.0F - stack.getDamageValue() / (float) stack.getMaxDamage()) * 100.0F);
        if (percent > 28) {
            this.warned[index] = false;
            return;
        }
        if (percent <= 15 && !this.warned[index]) {
            this.warned[index] = true;
            Notice.banner("Durability", label + " is at " + percent + "%");
        }
    }

    @Override
    public String panelNote() {
        return "A banner drops from the top when a piece is almost broken. It stays quiet.";
    }
}
