package com.example.examplemod.client.module;

import com.example.examplemod.client.ExampleModClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import static com.example.examplemod.client.module.ModuleManager.*;

/** One visible slot owner. Every selection precedes its use by at least one client tick. */
public final class MaceActions {
    private MaceActions() {}
    private enum Phase { IDLE, AXE, SPEAR, SMASH, SWORD, RETURN, PLATE, CHECK_PLATE, WINGS, PEARL, CHARGE, VIEW }
    private static Phase phase = Phase.IDLE;
    private static LocalPlayer actor;
    private static LivingEntity victim;
    private static Module owner;
    private static int origin, selected, due, timeout, retry, wings = -1, wingsUntil;
    private static boolean requested, automatic, back, turning, requireFall, requireGround;
    private static float pitch, lastPitch;
    private static ItemStack equipped;
    private static final AimTracker spear = new AimTracker();

    public static void requestDive() { bind(Minecraft.getInstance().player); requested = actor != null; }
    public static boolean busy() { return phase != Phase.IDLE; }
    private static boolean skip(LivingEntity e) { return com.example.examplemod.client.ExampleModClient.instance.combat.filtered(e); }
    private static void notice(String text) { com.example.examplemod.client.ExampleModClient.instance.notice(text); }

    private static boolean blocked() {
        var lon=com.example.examplemod.client.ExampleModClient.instance;
        return lon==null || !lon.handsAvailable();
    }

