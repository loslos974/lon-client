#![windows_subsystem = "windows"]
mod paint;
mod view;
use lon_launcher::*;
use paint::*;
use std::result::Result::Ok;
use std::{
    cell::RefCell,
    fs,
    mem::zeroed,
    path::PathBuf,
    process::{Child, Command},
    ptr::{null, null_mut},
    time::{Duration, Instant, SystemTime},
};
use windows_sys::Win32::{
    Foundation::*,
    Graphics::{Gdi::*, GdiPlus::*},
    System::{LibraryLoader::GetModuleHandleW, Threading::CreateMutexW},
    UI::WindowsAndMessaging::*,
};

#[derive(Clone, Copy, PartialEq)]
enum Action {
    Page(usize),
    Edition(Edition),
    Play,
    UseName,
    Pick(usize),
    RemoveName,
    Minimize,
    Maximize,
    Close,
    Versions,
    ReleaseJar,
    Folder,
    Setting(usize),
    File(usize),
}
struct App {
    root: PathBuf,
    edition: Edition,
    edition_pos: f32,
    image: *mut GpImage,
    files: [Vec<PathBuf>; 3],
    prefs: [bool; 3],
    game: Option<Child>,
    started: SystemTime,
    status: String,
    events: Vec<String>,
    page: usize,
    scroll: usize,
    limit: usize,
    mouse: (i32, i32),
    hits: Vec<(Box2, Action)>,
    clock: Instant,
    transition: Instant,
    frame: Instant,
    poll: Instant,
    hover: f32,
    pack_hover: f32,
    scenery: Option<Frame>,
    buffer: Option<Frame>,
    pan: (f32, f32),
    names: Vec<String>,
    draft: String,
    versions: bool,
    maximized: bool,
    pressed: Option<Action>,
    running: bool,
}
impl App {
    fn new(root: PathBuf, image: *mut GpImage) -> Self {
        let now = Instant::now();
        let edition = Edition::load(&root);
        let mut a = Self {
            names: profiles(&root),
            draft: String::new(),
            prefs: load(&root),
            edition,
            edition_pos: if edition == Edition::Eleven { 1. } else { 0. },
            root,
            image,
            files: Default::default(),
            game: None,
            started: SystemTime::now(),
            status: "Ready to play".into(),
            events: vec![],
            page: 0,
            scroll: 0,
            limit: 0,
            mouse: (-1, -1),
            hits: vec![],
            clock: now,
            transition: now,
            frame: now,
            poll: now,
            hover: 0.,
            pack_hover: 0.,
            scenery: None,
            buffer: None,
            pan: (0., 0.),
            versions: false,
            maximized: false,
            pressed: None,
            running: false,
        };
        a.refresh();
        a
    }
    fn refresh(&mut self) {
        let run = self.edition.root(&self.root).join("run");
        self.files = [1, 2, 3].map(|n| library(&run, n));
    }
    fn note(&mut self, s: &str) {
        self.status = s.to_owned();
        let t = self.clock.elapsed().as_secs();
        self.events
            .insert(0, format!("{:02}:{:02}     {}", t / 60, t % 60, s));
        self.events.truncate(100);
    }
    fn hit(&self) -> Option<Action> {
        self.hits
            .iter()
            .rev()
            .find(|(r, _)| inside(*r, self.mouse))
            .map(|(_, a)| *a)
    }
    fn click(&mut self) -> Option<i32> {
        let action = self.hit();
        if action != Some(Action::Versions) {
            self.versions = false;
        }
        match action? {
            Action::Versions if self.game.is_none() => self.versions = !self.versions,
            Action::Minimize => return Some(SW_MINIMIZE),
            Action::Maximize => {
                return Some(if self.maximized {
                    SW_RESTORE
                } else {
                    SW_MAXIMIZE
                })
            }
            Action::Pick(i) if i < self.names.len() => self.select_name(self.names[i].clone()),
            Action::UseName => self.select_name(self.draft.clone()),
            Action::RemoveName if self.names.len() > 1 => {
                let mut items = self.names.clone();
                items.remove(0);
                self.store_names(items);
            }
            Action::Page(n) => {
                self.page = n;
                self.transition = Instant::now();
                self.scroll = 0;
                self.refresh();
            }
            Action::Setting(i) => {
                self.prefs[i] = !self.prefs[i];
                if save(&self.root, self.prefs, self.edition).is_err() {
                    self.note("Could not save preferences");
                }
            }
            Action::Edition(edition) if self.game.is_none() && self.edition != edition => {
                if !edition.available(&self.root) {
                    self.note(&format!(
                        "Missing project at {}",
                        edition.root(&self.root).display()
                    ));
                    return None;
                }
                self.edition = edition;
                self.transition = Instant::now();
                self.scroll = 0;
                self.refresh();
                self.note(&format!(
                    "{}  ·  Minecraft {}  ·  Ready",
                    edition.name(),
                    edition.version()
                ));
                if save(&self.root, self.prefs, self.edition).is_err() {
                    self.note("Could not save preferences");
                }
            }
            Action::ReleaseJar => {
                if let Some(jar) = Edition::Eleven.release_jar(&self.root) {
                    if Command::new("explorer.exe")
                        .arg(format!("/select,{}", jar.display()))
                        .spawn().is_err() {
                        self.note("Could not open the Lon 11 folder");
                    }
                } else {
                    self.note("No matching Lon 11 JAR installed. Play uses the source project.");
                }
            }
            Action::Folder => {
                let p = self
                    .edition
                    .root(&self.root)
                    .join("run")
                    .join(PATHS.get(self.page).copied().unwrap_or(""));
                let _ = fs::create_dir_all(&p);
                let _ = Command::new("explorer.exe").arg(p).spawn();
            }
            Action::File(i) => {
                if let Some(p) = self.files[self.page - 1].get(i) {
                    let _ = Command::new("explorer.exe")
                        .arg(format!("/select,{}", p.display()))
                        .spawn();
                }
            }
            Action::Play if self.game.is_none() => {
                match launch(&self.root, self.edition, self.prefs[0], false) {
                    Ok(proc) => {
                        self.started = SystemTime::now();
                        self.game = Some(proc);
                        self.running = false;
                        self.note(&format!(
                            "Starting {}  ·  Minecraft {}",
                            self.edition.name(),
                            self.edition.version()
                        ));
                        if self.prefs[1] {
                            return Some(SW_MINIMIZE);
                        }
                    }
                    Err(e) => self.note(&e.to_string()),
                }
            }
            _ => {}
        }
        None
    }
    fn select_name(&mut self, name: String) {
        if !valid_name(&name) {
            self.note("Use 3–16 letters, numbers or underscores");
            return;
        }
        let mut items = self.names.clone();
        items.retain(|s| !s.eq_ignore_ascii_case(&name));
        items.insert(0, name);
        self.store_names(items);
    }
    fn store_names(&mut self, items: Vec<String>) {
        if self.game.is_some() {
            self.note("Close Minecraft before switching players");
            return;
        }
        if fs::write(
            self.root.join("launcher/desktop/players.json"),
            serde_json::to_vec(&items).unwrap(),
        )
        .is_ok()
        {
            self.names = items;
            self.scroll = 0;
            self.draft.clear();
            self.note(&format!("Selected {} for local play", self.names[0]));
        } else {
            self.note("Could not save local profiles");
        }
    }
    fn tick(&mut self) -> bool {
        if self.poll.elapsed() < Duration::from_millis(800) {
            return false;
        }
        self.poll = Instant::now();
        let Some(proc) = &mut self.game else {
            return false;
        };
        if let Ok(Some(exit)) = proc.try_wait() {
            self.game = None;
            self.running = false;
            self.transition = Instant::now();
            self.note(if exit.success() {
                "Minecraft closed  ·  Ready to play"
            } else {
                "Launch failed  ·  See logs/lon-launcher.log"
            });
            return self.prefs[1];
        }
        let path = self.edition.root(&self.root).join("run/logs/latest.log");
        if !self.running
            && path
                .metadata()
                .and_then(|m| m.modified())
                .is_ok_and(|m| m > self.started)
        {
            if fs::read_to_string(path).is_ok_and(|s| {
                s.contains("Using graphics device:")
                    || s.contains("Created: 512x")
                    || s.contains("Lon 11 ready")
            }) {
                self.running = true;
                self.note("Minecraft is running");
            }
        }
        false
    }
}
thread_local! {static APP:RefCell<Option<App>>=const{RefCell::new(None)};}
unsafe extern "system" fn handler(hwnd: HWND, msg: u32, w: WPARAM, l: LPARAM) -> LRESULT {
    if msg == WM_NCCALCSIZE {
        return 0;
    }
    if msg == WM_NCHITTEST {
        let mut p = POINT {
            x: l as i16 as i32,
            y: (l >> 16) as i16 as i32,
        };
        ScreenToClient(hwnd, &mut p);
        let mut rect = zeroed();
        GetClientRect(hwnd, &mut rect);
        let (x, y) = (p.x, p.y);
        if IsZoomed(hwnd) == 0 {
            let edge = match (x < 6, x >= rect.right - 6, y < 6, y >= rect.bottom - 6) {
                (true, _, true, _) => HTTOPLEFT,
                (true, _, _, true) => HTBOTTOMLEFT,
                (_, true, true, _) => HTTOPRIGHT,
                (_, true, _, true) => HTBOTTOMRIGHT,
                (true, _, _, _) => HTLEFT,
                (_, true, _, _) => HTRIGHT,
                (_, _, true, _) => HTTOP,
                (_, _, _, true) => HTBOTTOM,
                _ => 0,
            };
            if edge != 0 {
                return edge as isize;
            }
        }
        let drag = APP.with(|a| {
            a.try_borrow().ok().is_some_and(|v| {
                v.as_ref().is_some_and(|app| {
                    !app.versions && y < 80 && !app.hits.iter().any(|(r, _)| inside(*r, (x, y)))
                })
            })
        });
        return if drag { HTCAPTION } else { HTCLIENT } as isize;
    }
    let mut show = None;
    let handled = APP.with(|a| {
        let Ok(mut state) = a.try_borrow_mut() else {
            return false;
        };
        let Some(app) = state.as_mut() else {
            return false;
        };
        match msg {
            WM_GETMINMAXINFO => {
                let monitor = MonitorFromWindow(hwnd, MONITOR_DEFAULTTONEAREST);
                let mut m: MONITORINFO = zeroed();
                m.cbSize = std::mem::size_of::<MONITORINFO>() as u32;
                if GetMonitorInfoW(monitor, &mut m) != 0 {
                    let info = &mut *(l as *mut MINMAXINFO);
                    info.ptMaxPosition = POINT {
                        x: m.rcWork.left - m.rcMonitor.left,
                        y: m.rcWork.top - m.rcMonitor.top,
                    };
                    info.ptMaxSize = POINT {
                        x: m.rcWork.right - m.rcWork.left,
                        y: m.rcWork.bottom - m.rcWork.top,
                    };
                }
                (*(l as *mut MINMAXINFO)).ptMinTrackSize = POINT { x: 804, y: 510 };
            }
            WM_ERASEBKGND => {}
            WM_CHAR if app.page == 7 => {
                match w {
                    8 => {
                        app.draft.pop();
                    }
                    13 => app.select_name(app.draft.clone()),
                    27 => app.draft.clear(),
                    _ if w < 128
                        && app.draft.len() < 16
                        && ((w as u8).is_ascii_alphanumeric() || w == 95) =>
                    {
                        app.draft.push(w as u8 as char)
                    }
                    _ => {}
                }
                InvalidateRect(hwnd, null(), 0);
            }
            WM_KEYDOWN if w == 27 => {
                if app.versions {
                    app.versions = false;
                } else {
                    app.page = 0;
                    app.transition = Instant::now();
                }
                InvalidateRect(hwnd, null(), 0);
            }
            WM_PAINT => {
                let mut ps = zeroed();
                let dc = BeginPaint(hwnd, &mut ps);
                let mut r = zeroed();
                GetClientRect(hwnd, &mut r);
                if r.right > 0 && r.bottom > 0 {
                    let f = app
                        .buffer
                        .take()
                        .filter(|f| f.w == r.right && f.h == r.bottom)
                        .unwrap_or_else(|| Frame::new(dc, r.right, r.bottom));
                    app.maximized = IsZoomed(hwnd) != 0;
                    app.draw(&f);
                    f.present(dc);
                    app.buffer = Some(f);
                }
                EndPaint(hwnd, &ps);
            }
            WM_TIMER => {
                let old_running = app.running;
                let was_playing = app.game.is_some();
                if app.tick() {
                    show = Some(SW_RESTORE)
                }
                if IsIconic(hwnd) == 0
                    && (old_running != app.running
                        || was_playing != app.game.is_some()
                        || (!app.prefs[2]
                            && app.page == 0
                            && app.game.is_none()
                            && GetForegroundWindow() == hwnd)
                        || app.transition.elapsed().as_secs_f32() < 0.65)
                {
                    InvalidateRect(hwnd, null(), 0);
                }
            }
            WM_MOUSEMOVE | WM_LBUTTONDOWN | WM_LBUTTONUP => {
                app.mouse = (l as i16 as i32, (l >> 16) as i16 as i32);
                if msg == WM_LBUTTONDOWN {
                    app.pressed = app.hit();
                }
                if msg == WM_LBUTTONUP && app.hit() == app.pressed.take() {
                    if app.hit() == Some(Action::Close) {
                        PostMessageW(hwnd, WM_CLOSE, 0, 0);
                    } else {
                        show = app.click();
                    }
                }
                SetCursor(LoadCursorW(
                    0,
                    if app.hit().is_some() {
                        IDC_HAND
                    } else {
                        IDC_ARROW
                    },
                ));
                InvalidateRect(hwnd, null(), 0);
            }
            WM_MOUSEWHEEL => {
                if (1..=4).contains(&app.page) || app.page == 7 {
                    app.scroll = (app.scroll as i32 - 3 * ((w >> 16) as i16 as i32).signum())
                        .clamp(0, app.limit as i32) as usize;
                    InvalidateRect(hwnd, null(), 0);
                }
            }
            WM_CLOSE if app.game.is_some() => show = Some(SW_MINIMIZE),
            WM_DESTROY => PostQuitMessage(0),
            _ => return false,
        }
        true
    });
    if let Some(cmd) = show {
        ShowWindow(hwnd, cmd);
    }
    if handled {
        0
    } else {
        DefWindowProcW(hwnd, msg, w, l)
    }
}
fn main() {
    if let Err(e) = unsafe { run() } {
        if !std::env::args().any(|s| s == "--check") {
            unsafe {
                MessageBoxW(
                    0,
                    wide(&e.to_string()).as_ptr(),
                    wide("Lon Client").as_ptr(),
                    MB_ICONERROR,
                );
            }
        }
        std::process::exit(1);
    }
}
// Export only the launcher's own off-screen drawing surface during --check.
unsafe fn preview(frame: &Frame, target: HDC, file: &std::path::Path) -> std::io::Result<()> {
    let canvas = CreateCompatibleDC(target);
    let bmp = CreateCompatibleBitmap(target, frame.w, frame.h);
    let old = SelectObject(canvas, bmp);
    frame.present(canvas);
    SelectObject(canvas, old);
    DeleteDC(canvas);
    let mut image = null_mut();
    let created = GdipCreateBitmapFromHBITMAP(bmp, 0, &mut image);
    let encoder = windows_sys::core::GUID::from_u128(0x557cf406_1a04_11d3_9a73_0000f81ef32e);
    let saved = created == 0
        && GdipSaveImageToFile(
            image as *mut GpImage,
            wide(&file.to_string_lossy()).as_ptr(),
            &encoder,
            null(),
        ) == 0;
    if !image.is_null() {
        GdipDisposeImage(image as *mut GpImage);
    }
    DeleteObject(bmp);
    if !saved {
        return Err(std::io::Error::other("Launcher preview failed"));
    }
    Ok(())
}
unsafe fn run() -> std::io::Result<()> {
    windows_sys::Win32::UI::HiDpi::SetProcessDpiAwarenessContext(
        windows_sys::Win32::UI::HiDpi::DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2,
    );
    let root = project()?;
    let check = std::env::args().any(|s| s == "--check");
    let class = wide("LonRustLauncher");
    let mutex = CreateMutexW(null(), 0, wide(r"Local\LonRustDesktop").as_ptr());
    if !check && GetLastError() == ERROR_ALREADY_EXISTS {
        let old = FindWindowW(class.as_ptr(), null());
        ShowWindow(old, SW_RESTORE);
        SetForegroundWindow(old);
        return Ok(());
    }
    let mut token = 0;
    let mut input: GdiplusStartupInput = zeroed();
    input.GdiplusVersion = 1;
    if GdiplusStartup(&mut token, &input, null_mut()) != 0 {
        return Err(std::io::Error::other("Graphics startup failed"));
    }
    let mut image = null_mut();
    if GdipLoadImageFromFile(
        wide(&root.join("launcher/assets/lon-icon.png").to_string_lossy()).as_ptr(),
        &mut image,
    ) != 0
    {
        return Err(std::io::Error::other(
            "Cannot load launcher/assets/lon-icon.png",
        ));
    }
    let mut app = App::new(root.clone(), image);
    let window_test = check && std::env::args().any(|s| s == "--window-test");
    if check && !window_test {
        let dc = GetDC(0);
        let render = std::env::args().any(|s| s == "--preview");
        app.prefs[2] = true;
        for (width, height) in [(1366, 768), (1920, 1020), (804, 510), (1040, 680)] {
            let frame = Frame::new(dc, width, height);
            for edition in [Edition::Current, Edition::Eleven] {
                app.edition = edition;
                app.refresh();
                for i in 0..8 {
                    app.page = i;
                    app.draw(&frame);
                    for &(r, action) in &app.hits {
                        app.mouse = (r[0] + r[2] / 2, r[1] + r[3] / 2);
                        if app.hit() != Some(action)
                            || r[0] < 0
                            || r[1] < 0
                            || r[0] + r[2] > width
                            || r[1] + r[3] > height
                        {
                            return Err(std::io::Error::other("Unreachable launcher control"));
                        }
                    }
                    app.mouse = (-1, -1);
                    if i == 0 {
                        if !app.hits.iter().any(|(_, a)| *a == Action::Play) {
                            return Err(std::io::Error::other("Missing launcher controls"));
                        }
                        if render && edition == Edition::Eleven {
                            let dir = root.join("launcher/rust/target");
                            fs::create_dir_all(&dir)?;
                            preview(&frame, dc, &dir.join(format!("lon11-{width}.png")))?;
                        }
                    }
                }
            }
        }
        // Drop the cached graphics surface before shutting down GDI+.
        drop(app);
        ReleaseDC(0, dc);
        let only_eleven = std::env::args().any(|s| s == "--lon11");
        for edition in [Edition::Current, Edition::Eleven] {
            if only_eleven && edition == Edition::Current {
                continue;
            }
            if std::env::args().any(|s| s == "--ui-only") {
                continue;
            }
            if !launch(&root, edition, true, true)?.wait()?.success() {
                return Err(std::io::Error::other(format!(
                    "{} Gradle check failed",
                    edition.name()
                )));
            }
        }
    } else {
        APP.with(|a| a.replace(Some(app)));
        let mut wc: WNDCLASSW = zeroed();
        wc.lpfnWndProc = Some(handler);
        wc.hInstance = GetModuleHandleW(null());
        wc.lpszClassName = class.as_ptr();
        wc.hIcon = LoadImageW(
            0,
            wide(&root.join("launcher/app/lon-icon.ico").to_string_lossy()).as_ptr(),
            IMAGE_ICON,
            32,
            32,
            LR_LOADFROMFILE,
        );
        wc.hCursor = LoadCursorW(0, IDC_ARROW);
        wc.style = CS_HREDRAW | CS_VREDRAW;
        if RegisterClassW(&wc) == 0 {
            return Err(std::io::Error::last_os_error());
        }
        let width = (GetSystemMetrics(SM_CXSCREEN) * 84 / 100).clamp(804, 1400);
        let height = (width * 9 / 16)
            .max(510)
            .min((GetSystemMetrics(SM_CYSCREEN) - 70).max(510));
        let hwnd = CreateWindowExW(
            0,
            class.as_ptr(),
            wide("Lon Client").as_ptr(),
            WS_OVERLAPPEDWINDOW,
            (GetSystemMetrics(SM_CXSCREEN) - width) / 2,
            (GetSystemMetrics(SM_CYSCREEN) - height) / 2,
            width,
            height,
            0,
            0,
            wc.hInstance,
            null(),
        );
        if hwnd == 0 {
            return Err(std::io::Error::last_os_error());
        }
        if window_test {
            // Exercise the real window procedure off screen. No external input,
            // game launch or changes to preferences are needed for this check.
            let draw = || {
                InvalidateRect(hwnd, null(), 0);
                SendMessageW(hwnd, WM_PAINT, 0, 0);
            };
            let click = |action: Action| -> std::io::Result<()> {
                let r = APP
                    .with(|a| {
                        a.borrow()
                            .as_ref()
                            .unwrap()
                            .hits
                            .iter()
                            .find(|(_, act)| *act == action)
                            .map(|v| v.0)
                    })
                    .ok_or_else(|| std::io::Error::other("Control missing"))?;
                let pos = ((r[0] + r[2] / 2) | ((r[1] + r[3] / 2) << 16)) as isize;
                SendMessageW(hwnd, WM_LBUTTONDOWN, 1, pos);
                SendMessageW(hwnd, WM_LBUTTONUP, 0, pos);
                draw();
                Ok(())
            };
            draw();
            for page in [1, 2, 3, 4, 5, 6, 7] {
                click(Action::Page(page))?;
                if APP.with(|a| a.borrow().as_ref().unwrap().page) != page {
                    return Err(std::io::Error::other("Navigation failed"));
                }
                click(Action::Page(0))?;
            }
            click(Action::Page(7))?;
            for b in b"Test_11" {
                SendMessageW(hwnd, WM_CHAR, *b as usize, 0);
            }
            if APP.with(|a| a.borrow().as_ref().unwrap().draft != "Test_11") {
                return Err(std::io::Error::other("Player name entry failed"));
            }
            click(Action::Page(0))?;
            click(Action::Versions)?;
            if !APP.with(|a| a.borrow().as_ref().unwrap().versions) {
                return Err(std::io::Error::other("Version picker failed"));
            }
            SendMessageW(hwnd, WM_KEYDOWN, 27, 0);
            APP.with(|a| {
                let mut a = a.borrow_mut();
                let app = a.as_mut().unwrap();
                app.prefs[2] = false;
                app.pan = (0., 0.);
                app.mouse = (width - 1, height - 1);
            });
            let start = Instant::now();
            for _ in 0..60 {
                draw();
            }
            let elapsed = start.elapsed().as_secs_f64() * 1000. / 60.;
            if APP.with(|a| a.borrow().as_ref().unwrap().pan) == (0., 0.) {
                return Err(std::io::Error::other("Background didn't move"));
            }
            APP.with(|a| a.borrow_mut().as_mut().unwrap().prefs[2] = true);
            draw();
            if APP.with(|a| a.borrow().as_ref().unwrap().pan) != (0., 0.) {
                return Err(std::io::Error::other("Reduced motion failed"));
            }
            fs::write(root.join("launcher/rust/target/window-check.txt"),
                format!("{width}x{height}   60 hidden frames   {elapsed:.2} ms per draw   navigation, version picker, motion and reduced motion passed"))?;
            DestroyWindow(hwnd);
        } else {
            ShowWindow(hwnd, SW_SHOW);
            SetTimer(hwnd, 1, 16, None);
        }
        let mut msg = zeroed();
        while GetMessageW(&mut msg, 0, 0, 0) > 0 {
            TranslateMessage(&msg);
            DispatchMessageW(&msg);
        }
    }
    APP.with(|a| {
        a.replace(None);
    });
    GdipDisposeImage(image);
    GdiplusShutdown(token);
    CloseHandle(mutex);
    Ok(())
}
