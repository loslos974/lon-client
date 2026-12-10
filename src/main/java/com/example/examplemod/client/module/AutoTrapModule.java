package com.example.examplemod.client.module;

import com.example.examplemod.client.RealInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Boxes the nearest enemy in with obsidian, without drawing a target or block overlay. */
public final class AutoTrapModule extends Module {
    private static final Direction[] SUPPORT_ORDER = {
        Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP
    };

    private float range = readRange();
    private boolean top = readBool("auto_trap_top", true);
    private int originalSlot = -1;
    private int obsidianSlot = -1;
    private int waitTicks;

    public AutoTrapModule() {
        super("AUTO TRAP", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.level == null || client.gameMode == null
            || client.gui.screen() != null) {
            this.reset(client);
            return;
        }
        if (this.waitTicks > 0) {
            this.waitTicks--;
            return;
        }

        LocalPlayer player = client.player;
        Player target = this.nearestEnemy(client, player);
        int foundObsidian = findObsidian(player);
        if (target == null || foundObsidian < 0) {
            this.restore(client);
            return;
        }

        if (this.originalSlot < 0) {
            this.originalSlot = player.getInventory().getSelectedSlot();
            this.obsidianSlot = foundObsidian;
        } else if (this.obsidianSlot != foundObsidian) {
            this.obsidianSlot = foundObsidian;
        }
        if (player.getInventory().getSelectedSlot() != this.obsidianSlot) {
            RealInput.hotbar(client, this.obsidianSlot);
            this.waitTicks = 1;
            return;
        }

        for (BlockPos cell : this.cells(target)) {
            if (!client.level.getBlockState(cell).isAir()) {
                continue;
            }
            BlockHitResult support = this.supportHit(client, player, cell);
            if (support == null) {
                continue;
            }
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, support);
            player.swing(InteractionHand.MAIN_HAND);
            this.waitTicks = 1;
            return;
        }
        this.restore(client);
    }

    private Player nearestEnemy(Minecraft client, LocalPlayer player) {
        double rangeSquared = this.range * this.range;
        Player best = null;
        double bestDistance = rangeSquared;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Player candidate) || candidate == player || candidate.isRemoved()
                || !candidate.isAlive() || candidate.isSpectator() || candidate.isSleeping()
                || CombatFilter.skip(candidate)) {
                continue;
            }
            double distance = candidate.distanceToSqr(player);
            if (distance <= bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    private List<BlockPos> cells(Player target) {
        BlockPos feet = BlockPos.containing(target.getX(), target.getBoundingBox().minY + 0.01, target.getZ());
        List<BlockPos> cells = new ArrayList<>(this.top ? 9 : 8);
        for (int dy = 0; dy < 2; dy++) {
            BlockPos center = feet.above(dy);
            cells.add(center.north());
            cells.add(center.south());
            cells.add(center.west());
            cells.add(center.east());
        }
        if (this.top) {
            cells.add(feet.above(2));
        }
        return cells;
    }

    private BlockHitResult supportHit(Minecraft client, LocalPlayer player, BlockPos cell) {
        Vec3 eyes = player.getEyePosition();
        double reachSquared = player.blockInteractionRange() * player.blockInteractionRange();
        for (Direction towardSupport : SUPPORT_ORDER) {
            BlockPos support = cell.relative(towardSupport);
            if (client.level.getBlockState(support).getCollisionShape(client.level, support).isEmpty()) {
                continue;
            }
            Direction face = towardSupport.getOpposite();
            Vec3 point = Vec3.atCenterOf(support).add(
                face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            if (eyes.distanceToSqr(point) > reachSquared) {
                continue;
            }
            HitResult seen = client.level.clip(new ClipContext(eyes, point, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
            if (seen instanceof BlockHitResult hit && hit.getBlockPos().equals(support)) {
                return new BlockHitResult(hit.getLocation(), hit.getDirection(), support, false);
            }
        }
        return null;
    }

    private static int findObsidian(LocalPlayer player) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(Items.OBSIDIAN)) {
                return slot;
            }
        }
        return -1;
    }

    private void restore(Minecraft client) {
        if (this.originalSlot >= 0 && client != null && client.player != null
            && this.obsidianSlot >= 0
            && client.player.getInventory().getSelectedSlot() == this.obsidianSlot
            && this.obsidianSlot != this.originalSlot) {
            RealInput.hotbar(client, this.originalSlot);
        }
        this.originalSlot = -1;
        this.obsidianSlot = -1;
        this.waitTicks = 0;
    }

    private void reset(Minecraft client) {
        this.restore(client);
    }

    public float getRange() { return this.range; }
    public boolean placesTop() { return this.top; }

    public void setRange(float value) {
        this.range = Math.clamp(value, 1.0F, 6.0F);
        saveSetting("auto_trap_range", Float.toString(this.range));
    }

    public void toggleTop() {
        this.top = !this.top;
        saveSetting("auto_trap_top", Boolean.toString(this.top));
    }

    @Override
    public String panelNote() {
        return "Places obsidian around the nearest player. Hotbar selection is visible and restored.";
    }

    private static float readRange() {
        String saved = getSavedSetting("auto_trap_range");
        if (saved == null) return 4.0F;
        try {
            return Math.clamp(Float.parseFloat(saved), 1.0F, 6.0F);
        } catch (NumberFormatException ignored) {
            return 4.0F;
        }
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
