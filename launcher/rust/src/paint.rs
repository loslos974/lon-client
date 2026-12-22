use std::{cell::RefCell, collections::HashMap, ptr::null_mut};
use windows_sys::Win32::Graphics::{Gdi::*, GdiPlus::*};
pub fn wide(s: &str) -> Vec<u16> {
    s.encode_utf16().chain([0]).collect()
}
pub type Box2 = [i32; 4];
pub fn inside([x, y, w, h]: Box2, (a, b): (i32, i32)) -> bool {
    a >= x && b >= y && a < x + w && b < y + h
}
pub fn mix(a: u32, b: u32, t: f32) -> u32 {
    [0, 8, 16]
        .into_iter()
        .map(|s| {
            let x = ((a >> s) & 255) as f32;
            let y = ((b >> s) & 255) as f32;
            ((x + (y - x) * t) as u32) << s
        })
        .sum()
}
pub struct Frame {
    dc: HDC,
    g: *mut GpGraphics,
    surface: *mut GpBitmap,
    fonts: RefCell<HashMap<(i32, i32), *mut GpFont>>,
    formats: [*mut GpStringFormat; 3],
    old: HGDIOBJ,
    bmp: HBITMAP,
    pub w: i32,
    pub h: i32,
}
impl Frame {
    pub unsafe fn new(target: HDC, w: i32, h: i32) -> Self {
        let dc = CreateCompatibleDC(target);
        // GDI and GDI+ share a top-down DIB. No per-shape readback from the display.
        let mut info: BITMAPINFO = std::mem::zeroed();
        info.bmiHeader.biSize = std::mem::size_of::<BITMAPINFOHEADER>() as u32;
        info.bmiHeader.biWidth = w;
        info.bmiHeader.biHeight = -h;
        info.bmiHeader.biPlanes = 1;
        info.bmiHeader.biBitCount = 32;
        info.bmiHeader.biCompression = BI_RGB;
        let mut bits = null_mut();
        let mut bmp = CreateDIBSection(dc, &info, DIB_RGB_COLORS, &mut bits, 0, 0);
        if bmp == 0 {
            bmp = CreateCompatibleBitmap(target, w, h);
        }
        let old = SelectObject(dc, bmp);
        let mut g = null_mut();
        let mut surface = null_mut();
        const PIXEL_FORMAT_32BPP_RGB: i32 = 0x22009;
        if !bits.is_null()
            && GdipCreateBitmapFromScan0(
                w,
                h,
                w * 4,
                PIXEL_FORMAT_32BPP_RGB,
                bits as _,
                &mut surface,
            ) == 0
        {
            GdipGetImageGraphicsContext(surface as _, &mut g);
        }
        if g.is_null() {
            GdipCreateFromHDC(dc, &mut g);
        }
        GdipSetSmoothingMode(g, SmoothingModeAntiAlias);
        GdipSetTextRenderingHint(g, TextRenderingHintAntiAliasGridFit);
        let formats = [
            StringAlignmentNear,
            StringAlignmentCenter,
            StringAlignmentFar,
        ]
        .map(|align| {
            let mut fmt = null_mut();
            GdipCreateStringFormat(StringFormatFlagsNoWrap, 0, &mut fmt);
            GdipSetStringFormatAlign(fmt, align);
            GdipSetStringFormatLineAlign(fmt, StringAlignmentCenter);
            GdipSetStringFormatTrimming(fmt, StringTrimmingEllipsisCharacter);
            fmt
        });
        Self {
            surface,
            formats,
            fonts: RefCell::new(HashMap::new()),
            dc,
            old,
            bmp,
            w,
            h,
            g,
        }
    }

