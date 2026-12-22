package com.example.examplemod.client.module;

import com.example.examplemod.client.module.KillAuraRotations;
import com.example.examplemod.client.module.macro.AnchorGuard;
import com.example.examplemod.client.module.macro.CrystalDamage;
import com.example.examplemod.client.module.macro.MacroAim;
import com.example.examplemod.client.module.macro.MacroCombat;
import com.example.examplemod.mixin.GameModeCarriedInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places, charges, guards, and detonates one anchor the way Anubis Anchor Macro does. */
public final class AnchorMacroModule extends Module {
    private static final int MAX_STEPS_PER_TICK = 4;
    private static final int GUARD_TRIES = 2;
    private static final int SETTLE_TICKS = 5;

    private String mode = readString("anchor_macro_mode", "Single");
    private int delayTicks = readInt("anchor_macro_delay", 0, 0, 5);
    private boolean safeAnchor = readBoolean("anchor_macro_safe_anchor", true);
    private String ifUnguarded = readString("anchor_macro_unguarded", "Detonate");
    private boolean switchBack = readBoolean("anchor_macro_switch_back", false);
    private boolean protectLoot = readBoolean("anchor_macro_protect_loot", true);

    private Step step = Step.IDLE;
    private int tick;
    private int readyAt;
    private int deadline;
    private int previousSlot = -1;
    private int ownSlot = -1;
    private boolean refilled;
    private BlockPos anchorPos;
    private Vec3 sightline;
    private BlockHitResult replaceHit;
    private net.minecraft.client.multiplayer.ClientLevel activeLevel;
    private AnchorGuard.Spot guard;
    private Block guardBlock;
    private BlockState guardReported;
    private int guardTries;

    public AnchorMacroModule() {
        super("ANCHOR MACRO", -1, Category.COMBAT);
    }

    @Override
    public void setEnabled(boolean enabled) {
        boolean wasEnabled = isEnabled();
        super.setEnabled(enabled);
        if (!wasEnabled && enabled) {
            stop();
        }
        if (wasEnabled && !enabled) {
            Minecraft client = Minecraft.getInstance();
            if (this.step != Step.IDLE && client.player != null
                && !(client.gui.screen() instanceof AbstractContainerScreen)
                && switchBackDue(client.player)) {
                select(client, client.player, this.previousSlot, true);
            }
            stop();
        }
    }

    @Override
    public void toggle() {
        setEnabled(!isEnabled());
    }

    public void tick(Minecraft client) {
        if (!isEnabled()) {
            return;
        }
        this.tick++;
        LocalPlayer player = client.player;
        if (player == null || client.level == null || client.gameMode == null || player.isDeadOrDying()) {
            stop();
            return;
        }
        MacroCombat.updateLoot(client, player);
        MacroCombat.updateSpots(client, player);
        if (client.gui.screen() != null) {
            if (this.step != Step.IDLE && this.step != Step.SWITCH_BACK) {
                wrapUp(client, player);
            }
            return;
        }
        if (ModuleManager.AUTO_EAT.isEating() || ModuleManager.AUTO_INVENTORY_TOTEM.wantsHotbar()) {
            stop();
            return;
        }
        if (this.step != Step.IDLE && (hotbarMoved(player) || client.level != this.activeLevel)) {
            stop();
        }
        if ((MacroCombat.latched() || MacroCombat.killedNow()) && this.step != Step.IDLE && this.step != Step.SWITCH_BACK) {
            wrapUp(client, player);
        }
        if (MacroCombat.latched() && this.step == Step.IDLE) {
            if (!player.isUsingItem() && anchorInPlay(client, player)) {
                MacroCombat.suppressUse(client);
            }
            return;
        }
        if (this.step == Step.IDLE && !tryStart(client, player)) {
            return;
        }
        swallow(client);
        if (this.step == Step.SWITCH_BACK) {
            if (!MacroCombat.actedThisTick(player)) {
                if (switchBackDue(player)) {
                    select(client, player, this.previousSlot, true);
                }
                stop();
            }
            return;
        }
        for (int i = 0; i < MAX_STEPS_PER_TICK && this.tick >= this.readyAt
            && this.step != Step.IDLE && this.step != Step.SWITCH_BACK; i++) {
            if (this.tick >= this.deadline) {
                expire(client, player);
                continue;
            }
            if (MacroCombat.actedThisTick(player) || !MacroCombat.handsFree(client, player)) {
                break;
            }
            runStep(client, player);
        }
    }

    public void noteBlock(BlockPos pos, BlockState state) {
        if (this.step == Step.AWAIT_GUARD && this.guard != null && pos.equals(this.guard.pos())) {
            this.guardReported = state;
        }
    }

