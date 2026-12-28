/* Adapted from the supplied Anubis 1.0 for 1.21.11. GPL-3.0, see LICENSE_anubis. */
package com.example.examplemod.client.module.anubis;
import com.example.examplemod.client.ExampleModClient;
import com.example.examplemod.client.module.macro.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import java.util.Objects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class SingleAnchorMacroModule {
   private static final String SINGLE = "Single";
   private static final String DOUBLE = "Double";
   private static final String DETONATE = "Detonate";
   private static final String CANCEL = "Cancel";
   private static final int MAX_STEPS_PER_TICK = 4;
   private static final int GUARD_TRIES = 2;
   private static final int SETTLE_TICKS = 5;
   private static final float BLAST_PROOF = 600.0F;
   private Step step;
   private int tick;
   private int readyAt;
   private int deadline;
   private int previousSlot;
   private int ownSlot;
   private boolean refilled;
   private BlockPos anchorPos;
   private Vec3 sightline;
   private BlockHitResult replaceHit;
   private ClientLevel activeLevel;
   private AnchorGuard.Spot guard;
   private Block guardBlock;
   private BlockState guardReported;
   private int guardTries;

   private com.example.examplemod.client.module.Module options=ANCHOR_MACRO;
   private boolean safe(){return options==SAFE_ANCHOR || options.on("Safe anchor");}
   private boolean guardedOnly(){return options==SAFE_ANCHOR || options.value("If unguarded")==1;}
   private boolean twice(){return options==DOUBLE_ANCHOR || options==ANCHOR_MACRO && options.value("Mode")==1;}
   public SingleAnchorMacroModule(){stop();}
   public boolean active(){return step!=Step.IDLE;}
   public void clear(){stop();}
   protected void onEnable() {
      this.stop();
   }

   public void cancel() {
      Minecraft mc = Minecraft.getInstance();
      if (this.step != SingleAnchorMacroModule.Step.IDLE && mc.player != null && !(mc.screen instanceof AbstractContainerScreen)) {
         Inventory inventory = mc.player.getInventory();
         if (this.switchBackDue(inventory)) {
            inventory.setSelectedSlot(this.previousSlot);
         }
      }

      this.stop();
   }

   public void tickMacro() {
      if(active() && !options.isEnabled()) {cancel();return;}
      if(!active()) options=SAFE_ANCHOR.isEnabled()?SAFE_ANCHOR:DOUBLE_ANCHOR.isEnabled()?DOUBLE_ANCHOR:ANCHOR_MACRO;
      ++this.tick;
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null && mc.gameMode != null && !player.isDeadOrDying()) {
         MacroCombat.updateLoot(mc, player);
         MacroCombat.updateSpots(mc, player);
         Inventory inventory = player.getInventory();
         if (mc.screen != null) {
            if (this.step != SingleAnchorMacroModule.Step.IDLE && this.step != SingleAnchorMacroModule.Step.SWITCH_BACK) {
               this.wrapUp(inventory);
            }

         } else if (!ExampleModClient.instance.hands.eating() && !ExampleModClient.instance.invTotem.wantsHotbar()) {
            if (this.step != SingleAnchorMacroModule.Step.IDLE && (this.hotbarMovedByPlayer(inventory) || mc.level != this.activeLevel)) {
               this.stop();
            }

            if ((MacroCombat.latched() || MacroCombat.killedNow()) && this.step != SingleAnchorMacroModule.Step.IDLE && this.step != SingleAnchorMacroModule.Step.SWITCH_BACK) {
               this.wrapUp(inventory);
            }

            if (MacroCombat.latched() && this.step == SingleAnchorMacroModule.Step.IDLE) {
               if (!player.isUsingItem() && anchorInPlay(mc, player)) {
                  suppressUse(mc);
               }

            } else if (this.step != SingleAnchorMacroModule.Step.IDLE || this.tryStart(mc, player)) {
               swallowClicks(mc);
               if (this.step == SingleAnchorMacroModule.Step.SWITCH_BACK) {
                  if (!MacroCombat.actedThisTick(player)) {
                     if (this.switchBackDue(inventory)) {
                        inventory.setSelectedSlot(this.previousSlot);
                     }

                     this.stop();
                  }

               } else {
                  for(int i = 0; i < 4 && this.tick >= this.readyAt && this.step != SingleAnchorMacroModule.Step.IDLE && this.step != SingleAnchorMacroModule.Step.SWITCH_BACK; ++i) {
                     if (this.tick >= this.deadline) {
                        this.expire(inventory);
                     } else {
                        if (MacroCombat.actedThisTick(player) || !MacroCombat.handsFree(mc, player)) {
                           break;
                        }

                        this.runStep(mc, player);
                     }
                  }

               }
            }
         } else {
            this.stop();
         }
      } else {
         this.stop();
      }
   }

   public void onPacketApplied(Packet<?> packet) {
      if (this.step == SingleAnchorMacroModule.Step.AWAIT_GUARD && this.guard != null) {
         BlockPos spot = this.guard.pos();
         Packet var5 = packet;
         if (var5 instanceof ClientboundBlockUpdatePacket) {
            ClientboundBlockUpdatePacket update = (ClientboundBlockUpdatePacket)var5;
            if (update.getPos().equals(spot)) {
               this.guardReported = update.getBlockState();
            }
         } else {
            var5 = packet;
            if (var5 instanceof ClientboundSectionBlocksUpdatePacket) {
               ClientboundSectionBlocksUpdatePacket section = (ClientboundSectionBlocksUpdatePacket)var5;
               section.runUpdates((pos, state) -> {
                  if (pos.equals(spot)) {
                     this.guardReported = state;
                  }

               });
            }
         }

      }
   }

   private boolean tryStart(Minecraft mc, LocalPlayer player) {
      if (MacroCombat.rightClickComing(mc) && !MacroCombat.heldByOther(this)) {
         if (!player.isSpectator() && canClick(player) && !MacroCombat.actedThisTick(player) && MacroCombat.handsFree(mc, player) && !player.getOffhandItem().is(Items.GLOWSTONE)) {
            HitResult var4 = player.pick(player.blockInteractionRange(), 1.0F, false);
            if (var4 instanceof BlockHitResult) {
               BlockHitResult hit = (BlockHitResult)var4;
               if (hit.getType() == HitResult.Type.BLOCK) {
                  ClientLevel level = mc.level;
                  BlockState clicked = level.getBlockState(hit.getBlockPos());
                  boolean onAnchor = clicked.is(Blocks.RESPAWN_ANCHOR);
                  BlockPos target;
                  if (onAnchor) {
                     target = hit.getBlockPos().immutable();
                  } else {
                     if (!player.getMainHandItem().is(Items.RESPAWN_ANCHOR) || ExampleModClient.instance.silent.locked()) {
                        return false;
                     }

                     target = MacroCombat.placedObsidian(level, player, hit, clicked);
                  }

                  if (target != null && level.dimension() != Level.NETHER) {
                     if (options.on("Protect loot") && MacroCombat.lootNear(Vec3.atCenterOf(target))) {
                        return false;
                     }

                     Inventory inventory = player.getInventory();
                     boolean charged = chargeOf(clicked) > 0;
                     if (!charged && findHotbar(inventory, Items.GLOWSTONE) == -1) {
                        return false;
                     }

                     if (AnchorGuard.detonatorSlot(inventory) == -1) {
                        return false;
                     }

                     if (safe() && guardedOnly() && guardSlot(inventory, this.glowstoneNeeded(charged)) == -1) {
                        return false;
                     }

                     if (!MacroCombat.tryAcquire(this)) {
                        return false;
                     }

                     this.previousSlot = inventory.getSelectedSlot();
                     this.activeLevel = level;
                     this.anchorPos = target;
                     this.sightline = hit.getLocation();
                     Step first = safe() ? SingleAnchorMacroModule.Step.GUARD : SingleAnchorMacroModule.Step.CHARGE;
                     if (onAnchor) {
                        this.scheduleNow(first);
                     } else {
                        AnchorGuard.click(mc, player, hit);
                        this.schedule(first);
                     }

                     return true;
                  }

                  return false;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void swallowClicks(Minecraft mc) {
      MacroCombat.takeAttackClicks(mc);
      suppressUse(mc);
   }

   private static boolean anchorInPlay(Minecraft mc, LocalPlayer player) {
      ItemStack main = player.getMainHandItem();
      if (!main.is(Items.RESPAWN_ANCHOR) && !main.is(Items.GLOWSTONE)) {
         HitResult var4 = mc.hitResult;
         boolean var10000;
         if (var4 instanceof BlockHitResult) {
            BlockHitResult hit = (BlockHitResult)var4;
            if (hit.getType() == HitResult.Type.BLOCK && mc.level.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) {
               var10000 = true;
               return var10000;
            }
         }

         var10000 = false;
         return var10000;
      } else {
         return true;
      }
   }

   private static void suppressUse(Minecraft mc) {
      KeyMapping use = mc.options.keyUse;


      while(use.consumeClick()) {
      }

   }

   private void runStep(Minecraft mc, LocalPlayer player) {
      switch (this.step.ordinal()) {
         case 1 -> this.placeGuard(mc, player);
         case 2 -> this.awaitGuard(mc, player);
         case 3 -> this.charge(mc, player);
         case 4 -> this.detonate(mc, player);
         case 5 -> this.replace(mc, player);
      }

   }

   private void expire(Inventory inventory) {
      if (this.step != SingleAnchorMacroModule.Step.GUARD && this.step != SingleAnchorMacroModule.Step.AWAIT_GUARD) {
         this.wrapUp(inventory);
      } else {
         this.skipGuard(inventory);
      }

   }

   private void placeGuard(Minecraft mc, LocalPlayer player) {
      Inventory inventory = player.getInventory();
      BlockState anchor = mc.level.getBlockState(this.anchorPos);
      if (!anchor.is(Blocks.RESPAWN_ANCHOR)) {
         this.wrapUp(inventory);
      } else {
         AnchorGuard.Spot spot = AnchorGuard.find(mc.level, player, this.anchorPos, this.sightline);
         if (spot != null && spot.standing()) {
            this.guarded();
         } else {
            int slot = guardSlot(inventory, this.glowstoneNeeded(chargeOf(anchor) > 0));
            Rotation sent = Rotation.current();
            BlockHitResult hit = spot != null && sent != null ? AnchorGuard.hitAlong(mc.level, player, sent, spot) : null;
            if (spot != null && slot != -1 && (hit != null || !player.isPassenger())) {
               if (hit == null) {
                  Rotation.request(Rotation.fromTo(player.getEyePosition(), spot.aim()));
                  MacroCombat.claimTick(mc);
                  this.readyAt = this.tick + 1;
               } else {
                  this.guard = spot;
                  this.guardBlock = Block.byItem(inventory.getItem(slot).getItem());
                  this.guardReported = null;
                  this.select(inventory, slot);
                  AnchorGuard.click(mc, player, hit);
                  Rotation.request(Rotation.fromTo(player.getEyePosition(), Vec3.atCenterOf(this.anchorPos)));
                  ++this.guardTries;
                  if (guardedOnly()) {
                     this.schedule(SingleAnchorMacroModule.Step.AWAIT_GUARD);
                     this.deadline = this.readyAt + MacroCombat.confirmWindow(mc, player);
                  } else {
                     this.schedule(SingleAnchorMacroModule.Step.CHARGE);
                  }

               }
            } else {
               this.skipGuard(inventory);
            }
         }
      }
   }

   private void awaitGuard(Minecraft mc, LocalPlayer player) {
      boolean shown = mc.level.getBlockState(this.guard.pos()).is(this.guardBlock);
      if (shown && this.guardReported != null && this.guardReported.is(this.guardBlock)) {
         this.guarded();
      } else if (shown) {
         this.readyAt = this.tick + 1;
      } else if (this.guardTries < 2) {
         this.scheduleNow(SingleAnchorMacroModule.Step.GUARD);
      } else {
         this.skipGuard(player.getInventory());
      }

   }

   private void guarded() {
      this.guard = null;
      this.scheduleNow(SingleAnchorMacroModule.Step.CHARGE);
   }

   private void skipGuard(Inventory inventory) {
      this.guard = null;
      if (guardedOnly()) {
         this.wrapUp(inventory);
      } else {
         this.scheduleNow(SingleAnchorMacroModule.Step.CHARGE);
      }

   }

   private void charge(Minecraft mc, LocalPlayer player) {
      Inventory inventory = player.getInventory();
      BlockState state = mc.level.getBlockState(this.anchorPos);
      if (!state.is(Blocks.RESPAWN_ANCHOR)) {
         this.wrapUp(inventory);
      } else if (chargeOf(state) > 0 && !this.refilled) {
         this.scheduleNow(SingleAnchorMacroModule.Step.DETONATE);
      } else {
         int glowstone = findHotbar(inventory, Items.GLOWSTONE);
         if (glowstone != -1 && canClick(player)) {
            BlockHitResult hit = AnchorGuard.anchorHit(mc.level, player, this.anchorPos);
            if (hit == null) {
               this.readyAt = this.tick + 1;
            } else {
               this.select(inventory, glowstone);
               AnchorGuard.click(mc, player, hit);
               this.schedule(SingleAnchorMacroModule.Step.DETONATE);
            }
         } else {
            this.wrapUp(inventory);
         }
      }
   }

   private void detonate(Minecraft mc, LocalPlayer player) {
      Inventory inventory = player.getInventory();
      if (chargeOf(mc.level.getBlockState(this.anchorPos)) != 0 && canClick(player) && !player.getOffhandItem().is(Items.GLOWSTONE)) {
         BlockHitResult hit = AnchorGuard.anchorHit(mc.level, player, this.anchorPos);
         if (hit == null) {
            this.readyAt = this.tick + 1;
         } else {
            int refillSlot = twice() && !this.refilled && hit.getDirection() == Direction.UP && this.anchorPos.getY() >= player.getBlockY() && findHotbar(inventory, Items.GLOWSTONE) != -1 ? findHotbar(inventory, Items.RESPAWN_ANCHOR) : -1;
            int slot = refillSlot != -1 ? refillSlot : AnchorGuard.detonatorSlot(inventory);
            if (slot == -1) {
               this.wrapUp(inventory);
            } else if (this.lethal(player, inventory.getItem(slot))) {
               this.wrapUp(inventory);
            } else {
               this.select(inventory, slot);
               AnchorGuard.click(mc, player, hit);
               if (slot == refillSlot) {
                  this.refilled = true;
                  this.replaceHit = hit;
                  this.schedule(SingleAnchorMacroModule.Step.REPLACE);
               } else {
                  this.wrapUp(inventory);
               }

            }
         }
      } else {
         this.wrapUp(inventory);
      }
   }

   private void replace(Minecraft mc, LocalPlayer player) {
      Inventory inventory = player.getInventory();
      Rotation sent = Rotation.current();
      Vec3 eye = player.getEyePosition();
      boolean stillAimed = sent != null && (new AABB(this.anchorPos)).clip(eye, eye.add(Vec3.directionFromRotation(sent.pitch(), sent.yaw()).scale(player.blockInteractionRange()))).isPresent();
      if (this.replaceHit != null && stillAimed && player.getMainHandItem().is(Items.RESPAWN_ANCHOR) && canClick(player)) {
         AnchorGuard.click(mc, player, this.replaceHit);
         this.replaceHit = null;
         this.schedule(SingleAnchorMacroModule.Step.CHARGE);
      } else {
         this.wrapUp(inventory);
      }
   }

   private boolean lethal(LocalPlayer player, ItemStack held) {
      if (!held.is(Items.TOTEM_OF_UNDYING) && !player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
         float damage = CrystalDamage.estimate(Vec3.atCenterOf(this.anchorPos), player, 5.0F, this.anchorPos);
         return CrystalDamage.endangers(player, damage);
      } else {
         return false;
      }
   }

   private void wrapUp(Inventory inventory) {
      if (this.switchBackDue(inventory)) {
         this.step = SingleAnchorMacroModule.Step.SWITCH_BACK;
      } else {
         this.stop();
      }

   }

   private boolean switchBackDue(Inventory inventory) {
      return options.on("Switch back") && Inventory.isHotbarSlot(this.previousSlot) && this.ownSlot != -1 && this.ownSlot != this.previousSlot && inventory.getSelectedSlot() == this.ownSlot;
   }

   private boolean hotbarMovedByPlayer(Inventory inventory) {
      return inventory.getSelectedSlot() != (this.ownSlot != -1 ? this.ownSlot : this.previousSlot);
   }

   private void stop() {
      this.step = SingleAnchorMacroModule.Step.IDLE;
      this.anchorPos = null;
      this.sightline = null;
      this.replaceHit = null;
      this.activeLevel = null;
      this.previousSlot = -1;
      this.ownSlot = -1;
      this.refilled = false;
      this.guard = null;
      this.guardBlock = null;
      this.guardReported = null;
      this.guardTries = 0;
      MacroCombat.release(this);
   }

   private void schedule(Step next) {
      this.step = next;
      this.readyAt = this.tick + 1 + options.value("Delay");
      this.deadline = this.readyAt + 5;
   }

   private void scheduleNow(Step next) {
      this.step = next;
      this.readyAt = this.tick;
      this.deadline = this.tick + 5;
   }

   private void select(Inventory inventory, int slot) {
      if (inventory.getSelectedSlot() != slot) {
         inventory.setSelectedSlot(slot);
         this.ownSlot = slot;
      }
   }

   private static boolean canClick(LocalPlayer player) {
      return !player.isSecondaryUseActive();
   }

   private static int chargeOf(BlockState state) {
      return state.is(Blocks.RESPAWN_ANCHOR) ? (Integer)state.getValue(RespawnAnchorBlock.CHARGE) : 0;
   }

   private int glowstoneNeeded(boolean charged) {
      int needed = charged ? 0 : 1;
      return twice() ? needed + 1 : needed;
   }

   private static int guardSlot(Inventory inventory, int glowstoneNeeded) {
      int weaker = -1;

      for(int i = 0; i < 9; ++i) {
         ItemStack stack = inventory.getItem(i);
         if (!stack.is(Items.GLOWSTONE) && AnchorGuard.isGuardBlock(stack)) {
            if (Block.byItem(stack.getItem()).getExplosionResistance() >= 600.0F) {
               return i;
            }

            if (weaker == -1) {
               weaker = i;
            }
         }
      }

      if (weaker != -1) {
         return weaker;
      } else {
         int glowstone = findHotbar(inventory, Items.GLOWSTONE);
         return glowstone != -1 && countHotbar(inventory, Items.GLOWSTONE) > glowstoneNeeded ? glowstone : -1;
      }
   }

   private static int findHotbar(Inventory inventory, Item item) {
      for(int i = 0; i < 9; ++i) {
         if (inventory.getItem(i).is(item)) {
            return i;
         }
      }

      return -1;
   }

   private static int countHotbar(Inventory inventory, Item item) {
      int count = 0;

      for(int i = 0; i < 9; ++i) {
         ItemStack stack = inventory.getItem(i);
         if (stack.is(item)) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private static enum Step {
      IDLE,
      GUARD,
      AWAIT_GUARD,
      CHARGE,
      DETONATE,
      REPLACE,
      SWITCH_BACK;
   }
}
