//! Converte o markdown do Discord para o subconjunto de CommonMark aceito pelo `StyledText` do Slint.
//! Todo texto comum é escapado; só geramos as construções suportadas (negrito, itálico, riscado,
//! código inline, links, `<u>` e `<font color>`).

use crate::discord::types::Id;

pub trait Resolver {
    fn user(&self, id: Id) -> Option<String>;
    fn channel(&self, id: Id) -> Option<String>;
    fn role(&self, id: Id) -> Option<(String, u32)>;
}

pub struct Opts<'a> {
    pub resolver: &'a dyn Resolver,
    pub msg_id: Id,
    pub revealed_spoilers: bool,
    pub accent: &'a str,
    pub muted: &'a str,
}

fn esc_into(out: &mut String, c: char) {
    if c.is_ascii_punctuation() {
        out.push('\\');
        out.push(c);
    } else if c == '\t' {
        out.push_str("\u{a0}\u{a0}\u{a0}\u{a0}");
    } else {
        out.push(c);
    }
}

pub fn escape(s: &str) -> String {
    let mut o = String::with_capacity(s.len() + 8);
    for c in s.chars() {
        esc_into(&mut o, c);
    }
    o
}

fn code_span(s: &str) -> String {
    if s.is_empty() {
        return String::new();
    }
    let s = s.replace('\n', " ");
    let mut ticks = 1;
    while s.contains(&"`".repeat(ticks)) {
        ticks += 1;
    }
    let fence = "`".repeat(ticks);
    if s.starts_with('`') || s.ends_with('`') || s.starts_with(' ') {
        format!("{fence} {s} {fence}")
    } else {
        format!("{fence}{s}{fence}")
    }
}

fn link(text_md: &str, url: &str) -> String {
    let url = url.replace(' ', "%20").replace('(', "%28").replace(')', "%29").replace('<', "%3C").replace('>', "%3E");
    format!("[{text_md}](<{url}>)")
}

fn find_close(chars: &[char], from: usize, pat: &[char]) -> Option<usize> {
    let n = pat.len();
    let mut i = from;
    while i + n <= chars.len() {
        if chars[i] == '\\' {
            i += 2;
            continue;
        }
        if chars[i..i + n] == *pat {
            // evita casar "***" como "**" + "*" de forma ambígua: aceita
            return Some(i);
        }
        i += 1;
    }
    None
}

fn is_url_char(c: char) -> bool {
    !c.is_whitespace() && c != '<' && c != '>' && c != '"'
}

fn format_ts(ts: i64, style: &str) -> String {
    use chrono::{Local, TimeZone};
    let Some(dt) = Local.timestamp_opt(ts, 0).single() else { return ts.to_string() };
    match style {
        "t" => dt.format("%H:%M").to_string(),
        "T" => dt.format("%H:%M:%S").to_string(),
        "d" => dt.format("%d/%m/%Y").to_string(),
        "D" => dt.format("%d de %B de %Y").to_string(),
        "F" => dt.format("%A, %d de %B de %Y %H:%M").to_string(),
        "R" => {
            let diff = ts - chrono::Utc::now().timestamp();
            let (a, fut) = (diff.unsigned_abs(), diff > 0);
            let unit = |n: u64, one: &str, many: &str| format!("{n} {}", if n == 1 { one } else { many });
            let txt = if a < 60 {
                unit(a, "segundo", "segundos")
            } else if a < 3600 {
                unit(a / 60, "minuto", "minutos")
            } else if a < 86400 {
                unit(a / 3600, "hora", "horas")
            } else if a < 86400 * 30 {
                unit(a / 86400, "dia", "dias")
            } else if a < 86400 * 365 {
                unit(a / (86400 * 30), "mês", "meses")
            } else {
                unit(a / (86400 * 365), "ano", "anos")
            };
            if fut { format!("em {txt}") } else { format!("há {txt}") }
        }
        _ => dt.format("%d de %B de %Y %H:%M").to_string(),
    }
}