    private boolean tryStart(Minecraft client, LocalPlayer player) {
        if (!MacroCombat.rightClickComing(client) || MacroCombat.heldByOther(this)) {
            return false;
        }
        if (player.isSpectator() || player.isSecondaryUseActive() || MacroCombat.actedThisTick(player)
            || !MacroCombat.handsFree(client, player) || player.getOffhandItem().is(Items.SHIELD)) {
            return false;
        }
        BlockHitResult hit = MacroCombat.blockLook(player);
        if (hit == null) {
            return false;
        }
        BlockState clicked = client.level.getBlockState(hit.getBlockPos());
        boolean onAnchor = clicked.is(Blocks.RESPAWN_ANCHOR);
        BlockPos target;
        if (onAnchor) {
            target = hit.getBlockPos().immutable();
        } else if (player.getMainHandItem().is(Items.RESPAWN_ANCHOR) && !MacroAim.blocksActions()) {
            target = MacroCombat.placedObsidian(client.level, player, hit, clicked);
        } else {
            return false;
        }
        if (target == null || client.level.dimension() == Level.NETHER) {
            return false;
        }
        if (this.protectLoot && MacroCombat.lootNear(Vec3.atCenterOf(target))) {
            return false;
        }
        boolean charged = chargeOf(clicked) > 0;
        if (!charged && MacroCombat.hotbarSlot(player, Items.GLOWSTONE) == MacroCombat.NO_ROUTE) {
            return false;
        }
        if (AnchorGuard.detonatorSlot(player) == MacroCombat.NO_ROUTE) {
            return false;
        }
        if (this.safeAnchor && "Cancel".equals(this.ifUnguarded) && guardSlot(player, glowstoneNeeded(charged)) < 0) {
            return false;
        }
        if (!MacroCombat.tryAcquire(this)) {
            return false;
        }
        this.previousSlot = player.getInventory().getSelectedSlot();
        this.activeLevel = client.level;
        this.anchorPos = target;
        this.sightline = hit.getLocation();
        Step first = this.safeAnchor ? Step.GUARD : Step.CHARGE;
        if (onAnchor) {
            scheduleNow(first);
        } else {
            AnchorGuard.click(client, player, hit);
            schedule(first);
        }
        return true;
    }

    private static void swallow(Minecraft client) {
        MacroCombat.takeAttackClicks(client);
        MacroCombat.suppressUse(client);
    }