    private static int level(ItemStack stack, ResourceKey<Enchantment> key) {
        var holder = actor.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    private static int find(java.util.function.Predicate<ItemStack> accepts) {
        for (int i=0; i<9; i++) if (accepts.test(actor.getInventory().getItem(i))) return i;
        return -1;
    }

    private static Module autoOptions() {
        if (STUN_SLAM.isEnabled()) return STUN_SLAM;
        if (ELYTRA_MACE.isEnabled()) return ELYTRA_MACE;
        if (AUTO_MACE_V3.isEnabled()) return AUTO_MACE_V3;
        return AUTO_MACE_V2.isEnabled() ? AUTO_MACE_V2 : AUTO_MACE;
    }
    private static boolean predictive() { return autoOptions()!=AUTO_MACE_V2; }
    public static boolean silentEnabled() {
        return AUTO_MACE_V3.isEnabled() && AUTO_MACE_V3.on("Auto aim") && AUTO_MACE_V3.on("Silent Aim");
    }
    private static int aimFov() {
        return silentEnabled() ? AUTO_MACE_V3.value("Silent FOV") : autoOptions().value("Aim FOV");
    }
    private static boolean insideCone(Vec3 offset) {
        int degrees=aimFov();
        return degrees==360 || offset.normalize().dot(viewDirection())>=Math.cos(Math.toRadians(degrees*.5));
    }
    private static Vec3 aimPoint(LivingEntity e) {
        Vec3 center=e.getBoundingBox().getCenter();
        if (!silentEnabled()) return center;
        return switch(AUTO_MACE_V3.value("Aim Point")) {
            case 0 -> center.add(0,e.getBbHeight()*.44,0);
            case 1 -> center.add(0,e.getBbHeight()*.30,0);
            default -> center;
        };
    }
    private static Vec3 viewDirection() {
        var silent=ExampleModClient.instance.silent;
        return silent.maceTurn()?silent.maceView():actor.getLookAngle();
    }
    private static boolean integratedSwap(Module m) { return m==AUTO_MACE_V2 || m==AUTO_MACE_V3 || m==STUN_SLAM || m==ELYTRA_MACE; }
    private static boolean trackingSlam() {
        return owner==AUTO_MACE_V3 && owner.isEnabled() && owner.on("Auto aim")
            && (phase==Phase.AXE || phase==Phase.SMASH) && victim!=null && falling();
    }
    private static Module swapOptions() { return MACE_V3.isEnabled() ? MACE_V3 : MACE_V2; }

    // Approximation before toughness, resistance, criticals and server modifiers.
    public static double smashDamage(LocalPlayer p, ItemStack mace, LivingEntity enemy) {
        double fall=p.fallDistance;
        double bonus=fall>1.5 ? 4*Math.min(3,fall)+2*Math.clamp(fall-3,0d,5d)+Math.max(0,fall-8) : 0;
        int density=0, breach=0;
        if (mace.is(Items.MACE)) {
            var lookup=p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            density=EnchantmentHelper.getItemEnchantmentLevel(lookup.getOrThrow(Enchantments.DENSITY),mace);
            breach=EnchantmentHelper.getItemEnchantmentLevel(lookup.getOrThrow(Enchantments.BREACH),mace);
        }
        double raw=6+bonus+(bonus>0?.5*fall*density:0);
        double armor=enemy==null?0:enemy.getArmorValue();
        double reduction=Math.min(20,Math.max(armor*.2,armor-raw*.5))/25;
        return raw*(1-reduction*Math.max(0,1-.15*breach));
    }

    private static int mace(LivingEntity target,Module settings) {
        int first = -1;
        double best = -1;
        boolean damage=settings==MACE_V3 && MACE_V3.on("Damage priority");
        var key = switch (settings.value("Prefer")) {
            case 1 -> Enchantments.BREACH;
            case 2 -> Enchantments.WIND_BURST;
            default -> Enchantments.DENSITY;
        };
        for (int i=0; i<9; i++) {
            var item = actor.getInventory().getItem(i);
            if (!item.is(Items.MACE)) continue;
            if (!damage && settings.value("Prefer")==3) return i;
            double score = damage ? smashDamage(actor,item,target) : level(item,key);
            if (score>best) { first=i; best=score; }
        }
        return first;
    }

    private static boolean eligible(LivingEntity e) {
        return e != null && e != actor && e.level()==actor.level() && e.isAlive() && !e.isRemoved()
            && !e.isSpectator() && !e.isInvisible() && !skip(e)
            && (e instanceof Player other && !other.isCreative() || e instanceof Monster)
            && actor.level().clip(new ClipContext(actor.getEyePosition(),e.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor)).getType()==HitResult.Type.MISS;
    }

    private static LivingEntity hit(Minecraft mc) {
        if(falling() && (STUN_SLAM.isEnabled() || ELYTRA_MACE.isEnabled() || AUTO_MACE_V3.isEnabled() || AUTO_MACE.isEnabled() && actor.getMainHandItem().is(Items.MACE))) {
            var live=com.example.examplemod.client.module.macro.MacroCombat.pick(mc,actor);
            if(live instanceof EntityHitResult ray && ray.getEntity() instanceof LivingEntity e
                    && eligible(e) && actor.getEyePosition().distanceToSqr(ray.getLocation())<=
                    Math.pow(Math.min(actor.entityInteractionRange(),autoOptions().value("Range")*.1),2))return e;
            return null;
        }
        if (!(mc.hitResult instanceof EntityHitResult h) || !(h.getEntity() instanceof LivingEntity e)) return null;
        double reach = actor.entityInteractionRange();
        return eligible(e) && actor.getEyePosition().distanceToSqr(h.getLocation()) <= reach*reach ? e : null;
    }

    private static boolean falling() {
        return !actor.onGround() && !actor.isFallFlying() && !actor.getAbilities().flying && !actor.isPassenger()
            && !actor.isInWater() && !actor.isInLava() && !actor.onClimbable() && actor.getDeltaMovement().y < 0;
    }

    private static boolean facingShield(LivingEntity e) {
        return e.isBlocking() && e.getLookAngle().dot(actor.position().subtract(e.position()))>0;
    }

    private static void begin(Module module, LivingEntity target, boolean restore) {
        owner=module;
        victim=target;
        origin=selected=actor.getInventory().getSelectedSlot();
        back=restore;
        timeout=actor.tickCount+35;
        automatic=false;
    }

    private static void select(int slot, Phase next, int wait) {
        selected=slot;
        actor.getInventory().setSelectedSlot(slot);
        phase=next;
        due=actor.tickCount+Math.max(1,wait);
    }

    private static void finish(boolean restore) {
        if (busy() && restore && back && actor.getInventory().getSelectedSlot()==selected)
            actor.getInventory().setSelectedSlot(origin);
        if (turning && Math.abs(actor.getXRot()-lastPitch)<3) actor.setXRot(pitch);
        turning=false;
        if(owner==AUTO_MACE_V3)secondsLeft=0;
        phase=Phase.IDLE;
        owner=null;
        victim=null;
    }

    public static void reset() {
        flightTarget=null;
        tracked=null;secondsLeft=0;
        actor=null;
        victim=null;
        owner=null;
        wings=-1;
        equipped=null;
        turning=requested=false;
        retry=refillAfter=0;
        phase=Phase.IDLE;
        spear.reset();
    }

    private static void bind(LocalPlayer p) {
        if (actor!=p) { reset(); actor=p; }
    }

    /** Intercept a click only if a complete replacement action can start. */
    public static boolean intercept(Minecraft mc) {
        if (mc.player==null || mc.gameMode==null || mc.screen != null || !mc.player.isAlive() || mc.player.isSpectator()) return false;
        bind(mc.player);
        if (busy() && selected!=actor.getInventory().getSelectedSlot()) { finish(false); wings=-1; equipped=null; retry=actor.tickCount+10; return false; }
        if (busy()) return phase==Phase.AXE || phase==Phase.SPEAR || phase==Phase.SMASH || phase==Phase.SWORD;
        if ((!swapOptions().isEnabled() && !TOTEM_HIT.isEnabled()) || actor.isUsingItem() || blocked()) return false;
        var e=hit(mc);
        if (e==null) return false;
        var stack=actor.getMainHandItem();
        if (TOTEM_HIT.isEnabled() && stack.is(Items.TOTEM_OF_UNDYING)) {
            int sword=find(s->s.is(ItemTags.SWORDS) && (!TOTEM_HIT.on("Knockback only") || level(s,Enchantments.KNOCKBACK)>0));
            if (sword<0) return false;
            begin(TOTEM_HIT,e,TOTEM_HIT.on("Switch back"));
            select(sword,Phase.SWORD,TOTEM_HIT.value("Delay"));
            return true;
        }
        if (!swapOptions().isEnabled() || mc.options.keyUse.isDown()) return false;
        boolean window=switch (swapOptions().value("Attack window")) {
            case 1 -> actor.onGround();
            case 2 -> true;
            default -> falling() && actor.fallDistance>=swapOptions().value("Fall distance")*.1;
        };
        boolean allowed=switch (swapOptions().value("Start with")) {
            case 1 -> stack.is(ItemTags.SWORDS);
            case 2 -> stack.is(ItemTags.AXES);
            case 3 -> stack.is(ItemTags.SPEARS);
            case 4 -> true;
            default -> stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS) || stack.is(Items.MACE);
        };
        return window && allowed && startSmash(mc,e,false);
    }

