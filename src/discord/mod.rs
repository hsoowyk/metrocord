//! Camada de rede: gateway (WebSocket), REST, login por QR e download de imagens.
//! Roda num runtime tokio em thread separada; conversa com a UI por mensagens.

pub mod gateway;
pub mod http;
pub mod remote_auth;
pub mod types;
pub mod ws;

use std::path::PathBuf;
use std::sync::Arc;

use serde_json::Value;
use types::*;

/// Comandos enviados pela UI para a rede.
#[derive(Debug)]
pub enum Cmd {
    LoadMessages { channel: Id, before: Option<Id>, around: Option<Id> },
    Send { channel: Id, content: String, nonce: String, reply_to: Option<Id>, ping_reply: bool, files: Vec<PathBuf>, sticker: Option<Id> },
    Edit { channel: Id, msg: Id, content: String },
    Delete { channel: Id, msg: Id },
    React { channel: Id, msg: Id, emoji: String, add: bool },
    Typing(Id),
    Ack { channel: Id, msg: Id, manual: bool },
    AckGuild(Vec<(Id, Id)>),
    Pin { channel: Id, msg: Id, pin: bool },
    LoadPins(Id),
    Search { guild: Option<Id>, channel: Option<Id>, query: String, offset: u32 },
    SetStatus { status: String, custom: Option<String> },
    Gateway(Value),
    Image { key: String, url: String, max_w: u32, max_h: u32 },
    Profile { user: Id, guild: Option<Id> },
    OpenDm(Id),
    Relationship { user: Id, action: RelAction },
    AddFriend(String),
    LeaveGuild(Id),
    JoinInvite(String),
    PollVote { channel: Id, msg: Id, answers: Vec<u32> },
    SetNick { guild: Id, nick: String },
    LoadThreads(Id),
    MuteChannel { guild: Option<Id>, channel: Id, mute: bool },
    MuteGuild { guild: Id, mute: bool },
    CloseDm(Id),
    /// Login por e-mail/senha
    Login { login: String, password: String },
    Mfa { ticket: String, code: String },
    StartQr,
    CancelQr,
    /// Conecta o gateway com este token
    Connect(String),
    Disconnect,
}

#[derive(Debug, Clone, Copy)]
pub enum RelAction {
    Accept,
    Remove,
    Block,
}

#[derive(Debug, Clone, Copy, PartialEq)]
pub enum ConnState {
    Connecting,
    Connected,
    Reconnecting,
    Disconnected,
}

#[derive(Debug)]
pub enum QrEvent {
    Code(String),
    Scanned { username: String, avatar_url: Option<String> },
    Token(String),
    Cancelled,
    Error(String),
}

#[derive(Debug)]
pub enum LoginResult {
    Token(String),
    NeedMfa { ticket: String },
    Error(String),
}

/// Eventos enviados da rede para a UI.
pub enum Event {
    Gateway(gateway::GwEvent),
    Conn(ConnState, String),
    AuthFailed,
    Messages { channel: Id, before: Option<Id>, around: Option<Id>, msgs: Vec<Message> },
    SendResult { channel: Id, nonce: String, result: Result<Message, String> },
    Pins { channel: Id, msgs: Vec<Message> },
    Search { total: u32, msgs: Vec<Message>, offset: u32 },
    Image { key: String, buf: Option<slint::SharedPixelBuffer<slint::Rgba8Pixel>> },
    Profile(Box<UserProfile>),
    DmOpened(Box<Channel>),
    Threads { channel: Id, threads: Vec<Channel> },
    Login(LoginResult),
    Qr(QrEvent),
    Toast(String),
}

pub type Emitter = Arc<dyn Fn(Event) + Send + Sync>;

/// Propriedades do cliente enviadas ao Discord (identify e X-Super-Properties).
pub fn client_properties() -> Value {
    let build: u64 = std::env::var("METROCORD_BUILD_NUMBER")
        .ok()
        .and_then(|s| s.parse().ok())
        .unwrap_or(http::DEFAULT_BUILD_NUMBER);
    let (os, ua) = http::os_and_ua();
    serde_json::json!({
        "os": os,
        "browser": "Chrome",
        "device": "",
        "system_locale": http::locale(),
        "has_client_mods": false,
        "browser_user_agent": ua,
        "browser_version": http::CHROME_VERSION,
        "os_version": "",
        "referrer": "",
        "referring_domain": "",
        "referrer_current": "",
        "referring_domain_current": "",
        "release_channel": "stable",
        "client_build_number": build,
        "client_event_source": Value::Null,
    })
}

/// Inicia a thread de rede e devolve o canal de comandos.
pub fn spawn(emit: Emitter) -> tokio::sync::mpsc::UnboundedSender<Cmd> {
    let (tx, rx) = tokio::sync::mpsc::unbounded_channel();
    std::thread::Builder::new()
        .name("net".into())
        .stack_size(2 * 1024 * 1024)
        .spawn(move || {
            let rt = tokio::runtime::Builder::new_current_thread()
                .enable_all()
                .max_blocking_threads(2)
                .build()
                .expect("runtime tokio");
            rt.block_on(http::service(rx, emit));
        })
        .expect("thread de rede");
    tx
}
