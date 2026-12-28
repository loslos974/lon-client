package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.util.Mth;
import static com.example.examplemod.client.module.ModuleManager.*;

final class AirDefense {
    private LocalPlayer owner;
    private int glideUntil, blockUntil, lastAlert;
    private boolean shield;

    void glide(LocalPlayer p) {
        owner=p;
        glideUntil=p.tickCount+80;
    }
    boolean holding(Minecraft mc) {
        return shield && owner==mc.player && ANTI_MACE.isEnabled() && ExampleModClient.playing(mc)
            && owner.getUseItem().is(Items.SHIELD) && owner.tickCount<=blockUntil;
    }
    boolean tick(Minecraft mc,boolean available) {
        var p=mc.player;
        if (owner!=p) {
            owner=p; glideUntil=blockUntil=0; shield=false; lastAlert=-100;
        }
        if (glideUntil>p.tickCount && PEARL_BOOST.isEnabled()) {
            if (p.isFallFlying()) glideUntil=0;
            else if (p.getDeltaMovement().y<0 && !p.onGround() && p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                    && p.tryToStartFallFlying()) {
                p.connection.send(new ServerboundPlayerCommandPacket(p,ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                glideUntil=0;
            }
        }
        if (shield && (!holding(mc) || mc.options.keyUse.isDown() || !available)) {
            if (p.getUseItem().is(Items.SHIELD) && !mc.options.keyUse.isDown())mc.gameMode.releaseUsingItem(p);
            shield=false;
        }
        if (!available || !ANTI_MACE.isEnabled() || mc.options.keyUse.isDown() || mc.options.keyAttack.isDown()
                || p.isUsingItem() && !shield || !p.onGround())return shield;
        Player threat=null;
        int range=ANTI_MACE.value("Range");
        double soonest=ANTI_MACE.value("Shield lead");
        for (var enemy:mc.level.players()) {
            if (enemy==p || !enemy.isAlive() || enemy.isSpectator() || !enemy.getMainHandItem().is(Items.MACE)
                    || enemy.getDeltaMovement().y>=0 || ExampleModClient.instance.combat.protectedPlayer(enemy))continue;
            double height=enemy.getY()-p.getY();
            if (height<ANTI_MACE.value("Min height"))continue;
            double speed=-enemy.getDeltaMovement().y;
            double eta=(Math.sqrt(speed*speed+.16*Math.max(0,height-1.5))-speed)/.08;
            if (eta>soonest || enemy.position().add(enemy.getDeltaMovement().scale(eta)).subtract(p.position()).horizontalDistanceSqr()>range*range
                    || !p.hasLineOfSight(enemy))continue;
            soonest=eta; threat=enemy;
        }
        if (threat==null)return shield;
        if (ANTI_MACE.on("Alert") && p.tickCount-lastAlert>30) {
            ExampleModClient.instance.notice("Incoming mace · "+threat.getName().getString());
            lastAlert=p.tickCount;
        }
        var hand=p.getOffhandItem().is(Items.SHIELD)?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
        if(!p.getItemInHand(hand).is(Items.SHIELD) || p.getCooldowns().isOnCooldown(p.getItemInHand(hand)))return false;
        var d=threat.getEyePosition().subtract(p.getEyePosition());
        p.setYRot(Mth.approachDegrees(p.getYRot(),(float)Math.toDegrees(Math.atan2(-d.x,d.z)),45));
        p.setXRot(Mth.approachDegrees(p.getXRot(),(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())),30));
        if (!shield) {
            mc.gameMode.useItem(p,hand);
            shield=p.getUseItem().is(Items.SHIELD);
        }
        blockUntil=p.tickCount+(int)Math.ceil(soonest)+4;
        return shield;
    }
}
