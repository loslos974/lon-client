package com.example.examplemod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import static com.example.examplemod.client.module.ModuleManager.*;

/** Model-space accessories inherit the player's pose and the world's depth buffer. */
public final class AvatarExtras {
    private static final ModelPart BAR=box(0,-.5f,-.5f,14,1,1);
    private static final ModelPart EAR=box(-1,-3,-1,2,3,2);
    private static final ModelPart TAIL=box(-1,-1,0,2,2,5);
    private static ModelPart box(float x,float y,float z,float w,float h,float d) {
        MeshDefinition mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("piece",CubeListBuilder.create().texOffs(0,0).addBox(x,y,z,w,h,d),PartPose.ZERO);
        return LayerDefinition.create(mesh,64,64).bakeRoot();
    }
    private static void draw(ModelPart part,PoseStack pose,SubmitNodeCollector out,Identifier texture,int light,int color) {
        out.submitModelPart(part,pose,RenderTypes.entityTranslucent(texture),light,OverlayTexture.NO_OVERLAY,null,false,false,color,null,0);
    }
    public static void submit(AvatarRenderState state,PoseStack pose,SubmitNodeCollector out,Identifier skin,boolean self) {
        if (MODELS.isEnabled() && MODELS.value("Shape")==4 && (self || MODELS.on("Other players"))) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(state.yRot));
            pose.mulPose(Axis.XP.rotationDegrees(state.xRot));
            for(int side=-1;side<=1;side+=2) {
                pose.pushPose();
                pose.translate(side*.17,-.48,0);
                pose.mulPose(Axis.ZP.rotationDegrees(side*(14+5*(float)Math.sin(state.ageInTicks*.12))));
                draw(EAR,pose,out,skin,state.lightCoords,-1);
                pose.popPose();
            }
            pose.popPose();
            pose.pushPose();
            pose.translate(0,.67,.12);
            for(int i=0;i<3;i++) {
                pose.mulPose(Axis.YP.rotationDegrees(16*(float)Math.sin(state.ageInTicks*.11-i*.6)));
                pose.mulPose(Axis.XP.rotationDegrees(i==0?-24:28));
                draw(TAIL,pose,out,skin,state.lightCoords,-1);
                pose.translate(0,0,.28);
            }
            pose.popPose();
        }
        if(!self || !WINGS.isEnabled())return;
        float beat=(float)Math.sin(state.ageInTicks*.025*WINGS.value("Speed"));
        float size=WINGS.value("Size")*.01f;
        int tint=(WINGS.value("Opacity")*255/100<<24)|(ExampleModClient.instance.config.color()&0xffffff);
        for(int side=-1;side<=1;side+=2) {
            pose.pushPose();
            pose.translate(.13*side,.25,.17);
            pose.mulPose(Axis.YP.rotationDegrees((side==1?0:180)-side*(24+beat*16)));
            pose.scale(size,size,size);
            for(int i=0;i<9;i++) {
                pose.pushPose();
                pose.translate(0,i*.027,0);
                pose.mulPose(Axis.ZP.rotationDegrees(-42+i*9+beat*6));
                pose.scale(1.65f-.085f*i,.86f,.86f);
                draw(BAR,pose,out,skin,0xf000f0,tint);
                pose.popPose();
            }
            pose.popPose();
        }
    }
}
