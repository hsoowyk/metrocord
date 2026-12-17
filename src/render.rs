//! Converte o estado (Store) nos modelos exibidos pela UI.

use std::collections::HashMap;

use slint::{Color, ModelRc, SharedString, StyledText, VecModel};

use crate::app::App;
use crate::discord::types::*;
use crate::markdown::{self, Opts};
use crate::store::{self, MlEntry, Res, Store};
use crate::util::{self, fit, proxied, rgb};
use crate::*;

fn ss(s: impl AsRef<str>) -> SharedString {
    SharedString::from(s.as_ref())
}

fn model<T: Clone + 'static>(v: Vec<T>) -> ModelRc<T> {
    ModelRc::new(VecModel::from(v))
}

/// Texto de mensagens de sistema (entrou no servidor, fixou, boost…).
fn system_text(s: &Store, m: &Message, gid: Option<Id>) -> Option<(String, i32)> {
    let who = s.display_name(gid, m.author.id);
    let target = m.mentions.first().map(|u| s.display_name(gid, u.id)).unwrap_or_default();
    Some(match m.kind {
        1 => (format!("{who} adicionou {target} ao grupo."), 1),
        2 => (format!("{who} removeu {target} do grupo."), 3),
        3 => (format!("{who} iniciou uma chamada."), 3),
        4 => (format!("{who} mudou o nome do canal: {}", m.content), 0),
        5 => (format!("{who} mudou o ícone do grupo."), 0),
        6 => (format!("{who} fixou uma mensagem neste canal."), 2),
        7 => {
            let opts = ["entrou no servidor.", "acabou de chegar!", "apareceu. Dê boas-vindas!", "pulou para dentro do servidor.", "está aqui."];
            (format!("{who} {}", opts[(m.id % opts.len() as u64) as usize]), 1)
        }
        8 => (format!("{who} impulsionou o servidor!"), 0),
        9..=11 => (format!("{who} impulsionou o servidor! O servidor subiu de nível."), 0),
        12 => (format!("{who} começou a seguir um canal de anúncios."), 0),
        18 => (format!("{who} iniciou uma thread: {}", m.content), 0),
        21 => (format!("{who} iniciou uma thread a partir desta mensagem."), 0),
        24 => ("O AutoMod bloqueou uma mensagem.".into(), 0),
        36 | 37 | 38 | 39 => ("Atualização de evento/segurança do servidor.".into(), 0),
        46 => ("A enquete terminou.".into(), 0),
        0 | 19 | 20 | 23 => return None,
        _ => return None,
    })
}

impl App {
    pub fn styled(&mut self, m: &Message, gid: Option<Id>) -> StyledText {
        let revealed = self.revealed.contains(&m.id);
        let mut h: u64 = m.content.len() as u64;
        for b in m.content.bytes().take(256) {
            h = h.wrapping_mul(31).wrapping_add(b as u64);
        }
        h = h.wrapping_add(m.edited_timestamp.as_ref().map(|e| e.len() as u64 * 7).unwrap_or(0)) ^ (revealed as u64);
        if let Some((hh, st)) = self.md_cache.get(&m.id) {
            if *hh == h {
                return st.clone();
            }
        }
        let accent = crate::theme::hex(self.accent);
        let muted = crate::theme::hex(self.muted);
        let res = Res { s: &self.s, guild: gid };
        let st = markdown::styled(&m.content, &Opts { resolver: &res, msg_id: m.id, revealed_spoilers: revealed, accent: &accent, muted: &muted });
        if self.md_cache.len() > 2000 {
            self.md_cache.clear();
        }
        self.md_cache.insert(m.id, (h, st.clone()));
        st
    }

    fn md(&self, text: &str, gid: Option<Id>) -> StyledText {
        let accent = crate::theme::hex(self.accent);
        let muted = crate::theme::hex(self.muted);
        let res = Res { s: &self.s, guild: gid };
        markdown::styled(text, &Opts { resolver: &res, msg_id: 0, revealed_spoilers: true, accent: &accent, muted: &muted })
    }

