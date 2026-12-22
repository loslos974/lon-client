package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.client.module.ModuleManager.*;

public final class ViewControl {
    private CameraType previous;
    private Vec3 from, to;
    public float yaw,pitch;
    public boolean detached, flying;
    public void clear() {
        if (previous!=null) Minecraft.getInstance().options.setCameraType(previous);
        previous=null; detached=flying=false;
    }
    public void tick(Minecraft mc,boolean active) {
        if(!active || !(FREECAM.isEnabled() || FREE_LOOK.isActive())) { if(detached)clear();return; }
        var o=mc.options;
        if(!detached || flying!=FREECAM.isEnabled()) {
            if(!detached) previous=o.getCameraType();
            detached=true; flying=FREECAM.isEnabled();
            o.setCameraType(CameraType.THIRD_PERSON_BACK);
            yaw=mc.player.getYRot();pitch=mc.player.getXRot();from=to=mc.player.getEyePosition();
        }
        if(!flying)return;
        from=to;
        double f=(o.keyUp.isDown()?1:0)-(o.keyDown.isDown()?1:0);
        double l=(o.keyLeft.isDown()?1:0)-(o.keyRight.isDown()?1:0);
        double y=(o.keyJump.isDown()?1:0)-(o.keyShift.isDown()?1:0);
        double a=Math.toRadians(yaw);
        var d=new Vec3(l*Math.cos(a)-f*Math.sin(a),y,f*Math.cos(a)+l*Math.sin(a));
        if(d.lengthSqr()>0)to=to.add(d.normalize().scale(FREECAM.value("Speed")*.05*(o.keySprint.isDown()?2:1)));
    }
    public Vec3 position(float t) {return from.lerp(to,t);}
    public void mouse(double x,double y) {
        double factor=Minecraft.getInstance().options.sensitivity().get()*.6+.2;
        float rate=(float)(1.2*factor*factor*factor);
        yaw+=x*rate;
        pitch=Math.clamp(pitch+(float)y*rate,-90f,90f);
    }
}