    private static int returnSlot(int original) {
        int preferred=switch (swapOptions().value("Return item")) {
            case 1 -> find(s->s.is(ItemTags.SWORDS));
            case 2 -> find(s->s.is(ItemTags.AXES));
            case 3 -> find(s->s.is(ItemTags.SPEARS));
            case 4 -> find(s->s.is(Items.TOTEM_OF_UNDYING));
            default -> -1;
        };
        if (preferred>=0) return preferred;
        int fixed=swapOptions().value("Return slot");
        return fixed>0 ? fixed-1 : original;
    }

    private static boolean startSmash(Minecraft mc, LivingEntity e, boolean auto) {
        Module settings=auto && integratedSwap(autoOptions()) ? autoOptions() : swapOptions();
        boolean swap=settings.isEnabled();
        int slot=swap ? mace(e,settings) : actor.getInventory().getSelectedSlot();
        if (slot<0 || !actor.getInventory().getItem(slot).is(Items.MACE)) return false;
        boolean shield=facingShield(e);
        if(settings==STUN_SLAM && !shield && !settings.on("Slam unshielded")) return false;
        int axe=shield && swap && (settings==STUN_SLAM || settings.on("Stun slam")) ? find(s->s.is(ItemTags.AXES)) : -1;
        if (shield && axe<0) return false;
        boolean doubleHit=swap && !integratedSwap(settings) && swapOptions().on("Spear follow-up") && actor.getMainHandItem().is(ItemTags.SPEARS)
                && actor.getDeltaMovement().length()>=swapOptions().value("Min spear speed")*.1;
        begin(auto ? autoOptions() : swapOptions(),e,swap && settings.on("Switch back"));
        automatic=auto;
        requireFall=auto || swapOptions().value("Attack window")==0;
        requireGround=!auto && swapOptions().value("Attack window")==1;
        if (back && !integratedSwap(settings)) origin=returnSlot(origin);
        if (shield) select(axe,Phase.AXE,1);
        else if (doubleHit) select(selected,Phase.SPEAR,1);
        else if (slot==selected) {
            phase=Phase.SMASH;
            strike(mc);
        } else select(slot,Phase.SMASH,settings.value("Switch delay"));
        return true;
    }