    private static boolean anchorInPlay(Minecraft client, LocalPlayer player) {
        ItemStack main = player.getMainHandItem();
        if (main.is(Items.RESPAWN_ANCHOR) || main.is(Items.GLOWSTONE)) {
            return true;
        }
        return client.hitResult instanceof BlockHitResult hit
            && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
            && client.level.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR);
    }

    private void runStep(Minecraft client, LocalPlayer player) {
        switch (this.step) {
            case GUARD -> placeGuard(client, player);
            case AWAIT_GUARD -> awaitGuard(client, player);
            case CHARGE -> charge(client, player);
            case DETONATE -> detonate(client, player);
            case REPLACE -> replace(client, player);
            default -> { }
        }
    }

    private void expire(Minecraft client, LocalPlayer player) {
        if (this.step == Step.GUARD || this.step == Step.AWAIT_GUARD) {
            skipGuard(client, player);
        } else {
            wrapUp(client, player);
        }
    }

    private void placeGuard(Minecraft client, LocalPlayer player) {
        BlockState anchor = client.level.getBlockState(this.anchorPos);
        if (!anchor.is(Blocks.RESPAWN_ANCHOR)) {
            wrapUp(client, player);
            return;
        }
        AnchorGuard.Spot spot = AnchorGuard.find(client.level, player, this.anchorPos, this.sightline);
        if (spot != null && spot.standing()) {
            guarded();
            return;
        }
        int slot = guardSlot(player, glowstoneNeeded(chargeOf(anchor) > 0));
        KillAuraRotations.Rotation sent = MacroAim.sent();
        BlockHitResult hit = spot == null || sent == null ? null : AnchorGuard.hitAlong(client.level, player, sent, spot);
        if (spot == null || slot < 0 || (hit == null && !MacroAim.canRotate(player))) {
            skipGuard(client, player);
            return;
        }
        if (hit == null) {
            MacroAim.request(KillAuraRotations.lookingAt(spot.aim(), player.getEyePosition()));
            MacroCombat.claimTick(client);
            this.readyAt = this.tick + 1;
            return;
        }
        this.guard = spot;
        this.guardBlock = Block.byItem(player.getInventory().getItem(slot).getItem());
        this.guardReported = null;
        select(client, player, slot, false);
        AnchorGuard.click(client, player, hit);
        MacroAim.request(KillAuraRotations.lookingAt(Vec3.atCenterOf(this.anchorPos), player.getEyePosition()));
        this.guardTries++;
        // Both policies must confirm placement. Detonate mode only changes what
        // happens after the retries fail; it must not charge through a pending guard.
        schedule(Step.AWAIT_GUARD);
        this.deadline = this.readyAt + MacroCombat.confirmWindow(client, player);
    }

    private void awaitGuard(Minecraft client, LocalPlayer player) {
        boolean shown = client.level.getBlockState(this.guard.pos()).is(this.guardBlock);
        if (shown && this.guardReported != null && this.guardReported.is(this.guardBlock)) {
            guarded();
        } else if (shown) {
            this.readyAt = this.tick + 1;
        } else if (this.guardTries < GUARD_TRIES) {
            scheduleNow(Step.GUARD);
        } else {
            skipGuard(client, player);
        }
    }

    private void guarded() {
        this.guard = null;
        schedule(Step.CHARGE);
    }

    private void skipGuard(Minecraft client, LocalPlayer player) {
        this.guard = null;
        if ("Cancel".equals(this.ifUnguarded)) {
            wrapUp(client, player);
        } else {
            schedule(Step.CHARGE);
        }
    }

    private void charge(Minecraft client, LocalPlayer player) {
        BlockState state = client.level.getBlockState(this.anchorPos);
        if (!state.is(Blocks.RESPAWN_ANCHOR)) {
            wrapUp(client, player);
            return;
        }
        if (chargeOf(state) > 0 && !this.refilled) {
            scheduleNow(Step.DETONATE);
            return;
        }
        int glowstone = MacroCombat.hotbarSlot(player, Items.GLOWSTONE);
        if (glowstone < 0 || player.isSecondaryUseActive()) {
            wrapUp(client, player);
            return;
        }
        BlockHitResult hit = AnchorGuard.anchorHit(client.level, player, this.anchorPos);
        if (hit == null) {
            this.readyAt = this.tick + 1;
            return;
        }
        select(client, player, glowstone, false);
        AnchorGuard.click(client, player, hit);
        schedule(Step.DETONATE);
    }

    private void detonate(Minecraft client, LocalPlayer player) {
        if (chargeOf(client.level.getBlockState(this.anchorPos)) == 0 || player.isSecondaryUseActive()
            || player.getOffhandItem().is(Items.GLOWSTONE)) {
            wrapUp(client, player);
            return;
        }
        BlockHitResult hit = AnchorGuard.anchorHit(client.level, player, this.anchorPos);
        if (hit == null) {
            this.readyAt = this.tick + 1;
            return;
        }
        int refillSlot = "Double".equals(this.mode) && !this.refilled && hit.getDirection() == Direction.UP
            && this.anchorPos.getY() >= player.getBlockY()
            && MacroCombat.hotbarSlot(player, Items.GLOWSTONE) != MacroCombat.NO_ROUTE
            ? MacroCombat.hotbarSlot(player, Items.RESPAWN_ANCHOR) : -1;
        int slot = refillSlot != -1 ? refillSlot : AnchorGuard.detonatorSlot(player);
        if (slot < 0) {
            wrapUp(client, player);
            return;
        }
        if (lethal(player, player.getInventory().getItem(slot))) {
            wrapUp(client, player);
            return;
        }
        select(client, player, slot, false);
        AnchorGuard.click(client, player, hit);
        if (slot == refillSlot) {
            this.refilled = true;
            this.replaceHit = hit;
            schedule(Step.REPLACE);
        } else {
            wrapUp(client, player);
        }
    }

    private void replace(Minecraft client, LocalPlayer player) {
        KillAuraRotations.Rotation sent = MacroAim.sent();
        Vec3 eye = player.getEyePosition();
        boolean stillAimed = false;
        if (sent != null) {
            Vec3 end = eye.add(Vec3.directionFromRotation(sent.pitch(), sent.yaw()).scale(player.blockInteractionRange()));
            stillAimed = new AABB(this.anchorPos).clip(eye, end).isPresent();
        }
        if (!(this.replaceHit != null && stillAimed && player.getMainHandItem().is(Items.RESPAWN_ANCHOR)
            && !player.isSecondaryUseActive())) {
            wrapUp(client, player);
            return;
        }
        AnchorGuard.click(client, player, this.replaceHit);
        this.replaceHit = null;
        schedule(Step.CHARGE);
    }

    private boolean lethal(LocalPlayer player, ItemStack held) {
        if (held.is(Items.TOTEM_OF_UNDYING) || player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            return false;
        }
        float damage = CrystalDamage.estimate(Vec3.atCenterOf(this.anchorPos), player, 5.0F, this.anchorPos);
        return CrystalDamage.endangers(player, damage);
    }

    private void wrapUp(Minecraft client, LocalPlayer player) {
        if (switchBackDue(player)) {
            this.step = Step.SWITCH_BACK;
        } else {
            stop();
        }
    }

    private boolean switchBackDue(LocalPlayer player) {
        return this.switchBack && this.previousSlot >= 0 && this.previousSlot < 9 && this.ownSlot != -1
            && this.ownSlot != this.previousSlot && player.getInventory().getSelectedSlot() == this.ownSlot;
    }

    private boolean hotbarMoved(LocalPlayer player) {
        int expected = this.ownSlot != -1 ? this.ownSlot : this.previousSlot;
        return player.getInventory().getSelectedSlot() != expected;
    }

    private void stop() {
        this.step = Step.IDLE;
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
        MacroAim.releaseRequest();
    }

    private void schedule(Step next) {
        this.step = next;
        this.readyAt = this.tick + 1 + this.delayTicks;
        this.deadline = this.readyAt + SETTLE_TICKS;
    }

    private void scheduleNow(Step next) {
        this.step = next;
        this.readyAt = this.tick + this.delayTicks;
        this.deadline = this.tick + SETTLE_TICKS;
    }

    private void select(Minecraft client, LocalPlayer player, int slot, boolean restoring) {
        if (player.getInventory().getSelectedSlot() == slot) {
            return;
        }
        player.getInventory().setSelectedSlot(slot);
        ((GameModeCarriedInvoker) client.gameMode).lonClient$sendCarriedSlot();
        if (!restoring) {
            this.ownSlot = slot;
        }
    }

    private int glowstoneNeeded(boolean charged) {
        int needed = charged ? 0 : 1;
        return "Double".equals(this.mode) ? needed + 1 : needed;
    }

    private static int guardSlot(LocalPlayer player, int glowstoneNeeded) {
        int weaker = -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.GLOWSTONE) || !AnchorGuard.isGuardBlock(stack)) {
                continue;
            }
            Block block = ((net.minecraft.world.item.BlockItem) stack.getItem()).getBlock();
            if (block.getExplosionResistance() >= AnchorGuard.BLAST_PROOF) {
                return slot;
            }
            if (weaker == -1) {
                weaker = slot;
            }
        }
        if (weaker != -1) {
            return weaker;
        }
        int glowstone = MacroCombat.hotbarSlot(player, Items.GLOWSTONE);
        if (glowstone != MacroCombat.NO_ROUTE && MacroCombat.countHotbar(player, Items.GLOWSTONE) > glowstoneNeeded) {
            return glowstone;
        }
        return -1;
    }

    private static int chargeOf(BlockState state) {
        return state.hasProperty(RespawnAnchorBlock.CHARGE) ? state.getValue(RespawnAnchorBlock.CHARGE) : 0;
    }

    private enum Step { IDLE, GUARD, AWAIT_GUARD, CHARGE, DETONATE, REPLACE, SWITCH_BACK }

    public String mode() { return this.mode; }
    public int delayTicks() { return this.delayTicks; }
    public boolean safeAnchor() { return this.safeAnchor; }
    public String ifUnguarded() { return this.ifUnguarded; }
    public boolean switchBack() { return this.switchBack; }
    public boolean protectLoot() { return this.protectLoot; }
    public void cycleMode() { this.mode = "Single".equals(this.mode) ? "Double" : "Single"; saveSetting("anchor_macro_mode", this.mode); }
    public void setDelayTicks(int value) { this.delayTicks = Math.max(0, Math.min(5, value)); saveSetting("anchor_macro_delay", Integer.toString(this.delayTicks)); }
    public void toggleSafeAnchor() { this.safeAnchor = !this.safeAnchor; saveSetting("anchor_macro_safe_anchor", Boolean.toString(this.safeAnchor)); }
    public void cycleIfUnguarded() { this.ifUnguarded = "Detonate".equals(this.ifUnguarded) ? "Cancel" : "Detonate"; saveSetting("anchor_macro_unguarded", this.ifUnguarded); }
    public void toggleSwitchBack() { this.switchBack = !this.switchBack; saveSetting("anchor_macro_switch_back", Boolean.toString(this.switchBack)); }
    public void toggleProtectLoot() { this.protectLoot = !this.protectLoot; saveSetting("anchor_macro_protect_loot", Boolean.toString(this.protectLoot)); }

    private static String readString(String key, String fallback) { String value = getSavedSetting(key); return value == null ? fallback : value; }
    private static int readInt(String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(getSavedSetting(key)))); }
        catch (RuntimeException ignored) { return fallback; }
    }
    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
