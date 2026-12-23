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
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.example.examplemod.client.module.ModuleManager.*;

public final class DuelControl {
    private final ExampleModClient lon;
    private LivingEntity opponent;
    private int confirmedUntil=-1;
    private final GuiMotion.Clock clock=new GuiMotion.Clock();

    DuelControl(ExampleModClient lon) { this.lon=lon; }
    void reset() { opponent=null; confirmedUntil=-1; clock.reset(); }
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

    public boolean redirect(Minecraft mc) {
        if (!SILENT_AIM.isEnabled() || !available(mc) || mc.hitResult==null
                || mc.hitResult.getType()!=HitResult.Type.MISS || SWORD_BOT.isEnabled()) return false;
        var p=mc.player;
        if (SILENT_AIM.on("Weapons only") && !Combat.weapon(p.getMainHandItem())
                || SILENT_AIM.on("Ready only") && p.getAttackStrengthScale(0)<.99f) return false;
        double best=Math.cos(Math.toRadians(SILENT_AIM.value("Cone")));
        Player chosen=null;
        for (Player other:mc.level.players()) {
            if (!p.isWithinEntityInteractionRange(other,0) || !valid(mc,other)) continue;
            Vec3 delta=other.getBoundingBox().getCenter().subtract(p.getEyePosition());
            double score=delta.normalize().dot(p.getLookAngle());
            if(score>best) { chosen=other;best=score; }
        }
        if(chosen==null)return false;
        mc.gameMode.attack(p,chosen);
        p.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    boolean tick(Minecraft mc,boolean free) {
        opponent=null;
        if(!HIT_CRYSTAL.isEnabled())confirmedUntil=-1;
        if(!free || !available(mc))return false;
        var p=mc.player;
        if(p.tickCount<=confirmedUntil && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal crystal
                && crystal.isAlive() && p.isWithinEntityInteractionRange(crystal,0) && p.hasLineOfSight(crystal)) {
            float damage=CrystalDamage.estimate(crystal.position(),p);
            if (damage<=HIT_CRYSTAL.value("Max self damage") && !CrystalDamage.endangers(p,damage)) {
                confirmedUntil=-1;
                mc.gameMode.attack(p,crystal);
                p.swing(InteractionHand.MAIN_HAND);
                return true;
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

    void frame(Minecraft mc) {
        float dt=clock.tick();
        if(!tracking(mc))return;
        var p=mc.player;
        Vec3 v=opponent.getBoundingBox().getCenter().subtract(p.getEyePosition());
        float yaw=(float)Math.IEEEremainder(Math.toDegrees(Math.atan2(-v.x,v.z))-p.getYRot(),360);
        float pitch=(float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()))-p.getXRot();
        float step=dt*SWORD_BOT.value("Turn speed"), gain=1-(float)Math.exp(-dt*15);
        p.setYRot(p.getYRot()+Math.clamp(yaw*gain,-step,step));
        p.setXRot(Math.clamp(p.getXRot()+Math.clamp(pitch*gain,-step,step),-90f,90f));
    }

    public Input movement(Minecraft mc,Input raw) {
        if(!tracking(mc) || raw.forward() || raw.backward() || raw.left() || raw.right() || raw.shift() || raw.jump())return raw;
        var p=mc.player;
        if (!p.onGround() || p.getLookAngle().dot(opponent.position().subtract(p.position()).normalize())<.75)return raw;
        double distance=p.distanceTo(opponent);
        boolean forward=SWORD_BOT.on("Approach") && distance>2.75;
        boolean side=SWORD_BOT.on("Strafe") && distance<3.2;
        if(!forward && !side)return raw;
        boolean left=p.tickCount/16%2==0;
        Vec3 look=Vec3.directionFromRotation(0,p.getYRot());
        var ahead=p.position().add(look.scale(forward?.85:0)).add(look.cross(new Vec3(0,1,0)).scale(side?(left?-.85:.85):0));
        var cell=net.minecraft.core.BlockPos.containing(ahead);
        if(!mc.level.getBlockState(cell.below()).isCollisionShapeFullBlock(mc.level,cell.below())
                || !mc.level.getBlockState(cell).isAir() || !mc.level.getBlockState(cell.above()).isAir())return raw;
        return new Input(forward,false,side && left,side && !left,false,false,forward);
    }
}
