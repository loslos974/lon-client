package com.example.examplemod.client.module.anubis;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

record Rotation(float yaw, float pitch) {
    static Rotation current() {
        var p=Minecraft.getInstance().player;
        return new Rotation(p.getYRot(),p.getXRot());
    }
    static Rotation fromTo(Vec3 from,Vec3 to) {
        var v=to.subtract(from);
        return new Rotation((float)Math.toDegrees(Math.atan2(-v.x,v.z)),
                (float)-Math.toDegrees(Math.atan2(v.y,v.horizontalDistance())));
    }
    static void request(Rotation goal) {
        var p=Minecraft.getInstance().player;
        p.setYRot(p.getYRot()+(float)Math.IEEEremainder(goal.yaw-p.getYRot(),360));
        p.setXRot(goal.pitch);
    }
}