/// Tenta casar uma menção `<...>` começando em `i`. Retorna (markdown, próximo índice).
fn mention(chars: &[char], i: usize, o: &Opts) -> Option<(String, usize)> {
    let end = chars[i..].iter().position(|&c| c == '>')? + i;
    if end - i > 120 {
        return None;
    }
    let inner: String = chars[i + 1..end].iter().collect();
    let next = end + 1;
    if inner.starts_with("http://") || inner.starts_with("https://") {
        return Some((link(&escape(&inner), &inner), next));
    }
    if let Some(rest) = inner.strip_prefix("@&") {
        let id: Id = rest.parse().ok()?;
        let (name, color) = o.resolver.role(id).unwrap_or(("cargo-desconhecido".into(), 0));
        let col = if color == 0 { o.accent.to_string() } else { format!("#{color:06x}") };
        return Some((format!("<font color=\"{col}\">**@{}**</font>", escape(&name)), next));
    }
    if let Some(rest) = inner.strip_prefix('@') {
        let id: Id = rest.trim_start_matches('!').parse().ok()?;
        let name = o.resolver.user(id).unwrap_or_else(|| "usuário-desconhecido".into());
        return Some((link(&format!("**@{}**", escape(&name)), &format!("user:{id}")), next));
    }
    if let Some(rest) = inner.strip_prefix('#') {
        let id: Id = rest.parse().ok()?;
        let name = o.resolver.channel(id).unwrap_or_else(|| "canal-desconhecido".into());
        return Some((link(&format!("**\\#{}**", escape(&name)), &format!("channel:{id}")), next));
    }
    if inner.starts_with(':') || inner.starts_with("a:") {
        let parts: Vec<&str> = inner.split(':').collect();
        if parts.len() == 3 && parts[2].parse::<Id>().is_ok() {
            return Some((format!("<font color=\"{}\">:{}:</font>", o.muted, escape(parts[1])), next));
        }
    }
    if let Some(rest) = inner.strip_prefix("t:") {
        let mut it = rest.split(':');
        let ts: i64 = it.next()?.parse().ok()?;
        let style = it.next().unwrap_or("f");
        return Some((format!("`{}`", format_ts(ts, style).replace('`', "")), next));
    }
    if let Some(rest) = inner.strip_prefix("id:") {
        let label = match rest {
            "customize" => "Canais e cargos",
            "browse" => "Explorar canais",
            "guide" => "Guia do servidor",
            _ => rest,
        };
        return Some((format!("**{}**", escape(label)), next));
    }
    // comandos de barra: </nome:id>
    if let Some(rest) = inner.strip_prefix('/') {
        let name = rest.split(':').next()?;
        return Some((format!("<font color=\"{}\">**/{}**</font>", o.accent, escape(name)), next));
    }
    None
}

