package com.example.examplemod.client.module;

import com.example.examplemod.client.RealInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Turns the real camera and switches the hotbar. It only places, charges, and explodes
 * the respawn anchor you are looking at.
 */
public final class AnchorAuraModule extends Module {

    private enum Phase { PLACE, CHARGE, EXPLODE, RETURN }

    private static final float TURN = 32.0F;

    private Phase phase = Phase.PLACE;
    private BlockPos clickPos;
    private Direction face = Direction.UP;
    private Vec3 point = Vec3.ZERO;
    private int returnSlot = -1;
    private int waitTicks;
    private int delay = readDelay();

    public AnchorAuraModule() {
        super("ANCHOR AURA", -1, Category.COMBAT);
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
        if (this.returnSlot < 0) {
            this.returnSlot = player.getInventory().getSelectedSlot();
            this.phase = Phase.PLACE;
        }
        if (this.phase == Phase.RETURN) {
            if (player.getInventory().getSelectedSlot() != this.returnSlot) {
                RealInput.hotbar(client, this.returnSlot);
                this.waitTicks = this.delay;
                return;
            }
            this.returnSlot = -1;
            this.phase = Phase.PLACE;
            return;
        }
        if (!this.prepare(client, player)) {
            return;
        }
        if (!this.face(player)) {
            return;
        }
        int slot = this.slotFor(player);
        if (slot >= 0 && player.getInventory().getSelectedSlot() != slot) {
            RealInput.hotbar(client, slot);
            this.waitTicks = this.delay;
            return;
        }
        BlockHitResult click = new BlockHitResult(this.point, this.face, this.clickPos, false);
        client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, click);
        player.swing(InteractionHand.MAIN_HAND);
        this.advance();
        this.waitTicks = this.delay;
    }

    private boolean prepare(Minecraft client, LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        Vec3 end = eyes.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        BlockHitResult hit = client.level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos looked = hit.getBlockPos();
        BlockState state = client.level.getBlockState(looked);
        this.clickPos = looked;
        this.face = hit.getDirection();
        this.point = hit.getLocation();
        if (state.is(Blocks.RESPAWN_ANCHOR)) {
            int charge = state.getValue(RespawnAnchorBlock.CHARGE);
            if (charge <= 0) {
                if (this.find(player, Items.GLOWSTONE) < 0) {
                    return false;
                }
                this.phase = Phase.CHARGE;
            } else {
                this.phase = Phase.EXPLODE;
            }
            return true;
        }
        BlockPos placeAt = looked.relative(hit.getDirection());
        if (!client.level.getBlockState(placeAt).isAir() || this.find(player, Items.RESPAWN_ANCHOR) < 0) {
            return false;
        }
        this.phase = Phase.PLACE;
        return true;
    }

    private boolean face(LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        double dx = this.point.x - eyes.x;
        double dy = this.point.y - eyes.y;
        double dz = this.point.z - eyes.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
        float yawLeft = Mth.wrapDegrees(yaw - player.getYRot());
        float pitchLeft = pitch - player.getXRot();
        player.setYRot(player.getYRot() + Mth.clamp(yawLeft, -TURN, TURN));
        player.setXRot(Mth.clamp(player.getXRot() + Mth.clamp(pitchLeft, -TURN, TURN), -90.0F, 90.0F));
        player.setYHeadRot(player.getYRot());
        return Math.abs(yawLeft) < 12.0F && Math.abs(pitchLeft) < 12.0F;
    }

    private int slotFor(LocalPlayer player) {
        return switch (this.phase) {
            case CHARGE -> this.find(player, Items.GLOWSTONE);
            case PLACE -> this.find(player, Items.RESPAWN_ANCHOR);
            case EXPLODE -> this.findOther(player, Items.GLOWSTONE);
            case RETURN -> this.returnSlot;
        };
    }

    private void advance() {
        this.phase = switch (this.phase) {
            case PLACE -> Phase.CHARGE;
            case CHARGE -> Phase.EXPLODE;
            case EXPLODE -> Phase.RETURN;
            case RETURN -> Phase.PLACE;
        };
    }

    public int getDelay() {
        return this.delay;
    }

    public void setDelay(int delay) {
        this.delay = Math.max(0, Math.min(8, delay));
        saveSetting("anchor_delay", Integer.toString(this.delay));
    }

    private static int readDelay() {
        String value = getSavedSetting("anchor_delay");
        if (value == null) {
            return 0;
        }
        try {
            return Math.max(0, Math.min(8, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private void reset(Minecraft client) {
        this.waitTicks = 0;
        this.phase = Phase.PLACE;
        if (this.returnSlot >= 0 && client != null && client.player != null
            && client.player.getInventory().getSelectedSlot() != this.returnSlot) {
            RealInput.hotbar(client, this.returnSlot);
        }
        this.returnSlot = -1;
    }

    private int find(LocalPlayer player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return slot;
            }
        }
        return -1;
    }

    private int findOther(LocalPlayer player, Item item) {
        int selected = player.getInventory().getSelectedSlot();
        if (!player.getInventory().getItem(selected).is(item)) {
            return selected;
        }
        for (int slot = 0; slot < 9; slot++) {
            if (!player.getInventory().getItem(slot).is(item)) {
                return slot;
            }
        }
        return selected;
    }
}