    pub fn msg_item(&mut self, msgs: &[Message], idx: usize, has_more: bool) -> MessageItem {
        let m = &msgs[idx];
        let gid = m.guild_id.or_else(|| self.s.channels.get(&m.channel_id).and_then(|c| c.guild_id));
        let prev = if idx > 0 { msgs.get(idx - 1) } else { None };
        let ts = util::parse_ts(&m.timestamp).unwrap_or_else(|| util::from_ms(snowflake_ms(m.id)));
        let system = system_text(&self.s, m, gid);
        let is_reply = m.kind == 19 && m.message_reference.as_ref().map(|r| r.kind == 0).unwrap_or(true);
        let forwarded = m.message_reference.as_ref().map(|r| r.kind == 1).unwrap_or(false) && !m.message_snapshots.is_empty();

        let mut day_sep = String::new();
        if let Some(p) = prev {
            let pts = util::parse_ts(&p.timestamp).unwrap_or_else(|| util::from_ms(snowflake_ms(p.id)));
            if pts.date_naive() != ts.date_naive() {
                day_sep = util::long_date(&ts);
            }
        } else if !has_more {
            day_sep = util::long_date(&ts);
        }
        let new_sep = self.unread_marker == Some(m.id);
        let grouped = match prev {
            Some(p) => {
                let pts = snowflake_ms(p.id);
                p.author.id == m.author.id
                    && system.is_none()
                    && system_text(&self.s, p, gid).is_none()
                    && !is_reply
                    && day_sep.is_empty()
                    && !new_sep
                    && m.interaction_metadata.is_none()
                    && (snowflake_ms(m.id.max(p.id)) - pts).abs() < 7 * 60 * 1000
                    && !m.local_pending.then_some(()).is_some_and(|_| p.local_failed)
            }
            None => false,
        };

        let color = self.s.member_color(gid, m.author.id);
        let name = if m.author.id == 0 { "Sistema".to_string() } else { self.s.display_name(gid, m.author.id) };
        let name = if name == "Usuário desconhecido" { m.author.display_name().to_string() } else { name };

        // conteúdo (encaminhadas usam o snapshot)
        let (content_src, atts, embeds) = if forwarded {
            let snap = &m.message_snapshots[0].message;
            (snap.content.clone(), snap.attachments.clone(), snap.embeds.clone())
        } else {
            (m.content.clone(), m.attachments.clone(), m.embeds.clone())
        };
        let (content, has_content) = if let Some((t, _)) = &system {
            (StyledText::from_plain_text(t), true)
        } else if forwarded {
            let mut fm = m.clone();
            fm.content = content_src.clone();
            (self.styled(&fm, gid), !content_src.is_empty())
        } else {
            (self.styled(m, gid), !m.content.is_empty())
        };
        let jumbo = system.is_none() && atts.is_empty() && markdown::is_emoji_only(&content_src);

        // anexos
        let (mw, mh) = if self.cfg.compact { (320, 240) } else { (400, 300) };
        let attachments: Vec<AttachmentItem> = atts
            .iter()
            .map(|a| {
                let is_img = a.is_image() || (a.is_video() && a.width.is_some());
                let (w, h) = fit(a.width.unwrap_or(0), a.height.unwrap_or(0), mw, mh);
                let src = if a.proxy_url.is_empty() { &a.url } else { &a.proxy_url };
                let preview = if !is_img {
                    String::new()
                } else if a.is_video() {
                    proxied(&format!("{}{}format=webp", src, if src.contains('?') { "&" } else { "?" }), w, h).replace("format=webp&format=webp", "format=webp")
                } else {
                    proxied(src, w, h)
                };
                AttachmentItem {
                    url: ss(if is_img && !a.is_video() { proxied(src, 1600, 1600) } else { String::new() }),
                    open_url: ss(&a.url),
                    name: ss(&a.filename),
                    size: ss(util::human_size(a.size)),
                    preview: ss(preview),
                    w: w as i32,
                    h: h as i32,
                    is_image: is_img,
                    is_video: a.is_video(),
                    spoiler: a.spoiler(),
                    alt: ss(a.description.clone().unwrap_or_default()),
                }
            })
            .collect();

        // embeds
        let mut embed_items = Vec::new();
        for e in &embeds {
            let kind = e.kind.as_deref().unwrap_or("rich");
            let media_only = matches!(kind, "image" | "gifv") || (kind == "video" && e.description.is_none() && e.title.is_none());
            if media_only {
                if let Some(t) = e.thumbnail.as_ref().or(e.image.as_ref()) {
                    let (w, h) = fit(t.width.unwrap_or(0), t.height.unwrap_or(0), mw, mh);
                    embed_items.push(EmbedItem {
                        is_media: true,
                        is_video: kind != "image",
                        image: ss(proxied(t.best(), w, h)),
                        image_w: w as i32,
                        image_h: h as i32,
                        url: ss(e.url.clone().unwrap_or_else(|| t.url.clone())),
                        ..Default::default()
                    });
                }
                continue;
            }
            let (img, iw, ih) = match e.image.as_ref().or(if kind == "video" || kind == "article" { e.thumbnail.as_ref() } else { None }) {
                Some(i) => {
                    let (w, h) = fit(i.width.unwrap_or(0), i.height.unwrap_or(0), 400, 300);
                    (proxied(i.best(), w, h), w, h)
                }
                None => (String::new(), 0, 0),
            };
            let thumb = if img.is_empty() || e.image.is_some() {
                e.thumbnail.as_ref().filter(|_| e.image.is_some() || img.is_empty()).map(|t| proxied(t.best(), 80, 80)).unwrap_or_default()
            } else {
                String::new()
            };
            let desc = e.description.clone().unwrap_or_default();
            let fields: Vec<EmbedFieldItem> = e
                .fields
                .iter()
                .map(|f| EmbedFieldItem { name: ss(&f.name), value: self.md(&f.value, gid), inline: f.inline })
                .collect();
            let mut footer = e.footer.as_ref().and_then(|f| f.text.clone()).unwrap_or_default();
            if let Some(t) = e.timestamp.as_deref().and_then(util::parse_ts) {
                if !footer.is_empty() {
                    footer.push_str(" • ");
                }
                footer.push_str(&util::friendly(&t));
            }
            embed_items.push(EmbedItem {
                color: rgb(e.color.unwrap_or(0)),
                has_color: e.color.is_some(),
                provider: ss(e.provider.as_ref().and_then(|p| p.name.clone()).unwrap_or_default()),
                author: ss(e.author.as_ref().and_then(|a| a.name.clone()).unwrap_or_default()),
                author_icon: ss(e.author.as_ref().and_then(|a| a.icon_url.clone()).map(|u| proxied(&u, 44, 44)).unwrap_or_default()),
                title: ss(e.title.clone().unwrap_or_default()),
                url: ss(e.url.clone().unwrap_or_default()),
                has_description: !desc.is_empty(),
                description: if desc.is_empty() { StyledText::default() } else { self.md(&desc, gid) },
                fields: model(fields),
                footer: ss(footer),
                image: ss(img),
                image_w: iw as i32,
                image_h: ih as i32,
                thumb: ss(thumb),
                is_media: false,
                is_video: kind == "video",
            });
        }

        let reactions: Vec<ReactionItem> = m
            .reactions
            .iter()
            .map(|r| ReactionItem {
                key: ss(r.emoji.api_name()),
                label: ss(r.emoji.name.clone().unwrap_or_default()),
                img: ss(r.emoji.url(48).unwrap_or_default()),
                count: r.count as i32,
                me: r.me,
            })
            .collect();

        let stickers: Vec<AttachmentItem> = m
            .sticker_items
            .iter()
            .map(|s| AttachmentItem { name: ss(&s.name), preview: ss(s.url().unwrap_or_default()), ..Default::default() })
            .collect();

        // resposta
        let (mut reply_author, mut reply_text, mut reply_avatar, mut reply_color, mut reply_id) =
            (String::new(), String::new(), String::new(), self.on_surface, String::new());
        if is_reply && m.message_reference.is_some() {
            match &m.referenced_message {
                Some(r) => {
                    reply_author = format!("@{}", self.s.display_name(gid, r.author.id));
                    let res = Res { s: &self.s, guild: gid };
                    reply_text = if r.content.is_empty() {
                        if !r.attachments.is_empty() { "Clique para ver o anexo".into() } else { "Clique para ver a mensagem".into() }
                    } else {
                        markdown::plain_preview(&r.content, &res, 120)
                    };
                    reply_avatar = self.s.avatar(gid, r.author.id, 32);
                    let c = self.s.member_color(gid, r.author.id);
                    if c != 0 {
                        reply_color = rgb(c);
                    }
                    reply_id = r.id.to_string();
                }
                None => {
                    reply_text = "A mensagem original foi excluída".into();
                }
            }
        }

        // enquete
        let (mut has_poll, mut pq, mut popts, mut pfooter, mut pclosed) = (false, String::new(), Vec::new(), String::new(), false);
        if let Some(p) = &m.poll {
            has_poll = true;
            pq = p.question.text.clone().unwrap_or_default();
            let counts: HashMap<u32, (u32, bool)> = p
                .results
                .as_ref()
                .map(|r| r.answer_counts.iter().map(|a| (a.id, (a.count, a.me_voted))).collect())
                .unwrap_or_default();
            let total: u32 = counts.values().map(|c| c.0).sum();
            for a in &p.answers {
                let (votes, me) = counts.get(&a.answer_id).copied().unwrap_or((0, false));
                let emoji = a.poll_media.emoji.as_ref().and_then(|e| if e.id.is_none() { e.name.clone() } else { None });
                let text = match emoji {
                    Some(e) => format!("{e} {}", a.poll_media.text.clone().unwrap_or_default()),
                    None => a.poll_media.text.clone().unwrap_or_default(),
                };
                popts.push(PollOption {
                    id: a.answer_id as i32,
                    text: ss(text),
                    votes: votes as i32,
                    percent: if total > 0 { votes as f32 / total as f32 } else { 0.0 },
                    me,
                });
            }
            let expired = p.expiry.as_deref().and_then(util::parse_ts).map(|e| e < chrono::Local::now()).unwrap_or(false);
            pclosed = expired || p.results.as_ref().map(|r| r.is_finalized).unwrap_or(false);
            pfooter = format!(
                "{} voto{} • {}{}",
                total,
                if total == 1 { "" } else { "s" },
                if pclosed { "Enquete encerrada".to_string() } else {
                    p.expiry.as_deref().and_then(util::parse_ts).map(|e| format!("termina {}", util::friendly(&e).to_lowercase())).unwrap_or_default()
                },
                if p.allow_multiselect { " • várias respostas" } else { "" }
            );
        }

        let interaction = m
            .interaction_metadata
            .as_ref()
            .or(m.interaction.as_ref())
            .map(|i| {
                let who = i.user.as_ref().map(|u| self.s.display_name(gid, u.id)).unwrap_or_default();
                if i.name.is_empty() { format!("{who} usou um comando") } else { format!("{who} usou /{}", i.name) }
            })
            .unwrap_or_default();

        MessageItem {
            id: ss(m.id.to_string()),
            channel_id: ss(m.channel_id.to_string()),
            author_id: ss(m.author.id.to_string()),
            author_name: ss(name),
            author_color: rgb(color),
            has_color: color != 0,
            avatar: ss(if m.author.id == 0 { String::new() } else { self.s.avatar(gid, m.author.id, 80) }),
            bot: m.author.bot,
            timestamp: ss(util::friendly(&ts)),
            full_timestamp: ss(util::full(&ts)),
            short_time: ss(ts.format("%H:%M").to_string()),
            grouped,
            content,
            has_content,
            jumbo,
            edited: m.edited_timestamp.is_some(),
            mentioned: self.s.mentions_me(m),
            pinned: m.pinned,
            system: system.is_some(),
            system_icon: system.as_ref().map(|s| s.1).unwrap_or(0),
            is_mine: m.author.id == self.s.me.id,
            pending: m.local_pending,
            failed: m.local_failed,
            day_separator: ss(day_sep),
            new_separator: new_sep,
            has_reply: is_reply && m.message_reference.is_some(),
            reply_id: ss(reply_id),
            reply_author: ss(reply_author),
            reply_avatar: ss(reply_avatar),
            reply_color,
            reply_text: ss(reply_text),
            attachments: model(attachments),
            embeds: model(embed_items),
            reactions: model(reactions),
            stickers: model(stickers),
            has_poll,
            poll_question: ss(pq),
            poll_options: model(popts),
            poll_footer: ss(pfooter),
            poll_closed: pclosed,
            forwarded,
            thread_name: ss(m.thread.as_ref().and_then(|t| t.name.clone()).map(|n| {
                let c = m.thread.as_ref().and_then(|t| t.message_count).unwrap_or(0);
                format!("{n} — {c} mensagens")
            }).unwrap_or_default()),
            thread_id: ss(m.thread.as_ref().map(|t| t.id.to_string()).unwrap_or_default()),
            interaction: ss(interaction),
            channel_name: SharedString::new(),
        }
    }

