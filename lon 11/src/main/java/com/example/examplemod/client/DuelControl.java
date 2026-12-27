package com.example.examplemod.client;

import com.example.examplemod.client.module.MaceActions;
import com.example.examplemod.client.module.macro.CrystalDamage;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import static com.example.examplemod.client.module.ModuleManager.*;

public final class DuelControl {
    private final ExampleModClient lon;
    private LivingEntity opponent;
    private int confirmedUntil=-1;
    private final GuiMotion.Clock clock=new GuiMotion.Clock();

    DuelControl(ExampleModClient lon) { this.lon=lon; }
    void reset() { opponent=null; confirmedUntil=lastCrystal=-1; lastHitMs=0; clock.reset(); }
    void confirm(int tick) {
        if (HIT_CRYSTAL.isEnabled()) confirmedUntil=tick+HIT_CRYSTAL.value("Window");
    }

    private boolean available(Minecraft mc) {
        return ExampleModClient.playing(mc) && lon.handsAvailable() && !MaceActions.busy()
            && !mc.player.isUsingItem() && !mc.gameMode.isDestroying() && !mc.options.keyUse.isDown();
    }

    private boolean valid(Minecraft mc, LivingEntity e) {
        return e!=null && e!=mc.player && e.level()==mc.level && !e.isRemoved() && e.isAlive()
            && !e.isSpectator() && !e.isInvisible() && !lon.combat.filtered(e) && mc.player.hasLineOfSight(e);
    }

    private int lastCrystal=-1, lastTick;
    private long lastHitMs;

    // Adapted from the supplied Corz AutoHitCrystal.onReset scan.
    private EndCrystal nearest(Minecraft mc) {
        double range=HIT_CRYSTAL.value("Range") / 10.0;
        Vec3 eyePos = mc.player.getEyePosition();
        double rangeSquared = range * range;
        EndCrystal closest = null;
        double maxValue = Double.MAX_VALUE;

        for (var entity : mc.level.entitiesForRendering()) {
           if (entity instanceof EndCrystal candidate && candidate.isAlive()) {
              double squaredDistanceTo = eyePos.distanceToSqr(candidate.position());
              if (squaredDistanceTo <= rangeSquared && squaredDistanceTo < maxValue
                      && mc.player.isWithinEntityInteractionRange(candidate,0) && mc.player.hasLineOfSight(candidate)) {
                 closest = candidate;
                 maxValue = squaredDistanceTo;
              }
           }
        }
        return closest;
    }

