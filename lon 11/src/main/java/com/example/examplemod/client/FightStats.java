package com.example.examplemod.client;

import com.example.examplemod.client.render.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.UUID;
import static com.example.examplemod.client.module.ModuleManager.*;

/** Keep confirmed melee events separate from the approximate change in visible health. */
final class FightStats {
    private record Burst(Vec3 pos,long time,String text) {}
    private final ArrayDeque<Burst> bursts=new ArrayDeque<>();
    private final HashMap<UUID,Integer> pops=new HashMap<>();
    private LivingEntity victim;
    private float initial,damage;
    private int attacks,hits,peak;
    private long started,last,confirmed;
    private boolean wasAlive;
    private net.minecraft.core.BlockPos death;
    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
    private String latest="";
    private long popAt;

    void reset() {
        bursts.clear(); pops.clear(); victim=null; wasAlive=false;
        started=last=confirmed=popAt=0; latest="";
        attacks=hits=peak=0; damage=0;
    }
    void forgetDeath() { death=null; dimension=null; }
    void effect(Entity e, boolean pop) {
        if (!(e instanceof Player) || !POPS.isEnabled()) return;
        if (!pop) { pops.remove(e.getUUID()); return; }
        int n=pops.merge(e.getUUID(),1,Integer::sum);
        latest=e.getName().getString()+"  ·  "+n+" pops";
        popAt=System.nanoTime();
    }
    String count(LivingEntity target) {
        if (target!=null) return target.getName().getString()+"  ·  "+pops.getOrDefault(target.getUUID(),0)+" pops";
        return popAt!=0 && System.nanoTime()-popAt<5_000_000_000L?latest:"";
    }
    void attack(LivingEntity e) {
        long now=System.nanoTime();
        if (started==0 || now-last>RECAP.value("Timeout")*1_000_000_000L) {
            attacks=hits=peak=0; damage=0; started=now;
        }
        last=now; attacks++;
        victim=e; initial=e.getHealth()+e.getAbsorptionAmount(); confirmed=0;
    }
    void hit(LivingEntity e,int combo) {
        if(e!=victim)return;
        hits++; peak=Math.max(peak,combo);
        last=confirmed=System.nanoTime();
        if (SPARKS.isEnabled()) add(e,"");
    }
    private void add(LivingEntity e,String text) {
        if(bursts.size()>=16)bursts.removeFirst();
        bursts.addLast(new Burst(e.getBoundingBox().getCenter(),System.nanoTime(),text));
    }
    void tick(Minecraft mc) {
        var p=mc.player;
        long now=System.nanoTime();
        if (!POPS.isEnabled()) { pops.clear();popAt=0; }
        if (!DEATH_POINT.isEnabled()) forgetDeath();
        else if (!p.isAlive() && wasAlive) {
            death=p.blockPosition(); dimension=p.level().dimension();
        } else if(p.isAlive() && death!=null && dimension==p.level().dimension() && death.closerToCenterThan(p.position(),2))forgetDeath();
        wasAlive=p.isAlive();
        if (victim!=null && confirmed!=0) {
            float loss=initial-victim.getHealth()-victim.getAbsorptionAmount();
            if(loss>.01f) {
                damage+=loss;
                if(NUMBERS.isEnabled()) add(victim,String.format(Locale.ROOT,"−%.1f",loss));
                victim=null;
            } else if(now-confirmed>300_000_000L)victim=null;
        }
        if(last!=0 && now-last>1_000_000_000L)victim=null;
        while(!bursts.isEmpty() && now-bursts.getFirst().time()>900_000_000L) bursts.removeFirst();
    }
    String death(Minecraft mc) {
        if(death==null || dimension!=mc.level.dimension())return "";
        return "Death  ·  "+death.toShortString()+"  ·  "+Math.round(mc.player.position().distanceTo(Vec3.atCenterOf(death)))+" m";
    }
    String recap() {
        if(attacks==0)return "";
        return hits+"/"+attacks+" hits  ·  "+Math.round(hits*100f/attacks)+"%  ·  ×"+peak+"  ·  "+Math.round(damage)+" HP  ·  "+(last-started)/1_000_000_000L+"s";
    }
    boolean projecting() { return !bursts.isEmpty() || FOV_RING.isEnabled(); }
    void draw(Trajectory view,Canvas c,int accent,float fov) {
        if(FOV_RING.isEnabled()) {
            double angle=AIM_V4.isEnabled()?AIM_V4.value("Yaw FOV"):AIM_V3.isEnabled()?AIM_V3.value("Yaw FOV"):
                AIM_V2.isEnabled()?AIM_V2.value("Field of view"):AIM_ASSIST.isEnabled()?AIM_ASSIST.value("Field of view"):FOV_RING.value("Fallback FOV");
            float r=(float)(c.height*.5*Math.tan(Math.toRadians(Math.min(angle,175)*.5))/Math.tan(Math.toRadians(fov*.5)));
            if(r>1 && r<Math.hypot(c.width,c.height)*.5)c.ring(c.width*.5f,c.height*.5f,r,1.3f,Canvas.alpha(accent,.63f));
        }
        long now=System.nanoTime();
        for(var burst:bursts) {
            float t=(now-burst.time())/900_000_000f;
            if(t>=1 || !view.project(burst.pos(),c))continue;
            float x=view.px(),y=view.py();
            if(!burst.text().isEmpty()) {
                if(NUMBERS.isEnabled())c.center(burst.text(),x+16,y-22-54*t,17,Canvas.alpha(0xffff867d,1-t*t),true);
            } else if(SPARKS.isEnabled() && t<.6f) {
                int count=SPARKS.value("Count");
                int ink=switch(SPARKS.value("Color")) {case 1->0xffffc668;case 2->0xffff7886;default->accent;};
                for(int i=0;i<count;i++) {
                    double a=i*2*Math.PI/count;
                    float r=6+(i%3+3)*20*t;
                    c.circle(x+r*(float)Math.cos(a),y+r*(float)Math.sin(a)+60*t*t,2.4f-3*t,Canvas.alpha(ink,1-t/.6f));
                }
            }
        }
    }
}
