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
        if(next==AREA) {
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

    private static boolean place(Minecraft mc,BlockPos cell) {
        var p=mc.player;
        if(!(p.getMainHandItem().getItem() instanceof BlockItem) || !mc.level.hasChunkAt(cell)
                || !mc.level.getWorldBorder().isWithinBounds(cell) || !mc.level.getBlockState(cell).canBeReplaced()
                || p.getBoundingBox().intersects(new AABB(cell)))return false;
        for(Direction face:Direction.values()) {
            var support=cell.relative(face.getOpposite());
            var state=mc.level.getBlockState(support);
            if(!state.isFaceSturdy(mc.level,support,face) || state.hasBlockEntity() || !p.isWithinBlockInteractionRange(support,0))continue;
            Vec3 point=Vec3.atCenterOf(support).add(face.getStepX()*.499,face.getStepY()*.499,face.getStepZ()*.499);
            var seen=ray(mc,point);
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
        Module next=AREA.isActive()?AREA:BUILDER.isActive()?BUILDER:null;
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
        if(job==BUILDER) {
            for(var it=cells.iterator();it.hasNext();) {
                BlockPos cell=it.next();
                if(!mc.level.hasChunkAt(cell) || !mc.level.getBlockState(cell).canBeReplaced()) {it.remove();continue;}
                if(place(mc,cell)) {
                    it.remove(); count++; due=p.tickCount+BUILDER.value("Delay");return true;
                }
            }
        } else {
            for(var it=cells.iterator();it.hasNext();) {
                var cell=it.next();
                var state=mc.level.getBlockState(cell);
                if(!mc.level.hasChunkAt(cell) || !p.isWithinBlockInteractionRange(cell,0) || state.isAir()
                        || state.hasBlockEntity() || state.getDestroySpeed(mc.level,cell)<0
                        || AREA.on("Match block") && !state.is(original) || cell.equals(p.blockPosition().below())) {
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
