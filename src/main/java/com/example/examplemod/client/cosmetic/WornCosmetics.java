package com.example.examplemod.client.cosmetic;

import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/** Uses the animated player joints and the same packed light as the player's skin. */
public final class WornCosmetics {
    private static final CosmeticPreview HAT = new CosmeticPreview(true);
    private static final CosmeticPreview AURA = new CosmeticPreview(false);
    private static final float PIXEL = 1.0F / 16;

    private static float lift;
    private static long lastWing;
    private WornCosmetics() {}

    public static Identifier hatTexture(int choice) {
        return HAT.texture(choice, ModuleManager.COSMETICS.hatTint());
    }

    public static Identifier auraTexture(int choice) {
        return AURA.texture(choice, ModuleManager.COSMETICS.auraTint());
    }

    public static void submit(AvatarRenderState state, PlayerModel model, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft client = Minecraft.getInstance();
        var wardrobe = ModuleManager.COSMETICS;
        if (client.player == null || state.id != client.player.getId() || state.isInvisible || state.isSpectator
            || !wardrobe.isEnabled() || (client.options.getCameraType().isFirstPerson()
                && !(client.gui.screen() instanceof InventoryScreen)
                && !(client.gui.screen() instanceof com.example.examplemod.client.ClickGuiScreen))) return;
        int light = state.lightCoords;
        if (wardrobe.areHatsEnabled()) {
            int tint = wardrobe.hatTint();
            pose.pushPose();
            model.head.translateAndRotate(pose);
            boolean helmet = !state.headEquipment.isEmpty();
            pose.translate(0, -(helmet ? 9.15F : 8.53F) * PIXEL, 0);
            float width = helmet ? PIXEL * 1.12F : PIXEL;
            pose.scale(width, -PIXEL, -width);
            CosmeticWardrobe.hat(wardrobe.getHatChoice(), state.ageInTicks, pose,
                (transform, mesh) -> mesh.submit(transform, collector, light, tint));
            pose.popPose();
        }
        if (wardrobe.areAurasEnabled() || wardrobe.companion()!=0) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            pose.translate(0, 9.0F * PIXEL, 0);
            pose.scale(PIXEL, -PIXEL, -PIXEL);
            int tint = wardrobe.auraTint();
            var player = client.player;
            long now = System.nanoTime();
            float target = player.isFallFlying() || player.getAbilities().flying ? 1
                : (float) Math.min(.65, player.getDeltaMovement().horizontalDistance() * 2);
            lift += (target - lift) * (float) -Math.expm1(-Math.min(.15, (now-lastWing)*1e-9) * 9);
            lastWing = now;
            float time = wardrobe.auraTime(state.ageInTicks);
            CosmeticWardrobe.Draw draw = (transform, mesh) -> mesh.submit(transform, collector, light, tint);
            if (wardrobe.areAurasEnabled()) CosmeticWardrobe.aura(wardrobe.getAuraChoice(), time, pose, lift, draw);
            if (wardrobe.companion()!=0) CosmeticWardrobe.companion(wardrobe.companion(),time,pose,draw);
            pose.popPose();
        }
    }
}
