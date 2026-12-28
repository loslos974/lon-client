package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.function.Predicate;
import static com.example.examplemod.client.module.ModuleManager.*;

/**
 * One owner of the real selected slot. A change and an action always happen on separate ticks.
 * Manual selection takes priority, including during a delayed return to the previous item.
 */
public final class HandActions {
    private enum Step { USE, SECOND, EATING, PLACE, CHARGE, DETONATE, BREAK, RETURN }
    private final ExampleModClient lon;
    private Module owner;
    private Step step;
    private int prior, selected, due, deadline, retryAfter, potAfter;
    private LivingEntity target;
    private BlockPos block;
    private float pitchBefore, pitchTarget, pitchLast;
    private boolean steering, ownAttack;
    private boolean shield() { return owner==SHIELD_BREAKER || owner==SHIELD_V2; }
    private boolean lunge() { return owner==AUTO_SPEAR || owner==LUNGE_SWAP || owner==LUNGE_V2; }
    private boolean pearlPair() { return owner==PEARL_V2 || owner==PEARL_CATCH || owner==GRAPPLE || owner==PEARL_BOOST; }
    private boolean axeNeeded(LivingEntity e, LocalPlayer p) {
        return e.isBlocking() && (!SHIELD_V2.isEnabled() || !SHIELD_V2.on("Facing only")
                || e.getLookAngle().dot(p.position().subtract(e.position()))>0);
    }
    private final GuiMotion.Clock clock = new GuiMotion.Clock();

    public HandActions(ExampleModClient lon) { this.lon = lon; }
    public boolean busy() { return owner != null; }
    public boolean eating() { return (owner == AUTO_EAT || owner == GAP) && step == Step.EATING; }
    public boolean capturesAttack() { return !ownAttack && (owner == MACE_SWAP || shield() || lunge()); }
    public boolean capturesUse() { return lon.crystal.active() || owner != null && step != Step.EATING && (crystal() || anchor() || steering); }
    private boolean crystal() { return owner == CRYSTAL_AURA; }
    private boolean anchor() { return owner == ANCHOR_V2 || owner == ANCHOR_MACRO || owner == ANCHOR_AURA; }

    public void frame(Minecraft mc) {
        float dt = clock.tick();
        if (!steering || mc.player == null || mc.screen != null) return;
        LocalPlayer p = mc.player;
        // Don't fight a player dragging the mouse during an automatic pitch adjustment.
        if (Math.abs(p.getXRot() - pitchLast) > 3f) { steering = false; abort(mc, true); return; }
        float next = GuiMotion.damp(p.getXRot(), pitchTarget, dt, MOTION.isEnabled() ? .034f : 0);
        if (Math.abs(next - pitchTarget) < .65f) next = pitchTarget;
        p.setXRot(next);
        pitchLast = next;
    }

