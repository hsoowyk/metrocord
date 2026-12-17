//! Conexão com o gateway do Discord: zlib-stream, heartbeat, resume e despacho tipado.

use std::time::Duration;

use flate2::{Decompress, FlushDecompress};
use futures_util::{SinkExt, StreamExt};
use serde::de::DeserializeOwned;
use serde_json::{json, Value};
use tokio::sync::mpsc;
use tokio_tungstenite::tungstenite::{client::IntoClientRequest, protocol::Message as WsMsg};

use super::types::*;
use super::*;

const GATEWAY: &str = "wss://gateway.discord.gg";
/// DEDUPE_USER_OBJECTS | VERSIONED_READ_STATES | VERSIONED_USER_GUILD_SETTINGS | PRIORITIZED_READY_PAYLOAD
/// | NON_CHANNEL_READ_STATES | DEBOUNCE_MESSAGE_REACTIONS (não pede settings em protobuf)
const CAPABILITIES: u64 = (1 << 2) | (1 << 3) | (1 << 4) | (1 << 5) | (1 << 7);

pub enum GwEvent {
    Ready(Box<Ready>),
    ReadySupplemental(Box<ReadySupplemental>),
    Resumed,
    MessageCreate(Box<Message>),
    MessageUpdate(Box<MessageUpdate>),
    MessageDelete { id: Id, channel_id: Id },
    MessageDeleteBulk { ids: Vec<Id>, channel_id: Id },
    ReactionAdd(ReactionEvent),
    ReactionRemove(ReactionEvent),
    ReactionRemoveAll { channel_id: Id, message_id: Id },
    ReactionRemoveEmoji(ReactionEvent),
    TypingStart(TypingStart),
    PresenceUpdate(Box<Presence>),
    GuildCreate(Box<Guild>),
    GuildUpdate(Box<Guild>),
    GuildDelete { id: Id, unavailable: bool },
    ChannelCreate(Box<Channel>),
    ChannelUpdate(Box<Channel>),
    ChannelDelete(Box<Channel>),
    ThreadListSync { guild_id: Id, threads: Vec<Channel> },
    GuildMemberUpdate { guild_id: Id, member: Box<Member> },
    GuildMembersChunk { guild_id: Id, members: Vec<Member>, presences: Vec<Presence> },
    MemberListUpdate(Box<MemberListUpdate>),
    RoleUpsert { guild_id: Id, role: Role },
    RoleDelete { guild_id: Id, role_id: Id },
    EmojisUpdate { guild_id: Id, emojis: Vec<Emoji> },
    MessageAck { channel_id: Id, message_id: Id },
    RelationshipAdd(Box<Relationship>),
    RelationshipRemove(Id),
    UserUpdate(Box<User>),
    UserSettingsUpdate(Box<UserSettings>),
    UserGuildSettingsUpdate(Box<UserGuildSettings>),
    VoiceStateUpdate(Box<VoiceState>),
    ChannelPinsUpdate { channel_id: Id },
    PollVote { channel_id: Id, message_id: Id, user_id: Id, answer_id: u32, add: bool },
}

fn de<T: DeserializeOwned>(v: Value) -> Option<T> {
    match serde_json::from_value(v) {
        Ok(t) => Some(t),
        Err(e) => {
            eprintln!("[gateway] falha ao decodificar: {e}");
            None
        }
    }
}

fn id_of(v: &Value, k: &str) -> Id {
    match &v[k] {
        Value::String(s) => s.parse().unwrap_or(0),
        Value::Number(n) => n.as_u64().unwrap_or(0),
        _ => 0,
    }
}

