package com.example.examplemod.client;

import com.example.examplemod.client.module.MaceActions;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.client.module.ModuleManager.*;

/**
 * Corz SilentAim, EntityEyeUtils and MathClampUtils excerpts adapted to Mojang mappings.
 * Corz retains rights in the supplied source. Lon owns the lifecycle and integration.
 */
public final class SilentAim {
   private final ExampleModClient lon;
   private Minecraft mc;
   private Player owner, lockedTarget;
   private float yaw, pitch, prevSilentYaw, prevSilentPitch, lockedYaw, lockedPitch;
   private boolean silentTurnActive;
   private int mode = -1;
   private static final int MACE_TURN = -2;

   // V3 supplies the target and turn speed. Share Corz's camera and mouse handling only.
   public boolean maceTurn() { return mode == MACE_TURN && silentTurnActive; }

   public boolean beginMaceTurn(Minecraft game) {
      if (game.player == null || game.getCameraEntity()!=game.player || !ExampleModClient.playing(game)
            || game.gameMode.isDestroying() || lon.view.detached || SWORD_BOT.isEnabled()) return false;
      if (maceTurn() && game.player==owner) return true;
      if (locked()) return false;
      reset();
      mc=game;
      owner=game.player;
      mode=MACE_TURN;
      beginSilentTurn();
      return true;
   }

   public void endMaceTurn() { if (maceTurn()) reset(); }

   public Vec3 maceView() { return Vec3.directionFromRotation(pitch,yaw); }

   SilentAim(ExampleModClient lon) { this.lon = lon; }

   private Vec3 getAimPointPos(Player player) {
      double x = player.getX();
      double y = player.getY();
      double z = player.getZ();
      double height = player.getBbHeight();
      String formatText = SILENT_AIM.setting("Aim Point").display();

      return switch (formatText) {
         case "Head" -> new Vec3(x, y + height - 0.1, z);
         case "Body" -> new Vec3(x, y + height * 0.5, z);
         default -> new Vec3(x, y + height - 0.35, z);
      };
   }

   private boolean isWithinInteractionRange(Entity entity) {
      double entityInteractionRange = mc.player.entityInteractionRange();
      Vec3 eyePos = mc.player.getEyePosition();
      AABB boundingBox = entity.getBoundingBox();
      double maxMinX = Math.max(boundingBox.minX, Math.min(eyePos.x, boundingBox.maxX));
      double maxMinY = Math.max(boundingBox.minY, Math.min(eyePos.y, boundingBox.maxY));
      double maxMinZ = Math.max(boundingBox.minZ, Math.min(eyePos.z, boundingBox.maxZ));
      return eyePos.distanceToSqr(maxMinX, maxMinY, maxMinZ) <= entityInteractionRange * entityInteractionRange;
   }

   private static float[] getWrapDegrees(Vec3 vec, Vec3 vec2) {
      double deltaX = vec2.x - vec.x;
      double deltaY = vec2.y - vec.y;
      double deltaZ = vec2.z - vec.z;
      double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
      float degrees = (float)Math.toDegrees(Math.atan2(-deltaX, deltaZ));
      float degrees2 = (float)Math.toDegrees(Math.atan2(-deltaY, distance));
      return new float[]{Mth.wrapDegrees(degrees), Mth.clamp(degrees2, -90.0F, 90.0F)};
   }

   private double getWrapDegrees(Vec3 vec, float wrapDegreesValue, float wrapDegreesValue2) {
      if (mc.player == null) {
         return 180.0;
      } else {
         Vec3 eyePos = mc.player.getEyePosition();
         float[] wrapDegrees = getWrapDegrees(eyePos, vec);
         float wrapDegrees2 = Mth.wrapDegrees(wrapDegrees[0] - wrapDegreesValue);
         float wrapDegreesFactor = wrapDegrees[1] - wrapDegreesValue2;
         return Math.sqrt(wrapDegrees2 * wrapDegrees2 + wrapDegreesFactor * wrapDegreesFactor);
      }
   }

   private Player findBestTarget() {
      double silentAimValue = SILENT_AIM.value("FOV") / 2.0;
      Player next = null;
      double silentAimLimit = Double.MAX_VALUE;

      for (Player playerEntity : mc.level.players()) {
         if (!eligible(playerEntity)) continue;
         Vec3 headBody = this.getAimPointPos(playerEntity);
         double wrapDegrees = getWrapDegrees(headBody, this.yaw, this.pitch);
         if (!(wrapDegrees > silentAimValue) && (!SILENT_AIM.on("Visibility Check") || visible(headBody)) && wrapDegrees < silentAimLimit) {
            silentAimLimit = wrapDegrees;
            next = playerEntity;
         }
      }

      return next;
   }

   private void beginSilentTurn() {
      this.yaw = this.prevSilentYaw = mc.player.getYRot();
      this.pitch = this.prevSilentPitch = mc.player.getXRot();
      this.silentTurnActive = true;
   }

   private void commitSilentRotation() {
      if (this.silentTurnActive) {
         this.silentTurnActive = false;
         if (mc.player != null && mc.player == owner) {
            mc.player.setYRot(this.yaw);
            mc.player.setXRot(this.pitch);
            mc.player.yRotO = this.yaw;
            mc.player.xRotO = this.pitch;
         }
      }
   }

   public void applyRotationDelta(double clampYawValue, double clampYawValue2) {
      this.prevSilentYaw = this.yaw;
      this.prevSilentPitch = this.pitch;
      this.yaw += (float)(clampYawValue * 0.15);
      this.pitch = Mth.clamp(this.pitch + (float)(clampYawValue2 * 0.15), -90.0F, 90.0F);
   }