    private static void strike(Minecraft mc) {
        if (victim!=hit(mc) || (phase!=Phase.SWORD && ((requireFall && !falling()) || (requireGround && !actor.onGround())))) {
            finish(true); return;
        }
        var held=actor.getMainHandItem();
        boolean valid=switch(phase) {
            case AXE -> held.is(ItemTags.AXES);
            case SPEAR -> held.is(ItemTags.SPEARS);
            case SWORD -> held.is(ItemTags.SWORDS);
            case SMASH -> held.is(Items.MACE) && !facingShield(victim);
            default -> false;
        };
        if (!valid) { finish(true); return; }
        mc.gameMode.attack(actor,victim);
        actor.swing(InteractionHand.MAIN_HAND);
        Module settings=integratedSwap(owner) ? owner : swapOptions();
        if (phase==Phase.SPEAR || phase==Phase.AXE) {
            int slot=mace(victim,settings);
            if (slot<0) { finish(true); return; }
            select(slot,Phase.SMASH,settings.value(phase==Phase.AXE?"Stun delay":"Switch delay"));
            return;
        }
        retry=actor.tickCount+(automatic?autoOptions().value("Retry delay"):3);
        due=actor.tickCount+(owner==TOTEM_HIT?2:settings.value("Return delay"));
        phase=Phase.RETURN;
    }

    private static boolean use(Minecraft mc, InteractionHand hand) {
        if (actor.getCooldowns().isOnCooldown(actor.getItemInHand(hand))) return false;
        if (!mc.gameMode.useItem(actor,hand).consumesAction()) return false;
        actor.swing(hand);
        return true;
    }

    private static void dive(Minecraft mc) {
        int pearl=find(s->s.is(Items.ENDER_PEARL));
        int charge=find(s->s.is(Items.WIND_CHARGE));
        boolean off=DIVE_BOMB.value("Mode")==1;
        if (pearl<0 || (off ? !actor.getOffhandItem().is(Items.WIND_CHARGE) : charge<0)) {
            notice(off?"Need a hotbar pearl and offhand charge":"Need a pearl and wind charge in the hotbar");
            return;
        }
        if (actor.getCooldowns().isOnCooldown(actor.getInventory().getItem(pearl)) ||
                actor.getCooldowns().isOnCooldown(off?actor.getOffhandItem():actor.getInventory().getItem(charge))) {
            notice("Dive Bomb · item cooling down");
            return;
        }
        begin(DIVE_BOMB,null,DIVE_BOMB.on("Switch back"));
        turning=true;
        pitch=lastPitch=actor.getXRot();
        select(pearl,Phase.PEARL,1);
    }

    private static void throwStep(Minecraft mc) {
        if (Math.abs(actor.getXRot()-lastPitch)>3) { turning=false; finish(true); return; }
        float goal=phase==Phase.VIEW?pitch:-90f;
        lastPitch+=Math.clamp(goal-lastPitch,-36f,36f);
        actor.setXRot(lastPitch);
        if (lastPitch!=goal) return;
        if (phase==Phase.VIEW) { finish(true); return; }
        boolean off=DIVE_BOMB.value("Mode")==1;
        if (phase==Phase.PEARL) {
            if (!actor.getMainHandItem().is(Items.ENDER_PEARL)) { finish(true); return; }
            if (DIVE_BOMB.on("Auto jump") && actor.onGround()) actor.jumpFromGround();
            if (!use(mc,InteractionHand.MAIN_HAND)) { finish(true); return; }
            if (!off) {
                int charge=find(s->s.is(Items.WIND_CHARGE));
                if (charge<0) {finish(true);return;}
                select(charge,Phase.CHARGE,DIVE_BOMB.value("Delay"));
                return;
            }
        }
        var hand=off?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
        if (!actor.getItemInHand(hand).is(Items.WIND_CHARGE) || !use(mc,hand)) notice("Dive Bomb · charge unavailable");
        phase=Phase.VIEW;
        due=actor.tickCount+1;
    }

