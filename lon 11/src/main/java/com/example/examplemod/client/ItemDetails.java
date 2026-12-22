package com.example.examplemod.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.MapItem;
import net.minecraft.ChatFormatting;
import static com.example.examplemod.client.module.ModuleManager.*;

final class ItemDetails {
    static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            var mc = Minecraft.getInstance();
            if (mc.level == null || mc.options.keyShift.isDown()
                    || com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(),340)
                    || com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(),344)) return;
            if (BOX_TIP.isEnabled()) {
                var box = stack.get(DataComponents.CONTAINER);
                if (box != null) {
                    var contents = new java.util.LinkedHashMap<String,Integer>();
                    for (var item : box.nonEmptyItems())
                        contents.merge(item.getHoverName().getString(),item.getCount(),Integer::sum);
                    if (!contents.isEmpty()) {
                        lines.add(Component.literal("Contents · " + contents.size() + " types").withStyle(ChatFormatting.AQUA));
                        int n=0;
                        for (var entry : contents.entrySet()) {
                            if (++n > 12) { lines.add(Component.literal("+ " + (contents.size()-12) + " more")); break; }
                            lines.add(Component.literal(entry.getValue()+" × "+entry.getKey()).withStyle(ChatFormatting.GRAY));
                        }
                    }
                }
            }
            if (MAP_TIP.isEnabled() && stack.has(DataComponents.MAP_ID)) {
                var map = MapItem.getSavedData(stack,mc.level);
                if (map != null) {
                    lines.add(Component.literal("Center  "+map.centerX+"  "+map.centerZ+"   ·   1 to "+(1<<map.scale)).withStyle(ChatFormatting.AQUA));
                    lines.add(Component.literal(map.dimension.identifier().getPath()).withStyle(ChatFormatting.GRAY));
                }
            }
        });
    }
}
