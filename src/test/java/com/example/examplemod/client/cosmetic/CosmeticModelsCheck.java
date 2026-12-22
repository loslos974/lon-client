package com.example.examplemod.client.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;

import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.util.Arrays;
import java.util.HashSet;

/** Checks the same geometry that is submitted to the player and the wardrobe preview. */
public final class CosmeticModelsCheck {
    private CosmeticModelsCheck() {}

    public static void main(String[] args) throws IOException {
        int columns = 7, size = CosmeticPreview.SIZE;
        String[] companions={"DRONE","CUBE","JELLY","CRYSTAL"};
        int count = CosmeticWardrobe.HATS.length + CosmeticWardrobe.AURAS.length + companions.length;
        var sheet = new BufferedImage(columns * 133, ((count + columns - 1) / columns) * 137, BufferedImage.TYPE_INT_RGB);
        var canvas = sheet.createGraphics();
        canvas.setColor(new Color(0x0C1120));
        canvas.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        var seen = new HashSet<Integer>();
        for (String[] names : new String[][]{CosmeticWardrobe.HATS,CosmeticWardrobe.AURAS,companions}) {
            boolean hat=names==CosmeticWardrobe.HATS;
            for (int i = 0; i < names.length; i++) {
                String name = names[i];
                int[] image = CosmeticPreview.render(hat, names==companions ? -i-1 : i, -1);
                int visible = 0;
                for (int pixel : image) {
                    if (pixel == 0) continue;
                    if ((pixel >>> 24) != 255) throw new AssertionError(name + " translucent face");
                    visible++;
                }
                if (visible < 32 || !seen.add(Arrays.hashCode(image))) {
                    throw new AssertionError(name + " empty or duplicate preview");
                }
                int number = seen.size() - 1;
                int x = number % columns * 133, y = number / columns * 137;
                canvas.setColor(new Color(0x1C283D));
                canvas.fillRoundRect(x + 4, y + 4, 125, 129, 14, 14);
                var tile = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                tile.setRGB(0, 0, size, size, image, 0, size);
                canvas.drawImage(tile, x + 18, y + 9, null);
                canvas.setColor(new Color(hat ? 0xFAD49F : 0x91D9FF));
                canvas.drawString(name, x + (133 - canvas.getFontMetrics().stringWidth(name)) / 2, y + 121);
                PoseStack stack = new PoseStack();
                var root = stack.last();
                CosmeticWardrobe.Draw check = (pose, mesh) -> {
                    if (mesh.faces().isEmpty() || !pose.last().pose().isFinite()
                        || !pose.last().normal().isFinite() || pose.last().pose().determinant() <= 0) {
                        throw new AssertionError(name + " invalid or mirrored transform");
                    }
                    for (var face : mesh.faces()) {
                        if (!face.normal().isFinite() || (face.color() >>> 24) != 255) throw new AssertionError(name);
                    }
                };
                for (float time : new float[]{0, 0.5F, 14.2F, 1074.75F}) {
                    if (hat) CosmeticWardrobe.hat(i, time, stack, check);
                    else if (names==companions) CosmeticWardrobe.companion(i+1,time,stack,check);
                    else {
                        CosmeticWardrobe.aura(i, time, stack, check);
                        CosmeticWardrobe.aura(i, time, stack, 1, check);
                    }
                    if (stack.last() != root) throw new AssertionError(name + " leaked model transform");
                }
            }
        }
        canvas.dispose();
        com.example.examplemod.client.render.HeldModelsCheck.verify();
        for(boolean medal:new boolean[]{true,false}) {
            CosmeticMesh model=NoticeIcons.model(medal);
            var views=new HashSet<Integer>();
            for(int frame=0;frame<48;frame++) {
                int[] image=CosmeticPreview.render(false,0,-1,model,frame*7.5f);
                if (Arrays.stream(image).noneMatch(pixel->pixel!=0)) throw new AssertionError("empty notice");
                views.add(Arrays.hashCode(image));
            }
            if (views.size()<8) throw new AssertionError("static notice icon");
        }
        ImageIO.write(sheet, "png", new File("wardrobe.png"));
        System.out.println("Checked " + seen.size() + " distinct, opaque cosmetic models and previews.");
    }
}