fn inline(chars: &[char], o: &Opts, depth: u32) -> String {
    let mut out = String::with_capacity(chars.len() + 16);
    let mut i = 0;
    let n = chars.len();
    let mut prev_alnum = false;
    while i < n {
        let c = chars[i];
        let rest = &chars[i..];
        let starts = |p: &str| {
            let mut k = 0;
            for pc in p.chars() {
                if rest.get(k) != Some(&pc) {
                    return false;
                }
                k += 1;
            }
            true
        };
        // escapes do próprio Discord
        if c == '\\' && i + 1 < n && chars[i + 1].is_ascii_punctuation() {
            esc_into(&mut out, chars[i + 1]);
            i += 2;
            prev_alnum = false;
            continue;
        }
        if depth < 8 {
            if c == '`' {
                let ticks = if starts("``") { 2 } else { 1 };
                let fence: Vec<char> = vec!['`'; ticks];
                if let Some(end) = find_close(chars, i + ticks, &fence) {
                    let code: String = chars[i + ticks..end].iter().collect();
                    let code = code.trim();
                    if !code.is_empty() {
                        out.push_str(&code_span(code));
                        i = end + ticks;
                        continue;
                    }
                }
            }
            let pairs: [(&str, &str, &str); 4] = [("||", "", ""), ("**", "**", "**"), ("__", "<u>", "</u>"), ("~~", "~~", "~~")];
            let mut matched = false;
            for (pat, open, close) in pairs {
                if starts(pat) {
                    let p: Vec<char> = pat.chars().collect();
                    if let Some(end) = find_close(chars, i + 2, &p) {
                        if end > i + 2 {
                            let inner_md = inline(&chars[i + 2..end], o, depth + 1);
                            if pat == "||" {
                                if o.revealed_spoilers {
                                    out.push_str(&format!("<font color=\"{}\">{inner_md}</font>", o.muted));
                                } else {
                                    let len = chars[i + 2..end].len().clamp(3, 40);
                                    out.push_str(&link(&"█".repeat(len), &format!("spoiler:{}", o.msg_id)));
                                }
                            } else {
                                out.push_str(open);
                                out.push_str(&inner_md);
                                out.push_str(close);
                            }
                            i = end + 2;
                            matched = true;
                            break;
                        }
                    }
                }
            }
            if matched {
                prev_alnum = false;
                continue;
            }
            if (c == '*' || (c == '_' && !prev_alnum)) && i + 1 < n && !chars[i + 1].is_whitespace() {
                if let Some(end) = find_close(chars, i + 1, &[c]) {
                    let after_ok = c == '*' || chars.get(end + 1).map(|x| !x.is_alphanumeric()).unwrap_or(true);
                    if end > i + 1 && !chars[end - 1].is_whitespace() && after_ok {
                        out.push('*');
                        out.push_str(&inline(&chars[i + 1..end], o, depth + 1));
                        out.push('*');
                        i = end + 1;
                        prev_alnum = false;
                        continue;
                    }
                }
            }
        }
        if c == '<' {
            if let Some((md, next)) = mention(chars, i, o) {
                out.push_str(&md);
                i = next;
                prev_alnum = false;
                continue;
            }
        }
        if c == '[' {
            // link mascarado [texto](https://...)
            if let Some(close) = find_close(chars, i + 1, &[']']) {
                if chars.get(close + 1) == Some(&'(') {
                    if let Some(pend) = chars[close + 2..].iter().position(|&x| x == ')') {
                        let url: String = chars[close + 2..close + 2 + pend].iter().collect();
                        let url = url.trim().trim_start_matches('<').trim_end_matches('>').to_string();
                        if url.starts_with("http://") || url.starts_with("https://") {
                            let text = inline(&chars[i + 1..close], o, depth + 1);
                            out.push_str(&link(&text, &url));
                            i = close + 3 + pend;
                            continue;
                        }
                    }
                }
            }
        }
        if (c == 'h') && !prev_alnum && (starts("https://") || starts("http://")) {
            let mut end = i;
            while end < n && is_url_char(chars[end]) {
                end += 1;
            }
            while end > i && matches!(chars[end - 1], '.' | ',' | ':' | ';' | '!' | '?' | ')' | '\'' | '*' | '_' | '|' | '~') {
                end -= 1;
            }
            let url: String = chars[i..end].iter().collect();
            out.push_str(&link(&escape(&url), &url));
            i = end;
            prev_alnum = false;
            continue;
        }
        if c == '@' && (starts("@everyone") || starts("@here")) {
            let w = if starts("@everyone") { "@everyone" } else { "@here" };
            out.push_str(&format!("<font color=\"{}\">**{}**</font>", o.accent, escape(w)));
            i += w.chars().count();
            continue;
        }
        esc_into(&mut out, c);
        prev_alnum = c.is_alphanumeric();
        i += 1;
    }
    out
}

