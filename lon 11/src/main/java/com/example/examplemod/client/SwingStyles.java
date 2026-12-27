package com.example.examplemod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import static com.example.examplemod.client.module.ModuleManager.SWING_V2;

/** Corz HandCustomer swing transforms mapped to Lon's settings and Mojang PoseStack. */
public final class SwingStyles {
   private SwingStyles() {}

   private static void handleMultiplyDegrees(PoseStack matrixStack, HumanoidArm arm, float multiplyDegreesFactor, float multiplyDegreesFactor2) {
      int multiplyDegreesFactor3 = arm == HumanoidArm.RIGHT ? 1 : -1;
      float sin = Mth.sin(multiplyDegreesFactor * multiplyDegreesFactor * (float) Math.PI);
      matrixStack.mulPose(Axis.YP.rotationDegrees(multiplyDegreesFactor3 * (45.0F + sin * -20.0F * multiplyDegreesFactor2)));
      float sin2 = Mth.sin(Mth.sqrt(multiplyDegreesFactor) * (float) Math.PI);
      matrixStack.mulPose(Axis.ZP.rotationDegrees(multiplyDegreesFactor3 * sin2 * -20.0F * multiplyDegreesFactor2));
      matrixStack.mulPose(Axis.XP.rotationDegrees(sin2 * -80.0F * multiplyDegreesFactor2));
      matrixStack.mulPose(Axis.YP.rotationDegrees(multiplyDegreesFactor3 * -45.0F));
   }

