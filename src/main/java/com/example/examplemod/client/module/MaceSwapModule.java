package com.example.examplemod.client.module;

import com.example.examplemod.client.RealInput;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Presses the real hotbar key for a mace before the attack key is handled, then presses the old slot
 * a few ticks later so the selection is visible. Density is preferred. Breach is the fallback.
 */
public final class MaceSwapModule extends Module {
    private float minFall = 1.5F;
    private int returnSlot = -1;
    private int returnIn;

    public MaceSwapModule() {
        super("MACE SWAP", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
        try {
            String saved = getSavedSetting("mace_min_fall");
            if (saved != null) {
                this.minFall = clampFall(Float.parseFloat(saved));
            }
        } catch (NumberFormatException ignored) {
        }
    }

    public float getMinFall() {
        return this.minFall;
    }

    public void setMinFall(float minFall) {
        this.minFall = clampFall(minFall);
        saveSetting("mace_min_fall", Float.toString(this.minFall));
    }

    /** Call at the start of key handling, before vanilla reads the hotbar keys and the attack key. */
    public void beforeKeybinds(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.options == null || client.gui.screen() != null
            || this.returnSlot >= 0) {
            return;
        }
        KeyMapping attack = client.options.keyAttack;
        int clicks = 0;
        while (attack.consumeClick()) {
            clicks++;
        }
        if (clicks == 0) {
            return;
        }
        this.swapToMace(client);
        this.replay(client, clicks);
    }

    /** Trigger bot and other queued attacks use the same hotbar press as a real left click. */
    public void beforeQueuedAttack(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.options == null || client.gui.screen() != null
            || this.returnSlot >= 0) {
            return;
        }
        this.swapToMace(client);
    }

    private void swapToMace(Minecraft client) {
        LocalPlayer player = client.player;
        int current = player.getInventory().getSelectedSlot();
        int maceSlot = this.canSwap(player) ? this.pickMace(player) : -1;
        if (maceSlot < 0 || maceSlot == current) {
            return;
        }
        this.returnSlot = current;
        this.returnIn = 4;
        RealInput.hotbar(client, maceSlot);
    }

    public void tick(Minecraft client) {
        if (this.returnSlot < 0 || client.player == null || client.gui.screen() != null) {
            return;
        }
        this.returnIn--;
        if (this.returnIn > 0) {
            return;
        }
        RealInput.hotbar(client, this.returnSlot);
        this.returnSlot = -1;
    }

    private void replay(Minecraft client, int clicks) {
        for (int i = 0; i < clicks; i++) {
            RealInput.attack(client);
        }
    }

    private boolean canSwap(LocalPlayer player) {
        if (player.isUsingItem() || !this.falling(player)) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        return !held.isEmpty()
            && !(held.getItem() instanceof MaceItem)
            && (held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES));
    }

    private boolean falling(LocalPlayer player) {
        return !player.onGround()
            && !player.isInLiquid()
            && !player.onClimbable()
            && !player.getAbilities().flying
            && player.getDeltaMovement().y < 0.0
            && player.fallDistance >= this.minFall;
    }

    private int pickMace(LocalPlayer player) {
        int densitySlot = -1;
        int breachSlot = -1;
        int anySlot = -1;
        int densityLevel = 0;
        int breachLevel = 0;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!(stack.getItem() instanceof MaceItem)) {
                continue;
            }
            if (anySlot < 0) {
                anySlot = slot;
            }
            int density = enchantmentLevel(player, stack, Enchantments.DENSITY);
            int breach = enchantmentLevel(player, stack, Enchantments.BREACH);
            if (density > densityLevel) {
                densityLevel = density;
                densitySlot = slot;
            }
            if (breach > breachLevel) {
                breachLevel = breach;
                breachSlot = slot;
            }
        }
        if (densitySlot >= 0) {
            return densitySlot;
        }
        if (breachSlot >= 0) {
            return breachSlot;
        }
        return anySlot;
    }

    private static int enchantmentLevel(LocalPlayer player, ItemStack stack, ResourceKey<Enchantment> key) {
        try {
            Holder<Enchantment> holder = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(key);
            return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static float clampFall(float fall) {
        return Math.max(0.5F, Math.min(8.0F, fall));
    }
}
