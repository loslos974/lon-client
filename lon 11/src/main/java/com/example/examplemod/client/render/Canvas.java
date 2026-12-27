package com.example.examplemod.client.render;

import java.util.Arrays;

import static com.example.examplemod.client.GuiMotion.lerpArgb;

/** One ordered, clipped batch for text, curves and icons. Coordinates are logical UI pixels. */
public final class Canvas {
    static final int STRIDE = 12;
    float[] vertices = new float[512 * STRIDE];
    int[] colors = new int[512 * 2];
    int count;
    public final Atlas atlas;
    public float width, height, density;
    private float xMin, yMin, xMax, yMax, opacity = 1;

    public Canvas(Atlas atlas) { this.atlas = atlas; }

    public void begin(float width, float height, float scale) {
        this.width = width;
        this.height = height;
        density = scale;
        opacity = 1;
        count = theme = 0;
        unclip();
    }

    public void clip(float x, float y, float w, float h) {
        xMin = x; yMin = y; xMax = x + w; yMax = y + h;
    }
    public void unclip() { clip(0, 0, width, height); }
    public void opacity(float alpha) { opacity = Math.clamp(alpha, 0f, 1f); }
    public static int alpha(int color, float factor) {
        return color & 0xffffff | Math.round((color >>> 24) * Math.clamp(factor, 0f, 1f)) << 24;
    }
    // A panel is a contiguous batch. Drop the entire batch when the island covers it.
    public void discardSince(int start) { if(start>=0 && start<=count)count=start; }
    private int theme;
    public void theme(int style) { theme=style; }
    public boolean glass(){return theme==3;}
    public void lens(float x,float y,float w,float h,float radius) {
        if(w<5 || h<5)return;
        float r=Math.min(radius,Math.min(w,h)*.5f);
        round(x,y,w,h,r,0x20d2f1ff);
        float span=Math.max(1,w-r*2);
        fill(x+r,y,span,1,0x89ffffff);
        fill(x+r,y+h-1,span,1,0x486fcfff);
        if(h>2*r) {
            gradient(x,y+r,1,h-2*r,0x84ffffff,0x14caefff);
            gradient(x+w-1,y+r,1,h-2*r,0x17ddffff,0x619fe4ff);
        }
        for(int k=0;k<4;k++){
            float cx=(k==0 || k==3)?x+w-r:x+r,cy=k<2?y+h-r:y+r;
            for(int i=0;i<6;i++){
                double a=(k+i/6d)*Math.PI*.5,b=a+Math.PI/12;
                line(cx+r*(float)Math.cos(a),cy+r*(float)Math.sin(a),cx+r*(float)Math.cos(b),cy+r*(float)Math.sin(b),
                    1,k==2?0x95ffffff:k==0?0x527ecfff:0x39ffffff);
            }
        }
        if(span>4)gradient(x+r,y+1,span,Math.min(32,h*.45f),0x17ffffff,0x00ffffff);
    }
    private int ink(int color) {
        if(theme==0)return color;
        int rgb=color&0xffffff;
        if(glass()){
            int opacity=color>>>24;
            return switch(rgb) {
                case 0x10141c,0x0b101a -> (opacity*77/100<<24)|0x0b1c33;
                case 0x141923,0x1a202c,0x253243 -> (opacity*46/100<<24)|0x294364;
                case 0x242d3b,0x333e4c,0x384051 -> (opacity*42/100<<24)|0x739abc;
                case 0x2a3242 -> (opacity*26/100<<24)|0xd1edff;
                case 0x8b99af,0x66738a -> (opacity<<24)|0xb0cbe3;
                case 0xb1bdcf -> (opacity<<24)|0xd4e7fa;
                default -> color;
            };
        }
        int tinted=switch(rgb) {
            case 0x10141c,0x0b101a -> theme==1?0x06100c:0xf8f9fb;
            case 0x141923,0x1a202c,0x253243 -> theme==1?0x0b2117:0xe4edff;
            case 0x242d3b,0x333e4c -> theme==1?0x163c26:0xcbdcf7;
            case 0x2a3242,0x384051 -> theme==1?0x1e6b3a:0x8cacdf;
            case 0xf2f6fb -> theme==1?0xd8ffe6:0x0c2355;
            case 0xb1bdcf -> theme==1?0x9de6b6:0x27477e;
            case 0x8b99af,0x66738a -> theme==1?0x7dcaa0:0x46608c;
            case 0xffcd7b -> theme==1?rgb:0x894900;
            case 0xff827f -> theme==1?rgb:0xb52a45;
            default -> rgb;
        };
        return color&0xff000000 | tinted;
    }
    public int quads() { return count; }