fn parse_dispatch(t: &str, d: Value) -> Option<GwEvent> {
    use GwEvent::*;
    Some(match t {
        "READY" => Ready(Box::new(de(d)?)),
        "READY_SUPPLEMENTAL" => ReadySupplemental(Box::new(de(d)?)),
        "RESUMED" => Resumed,
        "MESSAGE_CREATE" => MessageCreate(Box::new(de(d)?)),
        "MESSAGE_UPDATE" => MessageUpdate(Box::new(de(d)?)),
        "MESSAGE_DELETE" => MessageDelete { id: id_of(&d, "id"), channel_id: id_of(&d, "channel_id") },
        "MESSAGE_DELETE_BULK" => MessageDeleteBulk {
            channel_id: id_of(&d, "channel_id"),
            ids: d["ids"].as_array()?.iter().filter_map(|x| x.as_str()?.parse().ok()).collect(),
        },
        "MESSAGE_REACTION_ADD" => ReactionAdd(de(d)?),
        "MESSAGE_REACTION_REMOVE" => ReactionRemove(de(d)?),
        "MESSAGE_REACTION_REMOVE_ALL" => {
            ReactionRemoveAll { channel_id: id_of(&d, "channel_id"), message_id: id_of(&d, "message_id") }
        }
        "MESSAGE_REACTION_REMOVE_EMOJI" => ReactionRemoveEmoji(de(d)?),
        "MESSAGE_REACTION_ADD_MANY" => {
            // reações agrupadas (DEBOUNCE): vira várias ADDs sem "me"
            return None;
        }
        "TYPING_START" => TypingStart(de(d)?),
        "PRESENCE_UPDATE" => PresenceUpdate(Box::new(de(d)?)),
        "GUILD_CREATE" => GuildCreate(Box::new(de(d)?)),
        "GUILD_UPDATE" => GuildUpdate(Box::new(de(d)?)),
        "GUILD_DELETE" => GuildDelete { id: id_of(&d, "id"), unavailable: d["unavailable"].as_bool().unwrap_or(false) },
        "CHANNEL_CREATE" | "THREAD_CREATE" => ChannelCreate(Box::new(de(d)?)),
        "CHANNEL_UPDATE" | "THREAD_UPDATE" => ChannelUpdate(Box::new(de(d)?)),
        "CHANNEL_DELETE" | "THREAD_DELETE" => ChannelDelete(Box::new(de(d)?)),
        "THREAD_LIST_SYNC" => ThreadListSync { guild_id: id_of(&d, "guild_id"), threads: de(d["threads"].clone())? },
        "GUILD_MEMBER_UPDATE" | "GUILD_MEMBER_ADD" => {
            GuildMemberUpdate { guild_id: id_of(&d, "guild_id"), member: Box::new(de(d)?) }
        }
        "GUILD_MEMBERS_CHUNK" => GuildMembersChunk {
            guild_id: id_of(&d, "guild_id"),
            members: de(d["members"].clone()).unwrap_or_default(),
            presences: de(d["presences"].clone()).unwrap_or_default(),
        },
        "GUILD_MEMBER_LIST_UPDATE" => MemberListUpdate(Box::new(de(d)?)),
        "GUILD_ROLE_CREATE" | "GUILD_ROLE_UPDATE" => RoleUpsert { guild_id: id_of(&d, "guild_id"), role: de(d["role"].clone())? },
        "GUILD_ROLE_DELETE" => RoleDelete { guild_id: id_of(&d, "guild_id"), role_id: id_of(&d, "role_id") },
        "GUILD_EMOJIS_UPDATE" => EmojisUpdate { guild_id: id_of(&d, "guild_id"), emojis: de(d["emojis"].clone())? },
        "MESSAGE_ACK" => MessageAck { channel_id: id_of(&d, "channel_id"), message_id: id_of(&d, "message_id") },
        "RELATIONSHIP_ADD" | "RELATIONSHIP_UPDATE" => RelationshipAdd(Box::new(de(d)?)),
        "RELATIONSHIP_REMOVE" => RelationshipRemove(id_of(&d, "id")),
        "USER_UPDATE" => UserUpdate(Box::new(de(d)?)),
        "USER_SETTINGS_UPDATE" => UserSettingsUpdate(Box::new(de(d)?)),
        "USER_GUILD_SETTINGS_UPDATE" => UserGuildSettingsUpdate(Box::new(de(d)?)),
        "VOICE_STATE_UPDATE" => VoiceStateUpdate(Box::new(de(d)?)),
        "CHANNEL_PINS_UPDATE" => ChannelPinsUpdate { channel_id: id_of(&d, "channel_id") },
        "MESSAGE_POLL_VOTE_ADD" | "MESSAGE_POLL_VOTE_REMOVE" => PollVote {
            channel_id: id_of(&d, "channel_id"),
            message_id: id_of(&d, "message_id"),
            user_id: id_of(&d, "user_id"),
            answer_id: d["answer_id"].as_u64().unwrap_or(0) as u32,
            add: t.ends_with("ADD"),
        },
        _ => return None,
    })
}

