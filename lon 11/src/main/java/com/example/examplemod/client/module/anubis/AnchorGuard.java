/* Adapted from the supplied Anubis 1.0 for 1.21.11. GPL-3.0, see LICENSE_anubis. */
package com.example.examplemod.client.module.anubis;
import net.minecraft.world.phys.HitResult;
import com.example.examplemod.client.ExampleModClient;
import com.example.examplemod.client.module.macro.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class AnchorGuard {
   public static final float BLAST_POWER = 5.0F;
   private static final double MIN_SHADE = 0.15;
   private static final double FACE_INSET = 0.3;
   private static final double AIM_INSET = 0.1;

   private AnchorGuard() {
   }

   public static Spot find(ClientLevel level, LocalPlayer player, BlockPos anchor, Vec3 sightline) {
      Vec3 blast = Vec3.atCenterOf(anchor);
      AABB body = player.getBoundingBox();
      List<Vec3> points = bodyPoints(body);
      List<Vec3> open = new ArrayList(points.size());

      for(Vec3 point : points) {
         BlockHitResult hit = level.clip(new ClipContext(point, blast, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
         if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(anchor)) {
            open.add(point);
         }
      }

      BlockPos feet = player.blockPosition();
      if ((double)open.size() < Math.ceil((double)points.size() * 0.15)) {
         return new Spot(feet, (BlockPos)null, (Direction)null, (Vec3)null);
      } else {
         int needed = (int)Math.ceil((double)open.size() * 0.15);
         Vec3 eye = player.getEyePosition();
         Set<BlockPos> around = new LinkedHashSet();

         for(int dx = -1; dx <= 1; ++dx) {
            for(int dz = -1; dz <= 1; ++dz) {
               if (dx != 0 || dz != 0) {
                  around.add(feet.offset(dx, 0, dz));
               }
            }
         }

         for(Direction side : Direction.Plane.HORIZONTAL) {
            around.add(anchor.relative(side));
         }

         List<Cell> cells = new ArrayList(around.size());

         for(BlockPos pos : around) {
            AABB box = new AABB(pos);
            if (!pos.equals(anchor) && !box.intersects(body) && !box.clip(eye, sightline).isPresent()) {
               int shade = shade(box, blast, open);
               if (shade >= needed) {
                  cells.add(new Cell(pos, shade, box.getCenter().distanceToSqr(blast)));
               }
            }
         }

         cells.sort(Comparator.comparingInt(Cell::shade).reversed().thenComparingDouble(Cell::distance));

         for(Cell cell : cells) {
            BlockState state = level.getBlockState(cell.pos());
            if (state.canBeReplaced()) {
               Spot spot = state.getShape(level, cell.pos()).isEmpty() ? supportFor(level, player, eye, cell.pos()) : direct(level, player, eye, cell.pos(), state);
               if (spot != null) {
                  return spot;
               }
            }
         }

         return null;
      }
   }

   public static BlockHitResult hitAlong(ClientLevel level, LocalPlayer player, Rotation look, Spot spot) {
      BlockHitResult hit = trace(level, player, look);
      if (hit != null && hit.getBlockPos().equals(spot.support())) {
         if (spot.face() != null && hit.getDirection() != spot.face()) {
            return null;
         } else {
            BlockPos placed = MacroCombat.placedObsidian(level, player, hit, level.getBlockState(spot.support()));
            return spot.pos().equals(placed) ? hit : null;
         }
      } else {
         return null;
      }
   }

   public static BlockHitResult anchorHit(ClientLevel level, LocalPlayer player, BlockPos anchor) {
      Rotation sent = Rotation.current();
      BlockHitResult hit = sent == null ? null : trace(level, player, sent);
      return hit != null && hit.getBlockPos().equals(anchor) ? hit : null;
   }

   public static boolean isGuardBlock(ItemStack stack) {
      Item var2 = stack.getItem();
      if (var2 instanceof BlockItem item) {
         Block block = item.getBlock();
         return !(block instanceof EntityBlock) && !(block instanceof FallingBlock) && block != Blocks.RESPAWN_ANCHOR && block != Blocks.TNT ? block.defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) : false;
      } else {
         return false;
      }
   }

   public static int detonatorSlot(Inventory inventory) {
      int totem = MacroCombat.hotbarSlot(Minecraft.getInstance().player, Items.TOTEM_OF_UNDYING);
      if (totem != -1) {
         return totem;
      } else {
         for(int slot = 0; slot < Inventory.getSelectionSize(); ++slot) {
            if (MacroCombat.isCombatItem(inventory.getItem(slot))) {
               return slot;
            }
         }

         return -1;
      }
   }

   public static int detonatorRoute(Inventory inventory, ItemStack main) {
      if (MacroCombat.isCombatItem(main)) {
         return -2;
      } else {
         int slot = detonatorSlot(inventory);
         return slot == -1 ? -1 : slot;
      }
   }

   public static Vec3 anchorAim(ClientLevel level, LocalPlayer player, BlockPos anchor) {
      Vec3 eye = player.getEyePosition();
      AABB box = (new AABB(anchor)).deflate(0.1);
      Rotation sent = Rotation.current();
      if (sent != null) {
         Vec3 direction = Vec3.directionFromRotation(sent.pitch(), sent.yaw());
         double along = box.getCenter().subtract(eye).dot(direction);
         if (along > (double)0.0F) {
            Vec3 on = eye.add(direction.scale(along));
            Vec3 toward = new Vec3(Mth.clamp(on.x, box.minX, box.maxX), Mth.clamp(on.y, box.minY, box.maxY), Mth.clamp(on.z, box.minZ, box.maxZ));
            BlockHitResult hit = trace(level, player, (Rotation.fromTo(eye, toward)));
            if (hit != null && hit.getBlockPos().equals(anchor)) {
               return toward;
            }
         }
      }

      Vec3 point = new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
      BlockHitResult hit = trace(level, player, (Rotation.fromTo(eye, point)));
      return hit != null && hit.getBlockPos().equals(anchor) ? point : null;
   }

   public static void click(Minecraft mc, LocalPlayer player, BlockHitResult hit) {
      ItemStack held = player.getMainHandItem();
      int countBefore = held.getCount();
      InteractionResult result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
      if (result instanceof InteractionResult.Success success) {
         if (success.swingSource() == InteractionResult.SwingSource.CLIENT) {
            player.swing(InteractionHand.MAIN_HAND);
            if (!held.isEmpty() && (held.getCount() != countBefore || player.hasInfiniteMaterials())) {
               mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
            }
         }
      }

      MacroCombat.claimTick(mc);
   }

   private static Spot direct(ClientLevel level, LocalPlayer player, Vec3 eye, BlockPos pos, BlockState state) {
      Spot spot = new Spot(pos, pos, (Direction)null, state.getShape(level, pos).bounds().move(pos).getCenter());
      Rotation look = (Rotation.fromTo(eye, spot.aim()));
      return hitAlong(level, player, look, spot) != null ? spot : null;
   }

   public static Spot supportFor(ClientLevel level, LocalPlayer player, Vec3 eye, BlockPos cell) {
      Spot best = null;
      double bestDistance = Double.MAX_VALUE;

      for(Direction side : Direction.values()) {
         BlockPos support = cell.relative(side);
         BlockState state = level.getBlockState(support);
         if (!state.canBeReplaced()) {
            VoxelShape shape = state.getShape(level, support);
            if (!shape.isEmpty()) {
               Direction face = side.getOpposite();
               Spot spot = null;

               for(Vec3 aim : faceAims(shape.bounds().move(support), face)) {
                  Spot candidate = new Spot(cell, support, face, aim);
                  Rotation look = (Rotation.fromTo(eye, aim));
                  if (hitAlong(level, player, look, candidate) != null) {
                     spot = candidate;
                     break;
                  }
               }

               if (spot != null) {
                  double distance = side == Direction.DOWN ? (double)-1.0F : eye.distanceToSqr(spot.aim());
                  if (distance < bestDistance) {
                     best = spot;
                     bestDistance = distance;
                  }
               }
            }
         }
      }

      return best;
   }

   private static List<Vec3> faceAims(AABB box, Direction face) {
      Direction.Axis axis = face.getAxis();
      double plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(axis) : box.min(axis);
      Vec3 center = box.getCenter().with(axis, plane);
      List<Vec3> aims = new ArrayList(5);
      aims.add(center);

      for(Direction toward : Direction.values()) {
         Direction.Axis along = toward.getAxis();
         if (along != axis) {
            aims.add(center.relative(toward, (box.max(along) - box.min(along)) * 0.3));
         }
      }

      return aims;
   }

   public static BlockHitResult trace(ClientLevel level, LocalPlayer player, Rotation look) {
      Vec3 eye = player.getEyePosition();
      Vec3 reach = Vec3.directionFromRotation(look.pitch(), look.yaw()).scale(player.blockInteractionRange());
      BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(reach), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
      return hit.getType() == HitResult.Type.BLOCK ? hit : null;
   }

   private static int shade(AABB box, Vec3 blast, List<Vec3> points) {
      int blocked = 0;

      for(Vec3 point : points) {
         if (box.clip(point, blast).isPresent()) {
            ++blocked;
         }
      }

      return blocked;
   }

   private static List<Vec3> bodyPoints(AABB body) {
      double stepX = (double)1.0F / ((body.maxX - body.minX) * (double)2.0F + (double)1.0F);
      double stepY = (double)1.0F / ((body.maxY - body.minY) * (double)2.0F + (double)1.0F);
      double stepZ = (double)1.0F / ((body.maxZ - body.minZ) * (double)2.0F + (double)1.0F);
      double offsetX = ((double)1.0F - Math.floor((double)1.0F / stepX) * stepX) / (double)2.0F;
      double offsetZ = ((double)1.0F - Math.floor((double)1.0F / stepZ) * stepZ) / (double)2.0F;
      List<Vec3> points = new ArrayList();

      for(double fx = (double)0.0F; fx <= (double)1.0F; fx += stepX) {
         for(double fy = (double)0.0F; fy <= (double)1.0F; fy += stepY) {
            for(double fz = (double)0.0F; fz <= (double)1.0F; fz += stepZ) {
               points.add(new Vec3(Mth.lerp(fx, body.minX, body.maxX) + offsetX, Mth.lerp(fy, body.minY, body.maxY), Mth.lerp(fz, body.minZ, body.maxZ) + offsetZ));
            }
         }
      }

      return points;
   }

   public static record Spot(BlockPos pos, BlockPos support, Direction face, Vec3 aim) {
      public boolean standing() {
         return this.support == null;
      }
   }

   private static record Cell(BlockPos pos, int shade, double distance) {
   }
}
