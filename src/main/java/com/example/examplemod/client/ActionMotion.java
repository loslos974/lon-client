package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import com.example.examplemod.mixin.SchematicBlockItemInvoker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import static com.example.examplemod.client.ClientStudio.FX;

/** Local visual effects. Sample movement and placement targets once per tick. */
public final class ActionMotion {
    private ActionMotion() {}
    private static LocalPlayer owner;
    private static boolean grounded;
    private static float previousY, currentY, stride, impact, fallSpeed;
    private static int landed, jumped;
    private static long hitAt, hurtAt, popAt, previewAt;
    private static long releaseAt;
    private static InteractionHand releaseHand;
    private static double bearing;
    private static final ArrayDeque<Pulse> pulses = new ArrayDeque<>();
    private record Pulse(BlockPos pos, long born) {}
    private static BlockPos preview;

    static void reset() {
        owner = null;
        previousY = currentY = stride = fallSpeed = impact = 0;
        jumped = landed = -100;
        hitAt = hurtAt = popAt = 0;
        releaseHand = null;
        preview = null;
        pulses.clear();
    }

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (!FX.isEnabled() || !ClientPreferences.animationsEnabled()) {
            if (owner!=null) reset();
            return;
        }
        if (owner != p) {
            reset();
            owner = p;
            grounded = p.onGround();
        }
        BlockPos target = FX.placement.index()==2 && !ModuleManager.SCAFFOLD.isEnabled() ? target(mc,p) : null;
        if (!java.util.Objects.equals(preview,target)) {
            preview = target;
            previewAt = System.nanoTime();
        }
        if (!FX.active(FX.placement)) pulses.clear();
        if (!FX.active(FX.movement) || p.isPassenger() || p.isInWater() || p.isFallFlying() || p.getAbilities().flying) {
            previousY = currentY = stride = fallSpeed = 0;
            jumped = landed = -100;
            grounded = p.onGround();
            return;
        }
        int t = p.tickCount;
        var velocity = p.getDeltaMovement();
        if (grounded && mc.options.keyJump.isDown() && t-jumped>6) jumped = t;
        if (grounded && !p.onGround() && velocity.y>.1 && t-jumped>3) jumped = t;
        if (!grounded && p.onGround()) {
            impact = Math.min(1,fallSpeed*1.9f);
            landed = t;
        }
        grounded = p.onGround();
        fallSpeed = grounded ? 0 : Math.max(fallSpeed,(float)-velocity.y);
        float run = grounded && p.isSprinting() ? (float)Math.min(1,velocity.horizontalDistance()*4) : 0;
        stride = GuiMotion.damp(stride,run,.05f,.095f);
        previousY = currentY;
        currentY = stride*.012f*(float)Math.sin(t*.94)
            + .047f*impact*wave((t-landed)/7f) + .021f*wave((t-jumped+1)/6f);
    }

    private static float wave(float t) {
        if (t<=0 || t>=1) return 0;
        return (float)(Math.sin(t*Math.PI*2)*(1-t)*(1-t)*1.6);
    }

    public static float bob(Camera camera,float partial) {
        if (!FX.active(FX.movement) || owner==null || camera.entity()!=owner || camera.isDetached()
            || camera.isPanoramicMode() || !ClientPreferences.animationsEnabled()) return 0;
        return (previousY+(currentY-previousY)*partial)*FX.movement.index();
    }

    public static void release(net.minecraft.world.entity.player.Player player) {
        if (!FX.active(FX.recoil) || player!=owner || player.getTicksUsingItem()<3) return;
        var item = player.getUseItem();
        if (item.is(Items.BOW) || item.is(Items.TRIDENT)) {
            releaseAt = System.nanoTime();
            releaseHand = player.getUsedItemHand();
        }
    }

    public static void recoil(PoseStack pose, InteractionHand hand, ItemStack item, boolean left, float swing) {
        if (!FX.active(FX.recoil) || !ClientPreferences.animationsEnabled()) return;
        if (releaseHand==hand) {
            float age = (System.nanoTime()-releaseAt)/210000000f;
            if (age>=1) releaseHand=null;
            else {
                float kick = wave(age)*FX.recoil.index();
                pose.translate(0,.016f*kick,.072f*kick);
                pose.mulPose(Axis.XP.rotationDegrees(-4*kick));
            }
        }
        if (swing<=0 || swing>=1) return;
        float k = (float)Math.pow(Math.sin(Math.PI*swing),2)*FX.recoil.index();
        float side = left ? -1 : 1;
        if (item.is(ItemTags.SWORDS)) {
            pose.translate(-side*.026f*k,0,.038f*k);
            pose.mulPose(Axis.ZP.rotationDegrees(side*5*k));
        } else if (item.is(ItemTags.AXES)) {
            pose.translate(0,-.034f*k,.06f*k);
            pose.mulPose(Axis.XP.rotationDegrees(7*k));
        } else if (item.is(Items.END_CRYSTAL)) {
            pose.translate(0,.035f*k,-.052f*k);
            pose.mulPose(Axis.YP.rotationDegrees(side*4*k));
        } else if (item.is(Items.ENDER_PEARL) || item.is(Items.SNOWBALL) || item.is(Items.EGG)
            || item.is(Items.BOW) || item.is(Items.CROSSBOW) || item.is(Items.TRIDENT)) {
            pose.translate(0,.016f*k,.072f*k);
            pose.mulPose(Axis.XP.rotationDegrees(-4*k));
        }
    }

    public static void damage(ClientboundDamageEventPacket event) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p==null || mc.level==null || !FX.isEnabled()) return;
        var source = event.getSource(mc.level);
        if (event.entityId()!=p.getId()) {
            if (FX.active(FX.hits) && source.getEntity()==p) hitAt = System.nanoTime();
            return;
        }
        if (!FX.active(FX.danger)) return;
        Vec3 from = source.getSourcePosition();
        if (from==null && source.getEntity()!=null) from = source.getEntity().position();
        if (from==null || from.subtract(p.position()).horizontalDistanceSqr()<.001) return;
        bearing = Math.atan2(p.getX()-from.x,from.z-p.getZ());
        hurtAt = System.nanoTime();
    }

    public static void totem() {
        if (FX.active(FX.burst)) popAt = System.nanoTime();
    }

    static void hud(GuiGraphicsExtractor g) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (!FX.isEnabled() || p==null || p.isDeadOrDying() || !ClientPreferences.animationsEnabled()) return;
        long now = System.nanoTime();
        int w = g.guiWidth(), h = g.guiHeight();
        if (FX.active(FX.danger)) {
            boolean fire = p.isOnFire() || p.isInLava();
            double phase = (now%900000000L)/900000000d;
            float beat = (float)(Math.exp(-320*Math.pow(phase-.18,2))+.6*Math.exp(-420*Math.pow(phase-.38,2)));
            float low = Math.clamp(1-(p.getHealth()+p.getAbsorptionAmount())/(p.getMaxHealth()*.35f),0,1);
            float alpha = fire ? 56+15*beat : low*(38+54*beat);
            for (int i=0;i<18 && alpha>1;i++) {
                int color = ((int)(alpha*(1-i/18f)*(1-i/18f))<<24) | (fire ? 0xff781f : 0xfb2754);
                g.fill(i,i,w-i,i+1,color);
                g.fill(i,h-1-i,w-i,h-i,color);
                g.fill(i,i+1,i+1,h-i-1,color);
                g.fill(w-1-i,i+1,w-i,h-i-1,color);
            }
        }
        g.pose().pushMatrix();
        g.pose().translate(w*.5f,h*.5f);
        float hurt = (now-hurtAt)/950000000f;
        if (FX.active(FX.danger) && hurtAt!=0 && hurt<1) {
            g.pose().pushMatrix();
            g.pose().rotate((float)(bearing-Math.toRadians(mc.gameRenderer.mainCamera().yRot())));
            int color = ((int)(245*(1-hurt*hurt))<<24)|0xff505c;
            g.pose().translate(0,-36-6*(1-hurt)*(1-hurt));
            for(int i=-8;i<=8;i++) {
                int y = Math.abs(i)/2;
                g.fill(i,y,i+1,y+3,color);
            }
            g.pose().popMatrix();
        }
        float hit = (now-hitAt)/230000000f;
        if (FX.active(FX.hits) && hitAt!=0 && hit<1) {
            spokes(g,4,6+5*hit,4,(float)Math.PI/4,((int)(255*(1-hit*hit))<<24)|0xf8fcff);
        }
        float pop = (now-popAt)/880000000f;
        if (FX.active(FX.burst) && popAt!=0 && pop<1) {
            float radius = Math.min(w,h)*.29f*GuiMotion.easeOut(pop);
            int alpha = (int)(240*(1-pop*pop))<<24;
            spokes(g,12,radius,8,pop*.6f,alpha|0xffcf5d);
            spokes(g,12,radius*.78f,5,.26f+pop*.6f,alpha|0x7dfcb2);
        }
        g.pose().popMatrix();
    }

    private static void spokes(GuiGraphicsExtractor g,int count,float radius,int length,float angle,int color) {
        g.pose().pushMatrix();
        g.pose().rotate(angle);
        for(int i=0;i<count;i++) {
            g.pose().pushMatrix();
            g.pose().translate(0,radius);
            g.fill(-1,0,1,length,color);
            g.pose().popMatrix();
            g.pose().rotate((float)Math.TAU/count);
        }
        g.pose().popMatrix();
    }

    private static BlockPos target(Minecraft mc, LocalPlayer p) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK
            || p.isSpectator() || mc.gui.screen()!=null) return null;
        InteractionHand hand = p.getMainHandItem().getItem() instanceof BlockItem
            ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        var stack = p.getItemInHand(hand);
        if (!(stack.getItem() instanceof BlockItem block)) return null;
        var context = new BlockPlaceContext(p,hand,stack,hit);
        if (!context.canPlace()) return null;
        context = block.updatePlacementContext(context);
        if (context==null || ((SchematicBlockItemInvoker)block).lonClient$previewPlacementState(context)==null) return null;
        return context.getClickedPos().immutable();
    }

    public static void placed(BlockPlaceContext context,BlockState state) {
        if (!FX.active(FX.placement) || !ClientPreferences.animationsEnabled() || owner==null
            || context.getPlayer()!=owner || context.getLevel()!=owner.level() || ModuleManager.SCAFFOLD.isEnabled()) return;
        var pos = context.getClickedPos().immutable();
        if (pulses.size()>=12) pulses.removeFirst();
        pulses.addLast(new Pulse(pos,System.nanoTime()));
        var dust = new BlockParticleOption(ParticleTypes.BLOCK,state);
        for (int i=0;i<6;i++) {
            double x = Math.cos(Math.TAU*i/6), z = Math.sin(Math.TAU*i/6);
            context.getLevel().addParticle(dust,pos.getX()+.5+.48*x,pos.getY()+1.02,pos.getZ()+.5+.48*z,
                x*.055,.055,z*.055);
        }
    }

    static void blocks() {
        if (!FX.active(FX.placement) || !ClientPreferences.animationsEnabled() || ModuleManager.SCAFFOLD.isEnabled()) return;
        long now = System.nanoTime();
        if (FX.placement.index()==2 && preview!=null) {
            float f = GuiMotion.easeOut((now-previewAt)/145000000f);
            Gizmos.cuboid(new AABB(preview).inflate(.006-.16*(1-f)),GizmoStyle.stroke(0x925ee3ff,1.6f));
        }
        while (!pulses.isEmpty() && now-pulses.peek().born>=360000000L) pulses.removeFirst();
        for (Pulse pulse : pulses) {
            float f = (now-pulse.born)/360000000f;
            int color = ((int)(205*(1-f)*(1-f))<<24)|0x81ffd9;
            Gizmos.cuboid(new AABB(pulse.pos).inflate(.005+.12*GuiMotion.easeOut(f)),GizmoStyle.stroke(color,2.4f));
        }
    }
}
