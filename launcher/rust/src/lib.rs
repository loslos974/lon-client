use std::{
    fs, io,
    os::windows::process::CommandExt,
    path::{Path, PathBuf},
    process::{Child, Command, Stdio},
};
pub const PAGES: [&str; 6] = [
    "Home",
    "Mods",
    "Worlds",
    "Screenshots",
    "Activity",
    "Settings",
];
pub const PATHS: [&str; 6] = ["", "mods", "saves", "screenshots", "logs", "config"];
pub fn project() -> io::Result<PathBuf> {
    std::env::current_exe()?
        .ancestors()
        .find(|p| {
            p.join("gradlew.bat").is_file() && p.join("launcher/desktop/resources.gradle").is_file()
        })
        .map(Path::to_owned)
        .ok_or_else(|| io::Error::other("Keep the launcher inside the Lon project."))
}
pub fn library(run: &Path, n: usize) -> Vec<PathBuf> {
    let mut items: Vec<_> = fs::read_dir(run.join(PATHS[n]))
        .into_iter()
        .flatten()
        .flatten()
        .map(|e| e.path())
        .filter(|p| {
            let ext = p
                .extension()
                .unwrap_or_default()
                .to_string_lossy()
                .to_lowercase();
            match n {
                1 => ext == "jar" && p.is_file(),
                2 => p.join("level.dat").is_file(),
                3 => matches!(ext.as_str(), "png" | "jpg" | "jpeg") && p.is_file(),
                _ => false,
            }
        })
        .collect();
    items.sort_by_cached_key(|p| std::cmp::Reverse(p.metadata().and_then(|m| m.modified()).ok()));
    items
}
#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Edition {
    Current,
    Eleven,
}

impl Edition {
    pub fn root(self, launcher: &Path) -> PathBuf {
        match self {
            Self::Current => launcher.to_owned(),
            Self::Eleven => {
                let sibling = launcher.parent().unwrap_or(launcher).join("lon 11");
                let bundled = launcher.join("lon 11");
                if sibling.join("gradlew.bat").is_file() || !bundled.join("gradlew.bat").is_file() {
                    sibling
                } else {
                    bundled
                }
            }
        }
    }
    pub fn version(self) -> &'static str {
        match self {
            Self::Current => "26.2",
            Self::Eleven => "1.21.11",
        }
    }
    pub fn name(self) -> &'static str {
        match self {
            Self::Current => "Lon Client",
            Self::Eleven => "Lon 11",
        }
    }
    pub fn available(self, root: &Path) -> bool {
        let path = self.root(root);
        path.join("gradlew.bat").is_file()
            && path.join("build.gradle").is_file()
            && path.join("src/main/resources/fabric.mod.json").is_file()
    }
    pub fn release_jar(self, root: &Path) -> Option<PathBuf> {
        if self != Self::Eleven {
            return None;
        }
        let project = self.root(root);
        let properties = fs::read_to_string(project.join("gradle.properties")).ok()?;
        let version = properties.lines().find_map(|s| s.strip_prefix("mod_version="))?.trim();
        if version.is_empty() || !version.bytes().all(|c| c.is_ascii_digit() || c == b'.') {
            return None;
        }
        let jar = project.join(format!("lon-11-{version}+{}.jar", self.version()));
        jar.is_file().then_some(jar)
    }
    pub fn launch_task(self, root: &Path) -> &'static str {
        if self.release_jar(root).is_some() {
            "runLonRelease"
        } else {
            "runClient"
        }
    }
    pub fn pack(self, root: &Path) -> Option<PathBuf> {
        if self != Self::Eleven {
            return None;
        }
        let project = self.root(root);
        let name = format!("Lon-11-Fabric-{}.mrpack", self.version());
        [
            project.join("build/distributions").join(&name),
            project.join(&name),
        ]
        .into_iter()
        .filter(|p| p.is_file())
        .max_by_key(|p| p.metadata().and_then(|m| m.modified()).ok())
    }
    pub fn load(root: &Path) -> Self {
        let prefs: serde_json::Value =
            serde_json::from_slice(&fs::read(preferences(root)).unwrap_or_default())
                .unwrap_or_default();
        if prefs["Version"] == Self::Eleven.version() && Self::Eleven.available(root) {
            Self::Eleven
        } else {
            Self::Current
        }
    }
}

