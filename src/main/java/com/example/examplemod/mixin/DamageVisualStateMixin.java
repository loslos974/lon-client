package com.example.examplemod.mixin;

import com.example.examplemod.client.render.DamageVisualState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class DamageVisualStateMixin implements DamageVisualState {
    @Unique private float lonClient$damage;

    @Override public float lonClient$damageWeight() { return this.lonClient$damage; }
    @Override public void lonClient$damageWeight(float weight) { this.lonClient$damage = weight; }
}
