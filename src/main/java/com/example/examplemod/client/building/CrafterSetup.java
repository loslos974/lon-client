package com.example.examplemod.client.building;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Reconciles only a crafter's nine enable flags; never clicks an inventory slot. Client thread only. */
public final class CrafterSetup {
    private static final int ALL = 0x1ff, TIMEOUT = 80;
    // Vanilla doesn't sync these flags on the world BE. A replacement BE never inherits this proof.
    private static final Map<CrafterBlockEntity, Integer> VERIFIED = new WeakHashMap<>();
    private static long proofRevision;
    private static WeakReference<CrafterMenu> awaitingPosition;
    private static CrafterSetup pending;

    private LocalPlayer actor;
    private ClientLevel level;
    private BlockPos pos;
    private CrafterBlockEntity entity;
    private CrafterScreen candidate;
    private boolean owned, conflict, sent;
    private int wanted, seen, serverMask;
    private long deadline;

    static long proofRevision() { return proofRevision; }

    public static boolean needsUpdate(ClientLevel level, SchematicView source, BlockPos pos) {
        if (level == null || source == null || !level.getBlockState(pos).is(Blocks.CRAFTER)) return false;
        int mask = source.crafterMask(pos);
        if (mask < 0) return false; // No explicit slot configuration to apply.
        return !(level.getBlockEntity(pos) instanceof CrafterBlockEntity entity)
            || !Integer.valueOf(mask).equals(VERIFIED.get(entity));
    }

    /** Call on the same client tick, immediately after using the target block from the world screen. */
    public void expectOpen(Minecraft client, BlockPos pos, int mask, long tick) {
        if (pending != null || mask < 0 || mask > ALL || client.player == null || client.level == null
            || client.gameMode == null || client.player.isSpectator() || client.gui.screen() != null
            || client.player.containerMenu != client.player.inventoryMenu
            || !client.player.containerMenu.getCarried().isEmpty()
            || !(client.level.getBlockEntity(pos) instanceof CrafterBlockEntity crafter)) return;
        this.actor = client.player;
        this.level = client.level;
        this.pos = pos.immutable();
        this.entity = crafter;
        this.wanted = mask;
        this.deadline = tick + TIMEOUT;
        pending = this;
    }

    public boolean active() { return this.pos != null; }

    /** Called before the server replaces the screen. A different GUI opening first is not ours. */
    public static void beforeOpen(Minecraft client) {
        if (pending != null && (pending.candidate != null || client.gui.screen() != null
            || client.player != pending.actor || pending.actor.containerMenu != pending.actor.inventoryMenu)) {
            pending.conflict = true;
            pending.owned = false;
        }
    }

    public static void afterOpen(Minecraft client, MenuType<?> type, int id) {
        CrafterScreen screen = type == MenuType.CRAFTER_3x3 && client.gui.screen() instanceof CrafterScreen s
            && client.player != null && s.getMenu() == client.player.containerMenu && s.getMenu().containerId == id ? s : null;
        awaitingPosition = screen == null ? null : new WeakReference<>(screen.getMenu());
        if (pending == null || pending.conflict) return;
        if (screen == null) pending.conflict = true;
        else pending.candidate = screen;
    }

    public static void afterBlockUpdate(Minecraft client, BlockPos pos, BlockState state) {
        if (awaitingPosition == null) return;
        var menu = awaitingPosition.get();
        awaitingPosition = null;
        // OpenScreen has no coordinates. Vanilla handleUseItemOn sends a standalone update for
        // the clicked block immediately after the menu's initial content/data, then its neighbor.
        boolean located = menu != null && client.player != null && client.player.containerMenu == menu
            && client.gui.screen() instanceof CrafterScreen screen && screen.getMenu() == menu
            && state.is(Blocks.CRAFTER) && client.level != null;
        // A later manual opening can change this previously verified mask without a block update.
        if (located && client.level.getBlockEntity(pos) instanceof CrafterBlockEntity crafter
            && VERIFIED.remove(crafter) != null) proofRevision++;
        if (pending == null || pending.candidate == null || pending.conflict) return;
        if (located && pending.candidate == client.gui.screen() && pending.pos.equals(pos)
            && client.level == pending.level && client.level.getBlockEntity(pos) == pending.entity) {
            pending.owned = true;
        } else {
            pending.conflict = true; // Don't change or close an unidentified menu.
        }
    }