    private void push(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3,
                      float u, float v, float u2, float v2, int top, int bottom) {
        if (count * 2 == colors.length) {
            vertices = Arrays.copyOf(vertices, vertices.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
        }
        int i = count * STRIDE;
        vertices[i] = x0; vertices[i + 1] = y0;
        vertices[i + 2] = x1; vertices[i + 3] = y1;
        vertices[i + 4] = x2; vertices[i + 5] = y2;
        vertices[i + 6] = x3; vertices[i + 7] = y3;
        vertices[i + 8] = u / Atlas.WIDTH; vertices[i + 9] = v / Atlas.HEIGHT;
        vertices[i + 10] = u2 / Atlas.WIDTH; vertices[i + 11] = v2 / Atlas.HEIGHT;
        if(theme!=0){top=ink(top);bottom=ink(bottom);}
        colors[count * 2] = opacity == 1 ? top : alpha(top, opacity);
        colors[count * 2 + 1] = opacity == 1 ? bottom : alpha(bottom, opacity);
        count++;
    }

    private void quad(float x, float y, float w, float h, float u, float v, float tw, float th, int top, int bottom) {
        if (w <= 0 || h <= 0 || x >= xMax || y >= yMax || x + w <= xMin || y + h <= yMin || (top | bottom) >>> 24 == 0) return;
        float l = Math.max(xMin, x), t = Math.max(yMin, y), r = Math.min(xMax, x + w), b = Math.min(yMax, y + h);
        float dy0 = (t - y) / h, dy1 = (b - y) / h;
        push(l, t, l, b, r, b, r, t, u + (l - x) * tw / w, v + dy0 * th,
            u + (r - x) * tw / w, v + dy1 * th, t == y ? top : lerpArgb(top, bottom, dy0),
            b == y + h ? bottom : lerpArgb(top, bottom, dy1));
    }

    public void fill(float x, float y, float w, float h, int color) { gradient(x, y, w, h, color, color); }
    public void gradient(float x, float y, float w, float h, int top, int bottom) {
        quad(x, y, w, h, atlas.solid.x() + 1, atlas.solid.y() + 1, 2, 2, top, bottom);
    }

    public void round(float x, float y, float w, float h, float radius, int color) {
        if (radius < .5f) fill(x, y, w, h, color);
        else nineSlice(atlas.rounded, x, y, w, h, radius, color);
    }
    public void shadow(float x, float y, float w, float h, float blur, int color) {
        nineSlice(atlas.shadow, x - blur, y - blur, w + blur * 2, h + blur * 2, blur * 1.6f, color);
    }

    private void nineSlice(Atlas.Region r, float x, float y, float w, float h, float radius, int color) {
        if (w <= 0 || h <= 0 || y >= yMax || y + h <= yMin || color >>> 24 == 0) return;
        float a = Math.min(radius, Math.min(w, h) / 2), b = r.w() / 2f - 2;
        float mw = w - 2 * a, mh = h - 2 * a, tx = r.x(), ty = r.y();
        for (int i = 0; i < 3; i++) {
            float dy = y + (i == 0 ? 0 : i == 1 ? a : h - a);
            float sh = i == 1 ? mh : a;
            float v = ty + (i == 0 ? 0 : i == 1 ? b : b + 4);
            float th = i == 1 ? 4 : b;
            if (sh <= 0) continue;
            quad(x, dy, a, sh, tx, v, b, th, color, color);
            if (mw > 0) quad(x + a, dy, mw, sh, tx + b, v, 4, th, color, color);
            quad(x + w - a, dy, a, sh, tx + b + 4, v, b, th, color, color);
        }
    }

    public void circle(float cx, float cy, float radius, int color) { round(cx - radius, cy - radius, 2 * radius, 2 * radius, radius, color); }
    public void icon(Icon icon, float x, float y, float size, int color) {
        Atlas.Region r = atlas.icons.get(icon);
        quad(x, y, size, size, r.x(), r.y(), r.w(), r.h(), color, color);
    }
    public void rotated(Icon icon, float cx, float cy, float size, double radians, int color) {
        Atlas.Region r = atlas.icons.get(icon);
        float c = (float) Math.cos(radians) * size / 2, s = (float) Math.sin(radians) * size / 2;
        push(cx - c + s, cy - s - c, cx - c - s, cy - s + c, cx + c - s, cy + s + c, cx + c + s, cy + s - c,
            r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), color, color);
    }
    public void face(float x0,float y0,float x1,float y1,float x2,float y2,float x3,float y3,int color) {
        var r=atlas.solid;
        push(x0,y0,x1,y1,x2,y2,x3,y3,r.x()+1,r.y()+1,r.x()+3,r.y()+3,color,color);
    }
    public void line(float x0, float y0, float x1, float y1, float width, int color) {
        float length = (float) Math.hypot(x1 - x0, y1 - y0);
        if (length < .01f || width <= 0) return;
        float dx = (y0 - y1) * width / (2 * length), dy = (x1 - x0) * width / (2 * length);
        var r = atlas.solid;
        push(x0 - dx, y0 - dy, x0 + dx, y0 + dy, x1 + dx, y1 + dy, x1 - dx, y1 - dy,
            r.x() + 1, r.y() + 1, r.x() + 3, r.y() + 3, color, color);
    }
    public void ring(float x, float y, float radius, float thickness, int color) {
        int segments = Math.clamp(Math.round(radius * 3), 16, 80);
        float px = x + radius, py = y;
        for (int i = 1; i <= segments; i++) {
            double angle = Math.PI * 2 * i / segments;
            float nx = x + (float) Math.cos(angle) * radius, ny = y + (float) Math.sin(angle) * radius;
            line(px, py, nx, ny, thickness, color);
            px = nx; py = ny;
        }
    }

