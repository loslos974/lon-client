package com.example.examplemod.mixin;

import com.example.examplemod.client.ExampleModClient;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(KeyboardInput.class)
abstract class MovementMixin {
    @Unique private int lon11$idle;
    @Unique private boolean lon11$jumpHeld;
    @Unique private int lon11$jumps;
    @org.spongepowered.asm.mixin.injection.Inject(method="tick",at=@At("TAIL"))
    private void lon11$space(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.example.examplemod.client.module.Golden3BlockModule.applyInput((KeyboardInput)(Object)this);
    }

    @Unique private static boolean lon11$down(Minecraft mc, KeyMapping mapping) {
        var key = KeyBindingHelper.getBoundKeyOf(mapping);
        return key.getType() == InputConstants.Type.KEYSYM && key.getValue() >= 0
            && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
    }

    // Modify the input before vanilla computes and normalizes its movement vector.
    @ModifyExpressionValue(method = "tick", at = @At(value = "NEW", target = "net/minecraft/world/entity/player/Input"))
    private Input lon11$movement(Input raw) {
        var lon = ExampleModClient.instance;
        var mc = Minecraft.getInstance();
        if (lon == null || mc.player == null || !mc.isWindowActive() || mc.isPaused()) return raw;
        if (mc.screen instanceof InventoryScreen inv && INVENTORY_MOVE.isEnabled()) {
            for (var child : inv.children()) if (child instanceof RecipeBookComponent<?> book && book.isVisible()) return raw;
            var o = mc.options;
            return new Input(lon11$down(mc, o.keyUp), lon11$down(mc, o.keyDown), lon11$down(mc, o.keyLeft),
                lon11$down(mc, o.keyRight), lon11$down(mc, o.keyJump), false, lon11$down(mc, o.keySprint));
        }
        if (!ExampleModClient.playing(mc)) return raw;
        if (lon.view.flying) return new Input(false,false,false,false,false,false,false);
        if (com.example.examplemod.client.Bridge.active())
            return autismclient.modules.ScaffoldModule.modifyMovementInput((KeyboardInput)(Object)this,raw);
        raw=lon.silent.movement(lon.duel.movement(mc,raw));
        boolean release = lon.combat.consumeForwardPause();
        boolean walking = AUTO_WALK.isEnabled() && !raw.backward();
        boolean forward = (raw.forward() || walking) && !release;
        boolean moving = forward || raw.left() || raw.right() || raw.backward();
        boolean sneak = raw.shift() || TOGGLE_SNEAK.isEnabled();
        var p=mc.player;
        boolean grounded=p.onGround();
        boolean press=raw.jump()&&!lon11$jumpHeld;
        lon11$jumpHeld=raw.jump();
        if(grounded)lon11$jumps=0;
        boolean assist=!sneak && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger() && !p.isSpectator();
        if(assist && CLIMB.isEnabled() && p.onClimbable() && (raw.jump()||forward)){
            var v=p.getDeltaMovement();
            p.setDeltaMovement(v.x,Math.max(v.y,CLIMB.value("Speed")*.01),v.z);
        }
        if(assist && AIR_JUMP.isEnabled() && press && !grounded && !p.isInWater() && !p.isInLava() && !p.onClimbable()
                && lon11$jumps<AIR_JUMP.value("Jumps")){
            p.jumpFromGround();
            lon11$jumps++;
        }
        boolean sprint = !release && (raw.sprint() || (AUTO_SPRINT.isEnabled() || walking && AUTO_WALK.on("Sprint")) && forward && !sneak);
        boolean jump = raw.jump() || lon.hands.spearJump() && mc.player.onGround() || lon.combat.consumeJump(moving)
            || AUTO_BRIDGE.isActive() && AUTO_BRIDGE.value("Mode")==2 && moving && mc.player.onGround()
                && mc.player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BlockItem
            || AUTO_JUMP.isEnabled() && mc.player.onGround() && moving && !sneak && !mc.player.isInWater()
                && (!AUTO_JUMP.on("Sprinting only") || mc.player.isSprinting());
        if(assist && AUTO_SURFACE.isEnabled() && p.isUnderWater() && p.getAirSupply()<=AUTO_SURFACE.value("Air")*20)jump=true;
        if(assist && PARKOUR.isEnabled() && grounded && moving && !jump && !p.isInWater()
                && (!PARKOUR.on("Sprint only") || p.isSprinting()) && !p.horizontalCollision){
            var motion=p.getDeltaMovement().multiply(1,0,1);
            if(motion.lengthSqr()>.001){
                var ahead=p.getBoundingBox().deflate(.25,0,.25).move(motion.normalize().scale(.36)).move(0,-.12,0);
                jump=!mc.level.getBlockCollisions(p,ahead).iterator().hasNext();
            }
        }
        if (!ANTI_AFK.isEnabled() || moving || jump || sneak || !mc.player.onGround()
                || mc.options.keyUse.isDown() || mc.options.keyAttack.isDown() || mc.player.isInWater()) lon11$idle = 0;
        else if (++lon11$idle >= ANTI_AFK.value("Interval") * 20) { jump = true; lon11$idle = 0; }
        if (forward == raw.forward() && sneak == raw.shift() && sprint == raw.sprint() && jump == raw.jump()) return raw;
        return new Input(forward, raw.backward(), raw.left(), raw.right(), jump, sneak, sprint);
    }
}