    // ------------------------------------------------------------------ servidores

    pub fn guild_items(&self) -> Vec<GuildItem> {
        let s = &self.s;
        let item = |gid: Id, in_folder: bool, fcolor: Color| -> Option<GuildItem> {
            let g = s.guilds.get(&gid)?;
            let (unread, mentions) = s.guild_unread(gid);
            Some(GuildItem {
                id: ss(gid.to_string()),
                name: ss(&g.name),
                icon: ss(g.icon.as_ref().map(|h| format!("https://cdn.discordapp.com/icons/{gid}/{h}.webp?size=96")).unwrap_or_default()),
                initials: ss(util::initials(&g.name)),
                unread,
                mentions: mentions as i32,
                selected: self.guild == Some(gid),
                muted: s.muted_guilds.contains(&gid),
                in_folder,
                folder_color: fcolor,
                ..Default::default()
            })
        };
        let mut out = Vec::new();
        if s.folders.is_empty() {
            for g in &s.guild_order {
                out.extend(item(*g, false, Color::default()));
            }
            return out;
        }
        let mut placed = std::collections::HashSet::new();
        // servidores que não estão em pasta nenhuma (novos) vêm primeiro
        let in_folders: std::collections::HashSet<Id> = s.folders.iter().flat_map(|f| f.guild_ids.iter().copied()).collect();
        for g in &s.guild_order {
            if !in_folders.contains(g) {
                out.extend(item(*g, false, Color::default()));
                placed.insert(*g);
            }
        }
        for f in &s.folders {
            let ids: Vec<Id> = f.guild_ids.iter().copied().filter(|g| s.guilds.contains_key(g)).collect();
            if ids.is_empty() {
                continue;
            }
            let fid = match &f.id {
                Some(serde_json::Value::Number(n)) => n.to_string(),
                Some(serde_json::Value::String(s)) => s.clone(),
                _ => String::new(),
            };
            if fid.is_empty() || ids.len() == 1 && f.name.is_none() {
                for g in ids {
                    out.extend(item(g, false, Color::default()));
                }
                continue;
            }
            let color = f.color.map(rgb).unwrap_or(self.accent);
            let open = self.folder_open.contains(&fid);
            let mut unread = false;
            let mut mentions = 0;
            let mut selected = false;
            for g in &ids {
                let (u, m) = s.guild_unread(*g);
                unread |= u && !s.muted_guilds.contains(g);
                mentions += m;
                selected |= self.guild == Some(*g);
            }
            let icons: Vec<SharedString> = ids
                .iter()
                .take(4)
                .map(|g| ss(s.guilds.get(g).and_then(|gd| gd.icon.as_ref().map(|h| format!("https://cdn.discordapp.com/icons/{g}/{h}.webp?size=32"))).unwrap_or_default()))
                .collect();
            out.push(GuildItem {
                id: ss(format!("folder:{fid}")),
                name: ss(f.name.clone().unwrap_or_else(|| "Pasta".into())),
                is_folder: true,
                folder_id: ss(&fid),
                folder_open: open,
                folder_color: color,
                unread,
                mentions: if open { 0 } else { mentions as i32 },
                selected: selected && !open,
                folder_icons: model(icons),
                ..Default::default()
            });
            if open {
                for g in ids {
                    out.extend(item(g, true, color));
                }
            }
        }
        out
    }

