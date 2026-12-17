//! Tabela de emojis unicode (atalhos estilo Discord/GitHub) e busca.

#[path = "emoji_data.rs"]
mod data;
pub use data::EMOJIS;

/// Procura o emoji pelo atalho exato (`smile` → 😄).
pub fn by_name(name: &str) -> Option<&'static str> {
    EMOJIS.iter().find(|(n, _, _)| *n == name).map(|(_, e, _)| *e)
}

/// Nome do atalho de um emoji (😄 → `smile`).
pub fn name_of(glyph: &str) -> Option<&'static str> {
    let g = glyph.trim_end_matches('\u{fe0f}');
    EMOJIS
        .iter()
        .find(|(_, e, _)| e.trim_end_matches('\u{fe0f}') == g)
        .map(|(n, _, _)| *n)
}

/// Busca por prefixo/trecho de nome ou palavra-chave.
pub fn search(q: &str, limit: usize) -> Vec<(&'static str, &'static str)> {
    let q = q.to_lowercase();
    let mut starts = Vec::new();
    let mut contains = Vec::new();
    let mut seen = std::collections::HashSet::new();
    for (n, e, tags) in EMOJIS {
        if n.starts_with(&q) {
            if seen.insert(*e) {
                starts.push((*n, *e));
            }
        } else if q.len() >= 2 && (n.contains(&q) || tags.contains(&q)) && seen.insert(*e) {
            contains.push((*n, *e));
        }
        if starts.len() >= limit {
            break;
        }
    }
    starts.extend(contains);
    starts.truncate(limit);
    starts
}

/// Substitui `:atalho:` por emojis no texto a enviar, sem mexer em código, menções e links.
pub fn replace_shortcodes(text: &str, custom: &dyn Fn(&str) -> Option<String>) -> String {
    let mut out = String::with_capacity(text.len());
    let mut buf = String::new();
    let mut chars = text.char_indices().peekable();
    let bytes = text;
    while let Some((i, c)) = chars.next() {
        let protected_end = match c {
            '`' => bytes[i + 1..].find('`').map(|e| i + 1 + e + 1),
            '<' => bytes[i + 1..].find('>').filter(|e| *e < 100).map(|e| i + 1 + e + 1),
            'h' if bytes[i..].starts_with("http://") || bytes[i..].starts_with("https://") => {
                Some(bytes[i..].find(char::is_whitespace).map(|e| i + e).unwrap_or(bytes.len()))
            }
            _ => None,
        };
        if let Some(end) = protected_end {
            out.push_str(&replace_plain(&buf, custom));
            buf.clear();
            out.push_str(&bytes[i..end]);
            while chars.peek().map(|(j, _)| *j < end).unwrap_or(false) {
                chars.next();
            }
        } else {
            buf.push(c);
        }
    }
    out.push_str(&replace_plain(&buf, custom));
    out
}

fn replace_plain(text: &str, custom: &dyn Fn(&str) -> Option<String>) -> String {
    let mut out = String::with_capacity(text.len());
    let mut rest = text;
    while let Some(start) = rest.find(':') {
        out.push_str(&rest[..start]);
        let after = &rest[start + 1..];
        match after.find(':') {
            Some(end) if end > 0 && after[..end].chars().all(|c| c.is_alphanumeric() || c == '_' || c == '+' || c == '-') => {
                let name = &after[..end];
                if let Some(c) = custom(name) {
                    out.push_str(&c);
                    rest = &after[end + 1..];
                } else if let Some(e) = by_name(name) {
                    out.push_str(e);
                    rest = &after[end + 1..];
                } else {
                    out.push(':');
                    rest = after;
                }
            }
            _ => {
                out.push(':');
                rest = after;
            }
        }
    }
    out.push_str(rest);
    out
}
