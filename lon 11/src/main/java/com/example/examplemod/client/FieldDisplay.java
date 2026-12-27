package com.example.examplemod.client;

import autismclient.util.AutismScaffoldPlaceRenderer;
import com.example.examplemod.client.render.Canvas;
import com.example.examplemod.mixin.MiningProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Canvas.alpha;

/** Tick-bounded world samples. All projected marks share Lon's projection and UI batch. */
public final class FieldDisplay {
    private record Sound(Vec3 position,String label,long start){}
    private record Crack(BlockPos pos,int stage,long at){}
    private final Map<Integer,Crack> cracks=new LinkedHashMap<>();
    private final ArrayDeque<Sound> sounds=new ArrayDeque<>();
    private final ArrayList<BlockPos> dark=new ArrayList<>();
    private final ArrayList<BlockPos> ripe=new ArrayList<>();
    private int overhead;
    private final ArrayList<Mob> mobs=new ArrayList<>();
    private final long[] age=new long[1];
    private BlockPos first,last;
    private Vec3 threat;
    private int arrival;
    String block="",material="",portal="";

    void clear(){
        cracks.clear();sounds.clear();dark.clear();mobs.clear();ripe.clear();overhead=0;
        first=last=null;threat=null;block=material=portal="";
    }

    void measure(Minecraft mc){
        var lon=ExampleModClient.instance;
        if(mc.player.isShiftKeyDown()){first=last=null;lon.notice("Ruler cleared");return;}
        if(!(mc.hitResult instanceof BlockHitResult h)||h.getType()!=HitResult.Type.BLOCK){lon.notice("Aim at a block");return;}
        var pos=h.getBlockPos();
        if(first==null||last!=null){first=pos.immutable();last=null;lon.notice("Start  ·  "+first.toShortString());}
        else{last=pos.immutable();lon.notice(dimensions());}
    }
    private String dimensions(){
        long x=Math.abs(first.getX()-last.getX())+1L,y=Math.abs(first.getY()-last.getY())+1L,z=Math.abs(first.getZ()-last.getZ())+1L;
        return x+" × "+y+" × "+z+"   ·   "+x*y*z+" blocks";
    }
    public void sound(ClientboundSoundPacket packet){
        if(!SOUND_RADAR.isEnabled())return;
        var p=Minecraft.getInstance().player;
        if(p==null)return;
        Vec3 at=new Vec3(packet.getX(),packet.getY(),packet.getZ());
        if(at.distanceToSqr(p.position())>Math.pow(SOUND_RADAR.value("Range"),2))return;
        String id=packet.getSound().value().location().getPath();
        int mode=SOUND_RADAR.value("Sounds");
        if(mode==0 && !(id.contains("hurt")||id.contains("attack")||id.contains("explode")
                ||id.contains("shoot")||id.contains("shield")||id.contains("totem")))return;
        if(mode==1 && !id.endsWith(".step"))return;
        String label=id.substring(id.lastIndexOf('.')+1).replace('_',' ');
        long now=System.nanoTime();
        sounds.removeIf(s->s.label.equals(label)&&at.distanceToSqr(s.position)<2);
        if(sounds.size()>=10)sounds.removeFirst();
        sounds.addLast(new Sound(at,label,now));
    }
    public void breaking(ClientboundBlockDestructionPacket packet){
        if(!BREAK_MARKS.isEnabled())return;
        int id=packet.getId(),stage=packet.getProgress();
        if(stage<0||stage>9){cracks.remove(id);return;}
        if(cracks.size()>=48&&!cracks.containsKey(id))cracks.remove(cracks.keySet().iterator().next());
        cracks.put(id,new Crack(packet.getPos().immutable(),stage,System.nanoTime()));
    }

