use super::*;
const INK: u32 = 0xf6fdff;
const SUB: u32 = 0xb4d2df;
const ACCENT: u32 = 0x81ddff;
const EDGE: u32 = 0x4486d9fa;
const GLASS: u32 = 0xf2091e2a;
const GREEN: u32 = 0xff60f4bd;
const ICONS: [&str; 6] = [
    "\u{e80f}", "\u{e74c}", "\u{e909}", "\u{eb9f}", "\u{e9d9}", "\u{e713}",
];

impl App {
    fn control(&mut self, rect: Box2, action: Action) -> bool {
        self.hits.push((rect, action));
        inside(rect, self.mouse)
    }
    pub(super) fn draw(&mut self, f: &Frame) {
        self.hits.clear();
        let (w, h) = (f.w, f.h);
        let scale = (w as f32 / 1560.).clamp(0.82, 1.38).min(h as f32 / 540.);
        let d = |v: i32| (v as f32 * scale).round() as i32;
        let still = self.prefs[2];
        let t = if still {
            0.
        } else {
            self.clock.elapsed().as_secs_f32()
        };
        let dt = self.frame.elapsed().as_secs_f32().min(0.1);
        self.frame = Instant::now();
        let ease = if still { 1. } else { 1. - (-dt * 15.).exp() };
        let slide = if still {
            0
        } else {
            (d(19) as f32
                * (1. - self.transition.elapsed().as_secs_f32() * 3.7)
                    .max(0.)
                    .powi(3)) as i32
        };
        let pad = d(21);
        if self
            .scenery
            .as_ref()
            .is_none_or(|bg| bg.w != w + 2 * pad || bg.h != h + 2 * pad)
        {
            self.scenery = Some(f.scenery(self.image, pad));
        }
        let (mut px, mut py) = (0., 0.);
        if !still {
            if self.mouse.0 >= 0 {
                px = (self.mouse.0 as f32 / w as f32 - 0.5) * 1.12;
                py = (self.mouse.1 as f32 / h as f32 - 0.5) * 0.90;
            }
            px += (t * 0.34).sin() * 0.36;
            py += (t * 0.46).sin() * 0.32;
        }
        let follow = if still { 1. } else { 1. - (-dt * 4.4).exp() };
        self.pan.0 += (px - self.pan.0) * follow;
        self.pan.1 += (py - self.pan.1) * follow;
        let offset = |v: f32| pad + (v.clamp(-0.98, 0.98) * pad as f32).round() as i32;
        f.background(
            self.scenery.as_ref().unwrap(),
            offset(self.pan.0),
            offset(self.pan.1),
        );
        if !still {
            // Two depths of floating sparks drift independently of the camera.
            for i in 0..41 {
                let seed = (i as f32 + 1.) * 39.43;
                let phase = (seed + t * (0.023 + 0.005 * (i % 5) as f32)).fract();
                let fade = ((phase * std::f32::consts::PI).sin()
                    * (0.62 + 0.37 * (seed + t * 1.34).sin()))
                .max(0.);
                let x = w as f32 * (seed * 0.741).fract() + scale * 21. * (seed + t * 0.63).sin()
                    - self.pan.0 * 32.;
                let y = h as f32 * (1.03 - phase) - self.pan.1 * 27.;
                let r = scale * (0.8 + 0.4 * (i % 3) as f32);
                let tint = if i % 3 == 0 { 0xffde9c } else { 0xcdf5ff };
                f.dot(x, y, r * 3.2, (((fade * 39.) as u32) << 24) | tint);
                f.dot(x, y, r, (((fade * 235.) as u32) << 24) | tint);
            }
        }
        if self.page != 0 {
            f.panel([0, 0, w, h], 0, 0x85031421, 0);
        }
        let top = d(17);
        let nh = d(41);
        f.mark(d(25), top + d(6), d(29));
        f.left([d(63), top, d(182), nh], d(17), 900, INK, "LON CLIENT");
        let nw = d(338);
        let mut nx = (w - nw) / 2;
        f.panel([nx, top, nw, nh], d(13), GLASS, EDGE);
        nx += d(4);
        for (page, title, ico, len) in [
            (0, "Home", "\u{e80f}", 84),
            (6, "Release Notes", "\u{e8a5}", 146),
            (7, "Account", "\u{e77b}", 100),
        ] {
            let rect = [nx, top + d(4), d(len), nh - d(8)];
            let hot = self.control(rect, Action::Page(page));
            let selected = self.page == page;
            if selected || hot {
                f.panel(
                    rect,
                    d(9),
                    if selected { 0xff154962 } else { 0xff18394a },
                    0,
                );
            }
            let fg = if selected || hot { INK } else { SUB };
            f.icon([nx + d(7), top, d(26), nh], d(14), fg, ico);
            f.left([nx + d(35), top, d(len - 36), nh], d(14), 600, fg, title);
            nx += d(len);
        }
        let wx = w - top - d(113);
        f.panel([wx, top, d(113), nh], d(13), GLASS, EDGE);
        for (i, action) in [Action::Minimize, Action::Maximize, Action::Close]
            .into_iter()
            .enumerate()
        {
            let x = wx + d(4 + i as i32 * 35);
            let b = [x, top + d(4), d(35), nh - d(8)];
            let hot = self.control(b, action);
            if hot {
                f.panel(b, d(8), if i == 2 { 0xffc44561 } else { 0xff21516a }, 0);
            }
            let icon = match i {
                0 => "\u{e921}",
                1 if self.maximized => "\u{e923}",
                1 => "\u{e922}",
                _ => "\u{e8bb}",
            };
            f.icon(b, d(10), if hot { INK } else { SUB }, icon);
        }
        if self.page == 0 {
            self.home(f, scale, ease, slide, t)
        } else {
            self.secondary(f, scale, slide)
        }
    }

