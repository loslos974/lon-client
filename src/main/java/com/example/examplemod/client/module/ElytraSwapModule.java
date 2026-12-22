package com.example.examplemod.client.module;

import com.example.examplemod.client.Notice;
import com.example.examplemod.mixin.GameModeCarriedInvoker;
import com.example.examplemod.mixin.MinecraftUseInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.AABB;

/**
 * Selects the hotbar slot that holds the elytra or chestplate, sends a right click, then selects
 * the slot that was held before. No inventory click is sent.
 * Keybind mode toggles on every press; auto mode equips a chestplate when a chosen target is below.
 */
public final class ElytraSwapModule extends Module {
    private boolean keyMode;
    private boolean players = true;
    private boolean hostiles = true;
    private float blocks = 5.0F;
    private boolean queued;
    private int cooldown;

    public ElytraSwapModule() {
        super("ELYTRA SWAP", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
        this.keyMode = "key".equals(getSavedSetting("elytra_swap_mode"));
        this.players = !"false".equals(getSavedSetting("elytra_swap_players"));
        this.hostiles = !"false".equals(getSavedSetting("elytra_swap_hostiles"));
        try {
            String saved = getSavedSetting("elytra_swap_blocks");
            if (saved != null) {
                this.blocks = clamp(Float.parseFloat(saved));
            }
        } catch (NumberFormatException ignored) {
        }
    }

    public boolean isKeyMode() {
        return this.keyMode;
    }

    public String modeName() {
        return this.keyMode ? "KEYBIND" : "AUTO";
    }

    public void cycleMode() {
        this.keyMode = !this.keyMode;
        saveSetting("elytra_swap_mode", this.keyMode ? "key" : "auto");
    }

    public boolean targetsPlayers() {
        return this.players;
    }

    public boolean targetsHostiles() {
        return this.hostiles;
    }

    public void togglePlayers() {
        this.players = !this.players;
        saveSetting("elytra_swap_players", Boolean.toString(this.players));
    }

    public void toggleHostiles() {
        this.hostiles = !this.hostiles;
        saveSetting("elytra_swap_hostiles", Boolean.toString(this.hostiles));
    }

    public float getBlocks() {
        return this.blocks;
    }

    public void setBlocks(float blocks) {
        this.blocks = clamp(blocks);
        saveSetting("elytra_swap_blocks", Float.toString(this.blocks));
    }

    @Override
    public boolean isActionBind() {
        return this.keyMode;
    }

    @Override
    public void runKeyAction() {
        if (!this.isEnabled() || this.queued) {
            return;
        }
        this.queued = true;
    }

    public void tick(Minecraft client) {
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        if (client.player == null || client.level == null || client.gameMode == null) {
            this.queued = false;
            return;
        }
        if (client.gui.screen() != null) {
            return;
        }
        if (!this.isEnabled() || this.cooldown > 0) {
            return;
        }
        boolean manual = this.keyMode && this.queued;
        this.queued = false;
        ItemStack worn = client.player.getItemBySlot(EquipmentSlot.CHEST);
        if (!manual && (this.keyMode || !worn.is(Items.ELYTRA) || !this.enemyBelow(client, client.player))) {
            return;
        }
        int exchangeSlot = worn.is(Items.ELYTRA)
            ? this.findChestplate(client.player)
            : this.findElytra(client.player);
        if (exchangeSlot < 0) {
            if (manual) {
                Notice.show(worn.is(Items.ELYTRA) ? "No chestplate on hotbar" : "No elytra on hotbar");
            }
            return;
        }
        this.useSlot(client, client.player, exchangeSlot);
    }

    private void useSlot(Minecraft client, LocalPlayer player, int slot) {
        Inventory inventory = player.getInventory();
        int original = inventory.getSelectedSlot();
        if (slot != original) {
            inventory.setSelectedSlot(slot);
            ((GameModeCarriedInvoker) client.gameMode).lonClient$sendCarriedSlot();
        }
        MinecraftUseInvoker use = (MinecraftUseInvoker) client;
        use.lonClient$pick(1.0F);
        use.lonClient$startUseItem();
        if (inventory.getSelectedSlot() != original) {
            inventory.setSelectedSlot(original);
            ((GameModeCarriedInvoker) client.gameMode).lonClient$sendCarriedSlot();
        }
        this.cooldown = 4;
    }

    private boolean enemyBelow(Minecraft client, LocalPlayer player) {
        if (!this.players && !this.hostiles) {
            return false;
        }
        double limit = this.blocks;
        AABB box = new AABB(
            player.getX() - limit, player.getY() - limit, player.getZ() - limit,
            player.getX() + limit, player.getY() - 0.25, player.getZ() + limit);
        for (Entity entity : client.level.getEntities(player, box, candidate -> this.counts(player, candidate))) {
            return true;
        }
        return false;
    }

    private boolean counts(LocalPlayer player, Entity entity) {
        if (CombatFilter.skip(entity)) {
            return false;
        }
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isSpectator()) {
            return false;
        }
        if (living instanceof Player) {
            if (!this.players) {
                return false;
            }
        } else if (living instanceof Enemy) {
            if (!this.hostiles) {
                return false;
            }
        } else {
            return false;
        }
        double dy = player.getY() - living.getY();
        if (dy < 0.25 || dy > this.blocks) {
            return false;
        }
        double dx = player.getX() - living.getX();
        double dz = player.getZ() - living.getZ();
        return dx * dx + dz * dz <= (double) this.blocks * this.blocks;
    }

    private int findChestplate(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || stack.is(Items.ELYTRA)) {
                continue;
            }
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            if (equippable != null && equippable.slot() == EquipmentSlot.CHEST) {
                return slot;
            }
        }
        return -1;
    }

    private int findElytra(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot).is(Items.ELYTRA)) {
                return slot;
            }
        }
        return -1;
    }

    private static float clamp(float blocks) {
        return Math.max(1.0F, Math.min(16.0F, blocks));
    }
}