   private boolean eligible(Player entity) {
      double range = SILENT_AIM.value("Range") / 10.0;
      return entity != owner && entity.isAlive() && entity.level() == mc.level && !entity.isRemoved()
            && !entity.isSpectator() && !entity.isInvisible() && !lon.combat.filtered(entity)
            && owner.getEyePosition().distanceToSqr(entity.getEyePosition()) <= range * range;
   }

   private boolean visible(Vec3 point) {
      return mc.level.clip(new ClipContext(owner.getEyePosition(),point,ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,owner)).getType() == HitResult.Type.MISS;
   }

   private boolean available(Minecraft game) {
      return SILENT_AIM.isEnabled() && !SWORD_BOT.isEnabled() && ExampleModClient.playing(game)
            && lon.handsAvailable() && !lon.site.mining() && !MaceActions.busy()
            && !game.player.isUsingItem() && !game.gameMode.isDestroying() && !game.options.keyUse.isDown()
            && !game.player.isPassenger() && game.getCameraEntity() == game.player
            && (!SILENT_AIM.on("Weapons only") || Combat.weapon(game.player.getMainHandItem()));
   }

   public void reset() {
      if (mc != null) commitSilentRotation();
      lockedTarget = owner = null;
      mode = -1;
   }

   void update(Minecraft game, boolean click) {
      if (maceTurn() && game.player==owner && game.getCameraEntity()==owner && MaceActions.silentEnabled()) {
         prevSilentYaw=yaw;
         prevSilentPitch=pitch;
         return;
      }
      if (game.player != owner || mode != SILENT_AIM.value("Rotation")) reset();
      mc = game;
      if (!available(game) || (SILENT_AIM.value("Activation") == 1 && !click && !game.options.keyAttack.isDown())) {
         reset();
         return;
      }
      owner = game.player;
      mode = SILENT_AIM.value("Rotation");
      if (!silentTurnActive) {
         yaw = owner.getYRot();
         pitch = owner.getXRot();
      }
      Player next = findBestTarget();
      if (next == null) { reset(); return; }
      float[] angles = getWrapDegrees(owner.getEyePosition(), getAimPointPos(next));
      if (lockedTarget == null) {
         lockedYaw = yaw;
         lockedPitch = pitch;
      }
      if (mode == 0 && !silentTurnActive) beginSilentTurn();
      lockedTarget = next;
      float dy = Mth.wrapDegrees(angles[0] - lockedYaw);
      float dp = angles[1] - lockedPitch;
      if (SILENT_AIM.on("Humanize")) {
         // Use the vanilla mouse increment and a bounded tick step instead of an instant snap.
         double gain = mc.options.sensitivity().get() * .6 + .2;
         float unit = (float)(gain * gain * gain * 1.2);
         dy = step(dy, unit);
         dp = step(dp, unit);
      }
      lockedYaw += dy;
      lockedPitch = Mth.clamp(lockedPitch + dp, -90f, 90f);
      if (mode <= 1) {
         owner.setYRot(lockedYaw);
         owner.setXRot(lockedPitch);
      }
      if (SILENT_AIM.on("Reveal Pose")) {
         owner.setYBodyRot(lockedYaw);
         owner.setYHeadRot(lockedYaw);
      }
   }

   private static float step(float delta, float unit) {
      float step = Math.abs(delta) < 2 ? delta : Mth.clamp(delta * .6f, -32f, 32f);
      return Math.round(step / unit) * unit;
   }

   public boolean locked() {
      return lockedTarget != null && mc != null && mc.player == owner && available(mc)
            && lockedTarget.isAlive() && !lockedTarget.isRemoved() && lockedTarget.level() == mc.level;
   }

   public boolean camera() { return silentTurnActive && (maceTurn() && mc.player==owner || locked()); }
   public float cameraYaw(float delta) { return Mth.rotLerp(delta,prevSilentYaw,yaw); }
   public float cameraPitch(float delta) { return Mth.lerp(delta,prevSilentPitch,pitch); }
   public float sendYaw(float original) { return mode >= 2 && locked() ? lockedYaw : original; }
   public float sendPitch(float original) { return mode >= 2 && locked() ? lockedPitch : original; }

   public Input movement(Input raw) {
      if (mode != 3 || !locked()) return raw;
      int f = (raw.forward()?1:0) - (raw.backward()?1:0);
      int s = (raw.left()?1:0) - (raw.right()?1:0);
      if (f == 0 && s == 0) return raw;
      double a = Math.atan2(s, f) + Math.toRadians(lockedYaw - owner.getYRot());
      int forward = (int)Math.round(Math.cos(a)), left = (int)Math.round(Math.sin(a));
      return new Input(forward>0,forward<0,left>0,left<0,raw.jump(),raw.shift(),raw.sprint());
   }

   public boolean attack(Minecraft game) {
      if (maceTurn()) return false;
      if (!available(game) || !SILENT_AIM.on("Hit Target") || game.hitResult == null
            || game.hitResult.getType() == HitResult.Type.BLOCK) return false;
      if (!locked() || !eligible(lockedTarget) || mode != SILENT_AIM.value("Rotation")) update(game,true);
      Player target = lockedTarget;
      if (target == null || !isWithinInteractionRange(target)
            || SILENT_AIM.on("Ready only") && owner.getAttackStrengthScale(0) < .99f
            || SILENT_AIM.on("Visibility Check") && !visible(getAimPointPos(target))) return false;
      Vec3 eye = owner.getEyePosition();
      Vec3 end = eye.add(Vec3.directionFromRotation(lockedPitch,lockedYaw).scale(owner.entityInteractionRange()));
      if (target.getBoundingBox().clip(eye,end).isEmpty()) return false;
      game.gameMode.attack(owner,target);
      owner.swing(InteractionHand.MAIN_HAND);
      owner.resetAttackStrengthTicker();
      return true;
   }
}
