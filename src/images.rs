//! Cache de imagens decodificadas, com orçamento de memória e descarte LRU.

use std::collections::{HashMap, HashSet};
use std::time::{Duration, Instant};

use slint::{Image, Rgba8Pixel, SharedPixelBuffer};
use tokio::sync::mpsc::UnboundedSender;

use crate::discord::Cmd;

struct Entry {
    img: Image,
    bytes: usize,
    last: Instant,
}

pub struct ImageCache {
    map: HashMap<String, Entry>,
    pending: HashSet<String>,
    failed: HashSet<String>,
    bytes: usize,
    budget: usize,
    net: UnboundedSender<Cmd>,
    pub dirty: bool,
}

impl ImageCache {
    pub fn new(net: UnboundedSender<Cmd>, budget_mb: usize) -> Self {
        Self {
            map: HashMap::new(),
            pending: HashSet::new(),
            failed: HashSet::new(),
            bytes: 0,
            budget: budget_mb * 1024 * 1024,
            net,
            dirty: false,
        }
    }

    fn dims(url: &str) -> (u32, u32) {
        let q = |k: &str| -> Option<u32> {
            let i = url.find(k)?;
            url[i + k.len()..].split(|c: char| !c.is_ascii_digit()).next()?.parse().ok()
        };
        if let (Some(w), Some(h)) = (q("width="), q("height=")) {
            return (w, h);
        }
        if let Some(s) = q("size=") {
            return (s, s);
        }
        (1280, 1280)
    }

    pub fn get(&mut self, url: &str) -> Image {
        if url.is_empty() {
            return Image::default();
        }
        if let Some(e) = self.map.get_mut(url) {
            e.last = Instant::now();
            return e.img.clone();
        }
        if !self.pending.contains(url) && !self.failed.contains(url) {
            self.pending.insert(url.to_string());
            let (w, h) = Self::dims(url);
            let _ = self.net.send(Cmd::Image { key: url.to_string(), url: url.to_string(), max_w: w, max_h: h });
        }
        Image::default()
    }

    pub fn insert(&mut self, key: String, buf: Option<SharedPixelBuffer<Rgba8Pixel>>) {
        self.pending.remove(&key);
        let Some(buf) = buf else {
            self.failed.insert(key);
            return;
        };
        let bytes = (buf.width() * buf.height() * 4) as usize;
        self.bytes += bytes;
        self.map.insert(key, Entry { img: Image::from_rgba8(buf), bytes, last: Instant::now() });
        self.dirty = true;
        self.evict();
    }

    fn evict(&mut self) {
        if self.bytes <= self.budget {
            return;
        }
        let now = Instant::now();
        let mut items: Vec<(Instant, String)> = self
            .map
            .iter()
            .filter(|(_, e)| now.duration_since(e.last) > Duration::from_secs(3))
            .map(|(k, e)| (e.last, k.clone()))
            .collect();
        items.sort();
        for (_, k) in items {
            if self.bytes <= self.budget * 3 / 4 {
                break;
            }
            if let Some(e) = self.map.remove(&k) {
                self.bytes -= e.bytes;
            }
        }
    }

    /// Libera imagens não usadas há algum tempo (chamado periodicamente).
    pub fn trim(&mut self, idle: Duration) {
        let now = Instant::now();
        let old: Vec<String> = self.map.iter().filter(|(_, e)| now.duration_since(e.last) > idle).map(|(k, _)| k.clone()).collect();
        for k in old {
            if let Some(e) = self.map.remove(&k) {
                self.bytes -= e.bytes;
            }
        }
        self.failed.clear();
    }
}
