//! Utilidades de data/hora e formatação.

use chrono::{DateTime, Datelike, Local, TimeZone};

const MONTHS: [&str; 12] = [
    "janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
];

pub fn parse_ts(s: &str) -> Option<DateTime<Local>> {
    DateTime::parse_from_rfc3339(s).ok().map(|d| d.with_timezone(&Local))
}

pub fn from_ms(ms: i64) -> DateTime<Local> {
    Local.timestamp_millis_opt(ms).single().unwrap_or_else(Local::now)
}

pub fn long_date(d: &DateTime<Local>) -> String {
    format!("{} de {} de {}", d.day(), MONTHS[d.month0() as usize], d.year())
}

pub fn short_date(d: &DateTime<Local>) -> String {
    format!("{} de {}. de {}", d.day(), &MONTHS[d.month0() as usize][..3], d.year())
}

pub fn friendly(d: &DateTime<Local>) -> String {
    let now = Local::now();
    let days = now.date_naive().signed_duration_since(d.date_naive()).num_days();
    let hm = d.format("%H:%M");
    match days {
        0 => format!("Hoje às {hm}"),
        1 => format!("Ontem às {hm}"),
        _ => format!("{} {hm}", d.format("%d/%m/%Y")),
    }
}

pub fn full(d: &DateTime<Local>) -> String {
    format!("{}, {} {}", weekday(d), long_date(d), d.format("%H:%M"))
}

fn weekday(d: &DateTime<Local>) -> &'static str {
    ["segunda-feira", "terça-feira", "quarta-feira", "quinta-feira", "sexta-feira", "sábado", "domingo"]
        [d.weekday().num_days_from_monday() as usize]
}

pub fn human_size(b: u64) -> String {
    let b = b as f64;
    if b < 1024.0 {
        format!("{b} B")
    } else if b < 1024.0 * 1024.0 {
        format!("{:.1} KB", b / 1024.0)
    } else if b < 1024.0 * 1024.0 * 1024.0 {
        format!("{:.1} MB", b / 1024.0 / 1024.0)
    } else {
        format!("{:.2} GB", b / 1024.0 / 1024.0 / 1024.0)
    }
}

pub fn initials(name: &str) -> String {
    let words: Vec<&str> = name.split_whitespace().collect();
    let mut s: String = if words.len() > 1 {
        words.iter().filter_map(|w| w.chars().next()).take(3).collect()
    } else {
        name.chars().take(2).collect()
    };
    if s.is_empty() {
        s.push('?');
    }
    s
}

pub fn rgb(c: u32) -> slint::Color {
    slint::Color::from_rgb_u8((c >> 16) as u8, (c >> 8) as u8, c as u8)
}

/// Memória residente do processo (Linux), para a tela "Sobre".
pub fn memory_usage() -> String {
    #[cfg(target_os = "linux")]
    {
        if let Ok(s) = std::fs::read_to_string("/proc/self/status") {
            for l in s.lines() {
                if let Some(v) = l.strip_prefix("VmRSS:") {
                    let kb: f64 = v.trim().trim_end_matches("kB").trim().parse().unwrap_or(0.0);
                    return format!("Memória em uso: {:.1} MB", kb / 1024.0);
                }
            }
        }
    }
    String::new()
}

/// Acrescenta parâmetros de redimensionamento a uma URL do media proxy do Discord.
pub fn proxied(url: &str, w: u32, h: u32) -> String {
    let sep = if url.contains('?') { '&' } else { '?' };
    if url.contains("media.discordapp.net") || url.contains("images-ext-") || url.contains("cdn.discordapp.com") {
        format!("{url}{sep}format=webp&width={w}&height={h}")
    } else {
        url.to_string()
    }
}

/// Encaixa (w,h) em (max_w,max_h) mantendo a proporção.
pub fn fit(w: u32, h: u32, max_w: u32, max_h: u32) -> (u32, u32) {
    if w == 0 || h == 0 {
        return (max_w.min(240), max_h.min(160));
    }
    let s = (max_w as f32 / w as f32).min(max_h as f32 / h as f32).min(1.0);
    (((w as f32 * s) as u32).max(32), ((h as f32 * s) as u32).max(32))
}
