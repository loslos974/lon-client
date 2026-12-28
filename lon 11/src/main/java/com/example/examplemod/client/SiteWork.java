package com.example.examplemod.client;

import com.example.examplemod.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;

import java.util.ArrayList;
import java.util.Comparator;
import static com.example.examplemod.client.module.ModuleManager.*;

/** A single bounded work area per hold. The selected tool or block stays in the player's hands. */
public final class SiteWork {
    private final ArrayList<BlockPos> cells=new ArrayList<>();
    private Module job;
    private BlockPos mining;
    private Block original;
    private Item held;
    private int slot, due, count;
    private int bridgeY=Integer.MIN_VALUE;
    private boolean finished;
    public boolean mining(){return mining!=null;}

    public void reset(Minecraft mc) {
        if (mining!=null && mc.player!=null && mc.gameMode!=null)mc.gameMode.stopDestroyBlock();
        cells.clear(); job=null; mining=null; original=null; held=null; finished=false; count=due=0;
    }

    private void complete(String message) {
        finished=true;
        ExampleModClient.instance.notice(message);
    }

    private void plan(Minecraft mc,Module next) {
        job=next;
        var p=mc.player;
        held=p.getMainHandItem().getItem();
        slot=p.getInventory().getSelectedSlot();
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK) {
            complete("Aim at a block and hold the bind again"); return;
        }
        BlockPos start=hit.getBlockPos();
        original=mc.level.getBlockState(start).getBlock();
        Direction face=hit.getDirection();
        Direction forward=p.getDirection();
        if(next==VEIN) {
            var state=mc.level.getBlockState(start);
            String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(original).getPath();
            if(VEIN.on("Ores only") && !id.endsWith("_ore") && !id.equals("ancient_debris")){
                complete("Select an ore vein");return;
            }
            if(!p.hasCorrectToolForDrops(state)){complete("Use a suitable mining tool");return;}
            // Bounded flood fill. The normal mining loop still requires a clear ray for every block.
            var visited=new java.util.HashSet<BlockPos>();
            int limit=VEIN.value("Limit");
            visited.add(start);
            cells.add(start);
            for(int i=0;i<cells.size() && cells.size()<limit;i++){
                BlockPos from=cells.get(i);
                for(BlockPos cursor:BlockPos.betweenClosed(from.offset(-1,-1,-1),from.offset(1,1,1))){
                    BlockPos pos=cursor.immutable();
                    if(!VEIN.on("Diagonals") && from.distManhattan(pos)!=1)continue;
                    if(!visited.add(pos)||!mc.level.hasChunkAt(pos)||!p.isWithinBlockInteractionRange(pos,0))continue;
                    if(mc.level.getBlockState(pos).is(original))cells.add(pos);
                    if(cells.size()>=limit)break;
                }
            }
        } else if(next==BED_DEFEND){
            var bed=mc.level.getBlockState(start);
            if(!(original instanceof net.minecraft.world.level.block.BedBlock) || !(held instanceof BlockItem block)
                    || !block.getBlock().defaultBlockState().isCollisionShapeFullBlock(mc.level,start)){
                complete("Hold a solid block and aim at a bed");return;
            }
            Direction dir=bed.getValue(net.minecraft.world.level.block.BedBlock.FACING);
            if(bed.getValue(net.minecraft.world.level.block.BedBlock.PART)==net.minecraft.world.level.block.state.properties.BedPart.HEAD)
                dir=dir.getOpposite();
            BlockPos other=start.relative(dir);
            if(!mc.level.getBlockState(other).is(original)){complete("Bed incomplete");return;}
            int layers=BED_DEFEND.value("Layers");
            var seen=new java.util.LinkedHashSet<BlockPos>();
            for(int layer=1;layer<=layers;layer++){
                for(int y=0;y<=layer;y++)for(BlockPos half:java.util.List.of(start,other)){
                    for(int a=-layer;a<=layer;a++)for(int b=-layer;b<=layer;b++){
                        BlockPos pos=half.offset(a,y,b);
                        if(Math.min(pos.distManhattan(start),pos.distManhattan(other))==layer)seen.add(pos);
                    }
                }
            }
            cells.addAll(seen);
        } else if(next==AREA) {
            int w=AREA.value("Width")/2,h=AREA.value("Height")/2;
            boolean flat=face.getAxis().isVertical();
            Direction across=(flat?forward:face).getClockWise();
            for(int z=-h;z<=h;z++)for(int x=-w;x<=w;x++)
                cells.add(start.relative(across,x).relative(flat?forward:Direction.UP,z));
            BlockPos origin=start;
            cells.sort(Comparator.comparingDouble(v->v.distSqr(origin)));
        } else {
            if(!(held instanceof BlockItem)) {complete("Hold a block to build");return;}
            if(!mc.level.getBlockState(start).canBeReplaced()) start=start.relative(face);
            int shape=BUILDER.value("Shape");
            Direction across=shape==0?forward:forward.getClockWise();
            for(int y=0;y<(shape==0?1:BUILDER.value("Size"));y++)
                for(int x=0;x<BUILDER.value("Length");x++)
                    cells.add(start.relative(across,x).relative(shape==2?Direction.UP:forward,y));
        }
    }

    private static BlockHitResult ray(Minecraft mc,Vec3 point) {
        var eye=mc.player.getEyePosition();
        return mc.level.clip(new ClipContext(eye,point,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
    }

    static boolean place(Minecraft mc,BlockPos cell) {
        var p=mc.player;
        if(!(p.getMainHandItem().getItem() instanceof BlockItem item) || !mc.level.hasChunkAt(cell)
                || !mc.level.getWorldBorder().isWithinBounds(cell) || !mc.level.getBlockState(cell).canBeReplaced()
                || p.getBoundingBox().intersects(new AABB(cell)) && !item.getBlock().defaultBlockState().getCollisionShape(mc.level,cell).isEmpty())return false;
        for(Direction face:Direction.values()) {
            var support=cell.relative(face.getOpposite());
            var state=mc.level.getBlockState(support);
            boolean bed=state.getBlock() instanceof net.minecraft.world.level.block.BedBlock && p.isShiftKeyDown() && BED_DEFEND.isActive();
            boolean farm=state.is(net.minecraft.world.level.block.Blocks.FARMLAND) && face==Direction.UP && HARVEST.isActive();
            if(!p.isWithinBlockInteractionRange(support,0))continue;
            if(!bed && !farm && (!state.isFaceSturdy(mc.level,support,face) || state.hasBlockEntity()
                    || state.getBlock() instanceof net.minecraft.world.level.block.BedBlock))continue;
            Vec3 point=Vec3.atCenterOf(support).add(face.getStepX()*.499,face.getStepY()*.499,face.getStepZ()*.499);
            var seen=ray(mc,bed||farm?Vec3.atCenterOf(support):point);
            if(seen.getType()!=HitResult.Type.BLOCK || !seen.getBlockPos().equals(support) || seen.getDirection()!=face)continue;
            if(mc.gameMode.useItemOn(p,InteractionHand.MAIN_HAND,seen).consumesAction()) {
                p.swing(InteractionHand.MAIN_HAND);
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean scaffold(Minecraft mc) {
        var p=mc.player;
        if(AUTO_BRIDGE.isActive()) {
            if(p.tickCount<due || p.isPassenger() || !(p.getMainHandItem().getItem() instanceof BlockItem)) return false;
            Vec3 motion=p.getDeltaMovement().multiply(1,0,1);
            boolean tower=motion.lengthSqr()<.001 && AUTO_BRIDGE.on("Tower") && mc.options.keyJump.isDown();
            int mode=AUTO_BRIDGE.value("Mode");
            if(!tower && (motion.lengthSqr()<.0001 || mode!=2 && !p.onGround()))return false;
            double lead=tower?0:mode==1?1.19:mode==2?.95:.72;
            var edge=BlockPos.containing(p.position().add(motion.normalize().scale(lead))).below();
            if(p.onGround() || tower || bridgeY==Integer.MIN_VALUE)bridgeY=p.getBlockY()-1;
            if(!tower && mode==2 && !p.onGround())edge=new BlockPos(edge.getX(),bridgeY,edge.getZ());
            if(!place(mc,edge) && (tower || !place(mc,new BlockPos(p.getBlockX(),edge.getY(),p.getBlockZ()))))return false;
            due=p.tickCount+AUTO_BRIDGE.value("Delay");
            return true;
        }
        bridgeY=Integer.MIN_VALUE;
        if(!SCAFFOLD.isEnabled() || p.tickCount<due || !p.onGround() || p.isPassenger()
                || SCAFFOLD.on("Only sneaking") && !p.isShiftKeyDown() || !(p.getMainHandItem().getItem() instanceof BlockItem))return false;
        Vec3 v=p.getDeltaMovement().multiply(1,0,1);
        if(v.lengthSqr()<.00001)return false;
        var edge=BlockPos.containing(p.position().add(v.normalize().scale(.74))).below();
        if(!place(mc,edge))return false;
        due=p.tickCount+SCAFFOLD.value("Delay");
        return true;
    }

    boolean tick(Minecraft mc,boolean free) {
        Module next=VEIN.isActive()?VEIN:BED_DEFEND.isActive()?BED_DEFEND:AREA.isActive()?AREA:BUILDER.isActive()?BUILDER:null;
        if(next!=job || !free || mc.options.keyAttack.isDown()) {
            reset(mc);
            if(!free || mc.options.keyAttack.isDown())return false;
        }
        if(next==null)return scaffold(mc);
        var p=mc.player;
        if(job==null)plan(mc,next);
        if(finished)return false;
        if(held!=p.getMainHandItem().getItem() || slot!=p.getInventory().getSelectedSlot()) {
            if(mining!=null) mc.gameMode.stopDestroyBlock();
            mining=null;complete("Stopped · selection changed");return true;
        }
        if(p.tickCount<due)return true;
        if(job==BUILDER || job==BED_DEFEND) {
            for(var it=cells.iterator();it.hasNext();) {
                BlockPos cell=it.next();
                if(!mc.level.hasChunkAt(cell) || !mc.level.getBlockState(cell).canBeReplaced()) {it.remove();continue;}
                if(place(mc,cell)) {
                    it.remove(); count++; due=p.tickCount+job.value("Delay");return true;
                }
            }
        } else {
            for(var it=cells.iterator();it.hasNext();) {
                var cell=it.next();
                var state=mc.level.getBlockState(cell);
                if(!mc.level.hasChunkAt(cell) || !p.isWithinBlockInteractionRange(cell,0) || state.isAir()
                        || state.hasBlockEntity() || state.getDestroySpeed(mc.level,cell)<0
                        || (job==VEIN || AREA.on("Match block")) && !state.is(original) || cell.equals(p.blockPosition().below())) {
                    if(cell.equals(mining)){mining=null;if(state.isAir())count++;}
                    it.remove();continue;
                }
                var hit=ray(mc,Vec3.atCenterOf(cell));
                if(hit.getType()!=HitResult.Type.BLOCK || !hit.getBlockPos().equals(cell))continue;
                if(!cell.equals(mining)) {
                    if(mining!=null)mc.gameMode.stopDestroyBlock();
                    if(!mc.gameMode.startDestroyBlock(cell,hit.getDirection())) {it.remove();mining=null;continue;}
                    mining=cell;
                } else mc.gameMode.continueDestroyBlock(cell,hit.getDirection());
                p.swing(InteractionHand.MAIN_HAND);
                return true;
            }
            if(mining!=null)mc.gameMode.stopDestroyBlock();
            mining=null;
        }
        complete(job.name+" · "+count+" done · "+cells.size()+" out of reach");
        return true;
    }
}