    fn home(&mut self, f: &Frame, s: f32, ease: f32, slide: i32, t: f32) {
        let d = |v: i32| (v as f32 * s).round() as i32;
        let (w, h) = (f.w, f.h);
        let margin = w / 32;
        let bottom = h - (h * 7 / 100).max(d(43));
        let cw = d(445).min(w * 41 / 100);
        let ch = d(364);
        let cx = w - margin - cw;
        let cy = bottom - ch;
        let inset = d(21);
        let ix = cx + inset;
        let inner = cw - 2 * inset;
        let eleven = self.edition == Edition::Eleven;
        f.panel(
            [cx - d(5), cy + d(6), cw + d(10), ch + d(6)],
            d(24),
            0x31000008,
            0,
        );
        f.gradient([cx, cy, cw, ch], d(18), 0xfc103246, 0xfd06151f, 0x806ebacf);
        f.left(
            [ix, cy + d(12), inner - d(70), d(43)],
            d(22),
            700,
            INK,
            "Supported Versions",
        );
        f.label(
            [ix, cy + d(13), inner, d(43)],
            d(13),
            600,
            SUB,
            "Fabric",
            DT_RIGHT,
        );
        let sy = cy + d(59);
        let sh = d(38);
        f.panel([ix, sy, inner, sh], d(11), 0xcc051520, 0x4545798f);
        let ew = (inner - d(6)) / 2;
        self.edition_pos += ((if eleven { 1. } else { 0. }) - self.edition_pos) * ease;
        let sx = ix + d(3) + (ew as f32 * self.edition_pos).round() as i32;
        let tab = [sx, sy + d(3), ew, sh - d(6)];
        f.gradient(tab, d(8), 0xff24b9df, 0xff087ca4, 0x998aeaff);
        for (i, ed) in [Edition::Current, Edition::Eleven].into_iter().enumerate() {
            let b = [ix + d(3) + i as i32 * ew, sy + d(3), ew, sh - d(6)];
            let hot = self.game.is_none() && self.control(b, Action::Edition(ed));
            f.center(
                b,
                d(14),
                700,
                if ed == self.edition || hot { INK } else { SUB },
                ed.version(),
            );
        }
        let rows = if eleven {
            [
                "V2 combat & macros",
                "Smooth HUD & ClickGUI",
                "Duel, Crystal & Mace profiles",
                "Visible hotbar swaps",
                "Saved local profiles",
            ]
        } else {
            [
                "Lon Client for Minecraft 26.2",
                "Fabric Loader 0.19.5",
                "Local development session",
                "Separate worlds & settings",
                "Mods & screenshot library",
            ]
        };
        for (i, name) in rows.iter().enumerate() {
            let y = cy + d(106 + i as i32 * 39);
            f.left(
                [ix, y, inner - d(25), d(39)],
                d(14).max(12),
                600,
                0xe4f5ff,
                name,
            );
            let (x, mid) = (ix + inner - d(7), y + d(20));
            f.line(x - d(5), mid, x - d(2), mid + d(3), 1.6, GREEN);
            f.line(x - d(2), mid + d(3), x + d(5), mid - d(4), 1.6, GREEN);
            f.line(ix, y + d(39), ix + inner, y + d(39), 1., 0x22b0deef);
        }
        for i in 1..=5 {
            let tw = inner / 5;
            let r = [ix + (i - 1) as i32 * tw, cy + d(312), tw, d(42)];
            let hot = self.control(r, Action::Page(i));
            if hot {
                f.panel(r, d(8), 0xff18445a, 0);
            }
            f.icon(
                [r[0], r[1], tw, d(21)],
                d(16),
                if hot {
                    INK
                } else {
                    [0, 0x70d9ff, 0x82d7aa, 0xe7ba77, 0x88c4ff, 0xc2e0ee][i]
                },
                ICONS[i],
            );
            f.center(
                [r[0], r[1] + d(22), tw, d(18)],
                d(12).max(11),
                600,
                if hot { INK } else { SUB },
                ["", "Mods", "Worlds", "Gallery", "Activity", "Settings"][i],
            );
        }
        let x = margin;
        let space = cx - x - margin;
        let by = bottom - d(51);
        f.left(
            [x - 2, by - d(146) + slide, space, d(70)],
            d(54),
            900,
            0x7edcff,
            "Lon",
        );
        f.left(
            [x + d(122), by - d(146) + slide, space - d(122), d(70)],
            d(54),
            900,
            INK,
            "Client",
        );
        let lines = if eleven {
            [
                "Lon 11  ·  Lightweight PvP for Fabric 1.21.11.",
                "Press Right Alt in game to open the ClickGUI.",
            ]
        } else {
            [
                "Your original Minecraft 26.2 client.",
                "Switch versions to play Lon 11 on Fabric 1.21.11.",
            ]
        };
        for (i, line) in lines.iter().enumerate() {
            f.left(
                [x, by - d(68) + d(i as i32 * 23) + slide, space, d(23)],
                d(16),
                600,
                0xdef5ff,
                line,
            );
        }
        let gap = d(10);
        let bw = d(171).min((space - 2 * gap) / 3);
        let bh = d(51);
        let play = [x, by, bw, bh];
        let hot = self.game.is_none() && self.control(play, Action::Play);
        self.hover += ((hot as u8 as f32) - self.hover) * ease;
        let yy = by - (self.hover * 2.).round() as i32;
        for i in 1..=10 {
            let b = d(i * 2);
            f.panel(
                [x - b, yy - b, bw + 2 * b, bh + 2 * b],
                d(12) + b,
                0x0b28c7ff,
                0,
            );
        }
        f.gradient(
            [x, yy, bw, bh],
            d(12),
            0xff000000 | mix(0x15abd6, 0x2bc7ef, self.hover),
            0xff057ea9,
            0xa988f2ff,
        );
        let label = if self.running {
            "Running"
        } else if self.game.is_some() {
            "Starting…"
        } else {
            "Play local"
        };
        if self.game.is_none() {
            f.center([x, yy, bw - d(23), bh], d(17), 700, INK, label);
            f.icon([x + bw - d(43), yy, d(28), bh], d(15), INK, "\u{e72a}");
        } else {
            f.center([x, yy, bw, bh], d(16), 700, INK, label);
            if !self.running {
                let lx = x + d(10) + ((bw - d(56)) as f32 * (0.5 + 0.5 * (t * 3.).sin())) as i32;
                f.panel([lx, yy + bh - d(6), d(36), d(2)], 1, 0xddffffff, 0);
            }
        }
        let vx = x + bw + gap;
        let vw = d(207).min((space - bw - 2 * gap) / 2);
        let version = [vx, by, vw, bh];
        let vh = self.game.is_none() && self.control(version, Action::Versions);
        f.panel(
            version,
            d(12),
            if vh || self.versions {
                0xfc0e3343
            } else {
                0xd106151e
            },
            EDGE,
        );
        if vw > d(175) {
            f.left([vx + d(13), by, d(59), bh], d(13), 600, SUB, "Version");
            f.left(
                [vx + d(78), by, vw - d(110), bh],
                d(16),
                700,
                INK,
                self.edition.version(),
            );
        } else {
            f.center(
                [vx, by, vw - d(21), bh],
                d(16),
                700,
                INK,
                self.edition.version(),
            );
        }
        f.icon(
            [vx + vw - d(35), by, d(29), bh],
            d(11),
            INK,
            if self.versions {
                "\u{e70d}"
            } else {
                "\u{e70e}"
            },
        );
        let ax = vx + vw + gap;
        let aw = (space - (ax - x)).min(d(182));
        let import = [ax, by, aw, bh];
        let ih = self.control(import, Action::Page(7));
        self.pack_hover += ((ih as u8 as f32) - self.pack_hover) * ease;
        f.panel(
            import,
            d(12),
            0xe9000000 | mix(0x081c28, 0x16506c, self.pack_hover),
            EDGE,
        );
        f.center([ax, by, aw - d(18), bh], d(14), 700, INK, &self.names[0]);
        f.icon([ax + aw - d(34), by, d(24), bh], d(12), INK, "\u{e8a7}");
        let status = if ih {
            "Manage local player profiles"
        } else {
            &self.status
        };
        f.dot(
            (x + d(4)) as f32,
            (bottom + d(21)) as f32,
            d(3) as f32,
            if self.running { 0xff81ddff } else { GREEN },
        );
        f.left(
            [x + d(15), bottom + d(7), space - d(15), d(28)],
            d(12),
            600,
            SUB,
            status,
        );
        if self.versions {
            let up = by - d(100);
            f.panel([vx, up, vw, d(91)], d(12), 0xff0d2b39, EDGE);
            for (i, ed) in [Edition::Current, Edition::Eleven].into_iter().enumerate() {
                let r = [vx + d(5), up + d(5 + i as i32 * 41), vw - d(10), d(39)];
                let hot = self.control(r, Action::Edition(ed));
                if hot || ed == self.edition {
                    f.panel(r, d(8), if hot { 0xff185874 } else { 0xff13445b }, 0);
                }
                f.center(r, d(14), 600, INK, &format!("Lon   {}", ed.version()));
            }
        }
    }

