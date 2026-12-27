package com.example.examplemod.client.module;

import com.example.examplemod.client.module.macro.CrystalDamage;
import com.example.examplemod.client.module.macro.MacroCombat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.HashMap;
import java.util.Map;

/** Hold right-click to break and place crystals the way Anubis Crystal Macro does. */
public final class CrystalMacroModule  {
    private static final int COUNTER_CAP = 1000;
    private static final int WEAPON_SETTLE_TICKS = 2;

    private final Module options = ModuleManager.CRYSTAL_V3;
    private final com.example.examplemod.client.module.anubis.CrystalMacroModule original =
            new com.example.examplemod.client.module.anubis.CrystalMacroModule();
    private boolean engaged, waitForRelease;
    public boolean active() { return original.active() || engaged || waitForRelease || ownSlot!=-1; }
    public void stop(Minecraft mc) {
        if(original.active())original.stop();
        if (mc.player!=null && !mc.player.isDeadOrDying()) restoreSlot(mc,mc.player);
        clear();
    }
    public void clear(){original.clear();resetState();waitForRelease=false;}
    public void manual(){if(original.active())original.manual();else if(active()){resetState();waitForRelease=true;}}
    private int savedSlot = -1;
    private int ownSlot = -1;
    private int ticksSinceAction = COUNTER_CAP;
    private int actionGap;
    private final Map<Integer, Integer> breakAttempts = new HashMap<>();
    private final Map<Integer, Integer> restUntil = new HashMap<>();
    private ItemStack lastMain;
    private int mainAge = COUNTER_CAP;
    private int pendingBreakId = -1;
    private int pendingBreakAge = COUNTER_CAP;
    private BlockPos pendingCrystalBase;
    private int pendingCrystalAge = COUNTER_CAP;
    private BlockPos pendingObsidian;
    private int pendingObsidianAge = COUNTER_CAP;

    public void tick(Minecraft client) {
        if(!options.isEnabled()){
            if(engaged || waitForRelease || ownSlot!=-1)stop(client);
            original.tick();
            return;
        }
        if(original.active())original.stop();
        Module current=options;
        if (current==ModuleManager.CRYSTAL_V3 && client.player!=null
                && client.player.getHealth()+client.player.getAbsorptionAmount()<options.value("Minimum health")) {
            if (active()) stop(client);
            return;
        }
        if (!options.isEnabled()) { if(active())stop(client); return; }
        if(waitForRelease) { if(!client.options.keyUse.isDown())waitForRelease=false; return; }
        if(ownSlot!=-1 && !ownsSelection(client.player)){manual();return;}
        ageCounters();
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null || player.isDeadOrDying()) {
            endHold(client);
            forgetSlots();
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (main != this.lastMain) {
            this.lastMain = main;
            this.mainAge = 0;
        }
        forgetGone(client);
        MacroCombat.updateLoot(client, player);
        if (MacroCombat.latched()) {
            endHold(client);
            if (!player.isUsingItem() && !com.example.examplemod.client.ExampleModClient.instance.hands.eating()
                && (ownsSelection(player) || activationAllows(player))) {
                MacroCombat.suppressUse(client);
            }
            return;
        }
        if (!holdActive(client, player)) {
            endHold(client);
            if (client.screen == null && !MacroCombat.hotbarTaken() && !MacroCombat.actedThisTick(player)) {
                restoreSlot(client, player);
            }
            return;
        }
        if (com.example.examplemod.client.ExampleModClient.instance.invTotem.wantsHotbar() || MacroCombat.heldByOther(this)) {
            MacroCombat.release(this);
            if (this.engaged) {
                MacroCombat.suppressUse(client);
            }
            return;
        }
        if (this.engaged) {
            if (!keepEngaged(player)) {
                endHold(client);
                return;
            }
        } else if (player.isUsingItem() || (!ownsSelection(player) && !activationAllows(player))) {
            return;
        }
        Plan plan = plan(client, player);
        if (!this.engaged && plan == null && !ownsSelection(player)) {
            return;
        }
        this.engaged = true;
        MacroCombat.suppressUse(client);
        MacroCombat.tryAcquire(this);
        if (plan == null || !MacroCombat.handsFree(client, player) || MacroCombat.actedThisTick(player)) {
            return;
        }
        MacroCombat.suppressUse(client);
        switch (plan.step) {
            case BREAK -> breakCrystal(client, player, plan);
            case CRYSTAL -> {
                if (useOnCrosshair(client, player, options.value("Place delay"), plan)) {
                    this.pendingCrystalBase = plan.target;
                    this.pendingCrystalAge = 0;
                }
            }
            case OBSIDIAN -> {
                if (useOnCrosshair(client, player, options.value("Obsidian delay"), plan)) {
                    this.pendingObsidian = plan.target;
                    this.pendingObsidianAge = 0;
                }
            }
        }
    }