/// Descompressor zlib-stream (um contexto por conexão).
struct Inflater {
    z: Decompress,
    buf: Vec<u8>,
    out: Vec<u8>,
}

impl Inflater {
    fn new() -> Self {
        Self { z: Decompress::new(true), buf: Vec::new(), out: Vec::new() }
    }

    fn push(&mut self, data: &[u8]) -> Option<Result<String, String>> {
        self.buf.extend_from_slice(data);
        if self.buf.len() < 4 || self.buf[self.buf.len() - 4..] != [0, 0, 0xff, 0xff] {
            return None;
        }
        self.out.clear();
        let mut input: &[u8] = &self.buf;
        loop {
            if self.out.capacity() - self.out.len() < 16 * 1024 {
                self.out.reserve((input.len() * 4).max(64 * 1024));
            }
            let before = self.z.total_in();
            if let Err(e) = self.z.decompress_vec(input, &mut self.out, FlushDecompress::Sync) {
                self.buf.clear();
                return Some(Err(e.to_string()));
            }
            let used = (self.z.total_in() - before) as usize;
            input = &input[used..];
            if input.is_empty() && self.out.len() < self.out.capacity() {
                break;
            }
        }
        self.buf.clear();
        if self.buf.capacity() > 1 << 20 {
            self.buf.shrink_to(64 * 1024);
        }
        let s = String::from_utf8_lossy(&self.out).into_owned();
        if self.out.capacity() > 4 << 20 {
            self.out = Vec::new(); // READY pode ter vários MB; não segura isso pra sempre
        }
        Some(Ok(s))
    }
}

enum Exit {
    /// Reconectar (com resume se possível)
    Reconnect,
    /// Sessão invalidada, identificar de novo
    Reidentify,
    /// Token inválido
    Fatal,
    /// Encerrado pela UI
    Stop,
}

struct Session {
    id: Option<String>,
    resume_url: Option<String>,
    seq: Option<u64>,
}

pub async fn run(token: String, ua: String, mut cmds: mpsc::UnboundedReceiver<Value>, emit: Emitter) {
    let mut s = Session { id: None, resume_url: None, seq: None };
    let mut backoff = 1u64;
    let mut first = true;
    loop {
        emit(Event::Conn(if first { ConnState::Connecting } else { ConnState::Reconnecting }, String::new()));
        first = false;
        match connect(&token, &ua, &mut s, &mut cmds, &emit).await {
            Ok(Exit::Fatal) => {
                emit(Event::AuthFailed);
                return;
            }
            Ok(Exit::Stop) => return,
            Ok(Exit::Reidentify) => {
                s = Session { id: None, resume_url: None, seq: None };
                backoff = 1;
            }
            Ok(Exit::Reconnect) => backoff = 1,
            Err(e) => {
                emit(Event::Conn(ConnState::Reconnecting, e));
                backoff = (backoff * 2).min(60);
            }
        }
        tokio::time::sleep(Duration::from_millis(backoff * 1000 + rand::random::<u64>() % 1000)).await;
    }
}