    public float measure(String text, float size, boolean bold) {
        Atlas.Face face = atlas.face(size * density, bold);
        float width = 0;
        for (int i = 0; i < text.length(); i++) width += face.glyph(text.charAt(i)).advance();
        return width * size / face.size;
    }
    public String fit(String text, float size, boolean bold, float maxWidth) {
        if (measure(text, size, bold) <= maxWidth) return text;
        Atlas.Face face = atlas.face(size * density, bold);
        float room = maxWidth * face.size / size - face.glyph('…').advance();
        int end = 0;
        while (end < text.length() && (room -= face.glyph(text.charAt(end)).advance()) >= 0) end++;
        return text.substring(0, end) + "…";
    }
    public float text(String text, float x, float middleY, float size, int color, boolean bold) {
        Atlas.Face face = atlas.face(size * density, bold);
        float scale = size / face.size;
        float baseline = Math.round((middleY + face.baseline * scale) * density) / density;
        for (int i = 0; i < text.length(); i++) {
            Atlas.Glyph glyph = face.glyph(text.charAt(i));
            Atlas.Region r = glyph.area();
            if (text.charAt(i) != ' ') {
                quad(x + glyph.dx() * scale, baseline + glyph.dy() * scale, r.w() * scale, r.h() * scale,
                    r.x(), r.y(), r.w(), r.h(), color, color);
            }
            x += glyph.advance() * scale;
        }
        return x;
    }
    public void center(String text, float x, float y, float size, int color, boolean bold) {
        text(text, x - measure(text, size, bold) / 2, y, size, color, bold);
    }
    public void right(String text, float x, float y, float size, int color, boolean bold) {
        text(text, x - measure(text, size, bold), y, size, color, bold);
    }
}
