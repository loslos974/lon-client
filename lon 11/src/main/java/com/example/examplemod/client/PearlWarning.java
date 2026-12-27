package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.HashSet;
import static com.example.examplemod.client.module.ModuleManager.PEARL_WARNING;

/** Adapted from Corz PearlCatch and FloorMathUtilsDirection. One notice per incoming pearl. */
final class PearlWarning {
   private final HashSet<Integer> pearlWarnSet = new HashSet<>();

   void reset() { pearlWarnSet.clear(); }

   void tick(Minecraft mc) {
      if (!PEARL_WARNING.isEnabled() || mc.player == null || mc.level == null) {
         pearlWarnSet.clear();
         return;
      }
      if (mc.player.tickCount % 3 != 0) return;
      if (mc.player != null && mc.level != null) {
         this.pearlWarnSet.removeIf(integer -> mc.level.getEntity(integer) == null);

         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof ThrownEnderpearl enderPearlEntity && !this.pearlWarnSet.contains(enderPearlEntity.getId())) {
               Entity owner = enderPearlEntity.getOwner();
               if (owner instanceof Player && owner != mc.player) {
                  Vec3 landing = landing(mc, enderPearlEntity.position(), enderPearlEntity.getDeltaMovement(), 300);
                  if (landing == null) continue;
                  double distanceTo = mc.player.position().distanceTo(landing);
                  if (distanceTo <= PEARL_WARNING.value("Radius") / 10.0) {
                     ExampleModClient.instance.notice(String.format("Pearl incoming · landing ~%.0f m away", distanceTo));
                     this.pearlWarnSet.add(enderPearlEntity.getId());
                  }
               }
            }
         }
      }
   }

   private static Vec3 landing(Minecraft mc, Vec3 vec, Vec3 velocity, int limit) {
      for (int i=0; i<limit; i++) {
         Vec3 add=vec.add(velocity);
         if (add.y<mc.level.getMinY() || !mc.level.hasChunkAt(net.minecraft.core.BlockPos.containing(add))) return null;
         var ray=mc.level.clip(new ClipContext(vec,add,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
         if(ray.getType()==HitResult.Type.BLOCK)return ray.getLocation();
         vec=add;
         velocity=velocity.scale(.99).subtract(0,.03,0);
      }
      return null;
   }
}