    pub fn home_badge(&self) -> i32 {
        let dm: u32 = self.s.private_channels.iter().map(|c| self.s.mentions(*c)).sum();
        let pending = self.s.relationships.values().filter(|r| r.0 == 3).count() as u32;
        (dm + pending) as i32
    }

    // ------------------------------------------------------------------ canais

    pub fn channel_items(&self) -> Vec<ChannelItem> {
        let s = &self.s;
        match self.guild {
            None => s
                .private_channels
                .iter()
                .filter_map(|cid| s.channels.get(cid))
                .map(|c| {
                    let dm = c.kind == 1;
                    let other = c.recipient_ids.first().copied().unwrap_or(0);
                    let pres = s.presences.get(&other).cloned().unwrap_or_default();
                    let icon = if dm {
                        s.avatar(None, other, 64)
                    } else {
                        c.icon.as_ref().map(|h| format!("https://cdn.discordapp.com/channel-icons/{}/{h}.webp?size=64", c.id)).unwrap_or_default()
                    };
                    let name = s.channel_name(c);
                    ChannelItem {
                        id: ss(c.id.to_string()),
                        kind: if dm { 7 } else { 8 },
                        initials: ss(util::initials(&name)),
                        name: ss(name),
                        unread: s.is_unread(c),
                        mentions: s.mentions(c.id) as i32,
                        selected: self.channel == Some(c.id) && !self.friends,
                        muted: s.is_muted(c),
                        icon: ss(icon),
                        status: if dm { pres.status as i32 } else { -1 },
                        subtitle: ss(if dm {
                            if s.users.get(&other).map(|u| u.bot).unwrap_or(false) { "Bot".into() } else { pres.activity }
                        } else {
                            format!("{} membros", c.recipient_ids.len() + 1)
                        }),
                        ..Default::default()
                    }
                })
                .collect(),
            Some(gid) => self.guild_channel_items(gid),
        }
    }