    // Estimate the closest pass using relative velocity. Only a live crosshair hit can trigger an attack.
    private static LivingEntity approach(Minecraft mc, int ticks) {
        var nearby=mc.level.getEntitiesOfClass(LivingEntity.class,actor.getBoundingBox().inflate(22));
        var eye=actor.getEyePosition();
        double best=Double.POSITIVE_INFINITY;
        LivingEntity result=null;
        for (var e:nearby) {
            if (!(e instanceof Player) && !(autoOptions().on("Hostile mobs") && e instanceof Monster)) continue;
            if (!eligible(e)) continue;
            if (autoOptions()==ELYTRA_MACE && flightTarget!=null && actor.isFallFlying() && e!=flightTarget)continue;
            Vec3 gap=aimPoint(e).subtract(eye);
            Vec3 motion=actor.getDeltaMovement().subtract(e.getDeltaMovement());
            double t=Math.clamp(gap.dot(motion)/Math.max(.001,motion.lengthSqr()),0.0,(double)ticks);
            double miss=gap.subtract(motion.scale(t)).lengthSqr();
            double range=autoOptions().value("Range")*.1+.65;
            if (miss>range*range || gap.y>0 || (autoOptions()!=AUTO_MACE_V3 && gap.dot(viewDirection())<0)) continue;
            if (silentEnabled() && AUTO_MACE_V3.on("Visibility Check") &&
                actor.level().clip(new ClipContext(eye,aimPoint(e),ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,actor)).getType()!=HitResult.Type.MISS) continue;
            double score=miss+.08*t;
            if(predictive()) {
                double angle=Math.toDegrees(Math.acos(Math.clamp(gap.normalize().dot(viewDirection()),-1d,1d)));
                if(angle>aimFov()*.5)continue;
                score+=angle*.025;
                if (e==tracked)score*=.6;
            }
            if (score<best) { best=score; result=e; }
        }
        return result;
    }

    private static boolean chest(ItemStack stack) {
        var gear=stack.get(DataComponents.EQUIPPABLE);
        return gear!=null && gear.slot()==EquipmentSlot.CHEST && !stack.is(Items.ELYTRA);
    }

    private static boolean prepareFlight(Minecraft mc) {
        if (!actor.isFallFlying() || !autoOptions().on("Chestplate") || wings>=0
                || actor.getDeltaMovement().y>-.12 || !actor.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return false;
        int slot=find(MaceActions::chest);
        if (slot<0 || approach(mc,autoOptions().value("Equip lead"))==null) return false;
        begin(autoOptions(),null,true);
        select(slot,Phase.PLATE,1);
        return true;
    }

    private static void equipment(Minecraft mc) {
        var held=actor.getMainHandItem();
        var armor=actor.getItemBySlot(EquipmentSlot.CHEST);
        if (phase==Phase.PLATE) {
            if (!actor.isFallFlying() || !chest(held) || !armor.is(Items.ELYTRA)
                    || approach(mc,autoOptions().value("Equip lead"))==null || !use(mc,InteractionHand.MAIN_HAND)) {
                finish(true); return;
            }
            phase=Phase.CHECK_PLATE;
            due=actor.tickCount+1;
        } else if (phase==Phase.CHECK_PLATE) {
            if (held.is(Items.ELYTRA) && chest(armor)) {
                if (autoOptions().on("Re-equip elytra")) {
                    wings=selected; wingsUntil=actor.tickCount+120; equipped=armor.copy();
                }
                finish(true);
            } else if (actor.tickCount-due>=4) finish(true);
        } else {
            if (held.is(Items.ELYTRA) && actor.onGround() && equipped!=null && armor.is(equipped.getItem()))
                use(mc,InteractionHand.MAIN_HAND);
            wings=-1; equipped=null;
            phase=Phase.RETURN;
            due=actor.tickCount+1;
        }
    }

    private static LivingEntity tracked;
    private static void aimAt(LivingEntity e) {
        Vec3 v=aimPoint(e).subtract(actor.getEyePosition());
        boolean first=predictive();
        if(first){
            tracked=e;
            Vec3 relative=e.getDeltaMovement().subtract(actor.getDeltaMovement());
            double lead=Math.clamp((v.length()-actor.entityInteractionRange())/Math.max(.3,relative.length()),.15,1.15);
            v=v.add(relative.scale(lead));
        }
        float yaw=(float)Math.IEEEremainder(Math.toDegrees(Math.atan2(-v.x,v.z))-actor.getYRot(),360);
        float pitchDelta=(float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance()))-actor.getXRot();
        if (first) {
            // Near the vertical axis, yaw can flip by 180 degrees for a tiny lateral offset.
            if(v.horizontalDistance()<e.getBbWidth()*.4)yaw=0;
            if(!insideCone(v))return;
        } else if (Math.hypot(yaw,pitchDelta)>autoOptions().value("Aim FOV")*.5) return;
        float limit=autoOptions().value("Turn speed")*.05f;
        float gain=first?.87f:.5f;
        if(silentEnabled() && !ExampleModClient.instance.silent.beginMaceTurn(Minecraft.getInstance()))return;
        if(silentEnabled()) {
            if(AUTO_MACE_V3.value("Rotation")==1) {
                gain=1;
                limit=180;
            }
            if(AUTO_MACE_V3.on("Humanize")) {
                double sensitivity=Minecraft.getInstance().options.sensitivity().get()*.6+.2;
                float unit=(float)(sensitivity*sensitivity*sensitivity*1.2);
                gain=Math.min(gain,.65f);
                yaw=Math.round(yaw*gain/unit)*unit;
                pitchDelta=Math.round(pitchDelta*gain/unit)*unit;
                gain=1;
            }
        }
        turn(Math.clamp(yaw*gain,-limit,limit),Math.clamp(pitchDelta*gain,-limit,limit));
    }

