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
    record Marker(BlockPos pos, int color, String label) {}
    private final Set<BlockPos> known=new HashSet<>();
    private final Map<Integer,ArrayDeque<Vec3>> paths=new HashMap<>();
    private final List<Burst> effects=new ArrayList<>();
    private final ArrayDeque<Vec3> trail=new ArrayDeque<>();
    private final List<Marker> markers=new ArrayList<>();
    private final List<BlockPos> ores=new ArrayList<>(), pending=new ArrayList<>();
    private BlockPos center;
    private int time,cursor,kind;
    private boolean grounded;

    void clear() {
        known.clear();paths.clear();effects.clear(); trail.clear(); markers.clear(); ores.clear(); pending.clear();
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
        if(TRAILS_V2.isEnabled()) {
            paths.keySet().removeIf(id->{
                var e=mc.level.getEntity(id);
                return e==null || e.isRemoved() || e.isInvisible() || e.isSpectator() || e.distanceToSqr(p)>1600
                    || e!=p && !TRAILS_V2.on("Others");
            });
            for(var e:mc.level.players()) {
                if(e.isInvisible() || e.isSpectator() || e.distanceToSqr(p)>1600
                        || e!=p && (!TRAILS_V2.on("Others") || paths.size()>=12 && !paths.containsKey(e.getId())))continue;
                var path=paths.computeIfAbsent(e.getId(),key->new ArrayDeque<>());
                if(!path.isEmpty() && path.getLast().distanceToSqr(e.position())>36)path.clear();
                path.add(e.position().add(0,.08,0));
                while(path.size()>TRAILS_V2.value("Duration")*20)path.removeFirst();
            }
        } else paths.clear();
        int markerLimit=PERFORMANCE.isEnabled()?PERFORMANCE.value("Marker limit"):96;
        int scanGap=PERFORMANCE.isEnabled()?PERFORMANCE.value("Storage scan gap"):15;
        var spawnerModule=FINDER.isEnabled()?FINDER:SPAWNERS;
        if(!FINDER.isEnabled())known.clear();
        if(!STORAGE.isEnabled() && !spawnerModule.isEnabled()) markers.clear();
        else if((time-1)%Math.max(scanGap,1)==0) {
            markers.clear();
            int range=Math.max(STORAGE.isEnabled()?STORAGE.value("Range"):0,spawnerModule.isEnabled()?spawnerModule.value("Range"):0);
            var cp=p.chunkPosition();
            int r=(range+15)/16;
            scan: for(int x=cp.x-r;x<=cp.x+r;x++) for(int z=cp.z-r;z<=cp.z+r;z++) {
                var chunk=mc.level.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var entry:chunk.getBlockEntities().values()) {
                    boolean spawner=entry instanceof SpawnerBlockEntity || entry instanceof TrialSpawnerBlockEntity;
                    if(!spawner && !(entry instanceof ChestBlockEntity || entry instanceof EnderChestBlockEntity
                            || entry instanceof BarrelBlockEntity || entry instanceof ShulkerBoxBlockEntity))continue;
                    var setting=spawner?spawnerModule:STORAGE;
                    if(setting==FINDER && entry instanceof TrialSpawnerBlockEntity && !FINDER.on("Trial"))continue;
                    if(!setting.isEnabled() || !entry.getBlockPos().closerToCenterThan(p.position(),setting.value("Range")))continue;
                    String label="";
                    if(setting==FINDER) {
                        var pos=entry.getBlockPos();
                        String name=entry instanceof TrialSpawnerBlockEntity?"Trial":"Spawner";
                        label=name+(FINDER.on("Show Coordinates")?" · "+pos.toShortString():"")
                            +(FINDER.on("Show Distance")?" · "+Math.round(Math.sqrt(pos.distToCenterSqr(p.position())))+" m":"");
                        if(known.size()>1024) known.removeIf(key->!key.closerToCenterThan(p.position(),160));
                        if(known.add(pos) && FINDER.on("Alerts")) ExampleModClient.instance.notice(label);
                    }
                    markers.add(new Marker(entry.getBlockPos(),spawner?0xffff6d81:0xffffbf62,label));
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
        return ATMOSPHERIC.isEnabled() || !paths.isEmpty() || BLOCK_OVERLAY.isEnabled() || !markers.isEmpty() || !ores.isEmpty() || !effects.isEmpty() || !trail.isEmpty();
    }
    private final float[] x=new float[8],y=new float[8];
    private final boolean[] shown=new boolean[8];
    private AABB smoothBox;
    private BlockPos lastBlock;
    private float progress, fade;
    private long lastFrame;
    // Anubis BlockOverlayModule's shape-relative transform preserves stairs and slabs during motion.
    private static double[] axis(double boxMin,double boxMax,double goalMin,double goalMax,double offset,double pop) {
        double goalSize=goalMax-goalMin;
        double scale=goalSize>1.0E-6?(boxMax-boxMin)/goalSize:1;
        double centre=(boxMin+boxMax)*.5;
        double a=centre*(1-pop)+(boxMin+offset*scale)*pop;
        return new double[]{a,scale*pop};
    }
    private static AABB interpolate(AABB a,AABB b,float t) {
        return new AABB(a.minX+(b.minX-a.minX)*t,a.minY+(b.minY-a.minY)*t,a.minZ+(b.minZ-a.minZ)*t,
                a.maxX+(b.maxX-a.maxX)*t,a.maxY+(b.maxY-a.maxY)*t,a.maxZ+(b.maxZ-a.maxZ)*t);
    }
    // Corz BlockOverlay.getRainbowGradient with Lon hue controls and the client's animation clock.
    private int getRainbowGradient(int accent,float partial) {
        float t=MOTION.isEnabled() && (BLOCK_OVERLAY.value("Renderer")!=0 || BLOCK_OVERLAY.on("Flow"))?(time+partial)*BLOCK_OVERLAY.value("Animation Speed")*.0005f:0;
        float hue=BLOCK_OVERLAY.value("Primary hue")/360f;
        return switch(BLOCK_OVERLAY.setting("Color").display()) {
            case "Static" -> java.awt.Color.HSBtoRGB(hue,.7f,1);
            case "Gradient" -> java.awt.Color.HSBtoRGB(hue+(BLOCK_OVERLAY.value("Secondary hue")/360f-hue)
                    *(.5f+.5f*(float)Math.sin(t)),.7f,1);
            case "Rainbow" -> java.awt.Color.HSBtoRGB(t*.1f,.7f,1);
            default -> accent;
        };
    }
    private void overlay(Trajectory view,Minecraft mc,Canvas c,BlockHitResult hit,int accent,float partial) {
        BlockPos pos=hit.getBlockPos();
        var state=mc.level.getBlockState(pos);
        var shape=state.getShape(mc.level,pos);
        if(shape.isEmpty())return;
        int mode=BLOCK_OVERLAY.value("Mode");
        int thickness=BLOCK_OVERLAY.value("Width");
        accent=getRainbowGradient(accent,partial);
        float pulse=BLOCK_OVERLAY.on("Pulse") && MOTION.isEnabled() ? .8f+.2f*(float)Math.cos((time+partial)*.18) : 1;
        int bit=switch(hit.getDirection().getAxis()) {case X->1;case Y->2;case Z->4;};
        int side=hit.getDirection().getAxisDirection()==net.minecraft.core.Direction.AxisDirection.POSITIVE?bit:0;
        var boxes=shape.toAabbs();
        boolean anubis=BLOCK_OVERLAY.value("Renderer")==0;
        boolean faceOnly=anubis && BLOCK_OVERLAY.on("Face only");
        long now=System.nanoTime();
        float dt=Math.min(.1f,(now-lastFrame)*1e-9f);
        AABB goal=shape.bounds().move(pos);
        boolean snap=!anubis || !MOTION.isEnabled() || !BLOCK_OVERLAY.on("Smooth") || smoothBox==null
                || now-lastFrame>250000000L || smoothBox.getCenter().distanceToSqr(goal.getCenter())>36;
        smoothBox=snap?goal:interpolate(smoothBox,goal,1-(float)Math.exp(-BLOCK_OVERLAY.value("Smooth speed")*dt));
        if(!pos.equals(lastBlock)){progress=0;fade=0;lastBlock=pos;}
        lastFrame=now;
        fade=snap?1:fade+(1-fade)*(1-(float)Math.exp(-18*dt));
        float want=0;
        if(anubis && BLOCK_OVERLAY.on("Mining progress") && mc.gameMode!=null && mc.gameMode.isDestroying()) {
            var mining=(com.example.examplemod.mixin.MiningProgress)mc.gameMode;
            if(pos.equals(mining.lon11$pos()))want=Math.clamp(mining.lon11$progress(),0f,1f);
        }
        progress=snap?want:progress+(want-progress)*(1-(float)Math.exp(-18*dt));
        double pop=.94+.06*fade;
        double[] ax=axis(smoothBox.minX,smoothBox.maxX,goal.minX,goal.maxX,pos.getX()-goal.minX,pop);
        double[] ay=axis(smoothBox.minY,smoothBox.maxY,goal.minY,goal.maxY,pos.getY()-goal.minY,pop);
        double[] az=axis(smoothBox.minZ,smoothBox.maxZ,goal.minZ,goal.maxZ,pos.getZ()-goal.minZ,pop);
        for(int b=0;b<Math.min(24,boxes.size());b++) {
            AABB part=boxes.get(b);
            AABB bounds=new AABB(ax[0]+ax[1]*part.minX,ay[0]+ay[1]*part.minY,az[0]+az[1]*part.minZ,
                ax[0]+ax[1]*part.maxX,ay[0]+ay[1]*part.maxY,az[0]+az[1]*part.maxZ).inflate(.002);
            for(int i=0;i<8;i++) {
                shown[i]=view.project(new Vec3((i&1)==0?bounds.minX:bounds.maxX,(i&2)==0?bounds.minY:bounds.maxY,
                    (i&4)==0?bounds.minZ:bounds.maxZ),c);
                if(!shown[i])continue;
                x[i]=view.px(); y[i]=view.py();
                for(int k=1;k<=4;k*=2)if((i&k)!=0 && shown[i-k]){
                    boolean face=(i&bit)==side && k!=bit;
                    if(mode==2 || faceOnly && !face) continue;
                    float w=face && mode!=1?thickness+1:thickness;
                    if(mode==3 || anubis && BLOCK_OVERLAY.on("Glow"))c.line(x[i-k],y[i-k],x[i],y[i],w+6,alpha(accent,BLOCK_OVERLAY.value("Glow Strength")*.007f*pulse));
                    c.line(x[i-k],y[i-k],x[i],y[i],w,alpha(accent,(face?pulse:.52f*pulse)*BLOCK_OVERLAY.value("Outline Alpha")*.01f));
                }
            }
            if(anubis && !faceOnly && mode!=1) {
                for(int axis=1;axis<=4;axis*=2) {
                    int u=axis==1?2:1,v=axis==4?2:4;
                    for(int a=0;a<=axis;a+=axis) {
                        int d=a|u,e=a|v,f=d|v;
                        if(shown[a] && shown[d] && shown[e] && shown[f])
                            c.face(x[a],y[a],x[d],y[d],x[f],y[f],x[e],y[e],alpha(accent,pulse*BLOCK_OVERLAY.value("Fill Alpha")*.005f));
                    }
                }
            } else if(mode!=1){
                int a=side, u=bit==1?2:1, v=bit==4?2:4;
                int d=a|u, e=a|v, f=d|v;
                if(shown[a] && shown[d] && shown[e] && shown[f])
                    c.face(x[a],y[a],x[d],y[d],x[f],y[f],x[e],y[e],alpha(accent,pulse*BLOCK_OVERLAY.value("Fill Alpha")*.01f));
            }
        }
        if(progress>.01 && view.project(hit.getLocation(),c)){
            c.round(view.px()-34,view.py()+13,68,5,2.5f,0xc509111e);
            c.round(view.px()-34,view.py()+13,68*progress,5,2.5f,accent);
        }
        if(BLOCK_OVERLAY.on("Label") && view.project(hit.getLocation(),c)) {
            String name=c.fit(state.getBlock().getName().getString(),13,true,170);
            float w=c.measure(name,13,true)+20;
            c.round(view.px()-w/2,view.py()+22,w,25,7,0xe609111e);
            c.center(name,view.px(),view.py()+34,13,0xfff4f9ff,true);
        }
    }

    private void atmosphere(Trajectory view,Minecraft mc,Canvas c,float partial,int accent) {
        int type=ATMOSPHERIC.value("Effect");
        double t=(time+partial)*ATMOSPHERIC.value("Speed")*.0005;
        Vec3 origin=mc.player.getEyePosition(partial);
        double wind=ATMOSPHERIC.value("Wind")/100.0;
        for(int i=1;i<=ATMOSPHERIC.value("Amount");i++) {
            double x=i*17.348+wind*(t*.65+Math.sin(i+t)*1.2), z=i*9.127+wind*Math.cos(i*.6+t*.7);
            double y=i*3.41+(type==0?-t:type==1?t*1.25:type==3?-t*.7:Math.sin(t+i)*.35);
            x-=16*Math.rint((x-origin.x)/16); z-=16*Math.rint((z-origin.z)/16); y-=10*Math.rint((y-origin.y)/10);
            Vec3 point=new Vec3(x,y,z);
            double dist=point.distanceTo(origin);
            if(dist<.7 || dist>=7.8 || !view.project(point,c))continue;
            float fade=(float)Math.clamp((7.8-dist)*.38,0,1);
            int color=type==0?0xffeff7ff:type==1?0xffff9752:type==3?0xffff92bb:accent;
            if(type==3) {
                float dx=(float)Math.cos(t*2+i)*2,dy=(float)Math.sin(t*1.3+i)*2;
                c.line(view.px()-dx,view.py()-dy,view.px()+dx,view.py()+dy,2,alpha(color,fade*.9f));
                continue;
            }
            c.circle(view.px(),view.py(),2.8f,alpha(color,.14f*fade));
            c.circle(view.px(),view.py(),1.35f,alpha(color,fade*.9f));
        }
    }

    void draw(Trajectory view,Minecraft mc,Canvas c,float partial,int accent) {
        if(BLOCK_OVERLAY.isEnabled() && mc.hitResult instanceof BlockHitResult h && h.getType()==HitResult.Type.BLOCK)
            overlay(view,mc,c,h,accent,partial);
        if(ATMOSPHERIC.isEnabled())atmosphere(view,mc,c,partial,accent);
        if(TRAILS_V2.isEnabled())for(var entry:paths.entrySet()) {
            if(entry.getKey()==mc.player.getId() && TRAILS_V2.on("Hide In First Person") && mc.options.getCameraType().isFirstPerson())continue;
            var path=entry.getValue();
            var entity=mc.level.getEntity(entry.getKey());
            if(entity==null)continue;
            double height=entity.getBbHeight()*TRAILS_V2.value("Height")*.01;
            int mode=TRAILS_V2.value("Mode");
            boolean valid=false;
            float px=0,py=0,bx=0,by=0;
            int j=0;
            for(Vec3 point:path) {
                boolean base=mode!=1 || view.project(point,c);
                float x0=view.px(),y0=view.py();
                boolean projected=base && view.project(point.add(0,height,0),c);
                float progress=(++j)/(float)path.size();
                float fade=1-(1-progress)*TRAILS_V2.value("Fade")*.01f;
                if(valid && projected && Math.abs(px-view.px())+Math.abs(py-view.py())>.1f) {
                    int color=switch(TRAILS_V2.value("Color Mode")) {
                        case 1 -> java.awt.Color.HSBtoRGB(progress*.7f+(MOTION.isEnabled()?(time+partial)*.005f:0),.7f,1);
                        case 2 -> java.awt.Color.HSBtoRGB(TRAILS_V2.value("Hue")/360f,.7f,1);
                        default -> accent;
                    };
                    int w=TRAILS_V2.value("Width");
                    if(mode==1)c.face(px,py,bx,by,x0,y0,view.px(),view.py(),alpha(color,fade*.28f));
                    if(TRAILS_V2.on("Glow"))c.rotated(com.example.examplemod.client.render.Icon.BLOOM,px,py,w*5,0,alpha(color,fade*.5f));
                    if(mode==2)c.circle(px,py,w*.7f,alpha(color,fade));
                    else c.line(px,py,view.px(),view.py(),w,alpha(color,fade));
                }
                valid=projected;px=view.px();py=view.py();bx=x0;by=y0;
            }
        }
        for(var mark:markers)if(view.project(Vec3.atCenterOf(mark.pos),c)) {
            if(!mark.label.isEmpty() && FINDER.isEnabled()) {
                float mx=view.px(),my=view.py();
                if(FINDER.on("Tracers"))c.line(c.width/2f,c.height/2f,mx,my,1,alpha(mark.color,.7f));
                if(FINDER.on("Beam") && view.project(Vec3.atCenterOf(mark.pos).add(0,FINDER.value("Beam Height"),0),c))
                    c.line(mx,my,view.px(),view.py(),3,alpha(mark.color,.6f));
                if(!view.project(Vec3.atCenterOf(mark.pos),c))continue;
            }
            if(!mark.label.isEmpty() && FINDER.isEnabled() && FINDER.on("Labels")) {
                float w=c.measure(mark.label,12,true)+16;
                c.round(view.px()-w/2,view.py()-29,w,21,6,0xdc0a121e);
                c.center(mark.label,view.px(),view.py()-19,12,0xffe8f6ff,true);
            }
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