    fn guild_channel_items(&self, gid: Id) -> Vec<ChannelItem> {
        let s = &self.s;
        let Some(g) = s.guilds.get(&gid) else { return Vec::new() };
        let mut chans: Vec<&Channel> = g.channels.iter().filter_map(|c| s.channels.get(c)).filter(|c| !c.is_thread()).collect();
        chans.sort_by_key(|c| (c.is_voice() as u8, c.position, c.id));
        let visible: Vec<&Channel> = chans.iter().copied().filter(|c| c.kind != 4 && s.can_view(c)).collect();
        let mut cats: Vec<&Channel> = chans.iter().copied().filter(|c| c.kind == 4).collect();
        cats.sort_by_key(|c| (c.position, c.id));

        let mut out = Vec::new();
        let row = |c: &Channel, out: &mut Vec<ChannelItem>| {
            let kind = match c.kind {
                2 => 1,
                5 => 3,
                15 | 16 => 4,
                13 => 6,
                10..=12 => 5,
                _ => 0,
            };
            let locked = s.permissions(c) & store::SEND_MESSAGES == 0 && c.kind == 0;
            out.push(ChannelItem {
                id: ss(c.id.to_string()),
                name: ss(c.name.clone().unwrap_or_default()),
                kind,
                unread: s.is_unread(c) && !c.is_voice(),
                mentions: s.mentions(c.id) as i32,
                selected: self.channel == Some(c.id),
                muted: s.is_muted(c),
                locked,
                nsfw: c.nsfw,
                parent: ss(c.parent_id.map(|p| p.to_string()).unwrap_or_default()),
                ..Default::default()
            });
            // threads: mostradas sob o canal pai quando relevantes
            let mut threads: Vec<&Channel> = g
                .channels
                .iter()
                .filter_map(|t| s.channels.get(t))
                .filter(|t| t.is_thread() && t.parent_id == Some(c.id))
                .filter(|t| !t.thread_metadata.as_ref().map(|m| m.archived).unwrap_or(false))
                .filter(|t| {
                    self.channel == Some(t.id)
                        || self.channel == Some(c.id)
                        || (s.is_unread(t) && s.read.contains_key(&t.id))
                        || self.expanded_forums.contains(&c.id)
                })
                .collect();
            threads.sort_by_key(|t| std::cmp::Reverse(t.last_message_id.unwrap_or(t.id)));
            let limit = if self.expanded_forums.contains(&c.id) { 25 } else { 6 };
            for t in threads.into_iter().take(limit) {
                out.push(ChannelItem {
                    id: ss(t.id.to_string()),
                    name: ss(t.name.clone().unwrap_or_default()),
                    kind: 5,
                    unread: s.is_unread(t) && s.read.contains_key(&t.id),
                    mentions: s.mentions(t.id) as i32,
                    selected: self.channel == Some(t.id),
                    muted: s.is_muted(t),
                    parent: ss(c.id.to_string()),
                    ..Default::default()
                });
            }
            // participantes de voz
            if c.is_voice() {
                let mut users: Vec<&VoiceState> = g.voice.values().filter(|v| v.channel_id == Some(c.id)).collect();
                users.sort_by_key(|v| s.display_name(Some(gid), v.user_id).to_lowercase());
                for v in users {
                    let mut flags = String::new();
                    if v.self_stream.unwrap_or(false) {
                        flags.push_str("AO VIVO ");
                    }
                    if v.self_video {
                        flags.push_str("📹 ");
                    }
                    if v.self_mute || v.mute {
                        flags.push_str("🔇 ");
                    }
                    if v.self_deaf || v.deaf {
                        flags.push_str("🎧̸ ");
                    }
                    let name = s.display_name(Some(gid), v.user_id);
                    out.push(ChannelItem {
                        id: ss(format!("voice:{}", v.user_id)),
                        kind: 9,
                        initials: ss(util::initials(&name)),
                        name: ss(name),
                        icon: ss(s.avatar(Some(gid), v.user_id, 44)),
                        subtitle: ss(flags.trim()),
                        ..Default::default()
                    });
                }
            }
        };
        for c in visible.iter().filter(|c| c.parent_id.is_none() || !cats.iter().any(|k| Some(k.id) == c.parent_id)) {
            row(c, &mut out);
        }
        for cat in cats {
            let children: Vec<&&Channel> = visible.iter().filter(|c| c.parent_id == Some(cat.id)).collect();
            if children.is_empty() {
                continue;
            }
            let collapsed = self.collapsed.contains(&cat.id);
            out.push(ChannelItem {
                id: ss(cat.id.to_string()),
                name: ss(cat.name.clone().unwrap_or_default().to_uppercase()),
                kind: 2,
                collapsed,
                ..Default::default()
            });
            for c in children {
                if collapsed && self.channel != Some(c.id) && !(s.is_unread(c) && !s.is_muted(c) && !c.is_voice()) {
                    continue;
                }
                row(c, &mut out);
            }
        }
        out
    }

