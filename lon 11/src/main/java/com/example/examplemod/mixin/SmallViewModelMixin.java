package com.example.examplemod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import static com.example.examplemod.client.module.ModuleManager.*;

@Mixin(ItemInHandRenderer.class)
abstract class SmallViewModelMixin {
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method="renderItem",at=@At("HEAD"),argsOnly=true)
    private ItemStack lon11$glint(ItemStack item) {
        if(!HAND_SHADER.isEnabled() || item.isEmpty() || item.hasFoil())return item;
        ItemStack rendered=item.copy();
        rendered.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
        return rendered;
    }
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method="renderItem",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int lon11$light(int light) {
        return com.example.examplemod.client.Studio.light(light);
    }
    @Inject(method="applyItemArmAttackTransform",at=@At("HEAD"),cancellable=true)
    private void lon11$swing(PoseStack poses,net.minecraft.world.entity.HumanoidArm arm,float progress,CallbackInfo ci) {
        if (!SWING_V2.isEnabled() || SWING_V2.value("Swing mode")==18) return;
        com.example.examplemod.client.SwingStyles.render(poses,arm,progress);
        ci.cancel();
    }
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void lon11$scale(LivingEntity entity, ItemStack stack, ItemDisplayContext view, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        poses.pushPose();
        if ((view==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT)
                || (view==ItemDisplayContext.FIRST_PERSON_LEFT_HAND && entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT))
            com.example.examplemod.client.Studio.pose(poses,stack);
        if (view != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && view != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) return;
        if ((SWING.isEnabled() || SWING_V2.isEnabled() && SWING_V2.value("Swing mode")==18) && entity.swinging && !entity.isUsingItem()) {
            boolean right=view==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
            boolean main=right==(entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT);
            if (main==(entity.swingingArm==net.minecraft.world.InteractionHand.MAIN_HAND)) {
                float t=net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
                float arc=(float)Math.sin(Math.PI*entity.getAttackAnim(t));
                if(SWING_V2.isEnabled()) {
                    float travel=arc*arc*SWING_V2.value("Travel")*.01f;
                    float angle=arc*arc*SWING_V2.value("Angle")*(right?-1:1);
                    switch(SWING_V2.value("Style")) {
                        case 1 -> { poses.translate(0,travel*.3f,-travel*2); poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(angle*.4f)); }
                        case 2 -> { poses.translate(0,travel,0); poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(angle*2)); }
                        default -> { poses.translate(right?-travel:travel,travel*.4f,0); poses.mulPose(com.mojang.math.Axis.YP.rotationDegrees(angle)); }
                    }
                } else {
                    poses.translate(0,arc*SWING.value("Lift")*.01f,0);
                    poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((right?-1:1)*arc*SWING.value("Angle")));
                }
            }
        }
        float scale = 1;
        if (SMALL_SHIELD.isEnabled() && stack.has(DataComponents.BLOCKS_ATTACKS)
                && !(entity.isBlocking() && SMALL_SHIELD.on("Keep blocking size"))) scale = SMALL_SHIELD.value("Size") / 100f;
        if (SMALL_TOTEM.isEnabled() && stack.is(Items.TOTEM_OF_UNDYING)) scale = SMALL_TOTEM.value("Size") / 100f;
        if (VIEWMODEL.isEnabled()) {
            String hand = view == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND ? "Right " : "Left ";
            poses.translate(VIEWMODEL.value(hand+"X")*.01f, VIEWMODEL.value(hand+"Y")*.01f, VIEWMODEL.value(hand+"Z")*.01f);
            poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(VIEWMODEL.value(hand+"roll")));
            scale *= VIEWMODEL.value(hand+"size")*.01f;
        }
        if (scale != 1) poses.scale(scale, scale, scale);
    }
    @Inject(method = "renderItem", at = @At("RETURN"))
    private void lon11$restore(LivingEntity entity, ItemStack stack, ItemDisplayContext view, PoseStack poses,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        poses.popPose();
    }
}