    fn secondary(&mut self, f: &Frame, s: f32, slide: i32) {
        let d = |v: i32| (v as f32 * s).round() as i32;
        let n = self.page;
        let title = match n {
            6 => "Release Notes",
            7 => "Account",
            _ => PAGES[n],
        };
        let width = d(794).min(f.w - d(90));
        let height = d(460).min(f.h - d(130));
        let x = (f.w - width) / 2;
        let y = (f.h - height) / 2 + d(20) + slide;
        f.gradient([x, y, width, height], d(21), 0xfb11374b, 0xfe061620, EDGE);
        let left = x + d(29);
        let inner = width - 2 * d(29);
        f.left(
            [left, y + d(20), inner - d(192), d(44)],
            d(28),
            700,
            INK,
            title,
        );
        let r = [left + inner - d(154), y + d(24), d(154), d(37)];
        let hot = self.control(
            r,
            if n <= 5 {
                Action::Folder
            } else {
                Action::Page(0)
            },
        );
        f.panel(r, d(10), if hot { 0xff1c5369 } else { 0xff16394d }, EDGE);
        f.center(
            r,
            d(13),
            600,
            INK,
            if n <= 5 {
                "Open folder   ↗"
            } else {
                "Back to Home"
            },
        );
        let top = y + d(92);
        f.left(
            [left, y + d(61), inner, d(21)],
            d(13),
            600,
            ACCENT,
            &format!(
                "{}    /    Fabric {}",
                self.edition.name(),
                self.edition.version()
            ),
        );
        if n == 5 {
            for (i, line) in [
                "Use cached Gradle dependencies only",
                "Minimize when starting Minecraft",
                "Reduce motion",
            ]
            .iter()
            .enumerate()
            {
                let r = [left, top + d(65 * i as i32), inner, d(54)];
                let hot = self.control(r, Action::Setting(i));
                f.panel(r, d(11), if hot { 0xff17475d } else { 0xff103042 }, 0);
                f.left(
                    [left + d(16), r[1], inner - d(98), r[3]],
                    d(15),
                    600,
                    INK,
                    line,
                );
                let on = self.prefs[i];
                let tx = left + inner - d(63);
                f.panel(
                    [tx, r[1] + d(15), d(45), d(24)],
                    d(12),
                    if on { 0xff19b3dc } else { 0xff365564 },
                    0,
                );
                f.dot(
                    (tx + if on { d(33) } else { d(12) }) as f32,
                    (r[1] + d(27)) as f32,
                    d(9) as f32,
                    0xffffffff,
                );
            }
            f.left(
                [left, top + d(211), inner, d(25)],
                d(14),
                600,
                SUB,
                &self.edition.root(&self.root).join("run").to_string_lossy(),
            );
        } else if n == 7 {
            f.left([left, top, inner, d(34)], d(20), 700, INK, "Local players");
            f.left(
                [left, top + d(34), inner, d(22)],
                d(14),
                400,
                SUB,
                "Type a name and press Enter. Local profiles do not sign in to Microsoft.",
            );
            let input = [left, top + d(67), inner - d(165), d(44)];
            f.panel(input, d(10), 0xff081f2c, 0xff58cef4);
            f.left(
                [left + d(14), input[1], input[2] - d(25), input[3]],
                d(16),
                600,
                INK,
                if self.draft.is_empty() {
                    "3–16 letters, numbers or underscores"
                } else {
                    &self.draft
                },
            );
            let add = [left + inner - d(154), input[1], d(154), input[3]];
            let hot = self.control(add, Action::UseName);
            f.panel(add, d(10), if hot { 0xff16afd9 } else { 0xff087fa3 }, 0);
            f.center(add, d(15), 700, INK, "Use name");
            let count = self.names.len();
            let visible = ((height - d(300)) / d(45)).clamp(1, 3) as usize;
            self.limit = count.saturating_sub(visible);
            self.scroll = self.scroll.min(self.limit);
            for i in self.scroll..(self.scroll + visible).min(count) {
                let row = [
                    left,
                    top + d(124 + 45 * (i - self.scroll) as i32),
                    inner,
                    d(39),
                ];
                let hot = self.control(row, Action::Pick(i));
                f.panel(
                    row,
                    d(9),
                    if i == 0 || hot {
                        0xff16516a
                    } else {
                        0xff103344
                    },
                    0,
                );
                f.left(
                    [left + d(15), row[1], inner - d(155), row[3]],
                    d(15),
                    600,
                    INK,
                    &self.names[i],
                );
                f.center(
                    [left + inner - d(117), row[1], d(110), row[3]],
                    d(13),
                    600,
                    ACCENT,
                    if i == 0 { "Selected" } else { "Switch" },
                );
            }
            if count > 1 {
                let rem = [left, y + height - d(80), d(176), d(32)];
                let hot = self.control(rem, Action::RemoveName);
                f.center(
                    rem,
                    d(13),
                    600,
                    if hot { INK } else { SUB },
                    "Forget selected name",
                );
            }
            if count > visible {
                f.left(
                    [left + d(201), y + height - d(80), d(200), d(32)],
                    d(13),
                    600,
                    SUB,
                    "Scroll for more players",
                );
            }
        } else if n == 6 {
            let lines = {
                [
                    (
                        "Lon 11 v1.1.0  ·  Fabric 1.21.11",
                        "Auto Mace V2, Sword PvP Bot, Auto Spear and new crystal tools.",
                    ),
                    (
                        "Building and visuals",
                        "Try Auto Builder, Area Miner, Trails V2 and the new Block Overlay.",
                    ),
                    (
                        "Play on 1.21.11",
                        "Play loads the matching installed JAR or falls back to source.",
                    ),
                ]
            };
            for (i, (header, body)) in lines.iter().enumerate() {
                let row = top + d(i as i32 * 76 + 7);
                f.left([left, row, inner, d(30)], d(18), 700, INK, header);
                f.left([left, row + d(31), inner, d(23)], d(15), 400, SUB, body);
            }
            let r = [left, top + d(243), d(200), d(44)];
            let hot = self.control(r, Action::Page(0));
            f.panel(r, d(10), if hot { 0xff25b7de } else { 0xff0886ae }, 0);
            f.center(r, d(15), 700, INK, "Choose version");
            let r = [left + d(212), top + d(243), d(190), d(44)];
            let hot = self.control(r, Action::ReleaseJar);
            f.panel(r, d(10), if hot { 0xff25b7de } else { 0xff184254 }, 0);
            f.center(r, d(15), 700, INK, "Show 1.21.11 JAR");
        } else {
            let count = if n == 4 {
                self.events.len()
            } else {
                self.files[n - 1].len()
            };
            let rows = ((height - d(146)) / d(49)).max(1) as usize;
            self.limit = count.saturating_sub(rows);
            self.scroll = self.scroll.min(self.limit);
            if count == 0 {
                f.icon([left, top + d(58), inner, d(58)], d(38), ACCENT, ICONS[n]);
                f.center(
                    [left, top + d(129), inner, d(35)],
                    d(17),
                    600,
                    INK,
                    "Nothing here yet",
                );
            }
            for (j, i) in (self.scroll..count).take(rows).enumerate() {
                let r = [left, top + j as i32 * d(49), inner, d(42)];
                let hot = n != 4 && self.control(r, Action::File(i));
                f.panel(r, d(9), if hot { 0xff184357 } else { 0xff112e3d }, 0);
                let name = if n == 4 {
                    self.events[i].clone()
                } else {
                    self.files[n - 1][i]
                        .file_name()
                        .unwrap_or_default()
                        .to_string_lossy()
                        .into_owned()
                };
                f.left(
                    [left + d(13), r[1], inner - d(54), r[3]],
                    d(14),
                    600,
                    INK,
                    &name,
                );
                if n != 4 {
                    f.icon(
                        [left + inner - d(43), r[1], d(42), r[3]],
                        d(14),
                        ACCENT,
                        "\u{e8a7}",
                    );
                }
            }
            if self.limit > 0 {
                let track = d(49) * rows as i32;
                f.panel(
                    [
                        left + inner + d(9),
                        top + track * self.scroll as i32 / count as i32,
                        d(4),
                        (track * rows as i32 / count as i32).max(5),
                    ],
                    2,
                    0xff4dbbdf,
                    0,
                );
            }
        }
        f.left(
            [left, y + height - d(41), inner, d(24)],
            d(13),
            600,
            SUB,
            &self.status,
        );
    }
}