    // ------------------------------------------------------------------ membros

    pub fn member_items(&self) -> (Vec<MemberItem>, String, bool) {
        let s = &self.s;
        let Some(cid) = self.channel else { return (Vec::new(), String::new(), false) };
        let Some(c) = s.channels.get(&cid) else { return (Vec::new(), String::new(), false) };
        let mk = |gid: Option<Id>, uid: Id| -> MemberItem {
            let p = s.presences.get(&uid).cloned().unwrap_or_default();
            let color = s.member_color(gid, uid);
            MemberItem {
                id: ss(uid.to_string()),
                name: ss(s.display_name(gid, uid)),
                color: rgb(color),
                has_color: color != 0,
                avatar: ss(s.avatar(gid, uid, 64)),
                status: if uid == s.me.id { self.my_status_code() } else { p.status as i32 },
                activity: ss(if uid == s.me.id && !s.my_custom.is_empty() { s.my_custom.clone() } else { p.activity }),
                bot: s.users.get(&uid).map(|u| u.bot).unwrap_or(false),
                owner: gid.and_then(|g| s.guilds.get(&g)).map(|g| g.owner_id == Some(uid)).unwrap_or(false) || (c.kind == 3 && c.owner_id == Some(uid)),
                ..Default::default()
            }
        };
        if c.is_private() {
            if c.kind == 1 {
                return (Vec::new(), String::new(), false);
            }
            let mut list = vec![MemberItem { is_header: true, name: ss(format!("MEMBROS — {}", c.recipient_ids.len() + 1)), ..Default::default() }];
            list.push(mk(None, s.me.id));
            for u in &c.recipient_ids {
                list.push(mk(None, *u));
            }
            return (list, String::new(), true);
        }
        let Some(gid) = c.guild_id else { return (Vec::new(), String::new(), false) };
        let Some(g) = s.guilds.get(&gid) else { return (Vec::new(), String::new(), false) };
        let mut out = Vec::new();
        if !g.member_list.is_empty() {
            for e in g.member_list.iter().take(2000) {
                match e {
                    Some(MlEntry::Group(id, count)) => {
                        let name = match id.as_str() {
                            "online" => "ONLINE".to_string(),
                            "offline" => "OFFLINE".to_string(),
                            rid => rid.parse::<Id>().ok().and_then(|r| g.roles.get(&r)).map(|r| r.name.to_uppercase()).unwrap_or_default(),
                        };
                        out.push(MemberItem { is_header: true, name: ss(format!("{name} — {count}")), ..Default::default() });
                    }
                    Some(MlEntry::Member(uid)) => out.push(mk(Some(gid), *uid)),
                    None => out.push(MemberItem { name: ss("…"), ..Default::default() }),
                }
            }
        } else {
            // sem lista do servidor ainda: membros conhecidos no cache
            let me = s.me.id;
            let my_online = self.my_status_code() > 0;
            let is_online = |u: &Id| if *u == me { my_online } else { s.presences.get(u).map(|p| p.status > 0).unwrap_or(false) };
            let mut known: Vec<Id> = s.members.keys().filter(|(g, _)| *g == gid).map(|(_, u)| *u).collect();
            known.sort_by_key(|u| (std::cmp::Reverse(is_online(u)), s.display_name(Some(gid), *u).to_lowercase()));
            let online = known.iter().filter(|u| is_online(u)).count();
            out.push(MemberItem { is_header: true, name: ss(format!("ONLINE — {online}")), ..Default::default() });
            for (i, u) in known.iter().take(300).enumerate() {
                if i == online {
                    out.push(MemberItem { is_header: true, name: ss("OFFLINE"), ..Default::default() });
                }
                out.push(mk(Some(gid), *u));
            }
        }
        let title = if g.member_count > 0 {
            format!("{} membros • {} online", g.member_count, g.online_count)
        } else {
            String::new()
        };
        (out, title, true)
    }

