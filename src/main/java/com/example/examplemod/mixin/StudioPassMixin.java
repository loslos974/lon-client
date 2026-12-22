package com.example.examplemod.mixin;

import com.example.examplemod.client.StudioPost;
import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Map;

@Mixin(PostPass.class)
public abstract class StudioPassMixin {
    @Shadow @Final private Map<String,GpuBuffer> customUniforms;
    @Inject(method="addToFrame",at=@At("HEAD"))
    private void lon$update(CallbackInfo ci) {
        StudioPost.update(customUniforms);
    }
}