    void tick(Minecraft mc){
        var p=mc.player;
        if(p==null||mc.level==null)return;
        int t=p.tickCount;
        if(!CROPS.isEnabled())ripe.clear();
        else if(t%10==0){
            ripe.clear();
            int radius=CROPS.value("Radius");
            BlockPos center=p.blockPosition();
            for(var pos:BlockPos.betweenClosed(center.offset(-radius,-1,-radius),center.offset(radius,1,radius))){
                if(!mc.level.hasChunkAt(pos))continue;
                var state=mc.level.getBlockState(pos);
                if(state.getBlock() instanceof net.minecraft.world.level.block.CropBlock plant && plant.isMaxAge(state))
                    ripe.add(pos.immutable());
            }
        }
        overhead=0;
        if(FALLING_ALERT.isEnabled()){
            var area=p.getBoundingBox().inflate(.45,0,.45).expandTowards(0,FALLING_ALERT.value("Height"),0);
            for(var b:mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class,area)){
                if(b.getY()<=p.getY() || b.getDeltaMovement().y>=0)continue;
                int d=(int)Math.ceil(b.getY()-p.getY());
                if(overhead==0||d<overhead)overhead=d;
            }
        }
        if(!RULER.isEnabled())first=last=null;
        if(!BREAK_MARKS.isEnabled())cracks.clear();
        else cracks.values().removeIf(b->System.nanoTime()-b.at>2_500_000_000L || mc.level.getBlockState(b.pos).isAir());
        if(!SOUND_RADAR.isEnabled())sounds.clear();
        else while(!sounds.isEmpty()&&System.nanoTime()-sounds.peekFirst().start>SOUND_RADAR.value("Duration")*1_000_000_000L)sounds.removeFirst();
        if(!LIGHT_GRID.isEnabled())dark.clear();
        else if(t%8==0){
            dark.clear();
            int r=LIGHT_GRID.value("Radius");
            BlockPos center=p.blockPosition();
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if(x*x+z*z>r*r)continue;
                for(int y=1;y>=-1;y--){
                    BlockPos pos=center.offset(x,y,z);
                    if(Toolbelt.dark(mc,pos,LIGHT_GRID.value("Max light"),LIGHT_GRID.on("Check sky"))){
                        dark.add(pos);break;
                    }
                }
            }
        }
        if(!MOB_RADAR.isEnabled())mobs.clear();
        else if(t%5==0){
            mobs.clear();
            int mode=MOB_RADAR.value("Type"),r=MOB_RADAR.value("Range");
            for(var m:mc.level.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(r))){
                if(!m.isAlive() || m.isInvisibleTo(p) || m.distanceToSqr(p)>r*r)continue;
                if(mode==0 && !(m instanceof Monster)||mode==1 && !(m instanceof Animal))continue;
                if(MOB_RADAR.on("Visible only")&&!p.hasLineOfSight(m))continue;
                mobs.add(m);
            }
            mobs.sort(Comparator.comparingDouble(m->m.distanceToSqr(p)));
            if(mobs.size()>24)mobs.subList(24,mobs.size()).clear();
        }
        threat=null;
        if(PROJECTILES.isEnabled())predict(mc);
        if(BLOCK_INFO.isEnabled()){
            block="";
            if(mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK){
                var pos=hit.getBlockPos();
                var state=mc.level.getBlockState(pos);
                var b=state.getBlock();
                float hardness=state.getDestroySpeed(mc.level,pos);
                String name=BLOCK_INFO.on("Registry ID")?BuiltInRegistries.BLOCK.getKey(b).toString():b.getName().getString();
                block=name+"  ·  "+(hardness<0?"Unbreakable":hardness+"  ·  "+(p.hasCorrectToolForDrops(state)?"Harvestable":"Wrong tool"));
            }
        }
        if(MATERIALS.isEnabled() && t%4==0){
            var held=p.getMainHandItem();
            material="";
            if(held.getItem() instanceof BlockItem){
                int count=0;
                for(int i=0;i<36;i++){
                    var s=p.getInventory().getItem(i);
                    if(s.is(held.getItem()))count+=s.getCount();
                }
                if(p.getOffhandItem().is(held.getItem()))count+=p.getOffhandItem().getCount();
                int max=held.getMaxStackSize();
                material=count+" × "+held.getHoverName().getString()+"  ·  "+count/max+" stacks + "+count%max;
            }
        }
        if(PORTAL_COORDS.isEnabled()){
            boolean nether=mc.level.dimension()==Level.NETHER;
            double ratio=nether?8:.125;
            portal=nether||mc.level.dimension()==Level.OVERWORLD
                ?(nether?"Overworld":"Nether")+"  ·  "+Mth.floor(p.getX()*ratio)+" / "+Mth.floor(p.getZ()*ratio):"";
        }
    }

    private void predict(Minecraft mc){
        var p=mc.player;
        int horizon=PROJECTILES.value("Look ahead");
        arrival=horizon+1;
        var box=p.getBoundingBox().inflate(PROJECTILES.value("Margin")*.1);
        for(var arrow:mc.level.getEntitiesOfClass(AbstractArrow.class,p.getBoundingBox().inflate(36))){
            Vec3 v=arrow.getDeltaMovement(),a=arrow.position();
            if(arrow.getOwner()==p||v.lengthSqr()<.01||v.dot(p.getEyePosition().subtract(a))<=0)continue;
            for(int i=1;i<=horizon&&i<arrival;i++){
                Vec3 b=a.add(v);
                var collision=box.move(p.getDeltaMovement().scale(i)).clip(a,b);
                if(collision.isPresent()){
                    var ray=mc.level.clip(new net.minecraft.world.level.ClipContext(arrow.position(),collision.get(),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,arrow));
                    if(ray.getType()==HitResult.Type.MISS){threat=arrow.position();arrival=i;}
                    break;
                }
                a=b;v=v.scale(arrow.isInWater()?.6:.99).add(0,-.05,0);
            }
        }
    }

    boolean projects(){
        return !mobs.isEmpty()||!dark.isEmpty()||!ripe.isEmpty()||overhead>0||!sounds.isEmpty()||!cracks.isEmpty()||threat!=null
            || first!=null || CHUNKS.isEnabled() || BREAK_MARKS.isEnabled() || Bridge.active();
    }
    private static void label(Canvas c,float x,float y,String text,int color){
        float w=c.measure(text,12,true)+16;
        c.round(x-w/2,y-10,w,20,6,0xd4091423);
        c.center(text,x,y,12,color,true);
    }
    private static void segment(Trajectory view,Canvas c,Vec3 a,Vec3 b,int tint,float width){
        if(!view.project(a,c))return;
        float ax=view.px(),ay=view.py();
        if(view.project(b,c))c.line(ax,ay,view.px(),view.py(),width,tint);
    }
    private static void box(Trajectory view,Canvas c,AABB bounds,int tint,float width){
        Vec3[] v=new Vec3[8];
        for(int i=0;i<8;i++)v[i]=new Vec3((i&1)==0?bounds.minX:bounds.maxX,(i&2)==0?bounds.minY:bounds.maxY,(i&4)==0?bounds.minZ:bounds.maxZ);
        for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0)segment(view,c,v[i],v[i|bit],tint,width);
    }
    private static void direction(Minecraft mc,Canvas c,Vec3 at,String text,int color,float radius){
        Vec3 d=at.subtract(mc.player.position());
        double angle=Math.atan2(-d.x,d.z)-Math.toRadians(mc.gameRenderer.getMainCamera().yRot());
        float x=c.width*.5f+(float)Math.sin(angle)*radius,y=c.height*.5f-(float)Math.cos(angle)*radius*.72f;
        label(c,x,y,text,color);
    }
    private static void crack(Trajectory view,Canvas c,BlockPos pos,float stage,String name,int tint){
        if(!view.project(Vec3.atCenterOf(pos),c))return;
        float x=view.px(),y=view.py()-25;
        if(!name.isEmpty())label(c,x,y-12,name,tint);
        c.round(x-34,y,68,6,3,0xce08111c);
        c.round(x-33,y+1,66*Mth.clamp(stage,0,1),4,2,tint);
    }
    void draw(Trajectory view,Minecraft mc,Canvas c,float partial,int accent){
        var p=mc.player;
        if(Bridge.active() && AUTISM_SCAFFOLD.on("Place animation")){
            BlockPos pos=AutismScaffoldPlaceRenderer.newest(age);
            if(pos!=null && age[0]<420_000_000L){
                float f=age[0]/420_000_000f;
                box(view,c,new AABB(pos).inflate(.012+.08*f*f),alpha(accent,1-f*f),2.4f-f);
            }
        }
        if(overhead>0)label(c,c.width*.5f,c.height*.5f-94,"Falling block  ·  "+overhead+" m",0xffffa463);
        for(var pos:ripe){
            if(view.project(Vec3.atBottomCenterOf(pos).add(0,1,0),c)){
                c.circle(view.px(),view.py(),3.8f,0xbc0a2030);
                c.circle(view.px(),view.py(),2.4f,0xff71f8a3);
            }
        }
        for(var pos:dark){
            Vec3 a=Vec3.atBottomCenterOf(pos).add(0,.035,0);
            segment(view,c,a.add(-.24,0,-.24),a.add(.24,0,.24),0xcaff7968,1.5f);
            segment(view,c,a.add(.24,0,-.24),a.add(-.24,0,.24),0xcaff7968,1.5f);
        }
        if(CHUNKS.isEnabled()){
            int x=p.getBlockX()&~15,z=p.getBlockZ()&~15;
            double y=p.getY()+.04;
            for(int side=0;side<=16;side+=16){
                for(int n=0;n<16;n++){
                    Vec3 a=new Vec3(x+n,y,z+side),b=new Vec3(x+side,y,z+n);
                    segment(view,c,a,a.add(1,0,0),accent,1.7f);
                    segment(view,c,b,b.add(0,0,1),accent,1.7f);
                }
                if(CHUNKS.on("Posts"))for(int end=0;end<=16;end+=16){
                    Vec3 corner=new Vec3(x+side,y,z+end);
                    for(int i=0;i<6;i++)segment(view,c,corner.add(0,i,0),corner.add(0,i+1,0),accent,1.5f);
                }
            }
        }
        if(first!=null && RULER.on("Draw box")){
            BlockPos end=last==null?first:last;
            box(view,c,new AABB(first).minmax(new AABB(end)).inflate(.008),accent,1.8f);
            if(view.project(Vec3.atCenterOf(end),c))label(c,view.px(),view.py()-23,last==null?"Start":dimensions(),accent);
        }
        for(Mob m:mobs){
            if(m.isRemoved()||!m.isAlive()||!view.project(m.getEyePosition(partial).add(0,.46,0),c))continue;
            String s=c.fit(m.getName().getString(),12,true,108)+" · "+Math.round(p.distanceTo(m))+"m";
            if(MOB_RADAR.on("Health"))s+=" · "+(int)Math.ceil(m.getHealth())+" HP";
            label(c,view.px(),view.py(),s,m instanceof Monster?0xffff9e90:0xff8de7bb);
        }
        if(BREAK_MARKS.isEnabled()){
            if(mc.gameMode!=null&&mc.gameMode.isDestroying()){
                MiningProgress m=(MiningProgress)mc.gameMode;
                crack(view,c,m.lon11$pos(),m.lon11$progress(),"",accent);
            }
            for(var entry:cracks.entrySet()){
                var b=entry.getValue();
                if(!b.pos.closerThan(p.blockPosition(),BREAK_MARKS.value("Range")))continue;
                var e=mc.level.getEntity(entry.getKey());
                crack(view,c,b.pos,(b.stage+1)*.1f,e==null||!BREAK_MARKS.on("Name")?"":e.getName().getString(),0xffff9768);
            }
        }
        for(Sound s:sounds){
            int d=(int)Math.round(p.position().distanceTo(s.position));
            float remaining=1-(System.nanoTime()-s.start)/(SOUND_RADAR.value("Duration")*1e9f);
            direction(mc,c,s.position,s.label+" · "+d+"m",alpha(accent,Mth.clamp(remaining*3,0,1)),106+Math.min(90,d*3));
        }
        if(threat!=null)direction(mc,c,threat,"Incoming · "+arrival+"t",0xffff8776,78);
    }
}