    pub fn my_status_code(&self) -> i32 {
        match self.s.my_status.as_str() {
            "online" | "" => 1,
            "idle" => 2,
            "dnd" => 3,
            _ => 0,
        }
    }

    // ------------------------------------------------------------------ amigos

    pub fn friend_items(&self, tab: i32) -> Vec<FriendItem> {
        let s = &self.s;
        let mut v: Vec<FriendItem> = s
            .relationships
            .iter()
            .filter(|(uid, (k, _))| match tab {
                0 => *k == 1 && s.presences.get(uid).map(|p| p.status > 0).unwrap_or(false),
                1 => *k == 1,
                2 => *k == 3 || *k == 4,
                3 => *k == 2,
                _ => false,
            })
            .map(|(uid, (k, _))| {
                let p = s.presences.get(uid).cloned().unwrap_or_default();
                FriendItem {
                    id: ss(uid.to_string()),
                    name: ss(s.display_name(None, *uid)),
                    username: ss(s.users.get(uid).map(|u| u.tag()).unwrap_or_default()),
                    avatar: ss(s.avatar(None, *uid, 80)),
                    status: p.status as i32,
                    activity: ss(p.activity),
                    kind: *k as i32,
                }
            })
            .collect();
        v.sort_by_key(|f| (f.kind, f.name.to_lowercase()));
        v
    }
}