async fn connect(
    token: &str,
    ua: &str,
    s: &mut Session,
    cmds: &mut mpsc::UnboundedReceiver<Value>,
    emit: &Emitter,
) -> Result<Exit, String> {
    let base = s.resume_url.clone().filter(|_| s.id.is_some()).unwrap_or_else(|| GATEWAY.to_string());
    let url = format!("{}/?encoding=json&v=9&compress=zlib-stream", base.trim_end_matches('/'));
    let mut req = url.into_client_request().map_err(|e| e.to_string())?;
    req.headers_mut().insert("User-Agent", ua.parse().unwrap());
    req.headers_mut().insert("Origin", "https://discord.com".parse().unwrap());
    let (ws, _) = tokio::time::timeout(Duration::from_secs(20), super::ws::connect(req))
        .await
        .map_err(|_| "Tempo esgotado ao conectar".to_string())?
        .map_err(|e| format!("Falha ao conectar: {e}"))?;
    let (mut sink, mut stream) = ws.split();
    let mut z = Inflater::new();
    let mut hb = tokio::time::interval(Duration::from_secs(3600));
    hb.set_missed_tick_behavior(tokio::time::MissedTickBehavior::Delay);
    let mut acked = true;
    let mut identified = false;

    loop {
        tokio::select! {
            frame = stream.next() => {
                let Some(frame) = frame else { return Ok(Exit::Reconnect) };
                let frame = frame.map_err(|e| e.to_string())?;
                let text = match frame {
                    WsMsg::Binary(b) => match z.push(&b) {
                        None => continue,
                        Some(Ok(t)) => t,
                        Some(Err(e)) => return Err(format!("zlib: {e}")),
                    },
                    WsMsg::Text(t) => t.to_string(),
                    WsMsg::Close(c) => {
                        let code: u16 = c.as_ref().map(|c| c.code.into()).unwrap_or(1000);
                        return Ok(match code {
                            4004 => Exit::Fatal,
                            4010..=4014 => Exit::Fatal,
                            4007 | 4009 => Exit::Reidentify,
                            _ => Exit::Reconnect,
                        });
                    }
                    _ => continue,
                };
                let mut v: Value = match serde_json::from_str(&text) {
                    Ok(v) => v,
                    Err(_) => continue,
                };
                drop(text);
                if let Some(n) = v["s"].as_u64() {
                    s.seq = Some(n);
                }
                match v["op"].as_u64().unwrap_or(99) {
                    0 => {
                        let t = v["t"].as_str().unwrap_or("").to_string();
                        let d = v["d"].take();
                        if t == "READY" {
                            s.id = d["session_id"].as_str().map(String::from);
                            s.resume_url = d["resume_gateway_url"].as_str().map(String::from);
                            emit(Event::Conn(ConnState::Connected, String::new()));
                        } else if t == "RESUMED" {
                            emit(Event::Conn(ConnState::Connected, String::new()));
                        }
                        if let Some(ev) = parse_dispatch(&t, d) {
                            emit(Event::Gateway(ev));
                        }
                    }
                    1 => {
                        sink.send(WsMsg::text(json!({"op": 1, "d": s.seq}).to_string())).await.map_err(|e| e.to_string())?;
                    }
                    7 => return Ok(Exit::Reconnect),
                    9 => {
                        let resumable = v["d"].as_bool().unwrap_or(false);
                        tokio::time::sleep(Duration::from_millis(1000 + rand::random::<u64>() % 4000)).await;
                        return Ok(if resumable { Exit::Reconnect } else { Exit::Reidentify });
                    }
                    10 => {
                        let ms = v["d"]["heartbeat_interval"].as_u64().unwrap_or(41250);
                        let jitter = (ms as f64 * rand::random::<f64>()) as u64;
                        hb = tokio::time::interval_at(
                            tokio::time::Instant::now() + Duration::from_millis(jitter),
                            Duration::from_millis(ms),
                        );
                        hb.set_missed_tick_behavior(tokio::time::MissedTickBehavior::Delay);
                        let payload = match (&s.id, s.seq) {
                            (Some(id), Some(seq)) => json!({"op": 6, "d": {"token": token, "session_id": id, "seq": seq}}),
                            _ => json!({"op": 2, "d": {
                                "token": token,
                                "capabilities": CAPABILITIES,
                                "properties": client_properties(),
                                "presence": {"status": "unknown", "since": 0, "activities": [], "afk": false},
                                "compress": false,
                                "client_state": {"guild_versions": {}},
                            }}),
                        };
                        sink.send(WsMsg::text(payload.to_string())).await.map_err(|e| e.to_string())?;
                        identified = true;
                    }
                    11 => acked = true,
                    _ => {}
                }
            }
            _ = hb.tick(), if identified => {
                if !acked {
                    return Err("Heartbeat sem resposta".into());
                }
                acked = false;
                sink.send(WsMsg::text(json!({"op": 1, "d": s.seq}).to_string())).await.map_err(|e| e.to_string())?;
            }
            cmd = cmds.recv() => {
                let Some(cmd) = cmd else { return Ok(Exit::Stop) };
                if identified {
                    sink.send(WsMsg::text(cmd.to_string())).await.map_err(|e| e.to_string())?;
                }
            }
        }
    }
}
