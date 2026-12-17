#![allow(dead_code)]
//! Tipos do protocolo do Discord (subconjunto tolerante: todo campo é opcional ou tem default).

use serde::{Deserialize, Deserializer, Serialize};
use serde_json::Value;

pub type Id = u64;

/// Snowflakes chegam como string (às vezes número). Converte para u64.
pub fn snowflake<'de, D: Deserializer<'de>>(d: D) -> Result<Id, D::Error> {
    #[derive(Deserialize)]
    #[serde(untagged)]
    enum S {
        Str(String),
        Num(u64),
    }
    Ok(match Option::<S>::deserialize(d)? {
        Some(S::Str(s)) => s.parse().unwrap_or(0),
        Some(S::Num(n)) => n,
        None => 0,
    })
}

pub fn opt_snowflake<'de, D: Deserializer<'de>>(d: D) -> Result<Option<Id>, D::Error> {
    let v = snowflake(d)?;
    Ok(if v == 0 { None } else { Some(v) })
}

pub fn snowflake_vec<'de, D: Deserializer<'de>>(d: D) -> Result<Vec<Id>, D::Error> {
    let v: Option<Vec<Value>> = Option::deserialize(d)?;
    Ok(v.unwrap_or_default()
        .into_iter()
        .filter_map(|x| match x {
            Value::String(s) => s.parse().ok(),
            Value::Number(n) => n.as_u64(),
            _ => None,
        })
        .collect())
}

fn null_default<'de, D, T>(d: D) -> Result<T, D::Error>
where
    D: Deserializer<'de>,
    T: Default + Deserialize<'de>,
{
    Ok(Option::<T>::deserialize(d)?.unwrap_or_default())
}

fn perm_string<'de, D: Deserializer<'de>>(d: D) -> Result<u64, D::Error> {
    let v: Option<Value> = Option::deserialize(d)?;
    Ok(match v {
        Some(Value::String(s)) => s.parse().unwrap_or(0),
        Some(Value::Number(n)) => n.as_u64().unwrap_or(0),
        _ => 0,
    })
}

/// Momento em que o snowflake foi criado (ms desde a época Unix).
pub fn snowflake_ms(id: Id) -> i64 {
    ((id >> 22) + 1_420_070_400_000) as i64
}

#[derive(Debug, Clone, Default, Deserialize, Serialize)]
pub struct User {
    #[serde(deserialize_with = "snowflake", default)]
    pub id: Id,
    #[serde(default, deserialize_with = "null_default")]
    pub username: String,
    #[serde(default, deserialize_with = "null_default")]
    pub discriminator: String,
    #[serde(default)]
    pub global_name: Option<String>,
    #[serde(default)]
    pub avatar: Option<String>,
    #[serde(default)]
    pub bot: bool,
    #[serde(default)]
    pub system: bool,
    #[serde(default)]
    pub banner: Option<String>,
    #[serde(default)]
    pub accent_color: Option<u32>,
    #[serde(default)]
    pub bio: Option<String>,
    #[serde(default)]
    pub pronouns: Option<String>,
    #[serde(default)]
    pub email: Option<String>,
    #[serde(default)]
    pub phone: Option<String>,
    #[serde(default)]
    pub mfa_enabled: Option<bool>,
    #[serde(default)]
    pub premium_type: Option<u8>,
}