   public static void render(PoseStack matrixStack, HumanoidArm arm, float swing) {
      float t=Mth.clamp(swing,0f,1f);
      float progress=switch (SWING_V2.value("Progress")) {
         case 1 -> 1f-(float)Math.cos(t * Math.PI / 2);
         case 2 -> (float)Math.sin(t * Math.PI / 2);
         case 3 -> (1f-(float)Math.cos(t * Math.PI))*.5f;
         default -> t;
      };
      float equip=0;
      int sign=arm==HumanoidArm.RIGHT?1:-1;
      float strength=SWING_V2.value("Strength")*.05f;
      String formatText=SWING_V2.setting("Swing mode").display();
      switch (formatText) {
         case "None":
         default:
            break;
         case "Block":
            matrixStack.mulPose(Axis.XP.rotationDegrees(sign * -45));
            matrixStack.mulPose(Axis.ZP.rotationDegrees((float)(sign * 45 + 90.0F * strength * Math.sin(progress * Math.PI))));
            matrixStack.mulPose(Axis.YP.rotationDegrees(sign * -90.0F));
            break;
         case "Smooth":
            handleMultiplyDegrees(matrixStack, arm, progress, strength);
            break;
         case "Akrien":
            if (progress > 0.0F) {
               float sin = Mth.sin(Mth.sqrt(progress) * (float) Math.PI);
               matrixStack.translate(0.0F, equip * -0.2F + 0.02F, 0.02F);
               matrixStack.mulPose(Axis.YP.rotationDegrees(45 * sign));
               matrixStack.mulPose(Axis.XP.rotationDegrees(sin * -85.0F * strength));
               matrixStack.translate(-0.1F * sign, 0.28F, 0.2F);
               matrixStack.mulPose(Axis.XP.rotationDegrees(-85.0F));
            } else {
               handleMultiplyDegrees(matrixStack, arm, progress, strength);
            }
            break;
         case "Stab":
            float sin2 = (float)Math.sin(progress * (Math.PI / 2) * 2.0);
            matrixStack.mulPose(Axis.YP.rotationDegrees(90 * sign));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-70 * sign));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-100.0F - 60.0F * strength * sin2));
            break;
         case "Spin":
            matrixStack.mulPose(Axis.XP.rotationDegrees(-progress * 360.0F * strength * 3.3F));
            break;
         case "Punch":
            float sin3 = (float)Math.sin(progress * (Math.PI / 2) * 2.0);
            matrixStack.mulPose(Axis.YP.rotationDegrees(45.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(sin3 * -40.0F * strength));
            matrixStack.mulPose(Axis.YP.rotationDegrees(30.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-80.0F));
            matrixStack.mulPose(Axis.YP.rotationDegrees(60.0F));
            break;
         case "Down":
            float sin4 = Mth.sin(progress * (float) Math.PI);
            matrixStack.translate(0.0F, -sin4 * 0.8F * strength, 0.0F);
            break;
         case "Custom":
            float sin5 = Mth.sin(Mth.sqrt(progress) * (float) Math.PI);
            float multiplyDegreesFactor5 = (float)SWING_V2.value("Custom X")*.1f;
            float multiplyDegreesFactor6 = (float)SWING_V2.value("Custom Y")*.1f;
            float multiplyDegreesFactor7 = (float)SWING_V2.value("Custom Z")*.1f;
            float multiplyDegreesValue4 = (float)SWING_V2.value("Custom Rotation");
            if (multiplyDegreesValue4 != 0.0F) {
               matrixStack.mulPose(Axis.XP.rotationDegrees(multiplyDegreesValue4));
            }

            matrixStack.mulPose(Axis.YP.rotationDegrees(sign * (45.0F + sin5 * -20.0F * multiplyDegreesFactor5)));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(sign * sin5 * -20.0F * multiplyDegreesFactor6));
            matrixStack.mulPose(Axis.XP.rotationDegrees(sin5 * -80.0F * multiplyDegreesFactor7));
            matrixStack.mulPose(Axis.YP.rotationDegrees(sign * -45.0F));
            break;
         case "Smooth2":
            float multiplyDegreesValue5 = (float)SWING_V2.value("Strength") * 10.0F;
            float sin6 = Mth.sin(progress * progress * (float) Math.PI);
            float sin7 = Mth.sin(Mth.sqrt(progress) * (float) Math.PI);
            matrixStack.mulPose(Axis.YP.rotationDegrees(45.0F + sin6 * (-multiplyDegreesValue5 / 4.0F)));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(sin7 * -(multiplyDegreesValue5 / 4.0F)));
            matrixStack.mulPose(Axis.XP.rotationDegrees(sin7 * -multiplyDegreesValue5));
            matrixStack.mulPose(Axis.YP.rotationDegrees(-45.0F));
            break;
         case "Self":
            float sin8 = Mth.sin(progress * (float) Math.PI);
            matrixStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-30.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-45.0F - (float)SWING_V2.value("Strength") * 10.0F * sin8));
            break;
         case "Forward":
            float sin9 = Mth.sin(Mth.sqrt(progress) * (float) Math.PI);
            matrixStack.translate(0.0, 0.0, -0.3 * sin9);
            matrixStack.mulPose(Axis.XP.rotationDegrees(sin9 * -35.0F));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(sin9 * 35.0F));
            break;
         case "Self2":
            float sin10 = Mth.sin(progress * (float) Math.PI);
            matrixStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-60.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-45.0F - (float)SWING_V2.value("Strength") * 10.0F * sin10));
            break;
         case "Down2":
            float sin11 = Mth.sin(progress * (float) Math.PI);
            matrixStack.translate(0.0F, -(sin11 * (float)SWING_V2.value("Strength") / 24.0F), 0.0F);
            matrixStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-30.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            break;
         case "Touch":
            float sin12 = Mth.sin(progress * (float) Math.PI);
            matrixStack.scale(1.0F, 1.0F, (float)(1.0 + sin12 * SWING_V2.value("Strength") / 4.0));
            matrixStack.translate(0.0F, 0.0F, -0.265F);
            matrixStack.mulPose(Axis.XP.rotationDegrees(-100.0F));
            break;
         case "Curt":
            float sqrt = Mth.sqrt(progress);
            float sin13 = Mth.sin(sqrt * (float) Math.PI);
            float sin14 = Mth.sin(progress * (float) Math.PI);
            matrixStack.translate(0.4F - sin13 * 0.2F, -0.2F + sin13 * 0.3F, -0.5F - sin14 * 0.2F);
            matrixStack.mulPose(Axis.YP.rotationDegrees(91.0F));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-40.0F + sin13 * -100.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-60.0F));
            break;
         case "Pander":
            matrixStack.scale(0.8F, 0.8F, 0.8F);
            float multiplyDegreesValue6 = 1.0F - equip;
            float sin15 = Mth.sin(progress * (float) Math.PI);
            matrixStack.translate(0.3 - sin15 * 0.15F, (double)(0.2F - multiplyDegreesValue6 * 0.12F), (double)(-0.15F - sin15 * 0.13F));
            matrixStack.mulPose(Axis.YP.rotationDegrees(76.0F - 10.0F * sin15));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(-16.0F - 8.0F * sin15));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-83.0F - 26.0F * sin15));
            break;
         case "BlockHit":
            float sin16 = Mth.sin((float)(progress * progress * Math.PI));
            matrixStack.mulPose(Axis.YP.rotationDegrees(45.0F));
            float sin17 = Mth.sin((float)(Mth.sqrt(progress) * Math.PI));
            matrixStack.mulPose(Axis.XP.rotationDegrees(sin16 * -20.0F));
            matrixStack.mulPose(Axis.ZP.rotationDegrees(sin17 * -20.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(sin17 * -80.0F));
            matrixStack.translate(0.4F, 0.2F, 0.2F);
            matrixStack.translate(-0.5F, 0.08F, 0.0F);
            matrixStack.mulPose(Axis.YP.rotationDegrees(20.0F));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-80.0F));
            matrixStack.mulPose(Axis.YP.rotationDegrees(20.0F));
      }
   }
}