    private static float yawLeft, pitchLeft, secondsLeft;
    private static void turn(float yaw, float pitchDelta) {
        yawLeft=yaw;
        pitchLeft=pitchDelta;
        secondsLeft=.05f;
    }

    public static void frame(Minecraft mc, boolean allowed, float dt) {
        if (secondsLeft<=0) return;
        if (!allowed || mc.player==null || mc.player!=actor || (busy() && !trackingSlam()) || mc.screen!=null
                || AIM_ASSIST.isEnabled() || AIM_V2.isEnabled() || (AIM_V3.isEnabled() || AIM_V4.isEnabled()) || KILL_AURA.isEnabled()) {
            secondsLeft=0;
            return;
        }
        float portion=Math.clamp(dt/secondsLeft,0f,1f);
        actor.setYRot(actor.getYRot()+yawLeft*portion);
        actor.setXRot(Math.clamp(actor.getXRot()+pitchLeft*portion,-90f,90f));
        if (silentEnabled() && ExampleModClient.instance.silent.maceTurn() && AUTO_MACE_V3.on("Reveal Pose")) {
            actor.setYBodyRot(actor.getYRot());
            actor.setYHeadRot(actor.getYRot());
        }
        yawLeft*=1-portion;
        pitchLeft*=1-portion;
        secondsLeft=Math.max(0f,secondsLeft-dt);
    }

    private static void spearAim(Minecraft mc) {
        if (!SPEAR_ASSIST.isEnabled() || !actor.getMainHandItem().is(ItemTags.SPEARS)
                || SPEAR_ASSIST.on("Hold use") && !mc.options.keyUse.isDown() || (AIM_ASSIST.isEnabled() || AIM_V2.isEnabled() || (AIM_V3.isEnabled() || AIM_V4.isEnabled()))) {
            spear.reset();
            return;
        }
        int fov=SPEAR_ASSIST.value("Field of view");
        var options=new AimTracker.Settings(SPEAR_ASSIST.value("Range")*.1,fov,fov,
                SPEAR_ASSIST.value("Yaw speed"),SPEAR_ASSIST.value("Pitch speed"),SPEAR_ASSIST.value("Priority"),0,true);
        var delta=spear.track(mc,options,MaceActions::skip,.05);
        if (delta!=null) turn(delta.yaw(),delta.pitch());
    }

