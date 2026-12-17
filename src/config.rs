//! Configurações persistidas em JSON no diretório de configuração do usuário.

use serde::{Deserialize, Serialize};
use std::path::PathBuf;

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(default)]
pub struct Config {
    pub token: Option<String>,
    pub theme_mode: i32,
    pub seed: u32,
    pub compact: bool,
    pub show_embeds: bool,
    pub show_images: bool,
    pub dev_mode: bool,
    pub gpu: bool,
    pub scale: f32,
    pub notifications: bool,
    pub notify_all_dms: bool,
    pub send_typing: bool,
    pub show_members: bool,
    pub last_guild: Option<u64>,
    pub last_channels: Vec<(u64, u64)>,
    pub collapsed: Vec<u64>,
    pub open_folders: Vec<String>,
    pub recent_emojis: Vec<String>,
}

impl Default for Config {
    fn default() -> Self {
        Self {
            token: None,
            theme_mode: 0,
            seed: 0xff5865F2,
            compact: false,
            show_embeds: true,
            show_images: true,
            dev_mode: false,
            gpu: false,
            scale: 1.0,
            notifications: true,
            notify_all_dms: true,
            send_typing: true,
            show_members: true,
            last_guild: None,
            last_channels: Vec::new(),
            collapsed: Vec::new(),
            open_folders: Vec::new(),
            recent_emojis: Vec::new(),
        }
    }
}

fn path() -> Option<PathBuf> {
    let mut p = dirs::config_dir()?;
    p.push("metrocord");
    Some(p.join("config.json"))
}

impl Config {
    pub fn load() -> Self {
        let mut c: Config = path()
            .and_then(|p| std::fs::read_to_string(p).ok())
            .and_then(|s| serde_json::from_str(&s).ok())
            .unwrap_or_default();
        if let Ok(t) = std::env::var("METROCORD_TOKEN") {
            if !t.is_empty() {
                c.token = Some(t);
            }
        }
        c
    }

    pub fn save(&self) {
        let Some(p) = path() else { return };
        if let Some(dir) = p.parent() {
            let _ = std::fs::create_dir_all(dir);
        }
        let Ok(data) = serde_json::to_string_pretty(self) else { return };
        let tmp = p.with_extension("json.tmp");
        #[cfg(unix)]
        {
            use std::io::Write;
            use std::os::unix::fs::OpenOptionsExt;
            if let Ok(mut f) = std::fs::OpenOptions::new().write(true).create(true).truncate(true).mode(0o600).open(&tmp) {
                let _ = f.write_all(data.as_bytes());
            }
        }
        #[cfg(not(unix))]
        {
            let _ = std::fs::write(&tmp, data);
        }
        let _ = std::fs::rename(tmp, p);
    }
}
