package com.example.examplemod.client.module;

import com.example.examplemod.client.module.KillAuraRotations.Rotation;
import com.example.examplemod.mixin.KeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Holds right click on obsidian and silently aims each crystal break and place. */
public final class CrystalAuraModule extends Module {
    private static final int MAX_DELAY_MS = 500;
    private int delayMs = readDelay();
    private long nextActionAt;
    private boolean armed;
    private boolean breaking;
    private BlockPos obsidian;
    private EndCrystal crystal;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    private float savedYaw;
    private float savedPitch;
    private Rotation aim;

    public CrystalAuraModule() {
        super("CRYSTAL AURA", -1, Category.COMBAT);
    }

    public int getDelay() {
        return this.delayMs;
    }

    public void setDelay(int delayMs) {
        this.delayMs = Math.max(0, Math.min(MAX_DELAY_MS, delayMs));
        saveSetting("crystal_aura_delay_ms", Integer.toString(this.delayMs));
    }

    /** Picks the obsidian under the crosshair. The hit itself waits for silent aim. */
    public void tick(Minecraft client) {
        this.armed = false;
        this.aim = null;
        if (!this.isEnabled() || client.player == null || client.level == null || client.gameMode == null
            || client.gui.screen() != null || !useHeld(client)) {
            return;
        }
        if (ModuleManager.SCAFFOLD.blocksCombat()
            || ModuleManager.PEARL_CATCH.silentRotation() != null
            || ModuleManager.INSTA_CHARGE.silentRotation() != null
            || ModuleManager.AUTO_POT.silentRotation() != null) {
            return;
        }
        InteractionHand crystalHand = this.crystalHand(client);
        BlockPos base = this.obsidianAlongLook(client);
        if (crystalHand == null || base == null) {
            return;
        }
        if (System.currentTimeMillis() < this.nextActionAt) {
            return;
        }
        EndCrystal onBlock = this.crystalOn(client, base);
        if (onBlock == null && client.hitResult instanceof EntityHitResult entityHit
            && entityHit.getEntity() instanceof EndCrystal looked && looked.isAlive()) {
            onBlock = looked;
        }
        Vec3 eyes = client.player.getEyePosition();
        Vec3 point = onBlock != null
            ? onBlock.getBoundingBox().getCenter()
            : Vec3.atCenterOf(base).add(0.0, 0.5, 0.0);
        this.hand = crystalHand;
        this.obsidian = base;
        this.crystal = onBlock;
        this.breaking = onBlock != null;
        this.savedYaw = client.player.getYRot();
        this.savedPitch = client.player.getXRot();
        this.aim = KillAuraRotations.lookingAt(point, eyes);
        this.armed = true;
    }

    /** Runs while silent aim is still applied, then the camera goes back. */
    public void flush(LocalPlayer player) {
        if (!this.armed || player == null) {
            return;
        }
        this.armed = false;
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null || client.level == null || this.obsidian == null) {
            return;
        }
        if (this.breaking && this.crystal != null && this.crystal.isAlive()) {
            client.gameMode.attack(player, this.crystal);
            player.swing(InteractionHand.MAIN_HAND);
        } else if (!this.breaking) {
            Vec3 top = Vec3.atCenterOf(this.obsidian).add(0.0, 0.5, 0.0);
            BlockHitResult place = new BlockHitResult(top, Direction.UP, this.obsidian, false);
            client.gameMode.useItemOn(player, this.hand, place);
        }
        this.nextActionAt = System.currentTimeMillis() + this.delayMs;
        this.aim = null;
    }

    public float cameraYaw() {
        return this.savedYaw;
    }

    public float cameraPitch() {
        return this.savedPitch;
    }

    public Rotation silentRotation() {
        return this.armed ? this.aim : null;
    }

    /** The held use key is cleared while this is true, so vanilla never sends that right click. */
    public boolean swallowUse(Minecraft client) {
        return this.isEnabled() && client.player != null && client.gui.screen() == null
            && this.crystalHand(client) != null && useHeld(client);
    }

    public static boolean useHeld(Minecraft client) {
        if (client == null || client.options == null || client.getWindow() == null) {
            return false;
        }
        InputConstants.Key bound = ((KeyMappingAccessor) client.options.keyUse).lonClient$boundKey();
        if (bound == null || bound == InputConstants.UNKNOWN) {
            return client.options.keyUse.isDown();
        }
        long window = client.getWindow().handle();
        int state = bound.getType() == InputConstants.Type.MOUSE
            ? GLFW.glfwGetMouseButton(window, bound.getValue())
            : GLFW.glfwGetKey(window, bound.getValue());
        return state == GLFW.GLFW_PRESS;
    }

    /** Block outline ray, so a crystal in front of the obsidian does not hide the block. */
    private BlockPos obsidianAlongLook(Minecraft client) {
        LocalPlayer player = client.player;
        Vec3 eyes = player.getEyePosition();
        Vec3 end = eyes.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        BlockHitResult hit = client.level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK && client.level.getBlockState(hit.getBlockPos()).is(Blocks.OBSIDIAN)) {
            return hit.getBlockPos();
        }
        if (client.hitResult instanceof EntityHitResult entityHit
            && entityHit.getEntity() instanceof EndCrystal looked && looked.isAlive()) {
            BlockPos under = BlockPos.containing(looked.getX(), looked.getY() - 1.0, looked.getZ());
            if (client.level.getBlockState(under).is(Blocks.OBSIDIAN)) {
                return under;
            }
        }
        return null;
    }

    private InteractionHand crystalHand(Minecraft client) {
        if (client.player.getMainHandItem().getItem() instanceof EndCrystalItem) {
            return InteractionHand.MAIN_HAND;
        }
        if (client.player.getOffhandItem().getItem() instanceof EndCrystalItem) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    private EndCrystal crystalOn(Minecraft client, BlockPos base) {
        double x = base.getX() + 0.5;
        double y = base.getY() + 1.0;
        double z = base.getZ() + 0.5;
        EndCrystal found = null;
        double best = 1.0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof EndCrystal crystal) || !crystal.isAlive()) {
                continue;
            }
            double distance = crystal.distanceToSqr(x, y, z);
            if (distance < best) {
                best = distance;
                found = crystal;
            }
        }
        return found;
    }

    private static int readDelay() {
        String value = getSavedSetting("crystal_aura_delay_ms");
        if (value == null) {
            return 50;
        }
        try {
            return Math.max(0, Math.min(MAX_DELAY_MS, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return 50;
        }
    }
}