    private static int refillAfter;
    private static void replenish(Minecraft mc) {
        if (!REPLENISH.isEnabled() || !(mc.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen)
                || actor.isCreative() || actor.containerMenu!=actor.inventoryMenu || !actor.inventoryMenu.getCarried().isEmpty()
                || actor.tickCount<refillAfter || actor.isUsingItem() || !mc.isWindowActive()) return;
        refillAfter=actor.tickCount+REPLENISH.value("Delay");
        var inv=actor.getInventory();
        for(int i=0;i<9;i++) {
            var stack=inv.getItem(i);
            if(i==inv.getSelectedSlot() || stack.isEmpty() || stack.getMaxStackSize()<2
                    || REPLENISH.on("Blocks only") && !(stack.getItem() instanceof net.minecraft.world.item.BlockItem)
                    || stack.getCount()*100>stack.getMaxStackSize()*REPLENISH.value("Threshold")) continue;
            for(int j=9;j<36;j++) {
                var source=inv.getItem(j);
                if(source.isEmpty() || !ItemStack.isSameItemSameComponents(stack,source))continue;
                var from=actor.inventoryMenu.getSlot(j);
                var to=actor.inventoryMenu.getSlot(36+i);
                if (from.container!=inv || to.container!=inv || !from.mayPickup(actor) || !to.mayPlace(source))return;
                pickup(mc,j);
                if(ItemStack.isSameItemSameComponents(actor.inventoryMenu.getCarried(),stack)) pickup(mc,36+i);
                if(!actor.inventoryMenu.getCarried().isEmpty()) pickup(mc,j);
                return;
            }
        }
    }
    private static void pickup(Minecraft mc,int slot) {
        mc.gameMode.handleInventoryMouseClick(actor.inventoryMenu.containerId,slot,0,net.minecraft.world.inventory.ClickType.PICKUP,actor);
    }

    private static boolean keepMaceView;
    public static boolean tick(Minecraft mc, boolean available) {
        var silent=ExampleModClient.instance.silent;
        keepMaceView=false;
        boolean handled=tickActions(mc,available);
        if(silent.maceTurn()){
            if(silentEnabled() && actor!=null && falling() && (keepMaceView || secondsLeft>0))return true;
            silent.endMaceTurn();
        }
        return handled;
    }

    private static boolean tickActions(Minecraft mc, boolean available) {
        secondsLeft=0;
        if (mc.player==null || mc.level==null || mc.gameMode==null || !mc.player.isAlive() || mc.player.isSpectator()) {
            reset(); return false;
        }
        bind(mc.player);
        if(!actor.isFallFlying() || !ELYTRA_MACE.isEnabled())flightTarget=null;
        int now=actor.tickCount;
        boolean dive=requested;
        requested=false;
        if (mc.screen!=null || !available || !mc.isWindowActive() || mc.isPaused() || actor.containerMenu!=actor.inventoryMenu
                || !actor.inventoryMenu.getCarried().isEmpty()) {
            if (busy()) finish(true);
            wings=-1; equipped=null;
            spear.reset();
            if (available && !mc.isPaused()) replenish(mc);
            return false;
        }
        if (busy() && selected!=actor.getInventory().getSelectedSlot()) {
            finish(false); wings=-1; equipped=null; retry=now+10; return false;
        }
        if (!autoOptions().isEnabled() || autoOptions()==STUN_SLAM || !autoOptions().on("Re-equip elytra") || now>wingsUntil) { wings=-1; equipped=null; }
        if (busy()) {
            if (!owner.isEnabled() || now>timeout || actor.isUsingItem() || mc.options.keyUse.isDown()) {
                finish(true); return true;
            }
            if (trackingSlam() && eligible(victim)) {
                keepMaceView=true;
                if(now<due && hit(mc)!=victim) aimAt(victim);
            }
            if (now<due) return true;
            switch (phase) {
                case AXE,SPEAR,SMASH,SWORD -> strike(mc);
                case PEARL,CHARGE,VIEW -> throwStep(mc);
                case PLATE,CHECK_PLATE,WINGS -> equipment(mc);
                case RETURN -> finish(true);
                default -> {}
            }
            return true;
        }
        if (dive && DIVE_BOMB.isEnabled() && !actor.isUsingItem() && !mc.options.keyUse.isDown()) {
            dive(mc); return busy();
        }
        if (!autoOptions().isEnabled() && !SPEAR_ASSIST.isEnabled()) return false;
        if (!KILL_AURA.isEnabled()) spearAim(mc);
        if (!autoOptions().isEnabled() || actor.isUsingItem() || mc.options.keyUse.isDown()
                || (mc.options.keyAttack.isDown() && !(silentEnabled() && AUTO_MACE_V3.value("Activation")==1))
                || KILL_AURA.isEnabled()) return false;
        if (wings>=0 && actor.onGround()) {
            if (actor.getInventory().getItem(wings).is(Items.ELYTRA)
                    && equipped!=null && actor.getItemBySlot(EquipmentSlot.CHEST).is(equipped.getItem())) {
                begin(autoOptions(),null,true);
                select(wings,Phase.WINGS,1); return true;
            }
            wings=-1; equipped=null;
        }
        if (now<retry || (!falling() && !actor.isFallFlying()) || (!actor.getMainHandItem().is(Items.MACE)
                && ((!integratedSwap(autoOptions()) && !swapOptions().isEnabled()) || find(stack->stack.is(Items.MACE))<0))) return false;
        if (silentEnabled() && AUTO_MACE_V3.value("Activation")==1 && !mc.options.keyAttack.isDown()) return false;
        if (autoOptions()!=STUN_SLAM && prepareFlight(mc)) return true;
        if (autoOptions()==ELYTRA_MACE && actor.isFallFlying()) return guideFlight(mc);
        if (!falling()) return false;
        var target=hit(mc);
        if (target instanceof Monster && !autoOptions().on("Hostile mobs")) target=null;
        if(target!=null && silentEnabled() && !insideCone(aimPoint(target).subtract(actor.getEyePosition()))) target=null;
        if(target!=null && ExampleModClient.instance.silent.maceTurn()) {
            keepMaceView=true;
        }
        if (target==null && autoOptions()!=STUN_SLAM && autoOptions().on("Auto aim") && !((AIM_ASSIST.isEnabled() || AIM_V2.isEnabled() || (AIM_V3.isEnabled() || AIM_V4.isEnabled())))) {
            var predicted=approach(mc,predictive()?autoOptions().value("Look ahead"):3);
            if (predicted!=null) aimAt(predicted);
            else tracked=null;
        }
        if (target==null || actor.fallDistance<autoOptions().value("Fall distance")*.1) return false;
        double range=autoOptions().value("Range")*.1;
        if (!predictive() && actor.getEyePosition().distanceToSqr(mc.hitResult.getLocation())>range*range) return false;
        if(silentEnabled() && AUTO_MACE_V3.on("Ready only") && actor.getAttackStrengthScale(0)<.99f)return false;
        return startSmash(mc,target,true);
    }

