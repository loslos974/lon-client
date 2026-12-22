package com.example.examplemod.client.module;

import com.example.examplemod.client.ExampleModClient;
import static com.example.examplemod.client.module.ModuleManager.TRAP;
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
public final class AutoTrapModule {
    private static final Direction[] SUPPORT_ORDER = {
        Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP
    };

    private int originalSlot = -1;
    private int obsidianSlot = -1;
    private int waitTicks;

    public boolean active() { return originalSlot >= 0; }
    public void clear() { originalSlot = obsidianSlot = -1; waitTicks = 0; }

    public boolean tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (active() && player.getInventory().getSelectedSlot() != obsidianSlot) {
            clear();
            waitTicks = 12;
            return false;
        }
        if (waitTicks > 0) { waitTicks--; return active(); }
        Player target = nearestEnemy(client,player);
        int slot = findObsidian(player);
        if (target != null && slot >= 0) {
            for (BlockPos cell : cells(target)) {
                if (!client.level.getBlockState(cell).isAir()
                        || !client.level.getEntities((Entity)null, new net.minecraft.world.phys.AABB(cell), Entity::isPickable).isEmpty()) continue;
                BlockHitResult support = supportHit(client,player,cell);
                if (support == null) continue;
                if (!active()) originalSlot = player.getInventory().getSelectedSlot();
                obsidianSlot = slot;
                if (player.getInventory().getSelectedSlot() != slot) {
                    player.getInventory().setSelectedSlot(slot);
                    return true;
                }
                if (client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, support).consumesAction())
                    player.swing(InteractionHand.MAIN_HAND);
                waitTicks = 1;
                return true;
            }
        }
        restore(client);
        return false;
    }

    private Player nearestEnemy(Minecraft client, LocalPlayer player) {
        double rangeSquared = Math.pow(TRAP.value("Range"), 2);
        Player best = null;
        double bestDistance = rangeSquared;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Player candidate) || candidate == player || candidate.isRemoved()
                || !candidate.isAlive() || candidate.isSpectator() || candidate.isSleeping()
                || ExampleModClient.instance.combat.filtered(candidate)) {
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
        List<BlockPos> cells = new ArrayList<>(TRAP.on("Top") ? 9 : 8);
        for (int dy = 0; dy < 2; dy++) {
            BlockPos center = feet.above(dy);
            cells.add(center.north());
            cells.add(center.south());
            cells.add(center.west());
            cells.add(center.east());
        }
        if (TRAP.on("Top")) {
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

    public void restore(Minecraft client) {
        if (this.originalSlot >= 0 && client != null && client.player != null
            && this.obsidianSlot >= 0
            && client.player.getInventory().getSelectedSlot() == this.obsidianSlot
            && this.obsidianSlot != this.originalSlot) {
            client.player.getInventory().setSelectedSlot(originalSlot);
        }
        this.originalSlot = -1;
        this.obsidianSlot = -1;
        this.waitTicks = 0;
    }

}