    public void noteCrystalAttack(EndCrystal crystal) {
        if (ModuleManager.CRYSTAL_MACRO.isEnabled()) { original.onAttack(crystal);return; }
        if (crystal.level().isClientSide()) {
            this.pendingBreakId = crystal.getId();
            this.pendingBreakAge = 0;
        }
    }

    private boolean holdActive(Minecraft client, LocalPlayer player) {
        return MacroCombat.canAct(client) && client.options.keyUse.isDown() && !player.isSpectator();
    }

    private boolean keepEngaged(LocalPlayer player) {
        if (ownsSelection(player)) {
            return true;
        }
        forgetSlots();
        return activationAllows(player);
    }

    private boolean ownsSelection(LocalPlayer player) {
        return this.ownSlot != -1 && player.getInventory().getSelectedSlot() == this.ownSlot;
    }

    private static boolean activationAllows(LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        ItemStack offhand = player.getOffhandItem();
        if (main.is(Items.END_CRYSTAL) || (offhand.is(Items.END_CRYSTAL) && MacroCombat.isCombatItem(main))) {
            return true;
        }
        boolean weapon = main.is(net.minecraft.tags.ItemTags.SWORDS) || main.is(net.minecraft.tags.ItemTags.AXES)
            || main.is(Items.MACE);
        boolean offhandOk = offhand.isEmpty() || offhand.is(Items.TOTEM_OF_UNDYING);
        return weapon && offhandOk && MacroCombat.hotbarSlot(player, Items.END_CRYSTAL) != MacroCombat.NO_ROUTE;
    }

    private void endHold(Minecraft client) {
        MacroCombat.release(this);
        if (!this.engaged) {
            return;
        }
        this.engaged = false;
        if (client.options != null && client.options.keyUse != null) {
            client.options.keyUse.setDown(client.screen == null && client.options.keyUse.isDown());
        }
    }

    private void restoreSlot(Minecraft client, LocalPlayer player) {
        if (this.ownSlot == -1) {
            return;
        }
        var inventory = player.getInventory();
        if (options.on("Switch back") && this.savedSlot >= 0 && this.savedSlot < 9 && this.savedSlot != this.ownSlot
            && inventory.getSelectedSlot() == this.ownSlot) {
            inventory.setSelectedSlot(this.savedSlot);
        }
        forgetSlots();
    }

    private void forgetSlots() {
        this.savedSlot = -1;
        this.ownSlot = -1;
    }

    private void resetState() {
        this.engaged = false;
        forgetSlots();
        this.ticksSinceAction = COUNTER_CAP;
        this.actionGap = 0;
        this.breakAttempts.clear();
        this.restUntil.clear();
        this.lastMain = null;
        this.mainAge = COUNTER_CAP;
        this.pendingBreakId = -1;
        this.pendingBreakAge = COUNTER_CAP;
        this.pendingCrystalBase = null;
        this.pendingCrystalAge = COUNTER_CAP;
        this.pendingObsidian = null;
        this.pendingObsidianAge = COUNTER_CAP;
        MacroCombat.release(this);
    }

    private Plan plan(Minecraft client, LocalPlayer player) {
        HitResult hit = look(client, player);
        int window = MacroCombat.confirmWindow(client, player);
        if (this.pendingCrystalBase != null && MacroCombat.hasCrystal(client.level, this.pendingCrystalBase)) {
            this.pendingCrystalBase = null;
        }
        EndCrystal crystal = crystalFrom(hit);
        if (crystal == null && hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
            crystal = crystalOn(client, blockHit.getBlockPos());
        }
        if (crystal != null) {
            if ((pendingBreakId==crystal.getId() && pendingBreakAge<window) || tooDangerous(player, crystal)) {
                return null;
            }
            return Plan.forBreak(crystal, weapon(player));
        }
        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = blockHit.getBlockPos();
        if (!client.level.getWorldBorder().isWithinBounds(pos)) {
            return null;
        }
        BlockState state = client.level.getBlockState(pos);
        if (MacroCombat.isBase(state)) {
            if (pos.equals(this.pendingCrystalBase) && this.pendingCrystalAge < window) {
                return null;
            }
            if (!MacroCombat.canHost(client.level, pos)) {
                return null;
            }
            int route = MacroCombat.route(player, Items.END_CRYSTAL, state, this.savedSlot);
            if (route == MacroCombat.NO_ROUTE && (player.getMainHandItem().is(Items.END_CRYSTAL)
                || player.getOffhandItem().is(Items.END_CRYSTAL))) {
                route = MacroCombat.READY;
            }
            return route == MacroCombat.NO_ROUTE ? null : Plan.forPlace(Step.CRYSTAL, blockHit, pos, route);
        }
        if (!options.on("Auto obsidian")) {
            return null;
        }
        if (MacroCombat.route(player, Items.END_CRYSTAL, Blocks.OBSIDIAN.defaultBlockState(), this.savedSlot) == MacroCombat.NO_ROUTE) {
            return null;
        }
        int route = MacroCombat.route(player, Items.OBSIDIAN, state, this.savedSlot);
        if (route == MacroCombat.NO_ROUTE) {
            return null;
        }
        BlockPos target = MacroCombat.obsidianTarget(client.level, player, blockHit, state);
        if (target == null || (target.equals(this.pendingObsidian) && this.pendingObsidianAge < window)) {
            return null;
        }
        return Plan.forPlace(Step.OBSIDIAN, blockHit, target, route);
    }

