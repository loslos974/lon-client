/* Adapted from the supplied Anubis 1.0 for 1.21.11. GPL-3.0, see LICENSE_anubis. */
package com.example.examplemod.client.module.anubis;
import com.example.examplemod.client.ExampleModClient;
import com.example.examplemod.client.module.macro.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.Objects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class CrystalMacroModule {
   private static final int COUNTER_CAP = 1000;
   private static final int WEAPON_SETTLE_TICKS = 2;
   private static final int MAX_BREAK_ATTEMPTS = 3;
   private static final int GHOST_REST_TICKS = 100;
   private boolean engaged;
   private int savedSlot = -1;
   private int ownSlot = -1;
   private int ticksSinceAction = 1000;
   private int actionGap;
   private final Int2IntOpenHashMap breakAttempts = new Int2IntOpenHashMap();
   private final Int2IntOpenHashMap restUntil = new Int2IntOpenHashMap();
   private ItemStack lastMain;
   private int mainAge = 1000;
   private int pendingBreakId = -1;
   private int pendingBreakAge = 1000;
   private BlockPos pendingCrystalBase;
   private int pendingCrystalAge = 1000;
   private BlockPos pendingObsidian;
   private int pendingObsidianAge = 1000;

   private static final com.example.examplemod.client.module.Module options=CRYSTAL_MACRO;
   private boolean waitRelease;
   public boolean active(){return engaged || ownSlot!=-1 || waitRelease;}
   public void stop(){onDisable();waitRelease=false;}
   public void clear(){resetState();waitRelease=false;}
   public void manual(){if(active()){resetState();waitRelease=true;}}
   protected void onEnable() {
      this.resetState();
   }

   protected void onDisable() {
      Minecraft mc = Minecraft.getInstance();
      this.endHold(mc);
      LocalPlayer player = mc.player;
      if (player != null && !hotbarTakenByOther()) {
         this.restoreSlot(player);
      }

      this.resetState();
   }

   public void tick() {
      if(!options.isEnabled()){if(active())stop();return;}
      if(waitRelease){if(!Minecraft.getInstance().options.keyUse.isDown())waitRelease=false;return;}
      if(ownSlot!=-1 && !ownsSelection(Minecraft.getInstance().player)){manual();return;}
      Minecraft mc = Minecraft.getInstance();
      this.ageCounters();
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null && mc.gameMode != null && !player.isDeadOrDying()) {
         ItemStack main = player.getMainHandItem();
         if (main != this.lastMain) {
            this.lastMain = main;
            this.mainAge = 0;
         }

         this.forgetGone(mc.level);
         MacroCombat.updateLoot(mc, player);
         if (MacroCombat.latched()) {
            this.endHold(mc);
            if (!player.isUsingItem() && !ExampleModClient.instance.hands.eating() && (this.ownsSelection(player) || activationAllows(player))) {
               suppressVanillaUse(mc);
            }

         } else if (!this.holdActive(mc, player)) {
            this.endHold(mc);
            if (mc.screen == null && !hotbarTakenByOther() && !MacroCombat.actedThisTick(player)) {
               this.restoreSlot(player);
            }

         } else if (!ExampleModClient.instance.invTotem.wantsHotbar() && !MacroCombat.heldByOther(this)) {
            if (this.engaged) {
               if (!this.keepEngaged(player)) {
                  this.endHold(mc);
                  return;
               }
            } else if (player.isUsingItem() || !this.ownsSelection(player) && !activationAllows(player)) {
               return;
            }

            Plan plan = this.plan(mc, player);
            if (this.engaged || plan != null || this.ownsSelection(player)) {
               this.engaged = true;
               MacroCombat.tryAcquire(this);
               suppressVanillaUse(mc);
               if (plan != null && MacroCombat.handsFree(mc, player) && !MacroCombat.actedThisTick(player) && !ExampleModClient.instance.silent.locked()) {
                  switch (plan.step().ordinal()) {
                     case 0:
                        this.breakCrystal(mc, player, plan);
                        break;
                     case 1:
                        if (this.useOnCrosshair(mc, player, options.value("Place delay"), plan)) {
                           this.pendingCrystalBase = plan.target();
                           this.pendingCrystalAge = 0;
                        }
                        break;
                     case 2:
                        if (this.useOnCrosshair(mc, player, options.value("Obsidian delay"), plan)) {
                           this.pendingObsidian = plan.target();
                           this.pendingObsidianAge = 0;
                        }
                  }

               }
            }
         } else {
            MacroCombat.release(this);
            if (this.engaged) {
               suppressVanillaUse(mc);
            }

         }
      } else {
         this.endHold(mc);
         this.forgetSlots();
      }
   }

   public void onAttack(Entity target) {
      Entity var3 = target;
      if (var3 instanceof EndCrystal crystal) {
         if (crystal.level().isClientSide()) {
            this.markBreak(crystal);
         }
      }

   }

   private boolean holdActive(Minecraft mc, LocalPlayer player) {
      return MacroCombat.canAct(mc) && mc.isWindowActive() && !player.isSpectator() && mc.options.keyUse.isDown();
   }

   private static boolean hotbarTakenByOther() {
      return ExampleModClient.instance.hands.eating() || ExampleModClient.instance.invTotem.wantsHotbar();
   }

   private boolean keepEngaged(LocalPlayer player) {
      if (this.ownsSelection(player)) {
         return true;
      } else {
         this.forgetSlots();
         return activationAllows(player);
      }
   }

   private boolean ownsSelection(LocalPlayer player) {
      return this.ownSlot != -1 && player.getInventory().getSelectedSlot() == this.ownSlot;
   }

   private static boolean activationAllows(LocalPlayer player) {
      ItemStack main = player.getMainHandItem();
      ItemStack offhand = player.getOffhandItem();
      if (!main.is(Items.END_CRYSTAL) && (!offhand.is(Items.END_CRYSTAL) || !MacroCombat.isCombatItem(main))) {
         return (main.is(ItemTags.SWORDS) || main.is(ItemTags.AXES) || main.is(Items.MACE)) && (offhand.isEmpty() || offhand.is(Items.TOTEM_OF_UNDYING)) && MacroCombat.hotbarSlot(player, Items.END_CRYSTAL) != -1;
      } else {
         return true;
      }
   }

   private void endHold(Minecraft mc) {
      MacroCombat.release(this);
      if (this.engaged) {
         this.engaged = false;
         mc.options.keyUse.setDown(mc.screen == null && mc.options.keyUse.isDown());
      }
   }

   private void restoreSlot(LocalPlayer player) {
      if (this.ownSlot != -1) {
         Inventory inventory = player.getInventory();
         if (options.on("Switch back") && Inventory.isHotbarSlot(this.savedSlot) && this.savedSlot != this.ownSlot && inventory.getSelectedSlot() == this.ownSlot) {
            inventory.setSelectedSlot(this.savedSlot);
         }

         this.forgetSlots();
      }
   }

   private void forgetSlots() {
      this.savedSlot = -1;
      this.ownSlot = -1;
   }

   private void resetState() {
      this.engaged = false;
      this.forgetSlots();
      this.ticksSinceAction = 1000;
      this.actionGap = 0;
      this.breakAttempts.clear();
      this.restUntil.clear();
      this.lastMain = null;
      this.mainAge = 1000;
      this.pendingBreakId = -1;
      this.pendingBreakAge = 1000;
      this.pendingCrystalBase = null;
      this.pendingCrystalAge = 1000;
      this.pendingObsidian = null;
      this.pendingObsidianAge = 1000;
      MacroCombat.release(this);
   }

   private static void suppressVanillaUse(Minecraft mc) {
      KeyMapping use = mc.options.keyUse;


      while(use.consumeClick()) {
      }

   }

   private Plan plan(Minecraft mc, LocalPlayer player) {
      HitResult hit = MacroCombat.pick(mc,player);
      // Aiming at the front of the base can pass just under the spawned crystal.
      if (hit instanceof BlockHitResult base && hit.getType()==HitResult.Type.BLOCK && MacroCombat.isBase(mc.level.getBlockState(base.getBlockPos()))) {
         EndCrystal above=com.example.examplemod.client.module.CrystalMacroModule.crystalOn(mc,base.getBlockPos());
         if(above!=null && player.hasLineOfSight(above)) hit=new EntityHitResult(above);
      }
      int window = MacroCombat.confirmWindow(mc, player);
      if (this.pendingCrystalBase != null && MacroCombat.hasCrystal(mc.level, this.pendingCrystalBase)) {
         this.pendingCrystalBase = null;
      }

      if (hit instanceof EntityHitResult entityHit) {
         Entity var13 = entityHit.getEntity();
         if (var13 instanceof EndCrystal crystal) {
            if (crystal.isAlive()) {
               if(crystal.getBoundingBox().distanceToSqr(player.getEyePosition())>Math.pow(player.entityInteractionRange(),2))return null;
               if (crystal.getId() == this.pendingBreakId && this.pendingBreakAge < window) {
                  return null;
               }

               if (this.restUntil.get(crystal.getId()) > player.tickCount) {
                  return null;
               }

               float selfDamage = CrystalDamage.estimate(crystal.position(), player);
               if (player.getAbilities().invulnerable || (selfDamage <= options.value("Max self damage") && !CrystalDamage.endangers(player, selfDamage))) {
                  int weapon = MacroCombat.weaponRoute(player);
                  return weapon == -1 ? null : CrystalMacroModule.Plan.forBreak(crystal, weapon);
               }

               return null;
            }
         }

         return null;
      } else {
         if (hit instanceof BlockHitResult blockHit) {
            if (blockHit.getType() == HitResult.Type.BLOCK) {
               ClientLevel level = mc.level;
               BlockPos pos = blockHit.getBlockPos();
               if (!level.getWorldBorder().isWithinBounds(pos)) {
                  return null;
               }

               BlockState state = level.getBlockState(pos);
               if (MacroCombat.isBase(state)) {
                  if (pos.equals(this.pendingCrystalBase) && this.pendingCrystalAge < window) {
                     return null;
                  }

                  if (!MacroCombat.canHost(level, pos)) {
                     return null;
                  }

                  int route = MacroCombat.route(player, Items.END_CRYSTAL, state, this.savedSlot);
                  return route == -1 ? null : CrystalMacroModule.Plan.forPlace(CrystalMacroModule.Step.CRYSTAL, blockHit, pos, route);
               }

               if (!options.on("Auto obsidian")) {
                  return null;
               }

               if (MacroCombat.route(player, Items.END_CRYSTAL, Blocks.OBSIDIAN.defaultBlockState(), this.savedSlot) == -1) {
                  return null;
               }

               int route = MacroCombat.route(player, Items.OBSIDIAN, state, this.savedSlot);
               if (route == -1) {
                  return null;
               }

               BlockPos target = MacroCombat.obsidianTarget(level, player, blockHit, state);
               if (target != null && (!target.equals(this.pendingObsidian) || this.pendingObsidianAge >= window)) {
                  return CrystalMacroModule.Plan.forPlace(CrystalMacroModule.Step.OBSIDIAN, blockHit, target, route);
               }

               return null;
            }
         }

         return null;
      }
   }

   private void breakCrystal(Minecraft mc, LocalPlayer player, Plan plan) {
      if (this.due(options.value("Break delay"))) {
         if (plan.route() != -2) {
            this.select(player, plan.route());
            return;
         }

         if (this.mainAge >= 2 || MacroCombat.enchantsAddDamage(player,player.getMainHandItem()) || MacroCombat.dealsDamage(player, ItemStack.EMPTY)) {
            if (MacroCombat.strike(mc, player, plan.crystal())) {
               MacroCombat.claimTick(mc);
               this.markBreak(plan.crystal());
               int id = plan.crystal().getId();
               if (this.breakAttempts.addTo(id, 1) + 1 >= 3) {
                  this.breakAttempts.remove(id);
                  this.restUntil.put(id, player.tickCount + 100);
               }

               this.acted();
            }
         }
      }
   }

   private boolean useOnCrosshair(Minecraft mc, LocalPlayer player, int delay, Plan plan) {
      if (!this.due(delay)) {
         return false;
      } else {
         if (plan.route() != -2) {
            this.select(player, plan.route());
            return false;
         }

         if (!MacroCombat.rightClick(mc, player, plan.blockHit())) {
            return false;
         } else {
            MacroCombat.claimTick(mc);
            this.acted();
            return true;
         }
      }
   }

   private boolean due(int delay) {
      return this.ticksSinceAction > Math.max(delay, this.actionGap - 1);
   }

   private void acted() {
      this.ticksSinceAction = 0;
      this.actionGap = options.on("Human pace") ? MacroCombat.humanGap() : 0;
   }

   private void forgetGone(ClientLevel level) {
      this.breakAttempts.keySet().removeIf((id) -> level.getEntity(id) == null);
      this.restUntil.keySet().removeIf((id) -> level.getEntity(id) == null);
   }

   private void select(LocalPlayer player, int slot) {
      Inventory inventory = player.getInventory();
      if (this.savedSlot == -1) {
         this.savedSlot = inventory.getSelectedSlot();
      }

      inventory.setSelectedSlot(slot);
      this.ownSlot = slot;
      this.lastMain = player.getMainHandItem();
      this.mainAge = 0;
   }

   private void markBreak(EndCrystal crystal) {
      this.pendingBreakId = crystal.getId();
      this.pendingBreakAge = 0;
   }

   private void ageCounters() {
      this.ticksSinceAction = Math.min(this.ticksSinceAction + 1, 1000);
      this.mainAge = Math.min(this.mainAge + 1, 1000);
      this.pendingBreakAge = Math.min(this.pendingBreakAge + 1, 1000);
      this.pendingCrystalAge = Math.min(this.pendingCrystalAge + 1, 1000);
      this.pendingObsidianAge = Math.min(this.pendingObsidianAge + 1, 1000);
   }

   private static enum Step {
      BREAK,
      CRYSTAL,
      OBSIDIAN;
   }

   private static record Plan(Step step, EndCrystal crystal, BlockHitResult blockHit, BlockPos target, int route) {
      static Plan forBreak(EndCrystal crystal, int weapon) {
         return new Plan(CrystalMacroModule.Step.BREAK, crystal, (BlockHitResult)null, (BlockPos)null, weapon);
      }

      static Plan forPlace(Step step, BlockHitResult blockHit, BlockPos target, int route) {
         return new Plan(step, (EndCrystal)null, blockHit, target, route);
      }
   }
}