    pub fn gradient(&self, [x, y, w, h]: Box2, radius: i32, top: u32, bottom: u32, border: u32) {
        if w <= 0 || h <= 0 {
            return;
        }
        unsafe {
            let mut path = null_mut();
            GdipCreatePath(FillModeWinding, &mut path);
            let d = (radius * 2).min(w).min(h);
            if d > 0 {
                for (l, t, a) in [
                    (x, y, 180.),
                    (x + w - d, y, 270.),
                    (x + w - d, y + h - d, 0.),
                    (x, y + h - d, 90.),
                ] {
                    GdipAddPathArcI(path, l, t, d, d, a, 90.);
                }
                GdipClosePathFigure(path);
            } else {
                GdipAddPathRectangleI(path, x, y, w, h);
            }
            let brush = if top == bottom {
                let mut b = null_mut();
                GdipCreateSolidFill(top, &mut b);
                b as *mut GpBrush
            } else {
                let mut b = null_mut();
                GdipCreateLineBrushFromRectI(
                    &Rect {
                        X: x,
                        Y: y,
                        Width: w,
                        Height: h,
                    },
                    top,
                    bottom,
                    LinearGradientModeVertical,
                    WrapModeTileFlipXY,
                    &mut b,
                );
                b as *mut GpBrush
            };
            GdipFillPath(self.g, brush, path);
            GdipDeleteBrush(brush);
            if border != 0 {
                let mut pen = null_mut();
                GdipCreatePen1(border, 1., UnitPixel, &mut pen);
                GdipDrawPath(self.g, pen, path);
                GdipDeletePen(pen);
            }
            GdipDeletePath(path);
        }
    }
    pub fn panel(&self, r: Box2, radius: i32, color: u32, border: u32) {
        self.gradient(r, radius, color, color, border)
    }
    pub fn dot(&self, x: f32, y: f32, size: f32, color: u32) {
        unsafe {
            let mut b = null_mut();
            GdipCreateSolidFill(color, &mut b);
            GdipFillEllipse(self.g, b as _, x - size, y - size, size * 2., size * 2.);
            GdipDeleteBrush(b as _);
        }
    }
    pub fn line(&self, x: i32, y: i32, x2: i32, y2: i32, width: f32, color: u32) {
        unsafe {
            let mut pen = null_mut();
            GdipCreatePen1(color, width, UnitPixel, &mut pen);
            GdipDrawLineI(self.g, pen, x, y, x2, y2);
            GdipDeletePen(pen);
        }
    }
    pub fn mark(&self, x: i32, y: i32, d: i32) {
        for (pts, c) in [
            (
                [(0, 95), (35, 6), (59, 6), (34, 72), (80, 72), (70, 95)],
                0xff48cdff,
            ),
            (
                [(49, 61), (72, 6), (96, 6), (73, 61), (64, 61), (60, 61)],
                0xffa3f5ff,
            ),
        ] {
            unsafe {
                let points = pts.map(|(px, py)| Point {
                    X: x + px * d / 100,
                    Y: y + py * d / 100,
                });
                let mut brush = null_mut();
                GdipCreateSolidFill(c, &mut brush);
                GdipFillPolygonI(self.g, brush as _, points.as_ptr(), 6, FillModeWinding);
                GdipDeleteBrush(brush as _);
            }
        }
    }
    pub fn label(&self, [x, y, w, h]: Box2, size: i32, weight: i32, c: u32, s: &str, align: u32) {
        if w <= 0 {
            return;
        }
        unsafe {
            let mut fonts = self.fonts.borrow_mut();
            let font = *fonts.entry((weight, size)).or_insert_with(|| {
                let face = match weight {
                    1 => "Segoe MDL2 Assets",
                    900 => "Arial Black",
                    600 => "Segoe UI Semibold",
                    _ => "Segoe UI",
                };
                let mut family = null_mut();
                if GdipCreateFontFamilyFromName(wide(face).as_ptr(), null_mut(), &mut family) != 0 {
                    GdipGetGenericFontFamilySansSerif(&mut family);
                }
                let mut font = null_mut();
                GdipCreateFont(
                    family,
                    size as f32,
                    if weight == 700 {
                        FontStyleBold
                    } else {
                        FontStyleRegular
                    },
                    UnitPixel,
                    &mut font,
                );
                GdipDeleteFontFamily(family);
                font
            });
            let mut b = null_mut();
            GdipCreateSolidFill(c | 0xff000000, &mut b);
            let bounds = RectF {
                X: x as f32,
                Y: y as f32,
                Width: w as f32,
                Height: h as f32,
            };
            GdipDrawString(
                self.g,
                wide(s).as_ptr(),
                -1,
                font,
                &bounds,
                self.formats[align as usize],
                b as _,
            );
            GdipDeleteBrush(b as _);
        }
    }
    pub fn icon(&self, r: Box2, sz: i32, c: u32, ch: &str) {
        self.label(r, sz, 1, c, ch, DT_CENTER);
    }
    pub fn center(&self, r: Box2, sz: i32, weight: i32, c: u32, s: &str) {
        self.label(r, sz, weight, c, s, DT_CENTER);
    }
    pub fn left(&self, r: Box2, sz: i32, weight: i32, c: u32, s: &str) {
        self.label(r, sz, weight, c, s, DT_LEFT);
    }

    // Cache the scaled artwork and lighting. Motion only needs a source offset and a blit.
    pub fn scenery(&self, image: *mut GpImage, pad: i32) -> Frame {
        unsafe {
            let (w, h) = (self.w + 2 * pad, self.h + 2 * pad);
            let bg = Frame::new(self.dc, w, h);
            bg.gradient([0, 0, w, h], 0, 0xff123551, 0xff04101e, 0);
            let cx = pad + (self.w as f32 * 0.405) as i32;
            let cy = pad + (self.h as f32 * 0.388) as i32;
            let side = (self.h * 78 / 100).min(self.w * 39 / 100);
            // A radial pool of cyan light behind the original transparent Lon mark.
            for i in (1..=64).rev() {
                bg.dot(cx as f32, cy as f32, (side * i) as f32 / 84., 0x0313afff);
            }
            GdipSetInterpolationMode(bg.g, InterpolationModeHighQualityBicubic);
            GdipDrawImageRectI(bg.g, image, cx - side / 2, cy - side / 2, side, side);
            bg.gradient(
                [0, h * 58 / 100, w, h - h * 58 / 100],
                0,
                0x00041421,
                0xdf020c16,
                0,
            );
            GdipFlush(bg.g, FlushIntentionSync);
            bg
        }
    }
    pub fn background(&self, bg: &Frame, x: i32, y: i32) {
        unsafe {
            BitBlt(self.dc, 0, 0, self.w, self.h, bg.dc, x, y, SRCCOPY);
            GdiFlush();
        }
    }
    pub unsafe fn present(&self, target: HDC) {
        GdipFlush(self.g, FlushIntentionSync);
        BitBlt(target, 0, 0, self.w, self.h, self.dc, 0, 0, SRCCOPY);
    }
}
impl Drop for Frame {
    fn drop(&mut self) {
        unsafe {
            for (_, font) in self.fonts.get_mut().drain() {
                GdipDeleteFont(font);
            }
            for fmt in self.formats {
                GdipDeleteStringFormat(fmt);
            }
            GdipDeleteGraphics(self.g);
            if !self.surface.is_null() {
                GdipDisposeImage(self.surface as _);
            }
            SelectObject(self.dc, self.old);
            DeleteObject(self.bmp);
            DeleteDC(self.dc);
        }
    }
}