    public boolean request(Minecraft mc, Module module) {
        if (!module.isEnabled() || busy() || mc.player == null || mc.gameMode == null || mc.screen != null
                || mc.player.isUsingItem() || !InventoryTools.ready(mc.player)) return false;
        if (module==CYCLE || module==LAYOUT) { lon.inventory.action(mc,module); return true; }
        if (module == ELYTRA_SWAP) { lon.inventory.chest(mc); return true; }
        LocalPlayer p = mc.player;
        owner = module; prior = selected = p.getInventory().getSelectedSlot();
        due = p.tickCount; deadline = due + 45;
        step = Step.USE; block = null; target = null;
        if (module==AUTO_SPEAR && module.value("Mode")==1) {
            int slot=module.value("Spear Slot")-1;
            if (!p.getInventory().getItem(slot).has(net.minecraft.core.component.DataComponents.PIERCING_WEAPON)) {
                module.setEnabled(false);
                lon.notice("Auto Spear · put a spear in slot "+(slot+1));
                return reject("Spear missing");
            }
            selected=slot;
            if (selected!=prior) p.getInventory().setSelectedSlot(slot);
            due=p.tickCount+1;
            return true;
        }
        if (shield() || module == MACE_SWAP || module == LUNGE_V2 || module==AUTO_SPEAR) {
            target = Combat.underCursor(mc);
            if (target == null || lon.combat.protectedPlayer(target)) return reject("Aim at an opponent");
        }
        boolean offCharge=module==PEARL_V2 && module.on("Offhand charge");
        if (pearlPair() && (find(p, Items.ENDER_PEARL) < 0 || (offCharge ? !p.getOffhandItem().is(Items.WIND_CHARGE) : find(p, Items.WIND_CHARGE) < 0)))
            return reject("Pearl and wind charge needed");
        if (module == INSTA_CHARGE || module == POT_CLUTCH || module == AUTO_POT || module == FAST_XP || module==SMART_POT || module==MLG || pearlPair()) {
            pitchBefore = pitchLast = p.getXRot();
            pitchTarget = pearlPair() ? -90 : 90;
            if (module==PEARL_V2 || module==PEARL_BOOST) pitchTarget=-module.value("Pitch");
            if (module==GRAPPLE) {
                pitchTarget=switch(module.value("Pitch")) { case 0 -> pitchBefore; case 2 -> -45f; default -> -90f; };
            }
            steering = module!=GRAPPLE || module.value("Pitch")!=0;
            due++;
        }
        if (crystal() || anchor()) {
            if (module==ANCHOR_V2) due+=module.value("Switch Delay");
            if (crystal() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal entity) {
                block = entity.blockPosition().below();
                step = Step.BREAK;
                return true;
            }
            if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
                return reject("Aim at a block");
            var state = mc.level.getBlockState(hit.getBlockPos());
            block = hit.getBlockPos();
            if (crystal()) {
                if (!(state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK))) return reject("Aim at obsidian or bedrock");
                step = nearbyCrystal(mc) == null ? Step.PLACE : Step.BREAK;
            } else {
                if (mc.level.dimension() == Level.NETHER) return reject("Anchor sequence paused in the Nether");
                if (state.is(Blocks.RESPAWN_ANCHOR)) {
                    step = state.getValue(RespawnAnchorBlock.CHARGE) > 0 ? Step.DETONATE : Step.CHARGE;
                } else {
                    if (find(p, Items.RESPAWN_ANCHOR) < 0) return reject("No anchor in hotbar");
                    if (!state.canBeReplaced()) block = block.relative(hit.getDirection());
                    if (!mc.level.getBlockState(block).canBeReplaced()) return reject("No room for an anchor");
                    step = Step.PLACE;
                }
                if (step != Step.DETONATE && find(p, Items.GLOWSTONE) < 0) return reject("No glowstone in hotbar");
            }
        }
        return true;
    }

    private boolean reject(String message) {
        if (owner.mode == Module.Mode.ACTION) lon.notice(message);
        resetAction();
        return false;
    }

    private static int find(LocalPlayer p, Item item) { return InventoryTools.find(p.getInventory(), 0, 9, s -> s.is(item)); }

    public boolean tick(Minecraft mc, Module action) {
        LocalPlayer p = mc.player;
        if (busy() && (!owner.isEnabled() || p.getInventory().getSelectedSlot() != selected || !InventoryTools.ready(p))) {
            abort(mc, true);
            return true;
        }
        if (!busy() && action==null && AUTO_SPEAR.isEnabled() && AUTO_SPEAR.value("Mode")==1) action=AUTO_SPEAR;
        if (!busy() && lon.inventory.totem(mc)) return true;
        if (!busy() && action != null) {
            if (!request(mc, action)) return false;
            if (!busy()) return true;
        }
        if (!busy() && !p.isUsingItem() && p.tickCount >= retryAfter && InventoryTools.ready(p)) automatic(mc);
        if (!busy()) { lon.inventory.refill(mc); return false; }
        if (p.tickCount > deadline) { abort(mc, true); return true; }
        if (step != Step.RETURN && owner.mode == Module.Mode.HOLD && !owner.isActive()) finish(mc);
        if (p.tickCount < due) return true;
        if (step == Step.RETURN) {
            if (steering && Math.abs(p.getXRot() - pitchBefore) > 1 && p.tickCount < due + 6) return true;
            abort(mc, true);
        } else if (step == Step.EATING) {
            if (!p.isUsingItem()) finish(mc);
        } else if (crystal() || anchor()) {
            if ((owner.mode == Module.Mode.TOGGLE || owner==ANCHOR_V2) && p.getHealth() + p.getAbsorptionAmount() < owner.value("Minimum health")) finish(mc);
            else if (crystal()) crystalStep(mc); else anchorStep(mc);
        } else {
            useStep(mc);
        }
        return true;
    }

    private void automatic(Minecraft mc) {
        LocalPlayer p = mc.player;
        boolean held = mc.options.keyAttack.isDown();
        LivingEntity hover = Combat.underCursor(mc);
        Module breaker=SHIELD_V2.isEnabled()?SHIELD_V2:SHIELD_BREAKER;
        if (MLG.isEnabled() && p.fallDistance>=MLG.value("Fall distance") && p.getDeltaMovement().y<-.25
                && !p.isFallFlying() && !p.isInWater() && mc.level.dimension()!=Level.NETHER
                && find(p,Items.WATER_BUCKET)>=0 && landing(mc,Math.min(11,4+Math.abs(p.getDeltaMovement().y)*4))) {
            request(mc,MLG);
        } else if (SMART_POT.isEnabled() && p.tickCount>=potAfter && p.onGround()
                && !mc.options.keyUse.isDown() && InventoryTools.find(p.getInventory(),0,9,s->InventoryTools.needed(p,s))>=0) {
            request(mc,SMART_POT);
            potAfter=p.tickCount+30;
        } else if (AUTO_POT.isEnabled() && p.tickCount >= potAfter && p.getHealth() <= AUTO_POT.value("Health")
                && (!AUTO_POT.on("Ground only") || p.onGround())
                && InventoryTools.find(p.getInventory(), 0, 9, InventoryTools::heal) >= 0) {
            request(mc, AUTO_POT);
            potAfter = p.tickCount + 16;
        } else if (FAST_XP.isActive() && find(p, Items.EXPERIENCE_BOTTLE) >= 0) {
            request(mc, FAST_XP);
        } else if (hover != null && hover.isAlive() && p.isWithinEntityInteractionRange(hover, 0)
                && !lon.combat.protectedPlayer(hover) && !hover.isSpectator()) {
            if (AUTO_SPEAR.isEnabled() && (!AUTO_SPEAR.on("Hold attack") || held)
                    && p.getDeltaMovement().length()>=AUTO_SPEAR.value("Min speed")*.1
                    && p.getAttackStrengthScale(0)>=.95f && !lon.combat.filtered(hover)
                    && InventoryTools.find(p.getInventory(),0,9,s->s.is(ItemTags.SPEARS))>=0) request(mc,AUTO_SPEAR);
            else if (MACE_SWAP.isEnabled() && (!MACE_SWAP.on("Hold attack") || held) && !p.onGround()
                    && p.fallDistance >= MACE_SWAP.value("Fall distance") * .1 && find(p, Items.MACE) >= 0)
                request(mc, MACE_SWAP);
            else if (breaker.isEnabled() && (!breaker.on("Hold attack") || held) && axeNeeded(hover,p)
                    && p.getAttackStrengthScale(0) >= .95f
                    && InventoryTools.find(p.getInventory(), 0, 9, s -> s.is(ItemTags.AXES)) >= 0) request(mc, breaker);
        }
        if (busy()) return;
        Module explosive = CRYSTAL_AURA.isEnabled() ? CRYSTAL_AURA : ANCHOR_AURA;
        if (explosive.isEnabled() && (!explosive.on("Hold use") || mc.options.keyUse.isDown())
                && p.getHealth() + p.getAbsorptionAmount() >= explosive.value("Minimum health")
                && !mc.gameMode.isDestroying() && !held) {
            if (request(mc, explosive)) return;
            retryAfter = p.tickCount + 3;
        }
        if (AUTO_EAT.isEnabled() && p.getFoodData().getFoodLevel() <= AUTO_EAT.value("Hunger") && p.canEat(false)
                && !held && !mc.options.keyUse.isDown() && InventoryTools.find(p.getInventory(), 0, 9, InventoryTools::food) >= 0)
            request(mc, AUTO_EAT);
    }

    private boolean select(Minecraft mc, Predicate<ItemStack> matches) {
        LocalPlayer p = mc.player;
        if (matches.test(p.getMainHandItem())) return true;
        int slot = InventoryTools.find(p.getInventory(), 0, 9, matches);
        if (slot < 0) {
            if (owner.mode == Module.Mode.ACTION) lon.notice(owner.name + " · missing hotbar item");
            finish(mc);
            return false;
        }
        p.getInventory().setSelectedSlot(slot);
        selected = slot;
        due = p.tickCount + 1;
        return false;
    }
    private boolean select(Minecraft mc, Item item) { return select(mc, stack -> stack.is(item)); }

    private void useStep(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (owner==AUTO_SPEAR && owner.value("Mode")==1) {
            var weapon=p.getMainHandItem().get(net.minecraft.core.component.DataComponents.PIERCING_WEAPON);
            if (weapon!=null) {
                mc.gameMode.piercingAttack(weapon);
                p.swing(InteractionHand.MAIN_HAND);
            }
            finish(mc);
            return;
        }
        if (owner == MACE_SWAP || shield() || lunge()) {
            if (owner != LUNGE_SWAP && (target == null || target != Combat.underCursor(mc) || !target.isAlive()
                    || !p.isWithinEntityInteractionRange(target, 0) || lon.combat.protectedPlayer(target)
                    || shield() && !axeNeeded(target,p) || owner == MACE_SWAP && p.onGround())) {
                finish(mc); return;
            }
            if (owner==LUNGE_V2 && step==Step.SECOND) {
                if (!select(mc,s->switch(owner.value("Follow up")) {
                    case 1 -> s.is(ItemTags.SWORDS);
                    case 2 -> s.is(ItemTags.AXES);
                    default -> s.is(Items.MACE);
                })) return;
            } else if (!select(mc, s -> owner == MACE_SWAP ? s.is(Items.MACE)
                    : shield() ? s.is(ItemTags.AXES) : s.is(ItemTags.SPEARS))) return;
            ownAttack = true;
            try { Combat.attack(mc); } finally { ownAttack = false; }
            if (owner==LUNGE_V2 && step==Step.USE && owner.value("Follow up")!=0) {
                step=Step.SECOND; due=p.tickCount+owner.value("Delay"); return;
            }
            finish(mc);
            return;
        }
        boolean offCharge=owner==PEARL_V2 && owner.on("Offhand charge") && step==Step.SECOND;
        if(offCharge && !p.getOffhandItem().is(Items.WIND_CHARGE)) { finish(mc); return; }
        boolean offhand = offCharge || owner == POT_CLUTCH && InventoryTools.heal(p.getOffhandItem());
        InteractionHand hand = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (owner==WEB || owner==AUTO_CART) { placeKit(mc); return; }
        if (owner==GAP) { if(!select(mc,s->s.is(Items.GOLDEN_APPLE)||s.is(Items.ENCHANTED_GOLDEN_APPLE)))return; }
        else if (owner==XBOW) { if(!select(mc,s->s.is(Items.CROSSBOW) && net.minecraft.world.item.CrossbowItem.isCharged(s)))return; }
        else if (owner==MLG) {
            if (p.onGround() || p.isInWater() || p.getDeltaMovement().y>=0) { finish(mc);return; }
            if(!select(mc,Items.WATER_BUCKET) || !landing(mc,Math.min(4.4,p.blockInteractionRange()-.1)))return;
        }
        else if (owner==SMART_POT) { if(!select(mc,s->InventoryTools.needed(p,s)))return; }
        else if (owner==AUTO_EAT) { if (!select(mc, InventoryTools::food)) return; }
        else if (owner == AUTO_POT || owner == POT_CLUTCH) { if (!offhand && !select(mc, InventoryTools::heal)) return; }
        else if (owner == FAST_XP) { if (!select(mc, Items.EXPERIENCE_BOTTLE)) return; }
        else if (owner == ROCKET) {
            if(!p.isFallFlying()){lon.notice("Start gliding first");finish(mc);return;}
            if(!select(mc,s->{
                var fireworks=s.get(net.minecraft.core.component.DataComponents.FIREWORKS);
                return s.is(Items.FIREWORK_ROCKET) && fireworks!=null && fireworks.explosions().isEmpty();
            }))return;
        }
        else if (owner == KEY_WIND || owner == INSTA_CHARGE || step == Step.SECOND) { if (!offCharge && !select(mc, Items.WIND_CHARGE)) return; }
        else if (!select(mc, Items.ENDER_PEARL)) return;
        if (steering && Math.abs(p.getXRot() - pitchTarget) > (owner==MLG?9f:1f)) return;
        if (p.getCooldowns().isOnCooldown(p.getItemInHand(hand))) {
            if (owner.mode == Module.Mode.ACTION) lon.notice(owner.name + " · on cooldown");
            finish(mc); return;
        }
        var result = mc.gameMode.useItem(p, hand);
        if (!result.consumesAction()) { finish(mc); return; }
        if (owner == AUTO_EAT || owner == GAP) { step = Step.EATING; return; }
        p.swing(hand);
        if (pearlPair() && step == Step.USE) {
            step = Step.SECOND;
            if (owner!=PEARL_V2 || !owner.on("Offhand charge")) select(mc, Items.WIND_CHARGE);
            due = p.tickCount + owner.value("Delay");
        } else if (owner==PEARL_BOOST) {
            if (owner.on("Open elytra")) lon.requestGlide(p);
            finish(mc);
        } else if (owner == FAST_XP && owner.isActive()) {
            due = p.tickCount + owner.value("Delay");
            deadline = p.tickCount + 15;
        } else finish(mc);
    }

    private EndCrystal nearbyCrystal(Minecraft mc) {
        for (EndCrystal e : mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(block.above()).inflate(.5))) {
            if (e.isAlive() && e.position().distanceToSqr(block.getX() + .5, block.getY() + 1, block.getZ() + .5) < 1) return e;
        }
        return null;
    }

    private static boolean landing(Minecraft mc, double depth) {
        var eye=mc.player.getEyePosition();
        var hit=mc.level.clip(new net.minecraft.world.level.ClipContext(eye,eye.add(0,-depth,0),
            net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,mc.player));
        return hit.getType()==HitResult.Type.BLOCK && hit.getDirection()==net.minecraft.core.Direction.UP;
    }

    private void placeKit(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK) { finish(mc); return; }
        var pos=hit.getBlockPos();
        var state=mc.level.getBlockState(pos);
        var cell=state.canBeReplaced()?pos:pos.relative(hit.getDirection());
        if (owner==WEB) {
            if (block==null) block=cell;
            double range=WEB.value("Distance")*.1;
            boolean close=mc.level.players().stream().anyMatch(other->other!=mc.player && other.isAlive()
                    && !other.isSpectator() && !lon.combat.filtered(other) && cell.closerToCenterThan(other.position(),range));
            if (!close || !block.equals(cell)) { lon.notice("Aim beside an opponent"); finish(mc);return; }
            if(!select(mc,Items.COBWEB))return;
        } else {
            boolean rail=state.is(net.minecraft.tags.BlockTags.RAILS);
            if (block==null) block=rail?pos:cell;
            if (!block.equals(rail?pos:cell)) { finish(mc); return; }
            if (!rail) {
                if (step==Step.SECOND) { if(mc.player.tickCount>due+5) finish(mc); return; }
                if (find(mc.player,Items.TNT_MINECART)<0) { lon.notice("Need a TNT minecart"); finish(mc); return; }
                if (!select(mc,Items.RAIL)) return;
                if (!place(mc,hit)) { finish(mc);return; }
                step=Step.SECOND;
                due=mc.player.tickCount+owner.value("Delay");
                return;
            }
            if (!select(mc,Items.TNT_MINECART)) return;
        }
        place(mc,hit);
        finish(mc);
    }

    private static boolean place(Minecraft mc, BlockHitResult hit) {
        if (!mc.player.isWithinBlockInteractionRange(hit.getBlockPos(), 0)) return false;
        var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        if (result.consumesAction()) {
            mc.player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private void crystalStep(Minecraft mc) {
        if (step == Step.PLACE) {
            if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                    || !hit.getBlockPos().equals(block) || !mc.level.isEmptyBlock(block.above())) { finish(mc); return; }
            if (!select(mc, Items.END_CRYSTAL)) return;
            if (!place(mc, hit)) { finish(mc); return; }
            step = Step.BREAK;
            due = mc.player.tickCount + owner.value("Delay");
        } else {
            EndCrystal e = nearbyCrystal(mc);
            if (e == null) {
                if (mc.player.tickCount > due + 8) finish(mc);
                return;
            }
            if (mc.player.isWithinEntityInteractionRange(e, 0) && mc.player.hasLineOfSight(e)
                    && (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == e
                    || mc.hitResult instanceof BlockHitResult base && base.getBlockPos().equals(block))) {
                mc.gameMode.attack(mc.player, e);
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
            finish(mc);
        }
    }

    private void anchorStep(Minecraft mc) {
        if (mc.level.dimension() == Level.NETHER || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) { finish(mc); return; }
        if (step == Step.PLACE) {
            BlockPos pos = hit.getBlockPos();
            if (!mc.level.getBlockState(pos).canBeReplaced()) pos = pos.relative(hit.getDirection());
            if (!block.equals(pos)) { finish(mc); return; }
            if (!select(mc, Items.RESPAWN_ANCHOR)) return;
            if (!place(mc, hit)) { finish(mc); return; }
            step = Step.CHARGE;
        } else {
            var state = mc.level.getBlockState(block);
            if (!state.is(Blocks.RESPAWN_ANCHOR) || !hit.getBlockPos().equals(block)) {
                if (mc.player.tickCount > due + 6) finish(mc);
                return;
            }
            if (step == Step.CHARGE && state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
                if (!select(mc, Items.GLOWSTONE)) return;
                if (!place(mc, hit)) { finish(mc); return; }
                step = Step.DETONATE;
            } else {
                if (state.getValue(RespawnAnchorBlock.CHARGE) < 1) {
                    if (mc.player.tickCount > due + 6) finish(mc);
                    return;
                }
                if(owner==ANCHOR_V2 && owner.on("Charge only")) { finish(mc);return; }
                if (owner==ANCHOR_V2 && owner.on("Use totem")) {
                    int slot=owner.value("Totem Slot")-1;
                    if(!mc.player.getInventory().getItem(slot).is(Items.TOTEM_OF_UNDYING)) {
                        lon.notice("Anchor paused · totem missing in slot "+(slot+1));
                        finish(mc);
                        return;
                    }
                    if(selected!=slot) {
                        mc.player.getInventory().setSelectedSlot(slot);
                        selected=slot;
                        due=mc.player.tickCount+1;
                        return;
                    }
                } else if (!select(mc, s -> !s.is(Items.GLOWSTONE) && !s.is(Items.RESPAWN_ANCHOR))) return;
                place(mc, hit);
                if (owner==ANCHOR_V2 && owner.on("Swap Back To Anchor")) {
                    int back=find(mc.player,Items.RESPAWN_ANCHOR);
                    if(back>=0)prior=back;
                }
                finish(mc); return;
            }
        }
        due = mc.player.tickCount + owner.value(owner==ANCHOR_V2 && step==Step.DETONATE?"Detonate delay":"Delay");
    }

    private void finish(Minecraft mc) {
        step = Step.RETURN;
        pitchTarget = pitchBefore;
        due = mc.player.tickCount + (owner==SHIELD_V2?owner.value("Return delay"):2);
        retryAfter = due + (crystal() || anchor() ? owner.value("Delay") : 1);
    }

    public void abort(Minecraft mc, boolean restore) {
        if (!busy()) return;
        LocalPlayer p = mc.player;
        if (p != null && restore) {
            if (eating() && p.isUsingItem() && mc.gameMode != null) mc.gameMode.releaseUsingItem(p);
            if (steering && Math.abs(p.getXRot() - pitchLast) <= 3) p.setXRot(pitchBefore);
            if (owner.on("Switch back") && p.getInventory().getSelectedSlot() == selected && selected != prior)
                p.getInventory().setSelectedSlot(prior);
        }
        resetAction();
    }
    private void resetAction() {
        if (owner==AUTO_SPEAR && owner.value("Mode")==1) {
            owner.setEnabled(false);
            lon.config.changed();
        }
        owner = null; target = null; block = null; step = null;
        selected = prior = -1; steering = false; ownAttack = false;
    }
    public void clear() { resetAction(); retryAfter = potAfter = 0; clock.reset(); }
    public boolean spearJump() {
        return owner==AUTO_SPEAR && step==Step.USE && owner.value("Mode")==1 && owner.on("Jump");
    }
}
