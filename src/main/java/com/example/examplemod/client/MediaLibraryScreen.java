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
        StudioUi.scrim(graphics, this.width, this.height, 1.0F);
        int x = 16;
        int y = 16;
        int listWidth = Math.min(280, this.width / 2);
        int panelH = this.height - 32;
        StudioUi.window(graphics, x, y, listWidth, panelH, 1.0F);
        StudioUi.title(graphics, this.font, "LIBRARY", x + 12, y + 10, listWidth - 24);
        StudioUi.rule(graphics, x + StudioUi.PAD, x + listWidth - StudioUi.PAD, y + StudioUi.TITLE_H);
        String[] filters = {"ALL", "SHOTS", "CLIPS"};
        for (int index = 0; index < filters.length; index++) {
            StudioUi.button(graphics, this.font, x + 12 + index * 58, y + 30, 54, StudioUi.CONTROL_H,
                filters[index], this.filter == index ? 1.0F : 0.0F, 0.0F, true);
        }
        int rowY = y + 56;
        int shownIndex = 0;
        int skipped = 0;
        StudioUi.clip(graphics, x + 8, rowY, listWidth - 16, Math.max(0, this.height - 28 - rowY));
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
            StudioUi.row(graphics, x + 8, rowY, listWidth - 16, StudioUi.CONTROL_H, index == this.selected, 0.0F);
            String kind = MediaLibrary.isClip(path) ? "CLIP  " : "SHOT  ";
            StudioUi.label(graphics, this.font, kind + path.getFileName(), x + 14, rowY + 6, listWidth - 28,
                index == this.selected ? StudioUi.titleInk() : StudioUi.bodyInk());
            rowY += StudioUi.CONTROL_H + StudioUi.GAP;
            shownIndex++;
        }
        StudioUi.unclip(graphics);
        if (shownIndex == 0) {
            StudioUi.label(graphics, this.font, "Nothing saved yet.", x + 14, y + 60, listWidth - 28, StudioUi.muted());
        }

        int viewX = x + listWidth + 12;
        int viewWidth = this.width - viewX - 16;
        StudioUi.window(graphics, viewX, y, viewWidth, panelH, 1.0F);
        Path current = this.current();
        if (current == null) {
            StudioUi.label(graphics, this.font, "Pick a file.", viewX + 14, y + 16, viewWidth - 28, StudioUi.muted());
        } else if (MediaLibrary.isClip(current)) {
            StudioUi.label(graphics, this.font, current.getFileName().toString(), viewX + 14, y + 16, viewWidth - 28, StudioUi.titleInk());
            if (ClipPlayer.isOpen(current) && !ClipPlayer.ready()) {
                StudioUi.label(graphics, this.font, "Loading the clip.", viewX + 14, y + 34, viewWidth - 28, StudioUi.muted());
            } else if (ClipPlayer.isOpen(current) && ClipPlayer.hasFrame()) {
                this.drawFitted(graphics, ClipPlayer.FRAME, viewX + 14, y + 36, viewWidth - 28, this.height - 150,
                    ClipPlayer.width(), ClipPlayer.height());
            } else {
                StudioUi.label(graphics, this.font, "PLAY watches it here.", viewX + 14, y + 34, viewWidth - 28, StudioUi.muted());
            }
            StudioUi.button(graphics, this.font, viewX + 14, this.height - 58, 80, StudioUi.CONTROL_H, "PLAY", 1.0F, 0.0F, true);
            StudioUi.button(graphics, this.font, viewX + 100, this.height - 58, 80, StudioUi.CONTROL_H, "FULL", 0.0F, 0.0F, true);
        } else if (this.previewReady && this.previewWidth > 0) {
            this.drawFitted(graphics, PREVIEW, viewX + 14, y + 14, viewWidth - 28, this.height - 140,
                this.previewWidth, this.previewHeight);
            StudioUi.button(graphics, this.font, viewX + 14, this.height - 58, 70, StudioUi.CONTROL_H, "FULL", 1.0F, 0.0F, true);
            StudioUi.button(graphics, this.font, viewX + 90, this.height - 58, 70, StudioUi.CONTROL_H, "COPY", 0.0F, 0.0F, true);
            StudioUi.button(graphics, this.font, viewX + 166, this.height - 58, 70, StudioUi.CONTROL_H, "OPEN", 0.0F, 0.0F, true);
        } else {
            StudioUi.label(graphics, this.font, "Couldn't open that picture.", viewX + 14, y + 16, viewWidth - 28, StudioUi.danger());
        }
        StudioUi.button(graphics, this.font, this.width - 92, 20, 70, StudioUi.CONTROL_H, "CLOSE", 0.0F, 0.0F, true);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        if (this.fullView) {
            if (inside(event.x(), event.y(), 16, this.height - 36, 80, StudioUi.CONTROL_H)) {
                this.fullView = false;
                return true;
            }
            Path current = this.current();
            if (current != null && inside(event.x(), event.y(), 104, this.height - 36, 80, StudioUi.CONTROL_H) && !MediaLibrary.isClip(current)) {
                MediaLibrary.copyFile(current);
                return true;
            }
            return true;
        }
        int x = 16;
        int y = 16;
        int listWidth = Math.min(280, this.width / 2);
        if (inside(event.x(), event.y(), this.width - 92, 20, 70, StudioUi.CONTROL_H)) {
            this.onClose();
            return true;
        }
        for (int index = 0; index < 3; index++) {
            if (inside(event.x(), event.y(), x + 12 + index * 58, y + 30, 54, StudioUi.CONTROL_H)) {
                this.filter = index;
                this.scroll = 0;
                return true;
            }
        }
        int rowY = y + 56;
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
            if (inside(event.x(), event.y(), x + 8, rowY, listWidth - 16, StudioUi.CONTROL_H)) {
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
            rowY += StudioUi.CONTROL_H + StudioUi.GAP;
        }
        int viewX = x + listWidth + 12;
        Path current = this.current();
        if (current != null && MediaLibrary.isClip(current)) {
            if (inside(event.x(), event.y(), viewX + 14, this.height - 58, 80, StudioUi.CONTROL_H)) {
                ClipPlayer.open(current);
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 100, this.height - 58, 80, StudioUi.CONTROL_H)) {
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
            if (inside(event.x(), event.y(), viewX + 14, this.height - 58, 70, StudioUi.CONTROL_H)) {
                this.fullView = true;
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 90, this.height - 58, 70, StudioUi.CONTROL_H)) {
                MediaLibrary.copyFile(current);
                return true;
            }
            if (inside(event.x(), event.y(), viewX + 166, this.height - 58, 70, StudioUi.CONTROL_H)) {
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
        StudioUi.button(graphics, this.font, 16, this.height - 36, 80, StudioUi.CONTROL_H, "BACK", 0.0F, 0.0F, true);
        if (!clip) {
            StudioUi.button(graphics, this.font, 104, this.height - 36, 80, StudioUi.CONTROL_H, "COPY", 1.0F, 0.0F, true);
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

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return StudioUi.inside(x, y, left, top, width, height);
    }
}