pub fn valid_name(name: &str) -> bool {
    (3..=16).contains(&name.len()) && name.bytes().all(|b| b.is_ascii_alphanumeric() || b == b'_')
}
pub fn profiles(root: &Path) -> Vec<String> {
    let mut names: Vec<String> = serde_json::from_slice(
        &fs::read(root.join("launcher/desktop/players.json")).unwrap_or_default(),
    )
    .unwrap_or_default();
    names.retain(|n| valid_name(n));
    if names.is_empty() {
        names.push("LonPlayer".into());
    }
    names
}
pub fn launch(root: &Path, edition: Edition, offline: bool, check: bool) -> io::Result<Child> {
    if !edition.available(root) {
        return Err(io::Error::new(
            io::ErrorKind::NotFound,
            format!("Missing {} project", edition.name()),
        ));
    }
    let project = edition.root(root);
    let logs = project.join("run/logs");
    fs::create_dir_all(&logs)?;
    let output = fs::File::create(logs.join(if check {
        "lon-check.log"
    } else {
        "lon-launcher.log"
    }))?;
    let mut cmd = Command::new("cmd.exe");
    // Each installation has its own wrapper, dependencies and game directory.
    cmd.current_dir(project)
        .args(["/d", "/c", "gradlew.bat", edition.launch_task(root), "--console=plain"]);
    cmd.env("LON_LOCAL_PLAYER", &profiles(root)[0])
        .arg("-I")
        .arg(root.join("launcher/desktop/profile.gradle"));
    if edition == Edition::Current {
        cmd.args(["-I", r"launcher\desktop\resources.gradle"]);
    }
    if offline || check {
        cmd.arg("--offline");
    }
    if check {
        cmd.arg("--dry-run");
    }
    cmd.creation_flags(0x08000000)
        .stdin(Stdio::null())
        .stdout(output.try_clone()?)
        .stderr(output)
        .spawn()
}
pub fn preferences(root: &Path) -> PathBuf {
    root.join("launcher/desktop/preferences.json")
}
pub const KEYS: [&str; 3] = ["Offline", "Minimize", "ReduceMotion"];
pub fn load(root: &Path) -> [bool; 3] {
    let data: serde_json::Value =
        serde_json::from_slice(&fs::read(preferences(root)).unwrap_or_default())
            .unwrap_or_default();
    KEYS.map(|k| data[k].as_bool().unwrap_or(false))
}
pub fn save(root: &Path, p: [bool; 3], edition: Edition) -> io::Result<()> {
    let mut data: serde_json::Map<String, serde_json::Value> =
        serde_json::from_slice(&fs::read(preferences(root)).unwrap_or_default())
            .unwrap_or_default();
    for (key, value) in KEYS.into_iter().zip(p) {
        data.insert(key.into(), value.into());
    }
    data.insert("Version".into(), edition.version().into());
    let data = serde_json::Value::Object(data);
    fs::write(preferences(root), data.to_string())
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn validate_player_names() {
        assert!(valid_name("Lon_11"));
        for bad in [
            "xy",
            "very_very_long_name",
            "name & test",
            "--options",
            "a.b",
        ] {
            assert!(!valid_name(bad));
        }
    }
    #[test]
    fn each_edition_has_an_independent_game_directory() {
        let project = Path::new(r"C:\Desktop\triple t client");
        assert_eq!(Edition::Current.root(project), project);
        assert_eq!(
            Edition::Eleven.root(project).join("run"),
            Path::new(r"C:\Desktop\lon 11\run")
        );
        assert_eq!(Edition::Current.version(), "26.2");
        assert_eq!(Edition::Eleven.version(), "1.21.11");
    }
    #[test]
    fn preference_roundtrip_preserves_old_settings_and_ignores_missing_version() -> io::Result<()> {
        let base = std::env::temp_dir().join(format!(
            "lon11-launcher-test-{}-{}",
            std::process::id(),
            std::time::SystemTime::now()
                .duration_since(std::time::UNIX_EPOCH)
                .unwrap()
                .as_nanos()
        ));
        let root = base.join("current");
        fs::create_dir_all(root.join("launcher/desktop"))?;
        fs::write(preferences(&root), r#"{"Offline":true,"Other":33}"#)?;
        assert_eq!(Edition::load(&root), Edition::Current);
        save(&root, [true, false, true], Edition::Eleven)?;
        assert_eq!(Edition::load(&root), Edition::Current);
        assert_eq!(load(&root), [true, false, true]);
        let eleven = Edition::Eleven.root(&root);
        fs::create_dir_all(eleven.join("src/main/resources"))?;
        for file in [
            "gradlew.bat",
            "build.gradle",
            "src/main/resources/fabric.mod.json",
        ] {
            fs::write(eleven.join(file), "")?;
        }
        assert_eq!(Edition::load(&root), Edition::Eleven);
        let props = eleven.join("gradle.properties");
        let release = eleven.join("lon-11-1.1.0+1.21.11.jar");
        fs::write(&props, "mod_version=1.1.0\r\n")?;
        assert_eq!(Edition::Eleven.launch_task(&root), "runClient");
        fs::write(&release, "test")?;
        assert_eq!(Edition::Eleven.release_jar(&root).as_ref(), Some(&release));
        assert_eq!(Edition::Eleven.launch_task(&root), "runLonRelease");
        assert_eq!(Edition::Current.launch_task(&root), "runClient");
        fs::write(&props, "mod_version=1.1.1\n")?;
        assert_eq!(Edition::Eleven.launch_task(&root), "runClient");
        fs::remove_file(release)?;
        fs::remove_file(props)?;
        assert!(Edition::Current.pack(&root).is_none());
        assert!(Edition::Eleven.pack(&root).is_none());
        let pack = eleven.join("Lon-11-Fabric-1.21.11.mrpack");
        fs::write(&pack, "test")?;
        assert_eq!(Edition::Eleven.pack(&root).as_ref(), Some(&pack));
        fs::remove_file(pack)?;
        let json: serde_json::Value = serde_json::from_slice(&fs::read(preferences(&root))?)?;
        assert_eq!(json["Other"], 33);
        for file in [
            "gradlew.bat",
            "build.gradle",
            "src/main/resources/fabric.mod.json",
        ] {
            fs::remove_file(eleven.join(file))?;
        }
        fs::remove_file(preferences(&root))?;
        for dir in [
            "lon 11/src/main/resources",
            "lon 11/src/main",
            "lon 11/src",
            "lon 11",
            "current/launcher/desktop",
            "current/launcher",
            "current",
            "",
        ] {
            fs::remove_dir(base.join(dir))?;
        }
        Ok(())
    }
}
