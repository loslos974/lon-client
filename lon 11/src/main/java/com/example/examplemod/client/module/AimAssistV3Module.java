package com.example.examplemod.client.module;

import com.example.examplemod.client.Combat;
import net.minecraft.client.Minecraft;
import static com.example.examplemod.client.module.ModuleManager.*;

public final class AimAssistV3Module {
    private final AimTracker tracker = new AimTracker();
    public void noteMouseInput(double dx, double dy) { if (AIM_V3.isEnabled() || AIM_V4.isEnabled()) tracker.mouse(dx,dy); }
    public void reset() { tracker.reset(); }

    public void frame(Minecraft mc, Combat combat, float dt) {
        var p = mc.player;
        var m = AIM_V4.isEnabled() ? AIM_V4 : AIM_V3;
        if (KILL_AURA.isEnabled() || !mc.mouseHandler.isMouseGrabbed() || p.isUsingItem() || mc.gameMode.isDestroying()
                || m.on("Weapons only") && !Combat.weapon(p.getMainHandItem())
                || m.on("Hold attack") && !mc.options.keyAttack.isDown()) {
            reset();
            return;
        }
        var settings = new AimTracker.Settings(m.value("Range") / 10.0,m.value("Yaw FOV"),m.value("Pitch FOV"),
                m.value("Yaw speed"),m.value("Pitch speed"),m.value("Priority"),m.value("Aim point"),m.on("Keep target"));
        var turn = tracker.turn(mc,settings,combat::filtered,dt,m==AIM_V4 ? m.value("Fine control")*.01 : 1.0);
        if (turn == null) return;
        p.setYRot(p.getYRot()+turn.yaw());
        p.setXRot(Math.clamp(p.getXRot()+turn.pitch(),-90f,90f));
    }
}
