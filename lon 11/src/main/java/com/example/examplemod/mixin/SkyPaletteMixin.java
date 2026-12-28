package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

import net.minecraft.client.renderer.state.SkyRenderState;

@Mixin(net.minecraft.client.renderer.SkyRenderer.class)
abstract class SkyPaletteMixin {
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void lon11$sky(net.minecraft.client.multiplayer.ClientLevel level,float partial,net.minecraft.client.Camera camera,
                           SkyRenderState sky,CallbackInfo ci) {
        if(!CUSTOM_SKY.isEnabled())return;
        double phase=(level.getGameTime()+partial)*CUSTOM_SKY.value("Speed")*.002;
        int first=switch(CUSTOM_SKY.value("Palette")) {case 1->0xff321d59; case 2->0xff0b3361; case 3->0xff721a31; default->0xff163764;};
        int second=switch(CUSTOM_SKY.value("Palette")) {case 1->0xfff98995; case 2->0xff51c9ff; case 3->0xffff983a; default->0xff57dfbd;};
        sky.skyColor=net.minecraft.util.ARGB.srgbLerp((float)(.5+.5*Math.sin(phase)),first,second);
        sky.starBrightness=CUSTOM_SKY.value("Stars")*.01f;
        sky.starAngle+=(float)(phase*.05);
    }
}