    /** Observe actual server data, including zeroes, independently of any local screen predictions. */
    public static void afterMenuData(Minecraft client, int id, int slot, int value) {
        var task = pending;
        if (task == null || task.candidate == null || task.conflict || task.actor != client.player
            || client.gui.screen() != task.candidate || task.actor.containerMenu != task.candidate.getMenu()
            || task.actor.containerMenu.containerId != id || slot < 0 || slot >= 9) return;
        if (value != 0 && value != 1) {
            task.conflict = true;
            return;
        }
        int bit = 1 << slot;
        task.seen |= bit;
        task.serverMask = value == 1 ? task.serverMask | bit : task.serverMask & ~bit;
    }

    /** Returns true only after all nine server-reported flags match the current schematic. */
    public boolean tick(Minecraft client, SchematicView source, long tick) {
        if (!this.active()) return false;
        if (client.level != this.level || client.player != this.actor || client.gameMode == null
            || this.actor.isSpectator() || this.conflict || tick >= this.deadline
            || source == null || source.crafterMask(this.pos) != this.wanted
            || this.level.getBlockEntity(this.pos) != this.entity
            || !this.actor.isWithinBlockInteractionRange(this.pos, 1.0)) return this.stop(client);
        var target = source.targetAt(this.pos);
        if (target == null || !PlacementPlanner.matchesState(this.level.getBlockState(this.pos), target)) return this.stop(client);
        if (this.candidate == null) {
            return client.gui.screen() == null && this.actor.containerMenu == this.actor.inventoryMenu
                ? false : this.stop(client);
        }
        var menu = this.candidate.getMenu();
        if (client.gui.screen() != this.candidate || this.actor.containerMenu != menu) return this.stop(client);
        if (!menu.getCarried().isEmpty()) return this.stop(client); // Never close with a stack on the cursor.
        if (!this.owned || this.seen != ALL) return false;

        int changes = this.serverMask ^ this.wanted;
        for (int i = 0; i < 9; i++) {
            int bit = 1 << i;
            if (menu.isSlotDisabled(i) != ((this.serverMask & bit) != 0)) {
                this.owned = false; // Someone clicked the UI; leave it to them.
                return this.stop(client);
            }
            if ((changes & bit) != 0 && menu.getSlot(i).hasItem()) return this.stop(client);
        }
        if (changes == 0) {
            VERIFIED.put(this.entity, this.wanted);
            this.reset(client);
            return true;
        }
        if (!this.sent) {
            this.sent = true;
            this.deadline = tick + TIMEOUT;
            for (int i = 0; i < 9; i++) {
                int bit = 1 << i;
                if ((changes & bit) != 0) {
                    // Same action as CrafterScreen, without its speculative setSlotState or inventory click.
                    client.gameMode.handleSlotStateChanged(i, menu.containerId, (this.wanted & bit) == 0);
                }
            }
        }
        return false;
    }

    private boolean stop(Minecraft client) { this.reset(client); return false; }

    public void reset(Minecraft client) {
        if (this.owned && client != null && client.player == this.actor && client.level == this.level
            && client.gui.screen() == this.candidate && this.actor.containerMenu == this.candidate.getMenu()
            && this.actor.containerMenu.getCarried().isEmpty()) this.actor.closeContainer();
        if (pending == this) pending = null;
        this.actor = null;
        this.level = null;
        this.pos = null;
        this.entity = null;
        this.candidate = null;
        this.owned = this.conflict = this.sent = false;
        this.seen = this.serverMask = 0;
    }
}
