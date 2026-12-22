package com.example.examplemod.client.building;

import java.util.Map;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Plans single-block leaf pillars, without changing jump height or sending custom movement. */
public final class LeafClimb {
    public static final int MAX_STEPS = 6;

    public record Step(PlacementPlanner.Target goal, BlockPos pos, BlockHitResult hit, Vec3 stand, BlockState leaf, int slot) {
        public boolean permanent() { return this.goal.pos().equals(this.pos); }
        public Step withSlot(int replacement) { return new Step(this.goal, this.pos, this.hit, this.stand, this.leaf, replacement); }
    }

    private LeafClimb() {}

    /** Jump clear of a schematic cube occupying the player's current cell. */
    public static Step permanentStep(ClientLevel level, LocalPlayer player, SchematicView source,
                                     double reach, boolean inventorySwap, Map<BlockPos, Long> retryAt) {
        BlockPos pos = feet(player);
        if (retryAt.containsKey(pos) || !player.onGround() || Math.abs(player.getY() - pos.getY()) > 0.06
            || !level.getBlockState(pos).isAir() || !level.getWorldBorder().isWithinBounds(pos)) return null;
        BlockState state = source.targetAt(pos);
        if (state == null || state.isAir() || !state.isCollisionShapeFullBlock(level, pos)
            || PlacementPlanner.multiBlock(state) || !FarmPlacement.acceptsFace(state, Direction.UP)
            || FarmPlacement.expected(level, source, pos, state) != state) return null;
        Integer slot = PlacementPlanner.materials(player, inventorySwap).get(state.getBlock().asItem());
        if (slot == null) return null;
        Vec3 stand = Vec3.atBottomCenterOf(pos);
        var body = player.getBoundingBox().move(stand.subtract(player.position()));
        if (!level.noCollision(player, body.expandTowards(0, 1.26, 0))) return null;
        Vec3 eyes = stand.add(0, player.getEyeHeight(net.minecraft.world.entity.Pose.CROUCHING) + 1.1, 0);
        var hit = PlacementPlanner.ray(level, player, eyes, stand.add(0, -0.25, 0));
        if (hit == null || hit.getDirection() != Direction.UP || !hit.getBlockPos().equals(pos.below())
            || eyes.distanceToSqr(hit.getLocation()) > reach * reach) return null;
        var target = new PlacementPlanner.Target(pos, state, slot);
        return new Step(target, pos, hit, stand, state, slot);
    }

    public static Step find(ClientLevel level, LocalPlayer player, SchematicView source, BlockPos feet,
                            double reach, int remaining, boolean inventorySwap, boolean allowSupports, Map<BlockPos, Long> retryAt,
                            Set<BlockPos> pending) {
        // The small clearance below the nominal block boundary includes farmland and paths.
        if (remaining <= 0 || !player.onGround() || player.getY() < feet.getY() - 0.18
            || player.getY() > feet.getY() + 0.06 || retryAt.containsKey(feet)
            || !clearCell(level, source, feet)) return null;
        var stand = new Vec3(feet.getX() + 0.5, player.getY(), feet.getZ() + 0.5);
        var body = player.getBoundingBox().deflate(0.01).move(stand.subtract(player.position()));
        if (!level.noCollision(player, body.minmax(body.move(0.0, 1.24, 0.0)))) return null;
        BlockPos support = feet.below();
        Vec3 above = stand.add(0, 0.65, 0);
        var contact = level.clip(new ClipContext(above, stand.add(0, -0.5, 0), ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, player));
        if (contact.getType() != HitResult.Type.BLOCK || contact.getDirection() != Direction.UP
            || !contact.getBlockPos().equals(support)) return null;
        int slot = leafSlot(player, inventorySwap);
        if (slot < 0) return null;
        BlockState leaf = leafState(player.getInventory().getItem(slot));
        if (leaf == null) return null;

        var goal = PlacementPlanner.findClimbGoal(level, player, source, feet, reach, remaining, inventorySwap, allowSupports, pending);
        if (goal == null) return null;
        return new Step(goal, feet, contact, stand, leaf, slot);
    }

    public static BlockPos feet(LocalPlayer player) {
        return BlockPos.containing(player.getX(), Mth.floor(player.getY() + 0.18), player.getZ());
    }

    public static boolean clearCell(ClientLevel level, SchematicView source, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos)
            && level.getBlockState(pos).isAir() && source.canScaffoldAt(pos);
    }

    public static boolean aboveStep(LocalPlayer player, BlockPos pos) {
        return overColumn(player, pos) && player.getBoundingBox().minY >= pos.getY() + 1.002
            && !player.getBoundingBox().intersects(new AABB(pos));
    }

    public static boolean overColumn(LocalPlayer player, BlockPos pos) {
        double x = player.getX() - pos.getX(), z = player.getZ() - pos.getZ();
        return x >= 0.0 && x < 1.0 && z >= 0.0 && z < 1.0;
    }

    public static boolean centered(LocalPlayer player, Step step) {
        return Math.hypot(step.stand.x - player.getX(), step.stand.z - player.getZ()) <= 0.19
            && player.getDeltaMovement().horizontalDistanceSqr() < 0.004;
    }

    public static BlockState leafState(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) return null;
        BlockState state = item.getBlock().defaultBlockState();
        return state.is(BlockTags.LEAVES) ? state : null;
    }

    static int leafSlot(LocalPlayer player, boolean inventorySwap) {
        int selected = player.getInventory().getSelectedSlot();
        if (usable(player, selected)) return selected;
        int size = inventorySwap ? 36 : PlacementPlanner.HOTBAR_SIZE;
        for (int slot = 0; slot < size; slot++) {
            if (usable(player, slot)) return slot;
        }
        return -1;
    }

    private static boolean usable(LocalPlayer player, int slot) {
        ItemStack stack = player.getInventory().getItem(slot);
        return leafState(stack) != null && !player.getCooldowns().isOnCooldown(stack);
    }
}
