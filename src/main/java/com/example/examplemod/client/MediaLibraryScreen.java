package com.example.examplemod.client;

import com.example.examplemod.client.media.ClipPlayer;
import com.example.examplemod.client.media.MediaLibrary;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Browses screenshots and recordings, and shows the selected picture. */
public final class MediaLibraryScreen extends Screen {
    private static final Identifier PREVIEW = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "library/preview");
    private final Screen parent;
    private List<Path> files = List.of();
    private int scroll;
    private int filter;
    private int selected = -1;
    private int previewWidth;
    private int previewHeight;
    private boolean previewReady;
    private boolean previewRegistered;
    private boolean fullView;
    private int listTick;
    private int viewLeft;
    private int viewTop;
    private int viewW;
    private int viewH;
    private boolean viewHit;

    public MediaLibraryScreen(Screen parent) {
        super(Component.literal("Library"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.reload();
    }

    private void reload() {
        this.files = MediaLibrary.list();
        if (this.selected >= this.files.size()) {
            this.selected = this.files.isEmpty() ? -1 : 0;
        }
        this.loadPreview();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        ClipPlayer.pump();
        this.viewHit = false;
        if (this.fullView) {
            this.drawFull(graphics);
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            return;
        }
        graphics.fill(0, 0, this.width, this.height, 0xE0101418);
        int x = 16;
        int y = 16;
        int listWidth = Math.min(280, this.width / 2);
        ClickGuiScreen.paintMenuPlate(graphics, x, y, listWidth, this.height - 32, true);
        graphics.text(this.font, "LIBRARY", x + 12, y + 10, ClickGuiScreen.menuInk(true), true);
        String[] filters = {"ALL", "SHOTS", "CLIPS"};
        for (int index = 0; index < filters.length; index++) {
            ClickGuiScreen.drawMenuButton(graphics, this.font, x + 12 + index * 58, y + 26, 54, 16,
                filters[index], this.filter == index);
        }
        int rowY = y + 50;
        int shownIndex = 0;
        int skipped = 0;
        for (int index = 0; index < this.files.size(); index++) {
            Path path = this.files.get(index);
            if (!this.passes(path)) {
                continue;
            }
            if (skipped++ < this.scroll) {
                continue;
            }
            if (rowY > this.height - 28) {
                break;
            }
            ClickGuiScreen.paintMenuPlate(graphics, x + 8, rowY, listWidth - 16, 20, index == this.selected);
            String kind = MediaLibrary.isClip(path) ? "CLIP  " : "SHOT  ";
            graphics.text(this.font, this.trim(kind + path.getFileName(), listWidth - 28), x + 14, rowY + 6,
                ClickGuiScreen.menuInk(index == this.selected), false);
            rowY += 24;
            shownIndex++;
        }
        if (shownIndex == 0) {
            graphics.text(this.font, "Nothing saved yet.", x + 14, y + 56, ClickGuiScreen.menuInk(false), false);
        }

        int viewX = x + listWidth + 12;
        int viewWidth = this.width - viewX - 16;
        ClickGuiScreen.paintMenuPlate(graphics, viewX, y, viewWidth, this.height - 32, true);
        Path current = this.current();
        if (current == null) {
            graphics.text(this.font, "Pick a file.", viewX + 14, y + 16, ClickGuiScreen.menuInk(false), false);
        } else if (MediaLibrary.isClip(current)) {
            graphics.text(this.font, current.getFileName().toString(), viewX + 14, y + 16, ClickGuiScreen.menuInk(true), false);
            if (ClipPlayer.isOpen(current) && !ClipPlayer.ready()) {
                graphics.text(this.font, "Loading the clip.", viewX + 14, y + 34, 0xFF9FB1C2, false);
            } else if (ClipPlayer.isOpen(current) && ClipPlayer.hasFrame()) {
                this.drawFitted(graphics, ClipPlayer.FRAME, viewX + 14, y + 36, viewWidth - 28, this.height - 150,
                    ClipPlayer.width(), ClipPlayer.height());
            } else {
                graphics.text(this.font, "PLAY watches it here.", viewX + 14, y + 34, 0xFF9FB1C2, false);
            }
            ClickGuiScreen.drawMenuButton(graphics, this.font, viewX + 14, this.height - 58, 80, 20, "PLAY", true);
            ClickGuiScreen.drawMenuButton(graphics, this.font, viewX + 100, this.height - 58, 80, 20, "FULL", false);
        } else if (this.previewReady && this.previewWidth > 0) {
            this.drawFitted(graphics, PREVIEW, viewX + 14, y + 14, viewWidth - 28, this.height - 140,
                this.previewWidth, this.previewHeight);
            ClickGuiScreen.drawMenuButton(graphics, this.font, viewX + 14, this.height - 58, 70, 20, "FULL", true);
            ClickGuiScreen.drawMenuButton(graphics, this.font, viewX + 90, this.height - 58, 70, 20, "COPY", false);
            ClickGuiScreen.drawMenuButton(graphics, this.font, viewX + 166, this.height - 58, 70, 20, "OPEN", false);
        } else {
            graphics.text(this.font, "Couldn't open that picture.", viewX + 14, y + 16, 0xFFFF8A98, false);
        }
        ClickGuiScreen.drawMenuButton(graphics, this.font, this.width - 92, 20, 70, 18, "CLOSE", false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        if (this.fullView) {
            if (inside(event.x(), event.y(), 16, this.height - 36, 80, 22)) {
                this.fullView = false;
                return true;
            }
            Path current = this.current();
            if (current != null && inside(event.x(), event.y(), 104, this.height - 36, 80, 22) && !MediaLibrary.isClip(current)) {
                MediaLibrary.copyFile(current);
                return true;
            }
            return true;
        }
        int x = 16;
        int y = 16;
        int listWidth = Math.min(280, this.width / 2);
        if (inside(event.x(), event.y(), this.width - 92, 20, 70, 18)) {
            this.onClose();
            return true;
        }
        for (int index = 0; index < 3; index++) {
            if (inside(event.x(), event.y(), x + 12 + index * 58, y + 26, 54, 16)) {
                this.filter = index;
                this.scroll = 0;
                return true;
            }
        }
        int rowY = y + 50;
        int skipped = 0;
        for (int index = 0; index < this.files.size(); index++) {
            Path path = this.files.get(index);
            if (!this.passes(path)) {
                continue;
            }
            if (skipped++ < this.scroll) {
                continue;
            }
            if (rowY > this.height - 28) {
                break;
            }
            if (inside(event.x(), event.y(), x + 8, rowY, listWidth - 16, 20)) {
                this.selected = index;
                this.fullView = false;
                if (!ClipPlayer.isOpen(path)) {
                    ClipPlayer.close();
                }
                this.loadPreview();
                if (doubleClick && !MediaLibrary.isClip(path)) {
                    this.fullView = true;
                }
                return true;
            }
            rowY += 24;
        }
        int viewX = x + listWidth + 12;
        Path current = this.current();
        if (current != null && MediaLibrary.isClip(current)) {
            if (inside(event.x(), event.y(), viewX + 14, this.height - 58, 80, 20)) {
                ClipPlayer.open(current);
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 100, this.height - 58, 80, 20)) {
                if (!ClipPlayer.isOpen(current)) {
                    ClipPlayer.open(current);
                }
                this.fullView = true;
                return true;
            }
        }
        if (current != null && !MediaLibrary.isClip(current)) {
            if (this.viewHit && inside(event.x(), event.y(), this.viewLeft, this.viewTop, this.viewW, this.viewH)) {
                this.fullView = true;
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 14, this.height - 58, 70, 20)) {
                this.fullView = true;
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 90, this.height - 58, 70, 20)) {
                MediaLibrary.copyFile(current);
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 166, this.height - 58, 70, 20)) {
                MediaLibrary.open(current);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int visible = 0;
        for (Path path : this.files) {
            if (this.passes(path)) {
                visible++;
            }
        }
        int room = Math.max(1, (this.height - 94) / 24);
        this.scroll = Math.max(0, Math.min(this.scroll + (vertical < 0 ? 1 : -1), Math.max(0, visible - room)));
        return true;
    }

    @Override
    public void tick() {
        if (this.fullView || ++this.listTick < 20) {
            return;
        }
        this.listTick = 0;
        Path current = this.current();
        List<Path> fresh = MediaLibrary.list();
        if (fresh.equals(this.files)) {
            return;
        }
        this.files = fresh;
        this.selected = current == null ? -1 : fresh.indexOf(current);
        if (this.selected < 0 && !fresh.isEmpty()) {
            this.selected = 0;
            this.loadPreview();
        }
    }

    @Override
    public void onClose() {
        ClipPlayer.close();
        this.minecraft.gui.setScreen(this.parent);
    }

    private void drawFull(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xFF000000);
        Path current = this.current();
        boolean clip = current != null && MediaLibrary.isClip(current);
        if (clip && ClipPlayer.hasFrame()) {
            this.drawFitted(graphics, ClipPlayer.FRAME, 0, 0, this.width, this.height - 48, ClipPlayer.width(), ClipPlayer.height());
        } else if (!clip && this.previewReady && this.previewWidth > 0) {
            this.drawFitted(graphics, PREVIEW, 0, 0, this.width, this.height - 48, this.previewWidth, this.previewHeight);
        } else if (clip && ClipPlayer.isOpen(current)) {
            graphics.text(this.font, "Loading the clip.", 16, 16, 0xFFF4F7FB, false);
        } else if (clip) {
            graphics.text(this.font, "Press PLAY.", 16, 16, 0xFFF4F7FB, false);
        }
        ClickGuiScreen.drawMenuButton(graphics, this.font, 16, this.height - 36, 80, 22, "BACK", false);
        if (!clip) {
            ClickGuiScreen.drawMenuButton(graphics, this.font, 104, this.height - 36, 80, 22, "COPY", true);
        }
    }

    private void drawFitted(GuiGraphicsExtractor graphics, Identifier texture, int areaX, int areaY, int areaW, int areaH,
                            int imageW, int imageH) {
        float scale = Math.min(areaW / (float) Math.max(1, imageW), areaH / (float) Math.max(1, imageH));
        int drawW = Math.max(1, Math.round(imageW * scale));
        int drawH = Math.max(1, Math.round(imageH * scale));
        int drawX = areaX + (areaW - drawW) / 2;
        int drawY = areaY + Math.max(0, (areaH - drawH) / 2);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, drawX, drawY, 0.0F, 0.0F,
            drawW, drawH, imageW, imageH, imageW, imageH);
        this.viewLeft = drawX;
        this.viewTop = drawY;
        this.viewW = drawW;
        this.viewH = drawH;
        this.viewHit = true;
    }

    private void loadPreview() {
        this.previewReady = false;
        Path path = this.current();
        if (path == null || MediaLibrary.isClip(path)) {
            return;
        }
        try (InputStream input = Files.newInputStream(path)) {
            NativeImage image = NativeImage.read(input);
            this.previewWidth = Math.max(1, image.getWidth());
            this.previewHeight = Math.max(1, image.getHeight());
            DynamicTexture texture = new DynamicTexture(() -> "Lon library preview", image);
            if (this.previewRegistered) {
                this.minecraft.getTextureManager().release(PREVIEW);
            }
            this.minecraft.getTextureManager().register(PREVIEW, texture);
            this.previewRegistered = true;
            texture.upload();
            this.previewReady = true;
        } catch (Exception ignored) {
            this.previewReady = false;
        }
    }

    private Path current() {
        if (this.selected < 0 || this.selected >= this.files.size()) {
            return null;
        }
        return this.files.get(this.selected);
    }

    private boolean passes(Path path) {
        boolean clip = MediaLibrary.isClip(path);
        return this.filter == 0 || (this.filter == 1 && !clip) || (this.filter == 2 && clip);
    }

    private String trim(String text, int width) {
        if (this.font.width(text) <= width) {
            return text;
        }
        while (text.length() > 4 && this.font.width(text + "...") > width) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