/// Converte uma mensagem inteira. Cada linha vira um parágrafo.
pub fn to_markdown(src: &str, o: &Opts) -> String {
    let mut paras: Vec<String> = Vec::new();
    let mut lines = src.split('\n').peekable();
    while let Some(line) = lines.next() {
        let trimmed = line.trim_start();
        // bloco de código ```lang ... ```
        if trimmed.starts_with("```") {
            let after = &trimmed[3..];
            let mut code_lines: Vec<String> = Vec::new();
            let mut closed = false;
            if let Some(pos) = after.find("```") {
                let one = &after[..pos];
                code_lines.push(one.to_string());
                closed = true;
            } else {
                // primeira linha: linguagem (ignorada) ou código
                let first = after.trim();
                if !first.is_empty() && first.contains(' ') {
                    code_lines.push(after.to_string());
                }
                for l in lines.by_ref() {
                    if let Some(pos) = l.find("```") {
                        if pos > 0 {
                            code_lines.push(l[..pos].to_string());
                        }
                        closed = true;
                        break;
                    }
                    code_lines.push(l.to_string());
                }
            }
            let _ = closed;
            for l in code_lines {
                let l = l.replace('\t', "    ");
                let lead = l.len() - l.trim_start().len();
                let body = l.trim_start();
                let pad = "\u{a0}".repeat(lead);
                paras.push(if body.is_empty() { format!("`{}\u{a0}`", pad) } else { format!("{}{}", pad, code_span(&format!("{}", body))) });
            }
            continue;
        }
        let mut prefix = String::new();
        let mut body = line;
        let mut wrap: Option<(String, String)> = None;
        // citações
        if let Some(r) = body.strip_prefix(">>> ").or_else(|| body.strip_prefix("> ")) {
            prefix.push_str(&format!("<font color=\"{}\">▍</font>\u{a0}", o.muted));
            body = r;
        }
        // títulos e subtexto
        if let Some(r) = body.strip_prefix("### ").or_else(|| body.strip_prefix("## ")).or_else(|| body.strip_prefix("# ")) {
            body = r;
            wrap = Some(("**".into(), "**".into()));
        } else if let Some(r) = body.strip_prefix("-# ") {
            body = r;
            wrap = Some((format!("<font color=\"{}\">", o.muted), "</font>".into()));
        }
        // listas
        let t = body.trim_start();
        let indent = body.len() - t.len();
        if let Some(r) = t.strip_prefix("- ").or_else(|| t.strip_prefix("* ")) {
            prefix.push_str(&"\u{a0}\u{a0}".repeat(indent / 2 + 1));
            prefix.push_str("•\u{a0}");
            body = r;
        } else if indent > 0 {
            prefix.push_str(&"\u{a0}".repeat(indent));
            body = t;
        }
        let chars: Vec<char> = body.chars().collect();
        let mut md = inline(&chars, o, 0);
        if let Some((a, b)) = wrap {
            if !md.is_empty() {
                md = format!("{a}{md}{b}");
            }
        }
        let p = format!("{prefix}{md}");
        paras.push(if p.trim().is_empty() { "\u{a0}".to_string() } else { p });
    }
    while paras.last().map(|p| p == "\u{a0}").unwrap_or(false) {
        paras.pop();
    }
    paras.join("\n\n")
}

pub fn styled(src: &str, o: &Opts) -> slint::StyledText {
    if src.is_empty() {
        return slint::StyledText::default();
    }
    let md = to_markdown(src, o);
    match slint::StyledText::from_markdown(&md) {
        Ok(t) => t,
        Err(_) => slint::StyledText::from_plain_text(src),
    }
}

/// Verdadeiro se a mensagem é só emojis (até 27), para renderizar em tamanho grande.
pub fn is_emoji_only(src: &str) -> bool {
    let s = src.trim();
    if s.is_empty() {
        return false;
    }
    let mut count = 0;
    let mut rest = s;
    while !rest.is_empty() {
        let r = rest.trim_start();
        if r.is_empty() {
            break;
        }
        if r.starts_with("<:") || r.starts_with("<a:") {
            match r.find('>') {
                Some(e) => {
                    rest = &r[e + 1..];
                    count += 1;
                    continue;
                }
                None => return false,
            }
        }
        let c = r.chars().next().unwrap();
        let cp = c as u32;
        let emojiish = cp >= 0x1F000 || (0x2600..=0x27BF).contains(&cp) || (0x2B00..=0x2BFF).contains(&cp)
            || cp == 0x200D || cp == 0xFE0F || (0x1F1E6..=0x1F1FF).contains(&cp) || (0x2190..=0x21FF).contains(&cp)
            || cp == 0x00A9 || cp == 0x00AE || (0x2300..=0x23FF).contains(&cp);
        if !emojiish {
            return false;
        }
        if cp != 0x200D && cp != 0xFE0F && !(0x1F3FB..=0x1F3FF).contains(&cp) {
            count += 1;
        }
        rest = &r[c.len_utf8()..];
    }
    count > 0 && count <= 27
}

