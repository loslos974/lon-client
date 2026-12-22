package com.example.examplemod.client;

import com.example.examplemod.client.render.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Canvas.alpha;

final class WorldVisuals {
    record Burst(Vec3 pos, int start, int particles, int color) {}
    record Marker(BlockPos pos, int color) {}
    private final List<Burst> effects=new ArrayList<>();
    private final ArrayDeque<Vec3> trail=new ArrayDeque<>();
    private final List<Marker> markers=new ArrayList<>();
    private final List<BlockPos> ores=new ArrayList<>(), pending=new ArrayList<>();
    private BlockPos center;
    private int time,cursor,kind;
    private boolean grounded;

    void clear() {
        effects.clear(); trail.clear(); markers.clear(); ores.clear(); pending.clear();
        time=cursor=0; center=null; grounded=false;
    }
    void effect(Entity e, boolean pop) {
        var option=pop?POP_FX:KILL_FX;
        if(option.isEnabled() && effects.size()<12) effects.add(new Burst(e.position().add(0,e.getBbHeight()*.6,0),time,
                option.value("Particles"),pop?0xffffcc52:0xffff657f));
    }
    void tick(Minecraft mc) {
        time++;
        var p=mc.player;
        effects.removeIf(f -> time-f.start>=20);
        if(JUMP_FX.isEnabled() && grounded && !p.onGround() && p.getDeltaMovement().y>.1 && effects.size()<12)
            effects.add(new Burst(p.position().add(0,-p.getDeltaMovement().y,0),time,0,0));
        grounded=p.onGround();
        if(TRAIL.isEnabled()) {
            if(!trail.isEmpty() && trail.getLast().distanceToSqr(p.position())>36)trail.clear();
            trail.add(p.position().add(0,.04,0));
            while(trail.size()>TRAIL.value("Duration")*20)trail.removeFirst();
        } else trail.clear();
        int markerLimit=PERFORMANCE.isEnabled()?PERFORMANCE.value("Marker limit"):96;
        int scanGap=PERFORMANCE.isEnabled()?PERFORMANCE.value("Storage scan gap"):15;
        if(!STORAGE.isEnabled() && !SPAWNERS.isEnabled()) markers.clear();
        else if(time%scanGap==1) {
            markers.clear();
            int range=Math.max(STORAGE.isEnabled()?STORAGE.value("Range"):0,SPAWNERS.isEnabled()?SPAWNERS.value("Range"):0);
            var cp=p.chunkPosition();
            int r=(range+15)/16;
            scan: for(int x=cp.x-r;x<=cp.x+r;x++) for(int z=cp.z-r;z<=cp.z+r;z++) {
                var chunk=mc.level.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var entry:chunk.getBlockEntities().values()) {
                    boolean spawner=entry instanceof SpawnerBlockEntity || entry instanceof TrialSpawnerBlockEntity;
                    if(!spawner && !(entry instanceof ChestBlockEntity || entry instanceof EnderChestBlockEntity
                            || entry instanceof BarrelBlockEntity || entry instanceof ShulkerBoxBlockEntity))continue;
                    var setting=spawner?SPAWNERS:STORAGE;
                    if(!setting.isEnabled() || !entry.getBlockPos().closerToCenterThan(p.position(),setting.value("Range")))continue;
                    markers.add(new Marker(entry.getBlockPos(),spawner?0xffff6d81:0xffffbf62));
                    if(markers.size()>=markerLimit)break scan;
                }
            }
        }
        if(!BLOCKS_ESP.isEnabled()) { ores.clear();pending.clear();cursor=0;return; }
        if(cursor==0 || kind!=BLOCKS_ESP.value("Block")) {
            center=p.blockPosition(); cursor=0; pending.clear();kind=BLOCKS_ESP.value("Block");
        }
        // 25 cubed over 20 ticks. Keep the previous result visible until the next scan completes.
        var q=new BlockPos.MutableBlockPos();
        int budget=PERFORMANCE.isEnabled()?PERFORMANCE.value("Blocks per tick"):800;
        for(int n=0;n<budget && cursor<15625;cursor++,n++) {
            q.setWithOffset(center,cursor%25-12,(cursor/25)%25-12,cursor/625-12);
            if(!mc.level.hasChunkAt(q)) continue;
            var state=mc.level.getBlockState(q);
            if(switch(kind) {
                case 1 -> state.is(Blocks.ANCIENT_DEBRIS);
                case 2 -> state.is(Blocks.OBSIDIAN);
                case 3 -> state.is(Blocks.RESPAWN_ANCHOR);
                case 4 -> state.is(Blocks.GOLD_ORE)||state.is(Blocks.DEEPSLATE_GOLD_ORE)||state.is(Blocks.NETHER_GOLD_ORE);
                default -> state.is(Blocks.DIAMOND_ORE)||state.is(Blocks.DEEPSLATE_DIAMOND_ORE);
            }) pending.add(q.immutable());
        }
        if(cursor>=15625) {
            pending.sort(Comparator.comparingDouble(v->v.distSqr(center)));
            ores.clear();ores.addAll(pending.subList(0,Math.min(Math.min(64,markerLimit),pending.size())));cursor=0;
        }
    }
    boolean visible() {
        return BLOCK_OVERLAY.isEnabled() || !markers.isEmpty() || !ores.isEmpty() || !effects.isEmpty() || !trail.isEmpty();
    }
    private final float[] x=new float[8],y=new float[8];
    private final boolean[] shown=new boolean[8];
    private void box(Trajectory view,Canvas c,BlockPos pos,int color) {
        for(int i=0;i<8;i++){
            shown[i]=view.project(new Vec3(pos.getX()+(i&1),pos.getY()+((i>>1)&1),pos.getZ()+((i>>2)&1)),c);
            if(!shown[i])continue;
            x[i]=view.px(); y[i]=view.py();
            for(int bit=1;bit<8;bit*=2)if((i&bit)!=0 && shown[i-bit])
                c.line(x[i-bit],y[i-bit],x[i],y[i],1.4f,color);
        }
    }
    void draw(Trajectory view,Minecraft mc,Canvas c,float partial,int accent) {
        if(BLOCK_OVERLAY.isEnabled() && mc.hitResult instanceof BlockHitResult h && h.getType()==HitResult.Type.BLOCK)
            box(view,c,h.getBlockPos(),accent);
        for(var mark:markers)if(view.project(Vec3.atCenterOf(mark.pos),c)) {
            c.circle(view.px(),view.py(),5,0xaa09111a); c.ring(view.px(),view.py(),4,2,mark.color);
        }
        for(var pos:ores)if(view.project(Vec3.atCenterOf(pos),c)) c.round(view.px()-3,view.py()-3,6,6,1,accent);
        int index=0;
        float prevX=0,prevY=0;
        boolean prev=false;
        for(var pos:trail) {
            boolean ok=view.project(pos,c);
            if(prev && ok)c.line(prevX,prevY,view.px(),view.py(),2,alpha(accent,index/(float)trail.size()));
            prev=ok;prevX=view.px();prevY=view.py();index++;
        }
        for(var f:effects) {
            float t=Math.clamp((time+partial-f.start)/20f,0f,1f);
            boolean ring=f.particles==0;
            int color=alpha(ring?accent:f.color,1-t*t);
            int steps=ring?40:f.particles;
            prev=false;
            for(int i=0;i<(ring?steps+1:steps);i++){
                double angle=i*Math.PI*2/steps;
                double radius=(1-Math.pow(1-t,3))*(ring?1.35:.6+i%4*.16);
                double dy=ring?.02:t*(1+(i*13%9)*.24)-1.6*t*t;
                boolean ok=view.project(f.pos.add(Math.cos(angle)*radius,dy,Math.sin(angle)*radius),c);
                if(ok && ring && prev)c.line(prevX,prevY,view.px(),view.py(),2,color);
                if(ok && !ring)c.circle(view.px(),view.py(),3-t*2,color);
                prev=ok;prevX=view.px();prevY=view.py();
            }
        }
    }
}
