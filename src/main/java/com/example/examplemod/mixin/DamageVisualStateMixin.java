package com.example.examplemod.mixin;

import com.example.examplemod.client.render.DamageVisualState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class DamageVisualStateMixin implements DamageVisualState {
    @Unique private float tripleT$damage;

    @Override public float tripleT$damageWeight() { return this.tripleT$damage; }
    @Override public void tripleT$damageWeight(float weight) { this.tripleT$damage = weight; }
}
