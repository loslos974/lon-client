package com.example.examplemod.client;

import com.example.examplemod.client.render.Canvas;
import com.example.examplemod.client.render.Icon;
import com.example.examplemod.mixin.ProjectionAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Canvas.alpha;

/** Bounded tick-time collision prediction. The HUD projects cached points with one view matrix. */
public final class Trajectory {
    private final Vec3[] points = new Vec3[97];
    private final List<Entity> players = new ArrayList<>(24);
    private final Matrix4f projection = new Matrix4f();
    private final Quaternionf rotation = new Quaternionf();
    private final Vector4f screen = new Vector4f();
    private int count;
    private boolean impact;
    private Vec3 origin = Vec3.ZERO;
    private final Combat combat;

    public Trajectory(Combat combat) { this.combat = combat; }

    final WorldVisuals visuals = new WorldVisuals();
    public void effect(Entity e,boolean pop) { visuals.effect(e,pop); }
    public void clear() { visuals.clear(); count = 0; players.clear(); }

    public void tick(Minecraft mc) {
        count = 0;
        LocalPlayer p = mc.player;
        visuals.tick(mc);
        players.clear();
        if (hud(ARROWS)) {
            int range = ARROWS.value("Range");
            for (var other : mc.level.players()) {
                if (other == p || !other.isAlive() || other.isSpectator() || p.distanceToSqr(other) > range * range) continue;
                players.add(other);
                if (players.size() == 24) break;
            }
        }
        if (!TRAJECTORY.isEnabled() || mc.screen != null) return;
        ItemStack stack = p.isUsingItem() ? p.getUseItem() : p.getMainHandItem();
        double speed, gravity, drag = .99;
        float offset = 0;
        if (stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)) {
            speed = 1.5; gravity = .03;
        } else if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            speed = .5; gravity = .05; offset = -20;
        } else if (stack.is(Items.EXPERIENCE_BOTTLE)) {
            speed = .7; gravity = .07; offset = -20;
        } else if (stack.is(Items.WIND_CHARGE)) {
            speed = 1.5; gravity = 0; drag = 1;
        } else if (stack.is(Items.BOW) && p.isUsingItem()) {
            double f = p.getTicksUsingItem() / 20d;
            speed = Math.min(3, f * f + 2 * f); gravity = .05;
            if (speed < .3) return;
        } else if (stack.is(Items.TRIDENT) && p.isUsingItem()) {
            speed = 2.5; gravity = .05;
        } else return;

        Vec3 pos = p.getEyePosition().add(0, -.1, 0);
        Vec3 aim = p.getLookAngle();
        if (offset != 0) aim = new Vec3(aim.x, -Math.sin(Math.toRadians(p.getXRot() + offset)), aim.z).normalize();
        Vec3 motion = p.getDeltaMovement();
        Vec3 velocity = aim.scale(speed).add(motion.x, p.onGround() ? 0 : motion.y, motion.z);
        points[count++] = pos;
        impact = false;
        int limit = TRAJECTORY.value("Steps");
        for (int i = 0; i < limit; i++) {
            Vec3 next = pos.add(velocity);
            HitResult hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            boolean blocked = hit.getType() != HitResult.Type.MISS;
            if (blocked) next = hit.getLocation();
            if (TRAJECTORY.on("Entity hits")) {
                var entity = ProjectileUtil.getEntityHitResult(mc.level, p, pos, next,
                    new AABB(pos, next).inflate(.35), Entity::canBeHitByProjectile, .3f);
                if (entity != null) { next = entity.getLocation(); blocked = true; }
            }
            points[count++] = next;
            if (blocked) { impact = true; break; }
            pos = next;
            velocity = velocity.scale(drag).add(0, -gravity, 0);
        }
    }

    float px() { return screen.x; }
    float py() { return screen.y; }
    boolean project(Vec3 position, Canvas c) {
        screen.set((float) (position.x - origin.x), (float) (position.y - origin.y), (float) (position.z - origin.z), 1);
        screen.mul(projection);
        if (screen.w <= .04f) return false;
        screen.x = (1 + screen.x / screen.w) * .5f * c.width;
        screen.y = (1 - screen.y / screen.w) * .5f * c.height;
        return screen.x >= 0 && screen.x < c.width && screen.y >= 0 && screen.y < c.height;
    }

    private void drawTarget(Minecraft mc, Canvas c, Entity target, float partial, int accent) {
        if (!target.isAlive() || target.isRemoved() || target.level() != mc.level
                || target.isInvisibleTo(mc.player) || combat.protectedPlayer(target)
                || TARGET_ESP.on("Visible only") && !mc.player.hasLineOfSight(target)) return;
        var chest = target.getEyePosition(partial).add(0, -.2 * target.getBbHeight(), 0);
        if (!project(chest, c)) return;
        float x = px(), y = py();
        float r = TARGET_ESP.value("Size");
        if (MOTION.isEnabled() && TARGET_ESP.on("Pulse")) {
            r *= 1 + .07f * (float)Math.sin((mc.player.tickCount + partial) * .24);
        }
        if (TARGET_ESP.value("Style") >= 2) {
            c.rotated(TARGET_ESP.value("Style")==2?Icon.TARGET_MARK:Icon.AIM_MARK,x,y,r*2.5f,
                    MOTION.isEnabled()?.35*Math.sin((mc.player.tickCount+partial)*.08):0,accent);
        } else if (TARGET_ESP.value("Style") == 0) {
            c.ring(x, y, r, 4, 0x99061018);
            c.ring(x, y, r, 2, accent);
        } else {
            for (int dx = -1; dx <= 1; dx += 2) for (int dy = -1; dy <= 1; dy += 2) {
                float a = x + dx * r, b = y + dy * r;
                c.line(a, b, a - dx * r * .48f, b, 2, accent);
                c.line(a, b, a, b - dy * r * .48f, 2, accent);
            }
        }
    }

    public void draw(Minecraft mc, Canvas c, float partial, int accent) {
        var opponent = TARGET_ESP.isEnabled() ? combat.target() : null;
        var fights=ExampleModClient.instance.fights;
        boolean maceCone=com.example.examplemod.client.module.MaceActions.silentEnabled() && AUTO_MACE_V3.on("Show cone");
        boolean cone=(maceCone || SILENT_AIM.isEnabled() && SILENT_AIM.on("Show cone")) && mc.screen==null;
        var field=ExampleModClient.instance.field;
        if (!cone && !field.projects() && !fights.projecting() && opponent == null && count == 0 && players.isEmpty() && !visuals.visible() && ExampleModClient.instance.notes.destination==null) return;
        var camera = mc.gameRenderer.getMainCamera();
        float fov = ((ProjectionAccessor) mc.gameRenderer).lon11$fov(camera, partial, true);
        if(cone){
            int degrees=maceCone ? AUTO_MACE_V3.value("Silent FOV") : SILENT_AIM.value("FOV");
            float radius=degrees>=180 ? Float.POSITIVE_INFINITY :
                (float)(c.height*.5*Math.tan(Math.toRadians(degrees*.5))/Math.tan(Math.toRadians(Math.max(1,fov)*.5)));
            float max=Math.min(c.width,c.height)*.465f;
            float r=Math.clamp(radius,4f,max);
            var silent=ExampleModClient.instance.silent;
            int tint=(maceCone?silent.maceTurn():silent.locked())?0xff66ffb6:accent;
            c.ring(c.width*.5f,c.height*.5f,r,3,0x51081627);
            c.ring(c.width*.5f,c.height*.5f,r,1.3f,alpha(tint,.8f));
            if(radius>max){
                float labelX=c.width*.5f+r*.64f,labelY=c.height*.5f-r*.64f;
                c.round(labelX-45,labelY-10,90,20,10,0xc0111e2a);
                c.center(degrees==360?"360° · all":degrees+"° · scaled",labelX,labelY,12,tint,true);
            }
        }
        origin = camera.position();
        projection.set(mc.gameRenderer.getProjectionMatrix(fov)).rotate(camera.rotation().conjugate(rotation));
        if (fights.projecting()) fights.draw(this,c,accent,fov);
        visuals.draw(this,mc,c,partial,accent);
        if(field.projects())field.draw(this,mc,c,partial,accent);
        if (opponent != null) drawTarget(mc,c,opponent,partial,accent);
        var notes=ExampleModClient.instance.notes;
        if(notes.destination!=null) {
            Vec3 target=Vec3.atCenterOf(notes.destination);
            boolean onScreen=project(target,c);
            float x=onScreen?Math.clamp(px(),95,c.width-95):c.width*.5f;
            float y=onScreen?Math.clamp(py(),24,c.height-24):c.height*.2f;
            double bearing=Math.atan2(origin.x-target.x,target.z-origin.z)-Math.toRadians(camera.yRot());
            c.round(x-92,y-14,184,28,8,0xe00c1520);
            c.rotated(Icon.ARROW,x-78,y,13,bearing,accent);
            c.text(c.fit(notes.label,13,true,94),x-64,y,13,0xffffffff,true);
            c.right(Math.round(mc.player.position().distanceTo(target))+" m",x+83,y,13,accent,true);
        }
        float lastX = 0, lastY = 0;
        boolean prev = false;
        if (TRAJECTORY.isEnabled()) for (int i = 0; i < count; i++) {
            boolean shown = project(points[i], c);
            if (shown && prev) {
                c.line(lastX, lastY, screen.x, screen.y, 3.4f, 0x88040910);
                c.line(lastX, lastY, screen.x, screen.y, 1.7f, accent);
            }
            if (shown && impact && i == count - 1) {
                c.circle(screen.x, screen.y, 5, 0xc9091119);
                c.circle(screen.x, screen.y, 3, accent);
            }
            lastX = screen.x; lastY = screen.y; prev = shown;
        }
        if (!hud(ARROWS)) return;
        for (int i = 0; i < players.size(); i++) {
            Entity e = players.get(i);
            if (e.isRemoved() || project(e.getEyePosition(partial), c)) continue;
            double angle = Math.atan2(origin.x - e.getX(), e.getZ() - origin.z) - Math.toRadians(camera.yRot());
            float radius = ARROWS.value("Radius");
            float x = c.width / 2 + (float) Math.sin(angle) * radius;
            float y = c.height / 2 - (float) Math.cos(angle) * radius;
            c.rotated(Icon.ARROW, x, y, 18, angle, 0xc710151e);
            c.rotated(Icon.ARROW, x, y, 14, angle, alpha(combat.friend(e) ? 0xff69e5a8 : 0xffff7986, .95f));
        }
    }
}