impl User {
    pub fn display_name(&self) -> &str {
        self.global_name
            .as_deref()
            .filter(|s| !s.is_empty())
            .unwrap_or(&self.username)
    }
    pub fn tag(&self) -> String {
        if self.discriminator.is_empty() || self.discriminator == "0" {
            self.username.clone()
        } else {
            format!("{}#{}", self.username, self.discriminator)
        }
    }
    pub fn avatar_url(&self, size: u32) -> String {
        match &self.avatar {
            Some(h) => format!(
                "https://cdn.discordapp.com/avatars/{}/{}.{}?size={}",
                self.id,
                h,
                if h.starts_with("a_") { "png" } else { "webp" },
                size
            ),
            None => {
                let idx = if self.discriminator.is_empty() || self.discriminator == "0" {
                    (self.id >> 22) % 6
                } else {
                    self.discriminator.parse::<u64>().unwrap_or(0) % 5
                };
                format!("https://cdn.discordapp.com/embed/avatars/{idx}.png")
            }
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Role {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub name: String,
    #[serde(default)]
    pub color: u32,
    #[serde(default)]
    pub colors: Option<RoleColors>,
    #[serde(default)]
    pub hoist: bool,
    #[serde(default)]
    pub position: i32,
    #[serde(default, deserialize_with = "perm_string")]
    pub permissions: u64,
    #[serde(default)]
    pub icon: Option<String>,
    #[serde(default)]
    pub unicode_emoji: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct RoleColors {
    #[serde(default)]
    pub primary_color: u32,
}

impl Role {
    pub fn color(&self) -> u32 {
        if self.color != 0 {
            self.color
        } else {
            self.colors.as_ref().map(|c| c.primary_color).unwrap_or(0)
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Overwrite {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(rename = "type", default)]
    pub kind: Value, // 0/"role" ou 1/"member"
    #[serde(default, deserialize_with = "perm_string")]
    pub allow: u64,
    #[serde(default, deserialize_with = "perm_string")]
    pub deny: u64,
}

impl Overwrite {
    pub fn is_member(&self) -> bool {
        matches!(&self.kind, Value::Number(n) if n.as_u64() == Some(1))
            || matches!(&self.kind, Value::String(s) if s == "member")
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ThreadMetadata {
    #[serde(default)]
    pub archived: bool,
    #[serde(default)]
    pub locked: bool,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Channel {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(rename = "type", default)]
    pub kind: u8,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(default)]
    pub name: Option<String>,
    #[serde(default)]
    pub topic: Option<String>,
    #[serde(default)]
    pub position: i32,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub parent_id: Option<Id>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub last_message_id: Option<Id>,
    #[serde(default)]
    pub permission_overwrites: Vec<Overwrite>,
    #[serde(default)]
    pub nsfw: bool,
    #[serde(default)]
    pub rate_limit_per_user: u32,
    /// DMs antigos (sem dedupe)
    #[serde(default)]
    pub recipients: Vec<User>,
    /// DMs com DEDUPE_USER_OBJECTS
    #[serde(default, deserialize_with = "snowflake_vec")]
    pub recipient_ids: Vec<Id>,
    #[serde(default)]
    pub icon: Option<String>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub owner_id: Option<Id>,
    #[serde(default)]
    pub thread_metadata: Option<ThreadMetadata>,
    #[serde(default)]
    pub message_count: Option<u32>,
    #[serde(default)]
    pub member_count: Option<u32>,
    #[serde(default)]
    pub bitrate: Option<u32>,
    #[serde(default)]
    pub user_limit: Option<u32>,
    #[serde(default)]
    pub last_pin_timestamp: Option<String>,
}

impl Channel {
    pub fn is_thread(&self) -> bool {
        matches!(self.kind, 10..=12)
    }
    pub fn is_private(&self) -> bool {
        matches!(self.kind, 1 | 3)
    }
    pub fn is_voice(&self) -> bool {
        matches!(self.kind, 2 | 13)
    }
    pub fn is_textlike(&self) -> bool {
        matches!(self.kind, 0 | 1 | 3 | 5 | 10 | 11 | 12) || self.is_voice()
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Emoji {
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub id: Option<Id>,
    #[serde(default)]
    pub name: Option<String>,
    #[serde(default)]
    pub animated: bool,
    #[serde(default = "yes")]
    pub available: bool,
}

fn yes() -> bool {
    true
}

impl Emoji {
    pub fn url(&self, size: u32) -> Option<String> {
        self.id.map(|id| {
            format!(
                "https://cdn.discordapp.com/emojis/{id}.{}?size={size}",
                if self.animated { "gif" } else { "webp" }
            )
        })
    }
    /// Forma usada na URL de reações: `nome:id` ou o próprio caractere unicode.
    pub fn api_name(&self) -> String {
        match self.id {
            Some(id) => format!("{}:{}", self.name.clone().unwrap_or_default(), id),
            None => self.name.clone().unwrap_or_default(),
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Sticker {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub name: String,
    #[serde(default)]
    pub format_type: u8,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Member {
    #[serde(default)]
    pub user: Option<User>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub user_id: Option<Id>,
    #[serde(default)]
    pub nick: Option<String>,
    #[serde(default, deserialize_with = "snowflake_vec")]
    pub roles: Vec<Id>,
    #[serde(default)]
    pub avatar: Option<String>,
    #[serde(default)]
    pub joined_at: Option<String>,
    #[serde(default)]
    pub communication_disabled_until: Option<String>,
    #[serde(default)]
    pub presence: Option<Presence>,
}

impl Member {
    pub fn uid(&self) -> Id {
        self.user
            .as_ref()
            .map(|u| u.id)
            .or(self.user_id)
            .unwrap_or(0)
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct GuildProperties {
    #[serde(default)]
    pub name: Option<String>,
    #[serde(default)]
    pub icon: Option<String>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub owner_id: Option<Id>,
    #[serde(default)]
    pub description: Option<String>,
    #[serde(default)]
    pub banner: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct VoiceState {
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub channel_id: Option<Id>,
    #[serde(default, deserialize_with = "snowflake")]
    pub user_id: Id,
    #[serde(default)]
    pub member: Option<Member>,
    #[serde(default)]
    pub self_mute: bool,
    #[serde(default)]
    pub self_deaf: bool,
    #[serde(default)]
    pub mute: bool,
    #[serde(default)]
    pub deaf: bool,
    #[serde(default)]
    pub self_video: bool,
    #[serde(default)]
    pub self_stream: Option<bool>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Guild {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub name: Option<String>,
    #[serde(default)]
    pub icon: Option<String>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub owner_id: Option<Id>,
    #[serde(default)]
    pub properties: Option<GuildProperties>,
    #[serde(default)]
    pub roles: Vec<Role>,
    #[serde(default)]
    pub channels: Vec<Channel>,
    #[serde(default)]
    pub threads: Vec<Channel>,
    #[serde(default)]
    pub emojis: Vec<Emoji>,
    #[serde(default)]
    pub stickers: Vec<Sticker>,
    #[serde(default)]
    pub members: Vec<Member>,
    #[serde(default)]
    pub presences: Vec<Presence>,
    #[serde(default)]
    pub voice_states: Vec<VoiceState>,
    #[serde(default)]
    pub member_count: Option<u32>,
    #[serde(default)]
    pub unavailable: bool,
    #[serde(default)]
    pub description: Option<String>,
    #[serde(default)]
    pub banner: Option<String>,
    #[serde(default)]
    pub premium_subscription_count: Option<u32>,
}

impl Guild {
    pub fn normalize(&mut self) {
        if let Some(p) = self.properties.take() {
            if self.name.is_none() {
                self.name = p.name;
            }
            if self.icon.is_none() {
                self.icon = p.icon;
            }
            if self.owner_id.is_none() {
                self.owner_id = p.owner_id;
            }
            if self.description.is_none() {
                self.description = p.description;
            }
            if self.banner.is_none() {
                self.banner = p.banner;
            }
        }
        let gid = self.id;
        for c in self.channels.iter_mut().chain(self.threads.iter_mut()) {
            c.guild_id = Some(gid);
        }
    }
    pub fn icon_url(&self, size: u32) -> Option<String> {
        self.icon.as_ref().map(|h| {
            format!(
                "https://cdn.discordapp.com/icons/{}/{}.webp?size={}",
                self.id, h, size
            )
        })
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Activity {
    #[serde(default)]
    pub name: String,
    #[serde(rename = "type", default)]
    pub kind: u8,
    #[serde(default)]
    pub state: Option<String>,
    #[serde(default)]
    pub details: Option<String>,
    #[serde(default)]
    pub emoji: Option<Emoji>,
}

impl Activity {
    pub fn describe(&self) -> String {
        match self.kind {
            0 => format!("Jogando {}", self.name),
            1 => format!("Transmitindo {}", self.details.as_deref().unwrap_or(&self.name)),
            2 => format!("Ouvindo {}", self.details.as_deref().map(|d| format!("{d} — {}", self.name)).unwrap_or(self.name.clone())),
            3 => format!("Assistindo {}", self.name),
            4 => {
                let e = self.emoji.as_ref().filter(|e| e.id.is_none()).and_then(|e| e.name.clone());
                match (e, self.state.as_deref()) {
                    (Some(e), Some(s)) => format!("{e} {s}"),
                    (Some(e), None) => e,
                    (None, Some(s)) => s.to_string(),
                    _ => String::new(),
                }
            }
            5 => format!("Competindo em {}", self.name),
            _ => self.name.clone(),
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Presence {
    #[serde(default)]
    pub user: Option<PartialUser>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub user_id: Option<Id>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(default)]
    pub status: String,
    #[serde(default)]
    pub activities: Vec<Activity>,
}

impl Presence {
    pub fn uid(&self) -> Id {
        self.user.as_ref().map(|u| u.id).or(self.user_id).unwrap_or(0)
    }
}

/// Usuário parcial (presences trazem só o id ou campos alterados).
#[derive(Debug, Clone, Default, Deserialize)]
pub struct PartialUser {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub username: Option<String>,
    #[serde(default)]
    pub global_name: Option<String>,
    #[serde(default)]
    pub avatar: Option<String>,
    #[serde(default)]
    pub discriminator: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Attachment {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub filename: String,
    #[serde(default)]
    pub size: u64,
    #[serde(default)]
    pub url: String,
    #[serde(default)]
    pub proxy_url: String,
    #[serde(default)]
    pub width: Option<u32>,
    #[serde(default)]
    pub height: Option<u32>,
    #[serde(default)]
    pub content_type: Option<String>,
    #[serde(default)]
    pub description: Option<String>,
    #[serde(default)]
    pub flags: u32,
    #[serde(default)]
    pub duration_secs: Option<f64>,
}

impl Attachment {
    pub fn is_image(&self) -> bool {
        self.width.is_some()
            && self
                .content_type
                .as_deref()
                .map(|c| c.starts_with("image/"))
                .unwrap_or_else(|| {
                    let f = self.filename.to_lowercase();
                    [".png", ".jpg", ".jpeg", ".gif", ".webp"].iter().any(|e| f.ends_with(e))
                })
    }
    pub fn is_video(&self) -> bool {
        self.content_type.as_deref().map(|c| c.starts_with("video/")).unwrap_or(false)
    }
    pub fn spoiler(&self) -> bool {
        self.filename.starts_with("SPOILER_")
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct EmbedMedia {
    #[serde(default)]
    pub url: String,
    #[serde(default)]
    pub proxy_url: Option<String>,
    #[serde(default)]
    pub width: Option<u32>,
    #[serde(default)]
    pub height: Option<u32>,
}

impl EmbedMedia {
    pub fn best(&self) -> &str {
        self.proxy_url.as_deref().filter(|s| !s.is_empty()).unwrap_or(&self.url)
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct EmbedNamed {
    #[serde(default)]
    pub name: Option<String>,
    #[serde(default)]
    pub text: Option<String>,
    #[serde(default)]
    pub url: Option<String>,
    #[serde(default)]
    pub icon_url: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct EmbedField {
    #[serde(default)]
    pub name: String,
    #[serde(default)]
    pub value: String,
    #[serde(default)]
    pub inline: bool,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Embed {
    #[serde(rename = "type", default)]
    pub kind: Option<String>,
    #[serde(default)]
    pub title: Option<String>,
    #[serde(default)]
    pub description: Option<String>,
    #[serde(default)]
    pub url: Option<String>,
    #[serde(default)]
    pub color: Option<u32>,
    #[serde(default)]
    pub timestamp: Option<String>,
    #[serde(default)]
    pub footer: Option<EmbedNamed>,
    #[serde(default)]
    pub image: Option<EmbedMedia>,
    #[serde(default)]
    pub thumbnail: Option<EmbedMedia>,
    #[serde(default)]
    pub video: Option<EmbedMedia>,
    #[serde(default)]
    pub provider: Option<EmbedNamed>,
    #[serde(default)]
    pub author: Option<EmbedNamed>,
    #[serde(default)]
    pub fields: Vec<EmbedField>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ReactionCountDetails {
    #[serde(default)]
    pub burst: u32,
    #[serde(default)]
    pub normal: u32,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Reaction {
    #[serde(default)]
    pub count: u32,
    #[serde(default)]
    pub me: bool,
    #[serde(default)]
    pub me_burst: bool,
    pub emoji: Emoji,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MessageReference {
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub message_id: Option<Id>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub channel_id: Option<Id>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(rename = "type", default)]
    pub kind: u8,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct StickerItem {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub name: String,
    #[serde(default)]
    pub format_type: u8,
}

impl StickerItem {
    pub fn url(&self) -> Option<String> {
        match self.format_type {
            1 | 2 => Some(format!("https://media.discordapp.net/stickers/{}.png?size=160", self.id)),
            4 => Some(format!("https://media.discordapp.net/stickers/{}.gif?size=160", self.id)),
            _ => None, // Lottie (3) não é suportado
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct PollMedia {
    #[serde(default)]
    pub text: Option<String>,
    #[serde(default)]
    pub emoji: Option<Emoji>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct PollAnswer {
    #[serde(default)]
    pub answer_id: u32,
    #[serde(default)]
    pub poll_media: PollMedia,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct PollAnswerCount {
    #[serde(default)]
    pub id: u32,
    #[serde(default)]
    pub count: u32,
    #[serde(default)]
    pub me_voted: bool,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct PollResults {
    #[serde(default)]
    pub is_finalized: bool,
    #[serde(default)]
    pub answer_counts: Vec<PollAnswerCount>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Poll {
    #[serde(default)]
    pub question: PollMedia,
    #[serde(default)]
    pub answers: Vec<PollAnswer>,
    #[serde(default)]
    pub expiry: Option<String>,
    #[serde(default)]
    pub allow_multiselect: bool,
    #[serde(default)]
    pub results: Option<PollResults>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MessageSnapshotInner {
    #[serde(default)]
    pub content: String,
    #[serde(default)]
    pub attachments: Vec<Attachment>,
    #[serde(default)]
    pub embeds: Vec<Embed>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MessageSnapshot {
    #[serde(default)]
    pub message: MessageSnapshotInner,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Interaction {
    #[serde(default)]
    pub name: String,
    #[serde(default)]
    pub user: Option<User>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Message {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(deserialize_with = "snowflake", default)]
    pub channel_id: Id,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(default)]
    pub author: User,
    #[serde(default)]
    pub member: Option<Member>,
    #[serde(default, deserialize_with = "null_default")]
    pub content: String,
    #[serde(default)]
    pub timestamp: String,
    #[serde(default)]
    pub edited_timestamp: Option<String>,
    #[serde(default)]
    pub tts: bool,
    #[serde(default)]
    pub mention_everyone: bool,
    #[serde(default)]
    pub mentions: Vec<User>,
    #[serde(default, deserialize_with = "snowflake_vec")]
    pub mention_roles: Vec<Id>,
    #[serde(default)]
    pub attachments: Vec<Attachment>,
    #[serde(default)]
    pub embeds: Vec<Embed>,
    #[serde(default)]
    pub reactions: Vec<Reaction>,
    #[serde(default)]
    pub nonce: Option<Value>,
    #[serde(default)]
    pub pinned: bool,
    #[serde(rename = "type", default)]
    pub kind: u8,
    #[serde(default)]
    pub flags: u64,
    #[serde(default)]
    pub message_reference: Option<MessageReference>,
    #[serde(default)]
    pub referenced_message: Option<Box<Message>>,
    #[serde(default)]
    pub sticker_items: Vec<StickerItem>,
    #[serde(default)]
    pub poll: Option<Poll>,
    #[serde(default)]
    pub message_snapshots: Vec<MessageSnapshot>,
    #[serde(default)]
    pub interaction_metadata: Option<Interaction>,
    #[serde(default)]
    pub interaction: Option<Interaction>,
    #[serde(default)]
    pub thread: Option<Channel>,
    #[serde(default)]
    pub call: Option<Value>,
    /// Campos locais (não vêm do Discord)
    #[serde(skip)]
    pub local_pending: bool,
    #[serde(skip)]
    pub local_failed: bool,
}

impl Message {
    pub fn nonce_str(&self) -> Option<String> {
        match &self.nonce {
            Some(Value::String(s)) => Some(s.clone()),
            Some(Value::Number(n)) => Some(n.to_string()),
            _ => None,
        }
    }
}

/// Mensagem parcial de MESSAGE_UPDATE (embeds atualizados etc.).
#[derive(Debug, Clone, Default, Deserialize)]
pub struct MessageUpdate {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(deserialize_with = "snowflake", default)]
    pub channel_id: Id,
    #[serde(default)]
    pub content: Option<String>,
    #[serde(default)]
    pub edited_timestamp: Option<String>,
    #[serde(default)]
    pub embeds: Option<Vec<Embed>>,
    #[serde(default)]
    pub attachments: Option<Vec<Attachment>>,
    #[serde(default)]
    pub pinned: Option<bool>,
    #[serde(default)]
    pub mentions: Option<Vec<User>>,
    #[serde(default)]
    pub flags: Option<u64>,
    #[serde(default)]
    pub poll: Option<Poll>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ReadStateEntry {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub last_message_id: Option<Id>,
    #[serde(default)]
    pub mention_count: u32,
    #[serde(default)]
    pub read_state_type: u8,
}

#[derive(Debug, Clone, Default, Deserialize)]
#[serde(untagged)]
pub enum Versioned<T> {
    Wrapped { entries: Vec<T> },
    List(Vec<T>),
    #[default]
    #[serde(skip)]
    None,
}

impl<T> Versioned<T> {
    pub fn into_vec(self) -> Vec<T> {
        match self {
            Versioned::Wrapped { entries } => entries,
            Versioned::List(v) => v,
            Versioned::None => Vec::new(),
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MuteConfig {
    #[serde(default)]
    pub end_time: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ChannelOverride {
    #[serde(deserialize_with = "snowflake")]
    pub channel_id: Id,
    #[serde(default)]
    pub muted: bool,
    #[serde(default)]
    pub collapsed: bool,
    #[serde(default)]
    pub message_notifications: u8,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct UserGuildSettings {
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(default)]
    pub muted: bool,
    #[serde(default)]
    pub suppress_everyone: bool,
    #[serde(default)]
    pub message_notifications: u8,
    #[serde(default)]
    pub channel_overrides: Vec<ChannelOverride>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct GuildFolder {
    #[serde(default)]
    pub id: Option<Value>,
    #[serde(default)]
    pub name: Option<String>,
    #[serde(default)]
    pub color: Option<u32>,
    #[serde(default, deserialize_with = "snowflake_vec")]
    pub guild_ids: Vec<Id>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct CustomStatus {
    #[serde(default)]
    pub text: Option<String>,
    #[serde(default)]
    pub emoji_name: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct UserSettings {
    #[serde(default)]
    pub status: Option<String>,
    #[serde(default)]
    pub custom_status: Option<CustomStatus>,
    #[serde(default)]
    pub guild_folders: Vec<GuildFolder>,
    #[serde(default, deserialize_with = "snowflake_vec")]
    pub guild_positions: Vec<Id>,
    #[serde(default)]
    pub theme: Option<String>,
    #[serde(default)]
    pub message_display_compact: Option<bool>,
    #[serde(default)]
    pub developer_mode: Option<bool>,
    #[serde(default)]
    pub locale: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Relationship {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(rename = "type", default)]
    pub kind: u8, // 1 amigo, 2 bloqueado, 3 pedido recebido, 4 pedido enviado
    #[serde(default)]
    pub user: Option<User>,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub user_id: Option<Id>,
    #[serde(default)]
    pub nickname: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MergedPresences {
    #[serde(default)]
    pub friends: Vec<Presence>,
    #[serde(default)]
    pub guilds: Vec<Vec<Presence>>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct Ready {
    #[serde(default)]
    pub session_id: String,
    #[serde(default)]
    pub resume_gateway_url: Option<String>,
    #[serde(default)]
    pub user: User,
    #[serde(default)]
    pub users: Vec<User>,
    #[serde(default)]
    pub guilds: Vec<Guild>,
    #[serde(default)]
    pub private_channels: Vec<Channel>,
    #[serde(default)]
    pub relationships: Vec<Relationship>,
    #[serde(default)]
    pub read_state: Versioned<ReadStateEntry>,
    #[serde(default)]
    pub user_guild_settings: Versioned<UserGuildSettings>,
    #[serde(default)]
    pub user_settings: Option<UserSettings>,
    #[serde(default)]
    pub merged_members: Vec<Vec<Member>>,
    #[serde(default)]
    pub presences: Vec<Presence>,
    #[serde(default)]
    pub sessions: Vec<Value>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct SupplementalGuild {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub voice_states: Vec<VoiceState>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ReadySupplemental {
    #[serde(default)]
    pub merged_presences: MergedPresences,
    #[serde(default)]
    pub guilds: Vec<SupplementalGuild>,
    #[serde(default)]
    pub merged_members: Vec<Vec<Member>>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct TypingStart {
    #[serde(deserialize_with = "snowflake")]
    pub channel_id: Id,
    #[serde(default, deserialize_with = "opt_snowflake")]
    pub guild_id: Option<Id>,
    #[serde(deserialize_with = "snowflake")]
    pub user_id: Id,
    #[serde(default)]
    pub member: Option<Member>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ReactionEvent {
    #[serde(deserialize_with = "snowflake", default)]
    pub user_id: Id,
    #[serde(deserialize_with = "snowflake")]
    pub channel_id: Id,
    #[serde(deserialize_with = "snowflake")]
    pub message_id: Id,
    #[serde(default)]
    pub emoji: Emoji,
    #[serde(default)]
    pub burst: bool,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MemberListGroup {
    #[serde(default)]
    pub id: String,
    #[serde(default)]
    pub count: u32,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MemberListItem {
    #[serde(default)]
    pub group: Option<MemberListGroup>,
    #[serde(default)]
    pub member: Option<Member>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MemberListOp {
    #[serde(default)]
    pub op: String,
    #[serde(default)]
    pub range: Option<[u32; 2]>,
    #[serde(default)]
    pub items: Vec<MemberListItem>,
    #[serde(default)]
    pub index: Option<u32>,
    #[serde(default)]
    pub item: Option<MemberListItem>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MemberListUpdate {
    #[serde(deserialize_with = "snowflake")]
    pub guild_id: Id,
    #[serde(default)]
    pub id: String,
    #[serde(default)]
    pub ops: Vec<MemberListOp>,
    #[serde(default)]
    pub groups: Vec<MemberListGroup>,
    #[serde(default)]
    pub member_count: u32,
    #[serde(default)]
    pub online_count: u32,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct UserProfile {
    #[serde(default)]
    pub user: User,
    #[serde(default)]
    pub user_profile: Option<ProfileExtra>,
    #[serde(default)]
    pub mutual_guilds: Vec<MutualGuild>,
    #[serde(default)]
    pub mutual_friends_count: Option<u32>,
    #[serde(default)]
    pub premium_since: Option<String>,
    #[serde(default)]
    pub guild_member: Option<Member>,
    #[serde(default)]
    pub connected_accounts: Vec<ConnectedAccount>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ProfileExtra {
    #[serde(default)]
    pub bio: Option<String>,
    #[serde(default)]
    pub pronouns: Option<String>,
    #[serde(default)]
    pub accent_color: Option<u32>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct MutualGuild {
    #[serde(deserialize_with = "snowflake")]
    pub id: Id,
    #[serde(default)]
    pub nick: Option<String>,
}

#[derive(Debug, Clone, Default, Deserialize)]
pub struct ConnectedAccount {
    #[serde(rename = "type", default)]
    pub kind: String,
    #[serde(default)]
    pub name: String,
}