/// Plain text para notificações e prévias de resposta.
pub fn plain_preview(src: &str, r: &dyn Resolver, max: usize) -> String {
    let mut out = String::new();
    let chars: Vec<char> = src.chars().collect();
    let mut i = 0;
    while i < chars.len() && out.chars().count() < max {
        if chars[i] == '<' {
            if let Some(end) = chars[i..].iter().position(|&c| c == '>') {
                let inner: String = chars[i + 1..i + end].iter().collect();
                let rep = if let Some(id) = inner.strip_prefix("@&").and_then(|x| x.parse().ok()) {
                    Some(format!("@{}", r.role(id).map(|x| x.0).unwrap_or_default()))
                } else if let Some(id) = inner.strip_prefix('@').and_then(|x| x.trim_start_matches('!').parse().ok()) {
                    Some(format!("@{}", r.user(id).unwrap_or_default()))
                } else if let Some(id) = inner.strip_prefix('#').and_then(|x| x.parse().ok()) {
                    Some(format!("#{}", r.channel(id).unwrap_or_default()))
                } else if inner.starts_with(':') || inner.starts_with("a:") {
                    inner.split(':').nth(1).map(|n| format!(":{n}:"))
                } else {
                    None
                };
                if let Some(rep) = rep {
                    out.push_str(&rep);
                    i += end + 1;
                    continue;
                }
            }
        }
        let c = chars[i];
        out.push(if c == '\n' { ' ' } else { c });
        i += 1;
    }
    if chars.len() > i {
        out.push('…');
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    struct R;
    impl Resolver for R {
        fn user(&self, _: Id) -> Option<String> {
            Some("fulano".into())
        }
        fn channel(&self, _: Id) -> Option<String> {
            Some("geral".into())
        }
        fn role(&self, _: Id) -> Option<(String, u32)> {
            Some(("mods".into(), 0xff0000))
        }
    }
    fn conv(s: &str) -> String {
        let o = Opts { resolver: &R, msg_id: 1, revealed_spoilers: false, accent: "#8ab4f8", muted: "#999999" };
        to_markdown(s, &o)
    }
    fn ok(s: &str) {
        let md = conv(s);
        assert!(slint::StyledText::from_markdown(&md).is_ok(), "falhou: {s:?} -> {md:?}");
    }

    #[test]
    fn valid_output() {
        for s in [
            "olá **mundo** *itálico* __sub__ ~~risco~~ `code`",
            "# Título\n## sub\n-# pequeno",
            "> citação com <@123> e <#456> e <@&789>",
            "```rust\nfn main() {\n    println!(\"oi\");\n}\n```",
            "link https://example.com/a_b?c=(d) e [mascarado](https://x.y/z)",
            "||spoiler|| <:pepe:12345> <t:1700000000:R> @everyone",
            "- item\n  - sub\n* outro",
            "1. numerado\n#hashtag <html> & * _ [ ] ( ) !",
            "****  __ ** * _ ~~ ` || unbalanced",
            "texto\n\n\nmais",
            "snake_case_identifier e 2*3*4",
            "</comando:123> <id:customize>",
        ] {
            ok(s);
        }
    }

    #[test]
    fn emoji_only() {
        assert!(is_emoji_only("😀😀"));
        assert!(is_emoji_only("<:pepe:123> 😀"));
        assert!(!is_emoji_only("oi 😀"));
    }
}