    private void breakCrystal(Minecraft client, LocalPlayer player, Plan plan) {
        if (!due(options.value("Break delay"))) {
            return;
        }
        if (plan.route != MacroCombat.READY) {
            select(client, player, plan.route);
            return;
        }
        if (this.mainAge < WEAPON_SETTLE_TICKS
            && !MacroCombat.enchantsAddDamage(player, player.getMainHandItem())
            && !MacroCombat.dealsDamage(player, ItemStack.EMPTY)) {
            return;
        }
        if (!MacroCombat.strike(client, player, plan.crystal)) {
            return;
        }
        MacroCombat.noteAction(player);
        MacroCombat.claimTick(client);
        noteCrystalAttack(plan.crystal);
        acted();
        if(options==ModuleManager.CRYSTAL_V3) actionGap=Math.max(actionGap,options.value("After break")+1);
    }

    private static HitResult look(Minecraft client, LocalPlayer player) {
        if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal crystal && crystal.isAlive()) {
            return client.hitResult;
        }
        HitResult picked = MacroCombat.pick(client, player);
        if (picked instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal crystal && crystal.isAlive()) {
            return picked;
        }
        return client.hitResult != null ? client.hitResult : picked;
    }

    private static EndCrystal crystalFrom(HitResult hit) {
        return hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof EndCrystal crystal && crystal.isAlive()
            ? crystal : null;
    }

    public static EndCrystal crystalOn(Minecraft client, BlockPos base) {
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof EndCrystal crystal && crystal.isAlive()
                && crystal.blockPosition().equals(base.above())) {
                return crystal;
            }
        }
        return null;
    }

    private boolean tooDangerous(LocalPlayer player, EndCrystal crystal) {
        if (player.getAbilities().instabuild || player.getAbilities().invulnerable) {
            return false;
        }
        if (player.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            return false;
        }
        float selfDamage = CrystalDamage.estimate(crystal.position(), player);
        return selfDamage > options.value("Max self damage") || CrystalDamage.endangers(player, selfDamage);
    }

    private static int weapon(LocalPlayer player) {
        int route = MacroCombat.weaponRoute(player);
        return route == MacroCombat.NO_ROUTE ? MacroCombat.READY : route;
    }

    private boolean useOnCrosshair(Minecraft client, LocalPlayer player, int delay, Plan plan) {
        if (!due(delay)) {
            return false;
        }
        if (plan.route != MacroCombat.READY) {
            select(client, player, plan.route);
            return false;
        }
        if (!MacroCombat.rightClick(client, player, plan.blockHit)) {
            return false;
        }
        MacroCombat.noteAction(player);
        MacroCombat.claimTick(client);
        acted();
        return true;
    }

    private boolean due(int delay) {
        return this.ticksSinceAction > Math.max(delay, this.actionGap - 1);
    }

    private void acted() {
        this.ticksSinceAction = 0;
        this.actionGap = options.on("Human pace") ? MacroCombat.humanGap() : 0;
    }

    private void forgetGone(Minecraft client) {
        this.breakAttempts.keySet().removeIf(id -> client.level.getEntity(id) == null);
        this.restUntil.keySet().removeIf(id -> client.level.getEntity(id) == null);
    }

    private void select(Minecraft client, LocalPlayer player, int slot) {
        var inventory = player.getInventory();
        if (this.savedSlot == -1) {
            this.savedSlot = inventory.getSelectedSlot();
        }
        if (inventory.getSelectedSlot() != slot) {
            inventory.setSelectedSlot(slot);
        }
        this.ownSlot = slot;
        this.lastMain = player.getMainHandItem();
        this.mainAge = 0;
    }

    private void ageCounters() {
        this.ticksSinceAction = Math.min(this.ticksSinceAction + 1, COUNTER_CAP);
        this.mainAge = Math.min(this.mainAge + 1, COUNTER_CAP);
        this.pendingBreakAge = Math.min(this.pendingBreakAge + 1, COUNTER_CAP);
        this.pendingCrystalAge = Math.min(this.pendingCrystalAge + 1, COUNTER_CAP);
        this.pendingObsidianAge = Math.min(this.pendingObsidianAge + 1, COUNTER_CAP);
    }

    private enum Step { BREAK, CRYSTAL, OBSIDIAN }

    private record Plan(Step step, EndCrystal crystal, BlockHitResult blockHit, BlockPos target, int route) {
        private static Plan forBreak(EndCrystal crystal, int weapon) {
            return new Plan(Step.BREAK, crystal, null, null, weapon);
        }

        private static Plan forPlace(Step step, BlockHitResult blockHit, BlockPos target, int route) {
            return new Plan(step, null, blockHit, target, route);
        }
    }

}