    boolean tick(Minecraft mc,boolean free) {
        opponent=null;
        if(!HIT_CRYSTAL.isEnabled())confirmedUntil=-1;
        if(!free || !available(mc))return false;
        var p=mc.player;
        if(HIT_CRYSTAL.isEnabled() && !lon.silent.locked() && !p.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS)
                && (System.nanoTime()/1_000_000L)-lastHitMs>=HIT_CRYSTAL.value("Delay")) {
            EndCrystal crystal=HIT_CRYSTAL.value("Trigger")==0 ? nearest(mc)
                    : p.tickCount<=confirmedUntil && mc.hitResult instanceof EntityHitResult hit
                    && hit.getEntity() instanceof EndCrystal hovered ? hovered : null;
            if(crystal!=null && crystal.isAlive() && p.isWithinEntityInteractionRange(crystal,0) && p.hasLineOfSight(crystal)) {
                float damage=CrystalDamage.estimate(crystal.position(),p);
                if (damage<=HIT_CRYSTAL.value("Max self damage") && !CrystalDamage.endangers(p,damage)) {
                    if(HIT_CRYSTAL.on("Rotate")) {
                        var delta=crystal.getBoundingBox().getCenter().subtract(p.getEyePosition());
                        float dy=(float)Math.IEEEremainder(Math.toDegrees(Math.atan2(-delta.x,delta.z))-p.getYRot(),360);
                        float dp=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()))-p.getXRot();
                        p.setYRot(p.getYRot()+Math.clamp(dy,-24f,24f));
                        p.setXRot(p.getXRot()+Math.clamp(dp,-24f,24f));
                        boolean ready=lastCrystal==crystal.getId() && lastTick==p.tickCount-1;
                        lastCrystal=crystal.getId();lastTick=p.tickCount;
                        if(!ready || Math.abs(dy)>2 || Math.abs(dp)>2)return true;
                    }
                    confirmedUntil=-1;
                    mc.gameMode.attack(p,crystal);
                    p.swing(InteractionHand.MAIN_HAND);
                    lastHitMs=(System.nanoTime()/1_000_000L);
                    return true;
                }
            }
        }
        if (!SWORD_BOT.isEnabled() || !p.getMainHandItem().is(ItemTags.SWORDS) || mc.options.keyAttack.isDown()) return false;
        int range=SWORD_BOT.value("Range");
        double best=range*range;
        for (LivingEntity e:mc.level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range))) {
            if (!(e instanceof Player) && !(SWORD_BOT.on("Hostile mobs") && e instanceof Monster)) continue;
            double d=p.distanceToSqr(e);
            if (d<best && valid(mc,e)) {best=d;opponent=e;}
        }
        if (opponent==null) return false;
        if (Combat.underCursor(mc)==opponent && p.isWithinEntityInteractionRange(opponent,0)
                && p.getAttackStrengthScale(0)>=.99f && !opponent.isBlocking() && opponent.hurtTime<=1) {
            mc.gameMode.attack(p,opponent);
            p.swing(InteractionHand.MAIN_HAND);
        }
        return true;
    }

    boolean tracking(Minecraft mc) {
        return opponent!=null && SWORD_BOT.isEnabled() && opponent.isAlive() && !opponent.isRemoved()
                && available(mc) && mc.player.getMainHandItem().is(ItemTags.SWORDS) && !mc.options.keyAttack.isDown();
    }

    // Corz SwordPvpBot turn profiles. Apply them to the configured Lon rate.
    private static float getTurnSpeedMultiplier(String fastSmoothText) {
        if ("Smooth".equalsIgnoreCase(fastSmoothText)) {
            return 0.75F;
        } else {
            return "Fast".equalsIgnoreCase(fastSmoothText) ? 1.15F : 1.0F;
        }
    }

    void frame(Minecraft mc) {
        float dt=clock.tick();
        if(!tracking(mc))return;
        var p=mc.player;
        Vec3 v=opponent.getBoundingBox().getCenter().subtract(p.getEyePosition());
        float yaw=(float)Math.IEEEremainder(Math.toDegrees(Math.atan2(-v.x,v.z))-p.getYRot(),360);
        float pitch=(float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()))-p.getXRot();
        float step=dt*SWORD_BOT.value("Turn speed")*getTurnSpeedMultiplier(SWORD_BOT.setting("Turn profile").display());
        float gain=1-(float)Math.exp(-dt*15);
        p.setYRot(p.getYRot()+Math.clamp(yaw*gain,-step,step));
        p.setXRot(Math.clamp(p.getXRot()+Math.clamp(pitch*gain,-step,step),-90f,90f));
    }

    public Input movement(Minecraft mc,Input raw) {
        if(!tracking(mc) || raw.forward() || raw.backward() || raw.left() || raw.right() || raw.shift() || raw.jump())return raw;
        var p=mc.player;
        if (!p.onGround() || p.getLookAngle().dot(opponent.position().subtract(p.position()).normalize())<.75)return raw;
        double distance=p.distanceTo(opponent);
        boolean aggressive=SWORD_BOT.value("Playstyle")==1;
        boolean ready=p.getAttackStrengthScale(0)>=.9f;
        boolean forward=SWORD_BOT.on("Approach") && distance>(aggressive?2.1:ready?2.75:3.45);
        boolean retreat=SWORD_BOT.on("Approach") && !aggressive && !ready && distance<3.1;
        boolean jump=SWORD_BOT.on("Jump Reset") && p.hurtTime==9
                || SWORD_BOT.on("Crit Hits") && !ready && distance<3.4 && p.getAttackStrengthScale(0)>.48f
                && opponent.getLookAngle().dot(p.position().subtract(opponent.position()).normalize())<-.3;
        boolean side=SWORD_BOT.on("Strafe") && distance<3.2;
        if(!forward && !side && !jump && !retreat)return raw;
        boolean left=p.tickCount/16%2==0;
        Vec3 look=Vec3.directionFromRotation(0,p.getYRot());
        var ahead=p.position().add(look.scale(forward?.85:retreat?-.85:0)).add(look.cross(new Vec3(0,1,0)).scale(side?(left?-.85:.85):0));
        var cell=net.minecraft.core.BlockPos.containing(ahead);
        if(!mc.level.getBlockState(cell.below()).isCollisionShapeFullBlock(mc.level,cell.below())
                || !mc.level.getBlockState(cell).isAir() || !mc.level.getBlockState(cell.above()).isAir())return raw;
        return new Input(forward,retreat,side && left,side && !left,jump,false,forward && !jump);
    }
}
