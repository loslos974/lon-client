package com.example.examplemod.client.module.macro;

import com.example.examplemod.client.module.KillAuraRotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

/** Picks a block that shades the player from an anchor, then clicks it along the sent look. */
public final class AnchorGuard {
    public static final float BLAST_PROOF = 600.0F;
    private static final double MIN_SHADE = 0.15;
    private static final double FACE_INSET = 0.3;

    private AnchorGuard() {
    }

    public record Spot(BlockPos pos, BlockPos support, Direction face, Vec3 aim) {
        public boolean standing() {
            return this.support == null;
        }
    }

    private record Cell(BlockPos pos, int shade, double distance) {
    }

    public static Spot find(ClientLevel level, LocalPlayer player, BlockPos anchor, Vec3 sightline) {
        Vec3 blast = Vec3.atCenterOf(anchor);
        AABB body = player.getBoundingBox();
        List<Vec3> points = bodyPoints(body);
        List<Vec3> open = new ArrayList<>(points.size());
        for (Vec3 point : points) {
            BlockHitResult hit = level.clip(new ClipContext(point, blast, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(anchor)) {
                open.add(point);
            }
        }
        BlockPos feet = player.blockPosition();
        if (open.size() < Math.ceil(points.size() * MIN_SHADE)) {
            return new Spot(feet, null, null, null);
        }
        int needed = (int) Math.ceil(open.size() * MIN_SHADE);
        Vec3 eye = player.getEyePosition();
        LinkedHashSet<BlockPos> around = new LinkedHashSet<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    around.add(feet.offset(dx, 0, dz));
                }
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            around.add(anchor.relative(side));
        }
        List<Cell> cells = new ArrayList<>();
        for (BlockPos pos : around) {
            AABB box = new AABB(pos);
            if (pos.equals(anchor) || box.intersects(body) || box.clip(eye, sightline).isPresent()) {
                continue;
            }
            int shade = shade(box, blast, open);
            if (shade >= needed) {
                cells.add(new Cell(pos, shade, box.getCenter().distanceToSqr(blast)));
            }
        }
        cells.sort(Comparator.comparingInt(Cell::shade).reversed().thenComparingDouble(Cell::distance));
        for (Cell cell : cells) {
            BlockState state = level.getBlockState(cell.pos());
            if (!state.canBeReplaced()) {
                continue;
            }
            Spot spot = state.getCollisionShape(level, cell.pos()).isEmpty()
                ? supportFor(level, player, eye, cell.pos())
                : direct(level, player, eye, cell.pos(), state);
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    public static BlockHitResult hitAlong(ClientLevel level, LocalPlayer player, KillAuraRotations.Rotation look, Spot spot) {
        BlockHitResult hit = trace(level, player, look);
        if (hit == null || !hit.getBlockPos().equals(spot.support())) {
            return null;
        }
        if (spot.face() != null && hit.getDirection() != spot.face()) {
            return null;
        }
        BlockPos placed = MacroCombat.placedObsidian(level, player, hit, level.getBlockState(spot.support()));
        return spot.pos().equals(placed) ? hit : null;
    }

    public static BlockHitResult anchorHit(ClientLevel level, LocalPlayer player, BlockPos anchor) {
        KillAuraRotations.Rotation sent = MacroAim.sent();
        BlockHitResult hit = sent == null ? null : trace(level, player, sent);
        return hit != null && hit.getBlockPos().equals(anchor) ? hit : null;
    }

    public static boolean isGuardBlock(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        Block block = blockItem.getBlock();
        if (block instanceof BaseEntityBlock || block instanceof FallingBlock || block == Blocks.RESPAWN_ANCHOR || block == Blocks.TNT) {
            return false;
        }
        return block.defaultBlockState().isSolidRender();
    }

    public static int detonatorSlot(LocalPlayer player) {
        int totem = MacroCombat.hotbarSlot(player, Items.TOTEM_OF_UNDYING);
        if (totem != MacroCombat.NO_ROUTE) {
            return totem;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (MacroCombat.isCombatItem(player.getInventory().getItem(slot))) {
                return slot;
            }
        }
        return MacroCombat.NO_ROUTE;
    }

    public static void click(Minecraft client, LocalPlayer player, BlockHitResult hit) {
        ItemStack held = player.getMainHandItem();
        int before = held.getCount();
        var result = client.gameMode.useItemOn(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        if (result instanceof net.minecraft.world.InteractionResult.Success success
            && success.swingSource() == net.minecraft.world.InteractionResult.SwingSource.CLIENT) {
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if (!held.isEmpty() && (held.getCount() != before || player.hasInfiniteMaterials())) {
                client.gameRenderer.itemInHandRenderer.itemUsed(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        }
        MacroCombat.claimTick(client);
    }

    private static Spot direct(ClientLevel level, LocalPlayer player, Vec3 eye, BlockPos pos, BlockState state) {
        Vec3 aim = state.getCollisionShape(level, pos).bounds().move(pos).getCenter();
        Spot spot = new Spot(pos, pos, null, aim);
        KillAuraRotations.Rotation look = MacroAim.align(player, KillAuraRotations.lookingAt(aim, eye));
        return hitAlong(level, player, look, spot) != null ? spot : null;
    }

    private static Spot supportFor(ClientLevel level, LocalPlayer player, Vec3 eye, BlockPos cell) {
        Spot best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Direction side : Direction.values()) {
            BlockPos support = cell.relative(side);
            BlockState state = level.getBlockState(support);
            VoxelShape shape = state.getCollisionShape(level, support);
            if (state.canBeReplaced() || shape.isEmpty()) {
                continue;
            }
            Direction face = side.getOpposite();
            Spot spot = null;
            for (Vec3 aim : faceAims(shape.bounds().move(support), face)) {
                Spot candidate = new Spot(cell, support, face, aim);
                KillAuraRotations.Rotation look = MacroAim.align(player, KillAuraRotations.lookingAt(aim, eye));
                if (hitAlong(level, player, look, candidate) != null) {
                    spot = candidate;
                    break;
                }
            }
            if (spot == null) {
                continue;
            }
            double distance = side == Direction.DOWN ? -1.0 : eye.distanceToSqr(spot.aim());
            if (distance < bestDistance) {
                best = spot;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static List<Vec3> faceAims(AABB box, Direction face) {
        Direction.Axis axis = face.getAxis();
        double plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? max(box, axis) : min(box, axis);
        Vec3 center = with(box.getCenter(), axis, plane);
        List<Vec3> aims = new ArrayList<>(5);
        aims.add(center);
        for (Direction toward : Direction.values()) {
            if (toward.getAxis() == axis) {
                continue;
            }
            double span = max(box, toward.getAxis()) - min(box, toward.getAxis());
            aims.add(center.add(toward.getStepX() * span * FACE_INSET, toward.getStepY() * span * FACE_INSET,
                toward.getStepZ() * span * FACE_INSET));
        }
        return aims;
    }

    public static BlockHitResult trace(ClientLevel level, LocalPlayer player, KillAuraRotations.Rotation look) {
        Vec3 eye = player.getEyePosition();
        Vec3 reach = Vec3.directionFromRotation(look.pitch(), look.yaw()).scale(player.blockInteractionRange());
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(reach), ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    private static int shade(AABB box, Vec3 blast, List<Vec3> points) {
        int blocked = 0;
        for (Vec3 point : points) {
            if (box.clip(point, blast).isPresent()) {
                blocked++;
            }
        }
        return blocked;
    }

    private static List<Vec3> bodyPoints(AABB body) {
        double stepX = 1.0 / ((body.maxX - body.minX) * 2.0 + 1.0);
        double stepY = 1.0 / ((body.maxY - body.minY) * 2.0 + 1.0);
        double stepZ = 1.0 / ((body.maxZ - body.minZ) * 2.0 + 1.0);
        double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
        double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
        List<Vec3> points = new ArrayList<>();
        for (double fx = 0.0; fx <= 1.0; fx += stepX) {
            for (double fy = 0.0; fy <= 1.0; fy += stepY) {
                for (double fz = 0.0; fz <= 1.0; fz += stepZ) {
                    points.add(new Vec3(
                        net.minecraft.util.Mth.lerp(fx, body.minX, body.maxX) + offsetX,
                        net.minecraft.util.Mth.lerp(fy, body.minY, body.maxY),
                        net.minecraft.util.Mth.lerp(fz, body.minZ, body.maxZ) + offsetZ));
                }
            }
        }
        return points;
    }

    private static double min(AABB box, Direction.Axis axis) {
        return switch (axis) {
            case X -> box.minX;
            case Y -> box.minY;
            case Z -> box.minZ;
        };
    }

    private static double max(AABB box, Direction.Axis axis) {
        return switch (axis) {
            case X -> box.maxX;
            case Y -> box.maxY;
            case Z -> box.maxZ;
        };
    }

    private static Vec3 with(Vec3 value, Direction.Axis axis, double plane) {
        return switch (axis) {
            case X -> new Vec3(plane, value.y, value.z);
            case Y -> new Vec3(value.x, plane, value.z);
            case Z -> new Vec3(value.x, value.y, plane);
        };
    }
}