    private static LivingEntity flightTarget;
    private static boolean diving, boosted;
    private static boolean guideFlight(Minecraft mc) {
        int range=ELYTRA_MACE.value("Search");
        if (!ELYTRA_MACE.on("Auto aim")) return false;
        if (!eligible(flightTarget) || actor.distanceToSqr(flightTarget)>range*range*2.25) {
            flightTarget=null;
            double best=range*range;
            for (var e:mc.level.getEntitiesOfClass(LivingEntity.class,actor.getBoundingBox().inflate(range))) {
                if (!(e instanceof Player || ELYTRA_MACE.on("Hostile mobs") && e instanceof Monster)
                        || actor.distanceToSqr(e)>=best || !eligible(e)) continue;
                flightTarget=e;
                best=actor.distanceToSqr(e);
            }
            diving=boosted=false;
        }
        if (flightTarget==null) return false;
        Vec3 delta=flightTarget.getBoundingBox().getCenter().add(flightTarget.getDeltaMovement().scale(2)).subtract(actor.getEyePosition());
        if (-delta.y>=ELYTRA_MACE.value("Height") || !ELYTRA_MACE.on("Boost")) diving=true;
        InteractionHand hand=actor.getMainHandItem().is(Items.FIREWORK_ROCKET)?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
        if (!boosted && !actor.getItemInHand(hand).is(Items.FIREWORK_ROCKET)) diving=true;
        float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
        float pitch=diving?(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())):-65f;
        float limit=ELYTRA_MACE.value("Turn speed")*.05f;
        turn(Math.clamp((float)Math.IEEEremainder(yaw-actor.getYRot(),360),-limit,limit),
             Math.clamp(pitch-actor.getXRot(),-limit,limit));
        if (!diving && !boosted && actor.getXRot()<-50 && use(mc,hand)) boosted=true;
        if (boosted && actor.getDeltaMovement().y<0) diving=true;
        return true;
    }
}
