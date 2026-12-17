//! Núcleo da aplicação: recebe eventos da rede, mantém navegação e atualiza a UI.

use std::cell::RefCell;
use std::collections::{HashMap, HashSet};
use std::path::PathBuf;
use std::rc::Rc;
use std::time::{Duration, Instant};

use slint::{ComponentHandle, Model, ModelRc, SharedString, StyledText, Timer, TimerMode, VecModel, Weak};
use tokio::sync::mpsc::UnboundedSender;

use crate::config::Config;
use crate::discord::types::*;
use crate::discord::{gateway::GwEvent, Cmd, ConnState, Event, LoginResult, QrEvent, RelAction};
use crate::images::ImageCache;
use crate::markdown;
use crate::store::{self, Change, Res, Store};
use crate::util;
use crate::*;

thread_local! {
    static APP: RefCell<Option<Rc<RefCell<App>>>> = const { RefCell::new(None) };
    static IMAGES: RefCell<Option<Rc<RefCell<ImageCache>>>> = const { RefCell::new(None) };
    static EPOCH_TIMER: Timer = Timer::default();
}

/// Executa `f` com acesso exclusivo ao App; se ele já estiver em uso, adia para o próximo ciclo.
pub fn with_app<F: FnOnce(&mut App) + 'static>(f: F) {
    let app = APP.with(|a| a.borrow().clone());
    let Some(app) = app else { return };
    match app.try_borrow_mut() {
        Ok(mut a) => f(&mut a),
        Err(_) => Timer::single_shot(Duration::ZERO, move || with_app(f)),
    }
}

/// Acesso imediato ao App (para callbacks que precisam devolver um valor).
pub fn try_app<R>(f: impl FnOnce(&mut App) -> R) -> Option<R> {
    let app = APP.with(|a| a.borrow().clone())?;
    let mut a = app.try_borrow_mut().ok()?;
    Some(f(&mut a))
}

fn ss(s: impl AsRef<str>) -> SharedString {
    SharedString::from(s.as_ref())
}

fn parse_id(s: &str) -> Id {
    s.parse().unwrap_or(0)
}

pub enum Confirm {
    DeleteMessage(Id, Id),
    LeaveGuild(Id),
    RemoveFriend(Id),
    CloseDm(Id),
}

pub enum InputKind {
    Nick(Id),
    Invite,
    CustomStatus,
}

const DIRTY_GUILDS: u8 = 1;
const DIRTY_CHANNELS: u8 = 2;
const DIRTY_MEMBERS: u8 = 4;
const DIRTY_FRIENDS: u8 = 8;
const DIRTY_TYPING: u8 = 16;

pub struct Models {
    pub guilds: Rc<VecModel<GuildItem>>,
    pub channels: Rc<VecModel<ChannelItem>>,
    pub messages: Rc<VecModel<MessageItem>>,
    pub members: Rc<VecModel<MemberItem>>,
    pub friends: Rc<VecModel<FriendItem>>,
    pub panel: Rc<VecModel<MessageItem>>,
    pub emojis: Rc<VecModel<EmojiItem>>,
    pub suggestions: Rc<VecModel<SuggestionItem>>,
    pub switch: Rc<VecModel<SwitchItem>>,
    pub files: Rc<VecModel<SharedString>>,
}

pub struct App {
    pub ui: Weak<AppWindow>,
    pub net: UnboundedSender<Cmd>,
    pub cfg: Config,
    pub s: Store,
    pub guild: Option<Id>,
    pub channel: Option<Id>,
    pub friends: bool,
    pub folder_open: HashSet<String>,
    pub collapsed: HashSet<Id>,
    pub expanded_forums: HashSet<Id>,
    pub last_channel: HashMap<Id, Id>,
    pub reply_to: Option<Id>,
    pub reply_ping: bool,
    pub editing: Option<Id>,
    pub files: Vec<PathBuf>,
    pub mention_map: Vec<(String, String)>,
    pub last_typing: Option<Instant>,
    pub m: Models,
    pub row_ids: Vec<Id>,
    pub md_cache: HashMap<Id, (u64, StyledText)>,
    pub revealed: HashSet<Id>,
    pub emoji_target: Option<Id>,
    pub confirm: Option<Confirm>,
    pub input: Option<InputKind>,
    pub search: Option<(String, u32, u32)>,
    pub switch_targets: Vec<(i32, Id)>,
    pub mfa_ticket: Option<String>,
    pub ml_sub: Option<(Id, Id, Vec<[u32; 2]>)>,
    pub unread_marker: Option<Id>,
    pub pending_jump: Option<Id>,
    pub dirty: u8,
    pub dirty_timer: Timer,
    pub toast_timer: Timer,
    pub ack_timer: Timer,
    pub tick_timer: Timer,
    pub accent: slint::Color,
    pub muted: slint::Color,
    pub on_surface: slint::Color,
    pub ready: bool,
    pub ticks: u32,
    pub suggestion_kind: char,
}

pub fn install(ui: &AppWindow, net: UnboundedSender<Cmd>, cfg: Config) -> Rc<RefCell<App>> {
    let m = Models {
        guilds: Rc::new(VecModel::default()),
        channels: Rc::new(VecModel::default()),
        messages: Rc::new(VecModel::default()),
        members: Rc::new(VecModel::default()),
        friends: Rc::new(VecModel::default()),
        panel: Rc::new(VecModel::default()),
        emojis: Rc::new(VecModel::default()),
        suggestions: Rc::new(VecModel::default()),
        switch: Rc::new(VecModel::default()),
        files: Rc::new(VecModel::default()),
    };
    ui.set_guilds(ModelRc::from(m.guilds.clone()));
    ui.set_channels(ModelRc::from(m.channels.clone()));
    ui.set_messages(ModelRc::from(m.messages.clone()));
    ui.set_members(ModelRc::from(m.members.clone()));
    ui.set_friends(ModelRc::from(m.friends.clone()));
    ui.set_panel_items(ModelRc::from(m.panel.clone()));
    ui.set_emojis(ModelRc::from(m.emojis.clone()));
    ui.set_suggestions(ModelRc::from(m.suggestions.clone()));
    ui.set_switch_items(ModelRc::from(m.switch.clone()));
    ui.set_pending_files(ModelRc::from(m.files.clone()));

    let images = Rc::new(RefCell::new(ImageCache::new(net.clone(), 48)));
    IMAGES.with(|i| *i.borrow_mut() = Some(images.clone()));
    {
        let images = images.clone();
        ui.global::<Img>().on_get(move |url, _| match images.try_borrow_mut() {
            Ok(mut c) => c.get(&url),
            Err(_) => slint::Image::default(),
        });
    }

    let app = App {
        ui: ui.as_weak(),
        net,
        collapsed: cfg.collapsed.iter().copied().collect(),
        folder_open: cfg.open_folders.iter().cloned().collect(),
        last_channel: cfg.last_channels.iter().copied().collect(),
        cfg,
        s: Store::default(),
        guild: None,
        channel: None,
        friends: true,
        expanded_forums: HashSet::new(),
        reply_to: None,
        reply_ping: true,
        editing: None,
        files: Vec::new(),
        mention_map: Vec::new(),
        last_typing: None,
        m,
        row_ids: Vec::new(),
        md_cache: HashMap::new(),
        revealed: HashSet::new(),
        emoji_target: None,
        confirm: None,
        input: None,
        search: None,
        switch_targets: Vec::new(),
        mfa_ticket: None,
        ml_sub: None,
        unread_marker: None,
        pending_jump: None,
        dirty: 0,
        dirty_timer: Timer::default(),
        toast_timer: Timer::default(),
        ack_timer: Timer::default(),
        tick_timer: Timer::default(),
        accent: slint::Color::from_rgb_u8(0xd0, 0xbc, 0xff),
        muted: slint::Color::from_rgb_u8(0x99, 0x99, 0x99),
        on_surface: slint::Color::from_rgb_u8(0xe6, 0xe0, 0xe9),
        ready: false,
        ticks: 0,
        suggestion_kind: ' ',
    };
    let rc = Rc::new(RefCell::new(app));
    APP.with(|a| *a.borrow_mut() = Some(rc.clone()));
    rc.borrow().tick_timer.start(TimerMode::Repeated, Duration::from_secs(2), || with_app(|a| a.tick()));
    rc
}

/// Entrega um evento da rede na thread da UI.
pub fn dispatch(ev: Event) {
    if let Event::Image { key, buf } = ev {
        let images = IMAGES.with(|i| i.borrow().clone());
        if let Some(images) = images {
            images.borrow_mut().insert(key, buf);
            bump_epoch();
        }
        return;
    }
    with_app(move |a| a.on_event(ev));
}

fn bump_epoch() {
    EPOCH_TIMER.with(|t| {
        if t.running() {
            return;
        }
        t.start(TimerMode::SingleShot, Duration::from_millis(40), || {
            with_app(|a| {
                if let Some(ui) = a.ui.upgrade() {
                    let g = ui.global::<Img>();
                    g.set_epoch(g.get_epoch().wrapping_add(1));
                }
            });
        });
    });
}

impl App {
    fn ui(&self) -> Option<AppWindow> {
        self.ui.upgrade()
    }

    pub fn send(&self, c: Cmd) {
        let _ = self.net.send(c);
    }

    pub fn toast(&mut self, text: impl Into<String>) {
        let Some(ui) = self.ui() else { return };
        ui.set_toast(ss(text.into()));
        self.toast_timer.start(TimerMode::SingleShot, Duration::from_millis(3500), || {
            with_app(|a| {
                if let Some(ui) = a.ui() {
                    ui.set_toast(SharedString::new());
                }
            })
        });
    }

    pub fn refresh_colors(&mut self) {
        if let Some(ui) = self.ui() {
            let t = ui.global::<Theme>();
            self.accent = t.get_primary();
            self.muted = t.get_on_surface_variant();
            self.on_surface = t.get_on_surface();
            self.md_cache.clear();
        }
    }

    pub fn save_cfg(&mut self) {
        self.cfg.collapsed = self.collapsed.iter().copied().collect();
        self.cfg.open_folders = self.folder_open.iter().cloned().collect();
        self.cfg.last_channels = self.last_channel.iter().map(|(a, b)| (*a, *b)).collect();
        self.cfg.last_guild = self.guild;
        self.cfg.save();
    }

    // ================================================================== login

    pub fn start(&mut self) {
        match self.cfg.token.clone() {
            Some(t) => {
                if let Some(ui) = self.ui() {
                    ui.set_screen(0);
                    ui.set_splash_text(ss("Conectando ao Discord…"));
                }
                self.send(Cmd::Connect(t));
            }
            None => self.show_login(""),
        }
    }

    pub fn show_login(&mut self, err: &str) {
        if let Some(ui) = self.ui() {
            ui.set_screen(1);
            ui.set_login_error(ss(err));
            ui.set_login_busy(false);
            ui.set_login_mfa(false);
            if ui.get_login_tab() == 0 {
                ui.set_qr_image(slint::Image::default());
                ui.set_qr_avatar(SharedString::new());
                ui.set_qr_status(ss("Preparando QR code…"));
                self.send(Cmd::StartQr);
            }
        }
    }

    pub fn login_with_token(&mut self, token: String) {
        let token = token.trim().trim_matches('"').to_string();
        if token.is_empty() {
            return;
        }
        self.send(Cmd::CancelQr);
        self.cfg.token = Some(token.clone());
        self.cfg.save();
        if let Some(ui) = self.ui() {
            ui.set_screen(0);
            ui.set_splash_text(ss("Conectando ao Discord…"));
        }
        self.send(Cmd::Connect(token));
    }

    pub fn logout(&mut self) {
        self.send(Cmd::Disconnect);
        self.cfg.token = None;
        self.save_cfg();
        self.s = Store::default();
        self.ready = false;
        self.channel = None;
        self.guild = None;
        self.m.messages.set_vec(Vec::new());
        self.row_ids.clear();
        self.show_login("");
    }

    fn qr_image(data: &str) -> slint::Image {
        let Ok(code) = qrcode::QrCode::new(data.as_bytes()) else { return slint::Image::default() };
        let w = code.width();
        let quiet = 2;
        let size = (w + quiet * 2) as u32;
        let mut buf = slint::SharedPixelBuffer::<slint::Rgba8Pixel>::new(size, size);
        let colors = code.to_colors();
        let px = buf.make_mut_slice();
        for y in 0..size as usize {
            for x in 0..size as usize {
                let dark = if x >= quiet && y >= quiet && x < w + quiet && y < w + quiet {
                    colors[(y - quiet) * w + (x - quiet)] == qrcode::Color::Dark
                } else {
                    false
                };
                let v = if dark { 0 } else { 255 };
                px[y * size as usize + x] = slint::Rgba8Pixel { r: v, g: v, b: v, a: 255 };
            }
        }
        slint::Image::from_rgba8(buf)
    }

    // ================================================================== eventos

    pub fn on_event(&mut self, ev: Event) {
        match ev {
            Event::Gateway(g) => {
                let ready = matches!(g, GwEvent::Ready(_));
                let change = self.s.apply(g);
                if ready {
                    self.on_ready();
                } else {
                    self.on_change(change);
                }
            }
            Event::Conn(state, msg) => {
                if let Some(ui) = self.ui() {
                    let text = match state {
                        ConnState::Connected => String::new(),
                        ConnState::Connecting => "Conectando…".into(),
                        ConnState::Reconnecting => {
                            if msg.is_empty() { "Reconectando…".into() } else { format!("Reconectando… ({msg})") }
                        }
                        ConnState::Disconnected => "Desconectado".into(),
                    };
                    if !self.ready && ui.get_screen() == 0 && !msg.is_empty() {
                        ui.set_splash_text(ss(&text));
                    }
                    ui.set_conn_text(ss(text));
                }
            }
            Event::AuthFailed => {
                self.cfg.token = None;
                self.cfg.save();
                self.ready = false;
                self.show_login("Sessão inválida ou expirada. Entre novamente.");
            }
            Event::Messages { channel, before, around, msgs } => self.on_messages(channel, before, around, msgs),
            Event::SendResult { channel, nonce, result } => self.on_send_result(channel, nonce, result),
            Event::Pins { channel, msgs } => {
                if self.channel == Some(channel) {
                    self.fill_panel(&msgs, false);
                    if let Some(ui) = self.ui() {
                        ui.set_panel_status(ss(if msgs.is_empty() { "Este canal não tem mensagens fixadas." } else { "" }));
                        ui.set_panel_more(false);
                    }
                }
            }
            Event::Search { total, msgs, offset } => {
                let append = offset > 0;
                self.fill_panel(&msgs, true);
                if let Some(ui) = self.ui() {
                    if !append {
                        ui.set_panel_status(ss(format!("{total} resultado{}", if total == 1 { "" } else { "s" })));
                    }
                    let shown = self.m.panel.row_count() as u32;
                    ui.set_panel_more(shown < total && !msgs.is_empty());
                }
                if let Some(s) = self.search.as_mut() {
                    s.2 = total;
                }
            }
            Event::Image { .. } => {}
            Event::Profile(p) => self.on_profile(*p),
            Event::DmOpened(c) => {
                let id = c.id;
                for u in &c.recipients {
                    self.s.add_user(u.clone());
                }
                let mut c = *c;
                for u in std::mem::take(&mut c.recipients) {
                    c.recipient_ids.push(u.id);
                }
                if !self.s.private_channels.contains(&id) {
                    self.s.private_channels.insert(0, id);
                }
                self.s.channels.entry(id).or_insert(c);
                self.guild = None;
                self.select_channel(id);
            }
            Event::Threads { channel, threads } => {
                let gid = self.s.channels.get(&channel).and_then(|c| c.guild_id);
                let mut ids = Vec::new();
                for mut t in threads {
                    t.guild_id = gid;
                    ids.push(t.id);
                    if let Some(g) = gid.and_then(|g| self.s.guilds.get_mut(&g)) {
                        if !g.channels.contains(&t.id) {
                            g.channels.push(t.id);
                        }
                    }
                    self.s.channels.insert(t.id, t);
                }
                self.s.forum_threads.insert(channel, ids);
                self.expanded_forums.insert(channel);
                self.refresh_channels();
            }
            Event::Login(r) => {
                let Some(ui) = self.ui() else { return };
                ui.set_login_busy(false);
                match r {
                    LoginResult::Token(t) => self.login_with_token(t),
                    LoginResult::NeedMfa { ticket } => {
                        self.mfa_ticket = Some(ticket);
                        ui.set_login_mfa(true);
                        ui.set_login_error(SharedString::new());
                    }
                    LoginResult::Error(e) => ui.set_login_error(ss(e)),
                }
            }
            Event::Qr(q) => {
                let Some(ui) = self.ui() else { return };
                match q {
                    QrEvent::Code(url) => {
                        ui.set_qr_image(Self::qr_image(&url));
                        ui.set_qr_status(ss("Escaneie com o app do Discord no celular"));
                    }
                    QrEvent::Scanned { username, avatar_url } => {
                        ui.set_qr_status(ss(format!("Olá, {username}! Confirme o login no celular.")));
                        ui.set_qr_avatar(ss(avatar_url.unwrap_or_default()));
                    }
                    QrEvent::Token(t) => self.login_with_token(t),
                    QrEvent::Cancelled => {
                        ui.set_qr_avatar(SharedString::new());
                        ui.set_qr_status(ss("Login cancelado no celular. Gerando novo código…"));
                        self.send(Cmd::StartQr);
                    }
                    QrEvent::Error(e) => {
                        ui.set_qr_status(ss(format!("Erro no QR code: {e}. Clique em \"QR code\" para tentar de novo.")));
                    }
                }
            }
            Event::Toast(t) => self.toast(t),
        }
    }

    fn on_ready(&mut self) {
        self.ready = true;
        self.md_cache.clear();
        let Some(ui) = self.ui() else { return };
        ui.set_screen(2);
        self.refresh_me();
        // restaura navegação
        let guild = self.cfg.last_guild.filter(|g| self.s.guilds.contains_key(g));
        let had_channel = self.channel;
        self.guild = guild;
        self.refresh_guilds();
        if let Some(c) = had_channel.filter(|c| self.s.channels.contains_key(c)) {
            // reconexão: recarrega o canal atual
            if let Some(l) = self.s.messages.get_mut(&c) {
                l.loaded = false;
            }
            self.select_channel(c);
        } else if let Some(g) = guild {
            self.select_guild(g);
        } else {
            self.select_home();
        }
        self.refresh_friends();
        self.update_title();
    }

    pub fn on_change(&mut self, c: Change) {
        match c {
            Change::None => {}
            Change::All => {
                self.mark(DIRTY_GUILDS | DIRTY_CHANNELS | DIRTY_MEMBERS | DIRTY_FRIENDS);
                self.refresh_me();
            }
            Change::Guild(_) | Change::GuildRemoved(_) => {
                if let Change::GuildRemoved(g) = c {
                    if self.guild == Some(g) && !self.s.guilds.contains_key(&g) {
                        self.select_home();
                    }
                }
                self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
            }
            Change::ChannelList(_) | Change::Unread(_) => self.mark(DIRTY_GUILDS | DIRTY_CHANNELS),
            Change::Channel(cid) => {
                if self.channel == Some(cid) {
                    self.render_messages(false);
                }
            }
            Change::MessageAdded(cid, mid, mentioned) => {
                if self.channel == Some(cid) {
                    self.append_message_row(mid);
                } else {
                    self.notify_message(cid, mid, mentioned);
                }
                self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
            }
            Change::NewMessageElsewhere(cid, mid, mentioned) => {
                let _ = mid;
                self.notify_message(cid, mid, mentioned);
                self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
            }
            Change::MessageChanged(cid, mid) => {
                if self.channel == Some(cid) {
                    self.update_row(mid);
                }
            }
            Change::MessageReplaced(cid, pos) => {
                if self.channel == Some(cid) {
                    self.update_row_at(pos);
                }
            }
            Change::MessageRemoved(cid, pos) => {
                if self.channel == Some(cid) && pos < self.row_ids.len() {
                    self.row_ids.remove(pos);
                    self.m.messages.remove(pos);
                    self.update_row_at(pos);
                }
            }
            Change::Typing(cid) => {
                if self.channel == Some(cid) {
                    self.mark(DIRTY_TYPING);
                }
            }
            Change::Presence(_) | Change::Member(..) | Change::Members(_) | Change::MemberList(_) => {
                self.mark(DIRTY_MEMBERS | DIRTY_FRIENDS);
                if self.guild.is_none() {
                    self.mark(DIRTY_CHANNELS);
                }
            }
            Change::Relationships(incoming) => {
                if let Some(uid) = incoming {
                    if self.cfg.notifications {
                        crate::platform::notify("Pedido de amizade", &format!("{} enviou um pedido de amizade", self.s.display_name(None, uid)), uid);
                    }
                }
                self.mark(DIRTY_FRIENDS | DIRTY_GUILDS);
            }
            Change::Me => self.refresh_me(),
            Change::Pins(cid) => {
                if self.channel == Some(cid) && self.ui().map(|u| u.get_side_panel() == 1).unwrap_or(false) {
                    self.send(Cmd::LoadPins(cid));
                }
            }
        }
    }

    fn mark(&mut self, flags: u8) {
        self.dirty |= flags;
        if !self.dirty_timer.running() {
            self.dirty_timer.start(TimerMode::SingleShot, Duration::from_millis(120), || with_app(|a| a.flush()));
        }
    }

    fn flush(&mut self) {
        let d = std::mem::take(&mut self.dirty);
        if d & DIRTY_GUILDS != 0 {
            self.refresh_guilds();
            self.update_title();
        }
        if d & DIRTY_CHANNELS != 0 {
            self.refresh_channels();
        }
        if d & DIRTY_MEMBERS != 0 {
            self.refresh_members();
        }
        if d & DIRTY_FRIENDS != 0 {
            self.refresh_friends();
        }
        if d & DIRTY_TYPING != 0 {
            self.refresh_typing();
        }
    }

    fn tick(&mut self) {
        self.ticks += 1;
        if self.channel.is_some() && self.s.typing.get(&self.channel.unwrap()).map(|t| !t.is_empty()).unwrap_or(false) {
            self.refresh_typing();
        }
        if self.ticks % 30 == 0 {
            if let Some(images) = IMAGES.with(|i| i.borrow().clone()) {
                images.borrow_mut().trim(Duration::from_secs(180));
            }
        }
        if let Some(ui) = self.ui() {
            if ui.get_show_settings() {
                ui.set_mem_usage(ss(util::memory_usage()));
            }
        }
    }

    fn update_title(&self) {
        let Some(ui) = self.ui() else { return };
        let mentions: u32 = self.s.read.values().map(|r| r.1).sum();
        let base = match self.channel.and_then(|c| self.s.channels.get(&c)) {
            Some(c) if !self.friends || self.guild.is_some() => {
                let n = self.s.channel_name(c);
                if c.is_private() { format!("@{n} — Metrocord") } else { format!("#{n} — Metrocord") }
            }
            _ => "Metrocord".to_string(),
        };
        ui.set_window_title(ss(if mentions > 0 { format!("({mentions}) {base}") } else { base }));
    }

    fn notify_message(&mut self, cid: Id, mid: Id, mentioned: bool) {
        if !self.cfg.notifications || !self.ready {
            return;
        }
        let Some(c) = self.s.channels.get(&cid) else { return };
        let dm = c.is_private();
        if !(mentioned || (dm && self.cfg.notify_all_dms)) {
            return;
        }
        if self.s.is_muted(c) || c.guild_id.map(|g| self.s.muted_guilds.contains(&g)).unwrap_or(false) && !mentioned {
            return;
        }
        if self.my_status_code() == 3 {
            return; // não perturbe
        }
        let Some(m) = self.s.messages.get(&cid).and_then(|l| l.msgs.iter().find(|m| m.id == mid)).cloned().or(None) else {
            // mensagem fora do cache: notifica sem texto
            let title = if dm { self.s.channel_name(c) } else { format!("#{}", self.s.channel_name(c)) };
            crate::platform::notify(&title, "Nova menção", cid);
            return;
        };
        let gid = c.guild_id;
        let author = self.s.display_name(gid, m.author.id);
        let title = if dm {
            if c.kind == 3 { format!("{author} ({})", self.s.channel_name(c)) } else { author }
        } else {
            let g = gid.and_then(|g| self.s.guilds.get(&g)).map(|g| g.name.clone()).unwrap_or_default();
            format!("{author} (#{}, {g})", self.s.channel_name(c))
        };
        let res = Res { s: &self.s, guild: gid };
        let mut body = markdown::plain_preview(&m.content, &res, 200);
        if body.is_empty() && !m.attachments.is_empty() {
            body = format!("Enviou {} anexo(s)", m.attachments.len());
        }
        crate::platform::notify(&title, &body, cid);
    }

    // ================================================================== refresh de modelos

    pub fn refresh_guilds(&mut self) {
        let items = self.guild_items();
        sync_model(&self.m.guilds, items);
        if let Some(ui) = self.ui() {
            ui.set_home_badge(self.home_badge());
            ui.set_home_selected(self.guild.is_none());
            ui.set_pending_friends(self.s.relationships.values().filter(|r| r.0 == 3).count() as i32);
        }
    }

    pub fn refresh_channels(&mut self) {
        let items = self.channel_items();
        sync_model(&self.m.channels, items);
        let Some(ui) = self.ui() else { return };
        match self.guild.and_then(|g| self.s.guilds.get(&g)) {
            Some(g) => {
                ui.set_guild_title(ss(&g.name));
                ui.set_guild_subtitle(ss(if g.member_count > 0 { format!("{} membros", g.member_count) } else { String::new() }));
            }
            None => {
                ui.set_guild_title(ss("Mensagens diretas"));
                ui.set_guild_subtitle(SharedString::new());
            }
        }
        ui.set_friends_selected(self.friends && self.guild.is_none());
    }

    pub fn refresh_members(&mut self) {
        let (items, title, available) = self.member_items();
        sync_model(&self.m.members, items);
        if let Some(ui) = self.ui() {
            ui.set_members_title(ss(title));
            ui.set_members_available(available);
        }
    }

    pub fn refresh_friends(&mut self) {
        let Some(ui) = self.ui() else { return };
        let items = self.friend_items(ui.get_friends_tab());
        sync_model(&self.m.friends, items);
        ui.set_pending_friends(self.s.relationships.values().filter(|r| r.0 == 3).count() as i32);
    }

    pub fn refresh_me(&mut self) {
        let Some(ui) = self.ui() else { return };
        let me = &self.s.me;
        ui.set_me_name(ss(me.display_name()));
        ui.set_me_username(ss(me.tag()));
        ui.set_me_avatar(ss(me.avatar_url(80)));
        ui.set_me_id(ss(me.id.to_string()));
        ui.set_me_email(ss(me.email.clone().unwrap_or_default()));
        ui.set_me_phone(ss(me.phone.clone().unwrap_or_default()));
        ui.set_me_mfa(me.mfa_enabled.unwrap_or(false));
        ui.set_me_custom(ss(&self.s.my_custom));
        ui.set_me_status(self.my_status_code());
    }

    fn refresh_typing(&mut self) {
        let Some(cid) = self.channel else { return };
        let names = self.s.typing_names(cid);
        let text = match names.len() {
            0 => String::new(),
            1 => format!("{} está digitando…", names[0]),
            2 => format!("{} e {} estão digitando…", names[0], names[1]),
            3 => format!("{}, {} e {} estão digitando…", names[0], names[1], names[2]),
            _ => "Várias pessoas estão digitando…".into(),
        };
        if let Some(ui) = self.ui() {
            ui.set_typing_text(ss(text));
        }
    }

    // ================================================================== navegação

    pub fn select_home(&mut self) {
        self.guild = None;
        self.friends = true;
        self.channel = None;
        self.unsubscribe_members();
        if let Some(ui) = self.ui() {
            ui.set_side_panel(0);
        }
        self.clear_composer_state();
        self.refresh_guilds();
        self.refresh_channels();
        self.refresh_friends();
        self.update_title();
    }

    pub fn select_guild(&mut self, gid: Id) {
        if !self.s.guilds.contains_key(&gid) {
            return;
        }
        self.guild = Some(gid);
        self.friends = false;
        // último canal visitado ou o primeiro de texto visível
        let target = self
            .last_channel
            .get(&gid)
            .copied()
            .filter(|c| self.s.channels.get(c).map(|c| self.s.can_view(c)).unwrap_or(false))
            .or_else(|| {
                let g = self.s.guilds.get(&gid)?;
                let mut text: Vec<&Channel> = g
                    .channels
                    .iter()
                    .filter_map(|c| self.s.channels.get(c))
                    .filter(|c| matches!(c.kind, 0 | 5) && self.s.can_view(c))
                    .collect();
                let cat_pos = |c: &Channel| c.parent_id.and_then(|p| self.s.channels.get(&p)).map(|p| p.position).unwrap_or(-1);
                text.sort_by_key(|c| (cat_pos(c), c.position));
                text.first().map(|c| c.id)
            });
        self.refresh_guilds();
        match target {
            Some(c) => self.select_channel(c),
            None => {
                self.channel = None;
                self.refresh_channels();
                self.m.messages.set_vec(Vec::new());
                self.row_ids.clear();
            }
        }
    }

    pub fn select_channel(&mut self, cid: Id) {
        let Some(c) = self.s.channels.get(&cid).cloned() else { return };
        if c.kind == 4 {
            return;
        }
        if c.kind == 15 || c.kind == 16 {
            // fórum: lista as publicações sob o canal
            if self.expanded_forums.contains(&cid) {
                self.expanded_forums.remove(&cid);
                self.refresh_channels();
            } else {
                self.send(Cmd::LoadThreads(cid));
            }
            return;
        }
        let prev = self.channel;
        let same = prev == Some(cid);
        self.guild = c.guild_id;
        self.friends = false;
        self.channel = Some(cid);
        if let Some(g) = c.guild_id {
            self.last_channel.insert(g, cid);
        }
        if !same {
            self.clear_composer_state();
            self.unread_marker = None;
            // marcador de "novas mensagens"
            if self.s.is_unread(&c) {
                if let Some((Some(last_read), _)) = self.s.read.get(&cid) {
                    self.unread_marker = Some(*last_read); // ajustado ao renderizar
                }
            }
        }
        let Some(ui) = self.ui() else { return };
        ui.set_home_selected(c.guild_id.is_none());
        let name = self.s.channel_name(&c);
        ui.set_channel_name(ss(&name));
        ui.set_channel_topic(ss(c.topic.clone().unwrap_or_default().replace('\n', " ")));
        ui.set_channel_kind(match c.kind {
            1 => 7,
            3 => 8,
            5 => 3,
            2 | 13 => 1,
            10..=12 => 5,
            _ => 0,
        });
        let perms = self.s.permissions(&c);
        let can_send = if c.is_thread() {
            perms & store::SEND_IN_THREADS != 0 && !c.thread_metadata.as_ref().map(|m| m.locked || m.archived).unwrap_or(false)
        } else {
            perms & store::SEND_MESSAGES != 0
        };
        ui.set_can_send(can_send);
        ui.set_can_manage(perms & store::MANAGE_MESSAGES != 0);
        ui.set_composer_placeholder(ss(if !can_send {
            "Você não tem permissão para enviar mensagens neste canal".to_string()
        } else if c.is_private() {
            format!("Conversar com @{name}")
        } else {
            format!("Conversar em #{name}")
        }));
        ui.set_slowmode_text(ss(if c.rate_limit_per_user > 0 { format!("Modo lento: {}s", c.rate_limit_per_user) } else { String::new() }));
        let (wt, wx) = if c.is_private() {
            (name.clone(), format!("Este é o começo do seu histórico de mensagens com {name}."))
        } else if c.is_thread() {
            (name.clone(), "Este é o começo desta thread.".into())
        } else {
            (format!("Boas-vindas a #{name}!"), format!("Este é o começo do canal #{name}."))
        };
        ui.set_welcome_title(ss(wt));
        ui.set_welcome_text(ss(wx));
        if ui.get_side_panel() == 1 {
            self.send(Cmd::LoadPins(cid));
        }
        if ui.get_side_panel() == 2 && !same {
            self.m.panel.set_vec(Vec::new());
            ui.set_panel_status(SharedString::new());
        }
        ui.set_typing_text(SharedString::new());

        let detached = self.s.messages.get(&cid).map(|l| l.detached).unwrap_or(false);
        let loaded = self.s.messages.get(&cid).map(|l| l.loaded).unwrap_or(false);
        if !loaded || (same && detached) {
            let l = self.s.messages.entry(cid).or_default();
            l.loading = true;
            l.detached = false;
            l.msgs.clear();
            self.m.messages.set_vec(Vec::new());
            self.row_ids.clear();
            ui.set_messages_loading(true);
            self.send(Cmd::LoadMessages { channel: cid, before: None, around: None });
        } else {
            self.render_messages(true);
            self.ack_current();
        }
        self.refresh_guilds();
        self.refresh_channels();
        self.subscribe_members(&c);
        self.refresh_members();
        self.update_title();
        ui.invoke_focus_composer();
    }

    fn subscribe_members(&mut self, c: &Channel) {
        let Some(gid) = c.guild_id else { return };
        let target = if c.is_thread() { c.parent_id.unwrap_or(c.id) } else { c.id };
        let ranges = vec![[0u32, 99u32]];
        if let Some((g, ch, r)) = &self.ml_sub {
            if *g == gid && *ch == target && *r == ranges {
                return;
            }
        }
        if let Some(g) = self.s.guilds.get_mut(&gid) {
            if g.member_list_channel != Some(target) {
                g.member_list.clear();
                g.member_list_channel = Some(target);
            }
        }
        self.send(Cmd::Gateway(serde_json::json!({
            "op": 14,
            "d": {
                "guild_id": gid.to_string(),
                "typing": true,
                "threads": true,
                "activities": true,
                "members": [],
                "channels": { target.to_string(): ranges },
                "thread_member_lists": [],
            }
        })));
        self.ml_sub = Some((gid, target, ranges));
    }

    pub fn members_range(&mut self, first: i32, last: i32) {
        let Some((gid, ch, cur)) = self.ml_sub.clone() else { return };
        let a = (first.max(0) as u32) / 100;
        let b = (last.max(0) as u32) / 100;
        let mut ranges = vec![[0, 99]];
        for k in a.max(1)..=b.max(a).min(a + 1) {
            ranges.push([k * 100, k * 100 + 99]);
        }
        ranges.dedup();
        if ranges == cur {
            return;
        }
        self.send(Cmd::Gateway(serde_json::json!({
            "op": 14,
            "d": { "guild_id": gid.to_string(), "channels": { ch.to_string(): ranges } }
        })));
        self.ml_sub = Some((gid, ch, ranges));
    }

    fn unsubscribe_members(&mut self) {
        self.ml_sub = None;
    }

    pub fn navigate(&mut self, delta: i32) {
        let ids: Vec<Id> = (0..self.m.channels.row_count())
            .filter_map(|i| self.m.channels.row_data(i))
            .filter(|c| !matches!(c.kind, 2 | 9 | 1 | 4))
            .map(|c| parse_id(&c.id))
            .collect();
        if ids.is_empty() {
            return;
        }
        let pos = self.channel.and_then(|c| ids.iter().position(|x| *x == c)).map(|p| p as i32).unwrap_or(-1);
        let next = (pos + delta).rem_euclid(ids.len() as i32) as usize;
        self.select_channel(ids[next]);
    }

    // ================================================================== mensagens

    fn on_messages(&mut self, cid: Id, before: Option<Id>, around: Option<Id>, mut msgs: Vec<Message>) {
        msgs.reverse(); // API devolve do mais novo para o mais antigo
        for m in &msgs {
            self.s.add_user(m.author.clone());
        }
        let n = msgs.len();
        let list = self.s.messages.entry(cid).or_default();
        list.loading = false;
        if before.is_some() {
            let existing: HashSet<Id> = list.msgs.iter().map(|m| m.id).collect();
            let new: Vec<Message> = msgs.into_iter().filter(|m| !existing.contains(&m.id)).collect();
            list.has_more = n >= 50;
            let added = new.len();
            let mut combined = new;
            combined.append(&mut list.msgs);
            list.msgs = combined;
            if self.channel == Some(cid) {
                self.prepend_rows(added);
            }
        } else {
            // preserva mensagens pendentes locais
            let pending: Vec<Message> = list.msgs.drain(..).filter(|m| m.local_pending || m.local_failed).collect();
            list.msgs = msgs;
            list.msgs.extend(pending);
            list.loaded = true;
            list.has_more = n >= 50;
            list.detached = around.is_some();
            if self.channel == Some(cid) {
                self.render_messages(true);
                if let Some(target) = around.or(self.pending_jump.take()) {
                    self.scroll_to_message(target);
                } else {
                    self.ack_current();
                }
            }
        }
        if let Some(ui) = self.ui() {
            if self.channel == Some(cid) {
                ui.set_messages_loading(false);
                ui.set_messages_has_more(self.s.messages.get(&cid).map(|l| l.has_more).unwrap_or(false));
            }
        }
    }

    pub fn render_messages(&mut self, scroll: bool) {
        let Some(cid) = self.channel else { return };
        let (msgs, has_more) = match self.s.messages.get(&cid) {
            Some(l) => (l.msgs.clone(), l.has_more),
            None => (Vec::new(), false),
        };
        // marcador: primeira mensagem depois da última lida
        if let Some(last_read) = self.unread_marker {
            if let Some(first_unread) = msgs.iter().find(|m| m.id > last_read && m.author.id != self.s.me.id) {
                self.unread_marker = Some(first_unread.id);
            } else if !msgs.iter().any(|m| m.id == last_read) {
                self.unread_marker = None;
            }
        }
        let items: Vec<MessageItem> = (0..msgs.len()).map(|i| self.msg_item(&msgs, i, has_more)).collect();
        self.row_ids = msgs.iter().map(|m| m.id).collect();
        self.m.messages.set_vec(items);
        if let Some(ui) = self.ui() {
            ui.set_messages_has_more(has_more);
            ui.set_messages_loading(self.s.messages.get(&cid).map(|l| l.loading).unwrap_or(false));
        }
        if scroll {
            self.scroll_bottom_soon();
        }
    }

    fn scroll_bottom_soon(&self) {
        // a altura real só é conhecida depois do layout: rola em alguns quadros seguidos
        for ms in [0u64, 30, 120, 300] {
            let ui = self.ui.clone();
            Timer::single_shot(Duration::from_millis(ms), move || {
                if let Some(ui) = ui.upgrade() {
                    ui.invoke_scroll_bottom();
                }
            });
        }
    }

    fn append_message_row(&mut self, mid: Id) {
        let Some(cid) = self.channel else { return };
        let Some(list) = self.s.messages.get(&cid) else { return };
        let msgs = list.msgs.clone();
        let has_more = list.has_more;
        let at_bottom = self.ui().map(|u| u.invoke_messages_at_bottom()).unwrap_or(true);
        // se o histórico foi aparado, renderiza tudo de novo
        if msgs.len() != self.row_ids.len() + 1 || msgs.last().map(|m| m.id) != Some(mid) {
            self.render_messages(at_bottom);
            return;
        }
        let idx = msgs.len() - 1;
        let item = self.msg_item(&msgs, idx, has_more);
        self.row_ids.push(mid);
        self.m.messages.push(item);
        let mine = msgs[idx].author.id == self.s.me.id;
        if at_bottom || mine {
            self.scroll_bottom_soon();
            self.schedule_ack();
        } else if let Some(m) = msgs.last() {
            if self.s.mentions_me(m) {
                // menção no canal atual mas fora da tela: conta como não lida
            }
        }
    }

    fn prepend_rows(&mut self, added: usize) {
        let Some(cid) = self.channel else { return };
        let Some(list) = self.s.messages.get(&cid) else { return };
        let msgs = list.msgs.clone();
        let has_more = list.has_more;
        let Some(ui) = self.ui() else { return };
        let h0 = ui.invoke_messages_content_height();
        let y0 = ui.invoke_messages_content_y();
        // a primeira linha antiga pode mudar (separador de dia / agrupamento)
        let mut items: Vec<MessageItem> = (0..added.min(msgs.len())).map(|i| self.msg_item(&msgs, i, has_more)).collect();
        if added < msgs.len() {
            let first_old = self.msg_item(&msgs, added, has_more);
            if self.m.messages.row_count() > 0 {
                self.m.messages.set_row_data(0, first_old);
            }
        }
        for (i, id) in msgs.iter().take(added).enumerate() {
            self.row_ids.insert(i, id.id);
        }
        items.reverse();
        for it in items {
            self.m.messages.insert(0, it);
        }
        let weak = self.ui.clone();
        Timer::single_shot(Duration::from_millis(16), move || {
            if let Some(ui) = weak.upgrade() {
                let h1 = ui.invoke_messages_content_height();
                ui.invoke_set_messages_content_y(y0 - (h1 - h0));
            }
        });
    }

    fn update_row(&mut self, mid: Id) {
        if let Some(pos) = self.row_ids.iter().position(|x| *x == mid) {
            self.md_cache.remove(&mid);
            self.update_row_at(pos);
        }
    }

    fn update_row_at(&mut self, pos: usize) {
        let Some(cid) = self.channel else { return };
        let Some(list) = self.s.messages.get(&cid) else { return };
        if pos >= list.msgs.len() || pos >= self.m.messages.row_count() {
            return;
        }
        let msgs = list.msgs.clone();
        let has_more = list.has_more;
        let item = self.msg_item(&msgs, pos, has_more);
        self.row_ids[pos] = msgs[pos].id;
        self.m.messages.set_row_data(pos, item);
    }

    fn scroll_to_message(&mut self, mid: Id) {
        if let Some(pos) = self.row_ids.iter().position(|x| *x == mid) {
            let ui = self.ui.clone();
            for ms in [10u64, 120] {
                let ui = ui.clone();
                Timer::single_shot(Duration::from_millis(ms), move || {
                    if let Some(ui) = ui.upgrade() {
                        ui.invoke_scroll_to_row(pos as i32);
                    }
                });
            }
        }
    }

    pub fn jump(&mut self, mid: Id, cid: Id) {
        let cid = if cid == 0 { self.channel.unwrap_or(0) } else { cid };
        if cid == 0 || mid == 0 {
            return;
        }
        if self.channel == Some(cid) && self.row_ids.contains(&mid) {
            self.scroll_to_message(mid);
            return;
        }
        if self.channel != Some(cid) {
            if !self.s.channels.contains_key(&cid) {
                self.toast("Canal não disponível");
                return;
            }
            let has = self.s.messages.get(&cid).map(|l| l.msgs.iter().any(|m| m.id == mid)).unwrap_or(false);
            if has {
                self.pending_jump = None;
                self.select_channel(cid);
                self.scroll_to_message(mid);
                return;
            }
            self.pending_jump = Some(mid);
            if let Some(l) = self.s.messages.get_mut(&cid) {
                l.loaded = false;
            }
            self.select_channel(cid);
            return;
        }
        // mesmo canal, mensagem fora do histórico carregado
        let l = self.s.messages.entry(cid).or_default();
        l.loading = true;
        self.send(Cmd::LoadMessages { channel: cid, before: None, around: Some(mid) });
    }

    pub fn load_older(&mut self) {
        let Some(cid) = self.channel else { return };
        let Some(l) = self.s.messages.get_mut(&cid) else { return };
        if l.loading || !l.has_more || !l.loaded {
            return;
        }
        let Some(first) = l.msgs.iter().find(|m| !m.local_pending).map(|m| m.id) else { return };
        l.loading = true;
        if let Some(ui) = self.ui.upgrade() {
            ui.set_messages_loading(true);
        }
        self.send(Cmd::LoadMessages { channel: cid, before: Some(first), around: None });
    }

    fn schedule_ack(&mut self) {
        self.ack_timer.start(TimerMode::SingleShot, Duration::from_millis(800), || with_app(|a| a.ack_current()));
    }

    pub fn ack_current(&mut self) {
        let Some(cid) = self.channel else { return };
        let Some(c) = self.s.channels.get(&cid) else { return };
        let Some(last) = c.last_message_id.or_else(|| self.s.messages.get(&cid).and_then(|l| l.msgs.last().map(|m| m.id))) else { return };
        let detached = self.s.messages.get(&cid).map(|l| l.detached).unwrap_or(false);
        if detached {
            return;
        }
        if self.s.is_unread(c) || self.s.mentions(cid) > 0 {
            self.s.ack(cid, last);
            self.send(Cmd::Ack { channel: cid, msg: last, manual: false });
            self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
            self.update_title();
        }
    }

    pub fn mark_unread(&mut self, mid: Id) {
        let Some(cid) = self.channel else { return };
        let Some(list) = self.s.messages.get(&cid) else { return };
        let Some(pos) = list.msgs.iter().position(|m| m.id == mid) else { return };
        let prev = if pos > 0 { list.msgs[pos - 1].id } else { mid - 1 };
        self.s.read.insert(cid, (Some(prev), 0));
        self.send(Cmd::Ack { channel: cid, msg: prev, manual: true });
        self.unread_marker = Some(prev);
        self.render_messages(false);
        self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
    }

    pub fn mark_guild_read(&mut self, gid: Id) {
        let Some(g) = self.s.guilds.get(&gid) else { return };
        let list: Vec<(Id, Id)> = g
            .channels
            .iter()
            .filter_map(|c| self.s.channels.get(c))
            .filter(|c| self.s.is_unread(c) || self.s.mentions(c.id) > 0)
            .filter_map(|c| c.last_message_id.map(|m| (c.id, m)))
            .collect();
        for (c, m) in &list {
            self.s.ack(*c, *m);
        }
        if !list.is_empty() {
            self.send(Cmd::AckGuild(list));
        }
        self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
    }

    fn fill_panel(&mut self, msgs: &[Message], append: bool) {
        let mut items = Vec::new();
        for i in 0..msgs.len() {
            let mut it = self.msg_item(msgs, i, true);
            it.grouped = false;
            it.day_separator = SharedString::new();
            it.new_separator = false;
            if self.search.is_some() {
                if let Some(c) = self.s.channels.get(&msgs[i].channel_id) {
                    it.channel_name = ss(self.s.channel_name(c));
                }
            }
            items.push(it);
        }
        if append {
            for it in items {
                self.m.panel.push(it);
            }
        } else {
            self.m.panel.set_vec(items);
        }
    }

    pub fn open_pins(&mut self) {
        let Some(cid) = self.channel else { return };
        self.search = None;
        self.m.panel.set_vec(Vec::new());
        if let Some(ui) = self.ui() {
            ui.set_side_panel(1);
            ui.set_panel_status(ss("Carregando…"));
            ui.set_panel_more(false);
        }
        self.send(Cmd::LoadPins(cid));
    }

    pub fn do_search(&mut self, q: String, more: bool) {
        let q = q.trim().to_string();
        let (q, offset) = if more {
            match &self.search {
                Some((q, off, _)) => (q.clone(), off + 25),
                None => return,
            }
        } else {
            (q, 0)
        };
        if q.is_empty() {
            return;
        }
        let Some(cid) = self.channel else { return };
        let gid = self.s.channels.get(&cid).and_then(|c| c.guild_id);
        self.search = Some((q.clone(), offset, 0));
        if !more {
            self.m.panel.set_vec(Vec::new());
            if let Some(ui) = self.ui() {
                ui.set_panel_status(ss("Buscando…"));
            }
        }
        self.send(Cmd::Search { guild: gid, channel: if gid.is_none() { Some(cid) } else { None }, query: q, offset });
    }

    // ================================================================== compositor

    fn clear_composer_state(&mut self) {
        self.reply_to = None;
        self.editing = None;
        self.files.clear();
        self.mention_map.clear();
        self.m.files.set_vec(Vec::new());
        self.m.suggestions.set_vec(Vec::new());
        if let Some(ui) = self.ui() {
            ui.set_reply_name(SharedString::new());
            ui.set_editing(false);
            ui.set_composer_text(SharedString::new());
        }
    }

    fn prepare_outgoing(&self, text: &str) -> String {
        let mut out = text.to_string();
        // menções escolhidas no autocompletar
        let mut map = self.mention_map.clone();
        map.sort_by_key(|(d, _)| std::cmp::Reverse(d.len()));
        for (display, raw) in &map {
            out = out.replace(display.as_str(), raw);
        }
        // :atalhos: de emojis (customizados do servidor e unicode)
        let gid = self.guild;
        let s = &self.s;
        let custom = |name: &str| -> Option<String> {
            let g = s.guilds.get(&gid?)?;
            let e = g.emojis.iter().find(|e| e.name.as_deref() == Some(name) && e.available)?;
            Some(format!("<{}:{}:{}>", if e.animated { "a" } else { "" }, name, e.id?))
        };
        out = crate::emoji::replace_shortcodes(&out, &custom);
        // comandos clássicos do cliente
        if let Some(rest) = out.strip_prefix("/shrug") {
            out = format!("{} ¯\\\\_(ツ)\\_/¯", rest.trim()).trim().to_string();
        } else if let Some(rest) = out.strip_prefix("/tableflip") {
            out = format!("{} (╯°□°)╯︵ ┻━┻", rest.trim()).trim().to_string();
        } else if let Some(rest) = out.strip_prefix("/unflip") {
            out = format!("{} ┬─┬ノ( º _ ºノ)", rest.trim()).trim().to_string();
        } else if let Some(rest) = out.strip_prefix("/me ") {
            out = format!("_{}_", rest.trim());
        } else if let Some(rest) = out.strip_prefix("/spoiler ") {
            out = format!("||{}||", rest.trim());
        }
        out
    }

    pub fn send_composer(&mut self) {
        let Some(ui) = self.ui() else { return };
        let Some(cid) = self.channel else { return };
        let raw = ui.get_composer_text().to_string();
        let text = raw.trim_end().to_string();
        if let Some(mid) = self.editing.take() {
            ui.set_editing(false);
            ui.set_composer_text(SharedString::new());
            let content = self.prepare_outgoing(text.trim());
            if content.is_empty() {
                self.ask_delete(cid, mid);
                return;
            }
            if let Some(m) = self.s.messages.get_mut(&cid).and_then(|l| l.msgs.iter_mut().find(|m| m.id == mid)) {
                if m.content == content {
                    return;
                }
                m.content = content.clone();
                m.edited_timestamp = Some(chrono::Utc::now().to_rfc3339());
            }
            self.update_row(mid);
            self.send(Cmd::Edit { channel: cid, msg: mid, content });
            return;
        }
        if text.trim().is_empty() && self.files.is_empty() {
            return;
        }
        let content = self.prepare_outgoing(text.trim());
        // divide mensagens longas (limite de 2000 caracteres)
        let mut chunks = split_message(&content, 2000);
        if chunks.is_empty() {
            chunks.push(String::new());
        }
        let files = std::mem::take(&mut self.files);
        let reply = self.reply_to.take();
        for (i, chunk) in chunks.into_iter().enumerate() {
            let f = if i == 0 { files.clone() } else { Vec::new() };
            self.send_raw(cid, chunk, if i == 0 { reply } else { None }, f);
        }
        self.m.files.set_vec(Vec::new());
        self.mention_map.clear();
        self.m.suggestions.set_vec(Vec::new());
        ui.set_reply_name(SharedString::new());
        ui.set_composer_text(SharedString::new());
        self.last_typing = None;
    }

    fn send_raw(&mut self, cid: Id, content: String, reply: Option<Id>, files: Vec<PathBuf>) {
        let now = chrono::Utc::now();
        let nonce_id = ((now.timestamp_millis() - 1_420_070_400_000) as u64) << 22 | (rand::random::<u64>() & 0x3fffff);
        let nonce = nonce_id.to_string();
        let mut local = Message {
            id: nonce_id,
            channel_id: cid,
            guild_id: self.guild,
            author: self.s.me.clone(),
            content: content.clone(),
            timestamp: now.to_rfc3339(),
            nonce: Some(serde_json::Value::String(nonce.clone())),
            local_pending: true,
            kind: if reply.is_some() { 19 } else { 0 },
            ..Default::default()
        };
        if let Some(r) = reply {
            local.message_reference = Some(MessageReference { message_id: Some(r), channel_id: Some(cid), guild_id: self.guild, kind: 0 });
            local.referenced_message = self.s.messages.get(&cid).and_then(|l| l.msgs.iter().find(|m| m.id == r)).cloned().map(Box::new);
        }
        for f in &files {
            local.attachments.push(Attachment {
                filename: f.file_name().map(|n| n.to_string_lossy().to_string()).unwrap_or_default(),
                size: std::fs::metadata(f).map(|m| m.len()).unwrap_or(0),
                ..Default::default()
            });
        }
        let l = self.s.messages.entry(cid).or_default();
        if l.loaded && !l.detached {
            l.msgs.push(local);
            self.append_message_row(nonce_id);
        }
        self.scroll_bottom_soon();
        let ping = self.reply_ping;
        self.send(Cmd::Send { channel: cid, content, nonce, reply_to: reply, ping_reply: ping, files, sticker: None });
    }

    fn on_send_result(&mut self, cid: Id, nonce: String, result: Result<Message, String>) {
        if let Ok(m) = &result {
            if let Some(c) = self.s.channels.get_mut(&cid) {
                c.last_message_id = Some(m.id);
            }
            self.s.ack(cid, m.id);
        }
        let Some(list) = self.s.messages.get_mut(&cid) else { return };
        let pos = list.msgs.iter().position(|m| m.local_pending && m.nonce_str().as_deref() == Some(nonce.as_str()));
        match result {
            Ok(m) => {
                if let Some(pos) = pos {
                    if list.msgs.iter().any(|x| x.id == m.id) {
                        list.msgs.remove(pos);
                        if self.channel == Some(cid) {
                            self.render_messages(false);
                        }
                    } else {
                        list.msgs[pos] = m;
                        if self.channel == Some(cid) {
                            self.update_row_at(pos);
                        }
                    }
                }
            }
            Err(e) => {
                if let Some(pos) = pos {
                    list.msgs[pos].local_pending = false;
                    list.msgs[pos].local_failed = true;
                    if self.channel == Some(cid) {
                        self.update_row_at(pos);
                    }
                }
                self.toast(format!("Não foi possível enviar: {e}"));
            }
        }
    }

    pub fn retry(&mut self, mid: Id) {
        let Some(cid) = self.channel else { return };
        let Some(list) = self.s.messages.get_mut(&cid) else { return };
        let Some(pos) = list.msgs.iter().position(|m| m.id == mid && m.local_failed) else { return };
        let m = list.msgs.remove(pos);
        self.render_messages(false);
        let reply = m.message_reference.and_then(|r| r.message_id);
        self.send_raw(cid, m.content, reply, Vec::new());
    }

    pub fn start_edit_last(&mut self) -> bool {
        let Some(cid) = self.channel else { return false };
        let me = self.s.me.id;
        let Some(m) = self
            .s
            .messages
            .get(&cid)
            .and_then(|l| l.msgs.iter().rev().find(|m| m.author.id == me && !m.local_pending && !m.local_failed))
            .map(|m| m.id)
        else {
            return false;
        };
        self.start_edit(m);
        true
    }

    pub fn start_edit(&mut self, mid: Id) {
        let Some(cid) = self.channel else { return };
        let Some(content) = self.s.messages.get(&cid).and_then(|l| l.msgs.iter().find(|m| m.id == mid)).map(|m| m.content.clone()) else { return };
        self.editing = Some(mid);
        self.reply_to = None;
        if let Some(ui) = self.ui() {
            ui.set_editing(true);
            ui.set_reply_name(SharedString::new());
            ui.set_composer_text(ss(&content));
            ui.invoke_focus_composer();
            ui.invoke_composer_cursor_end();
        }
    }

    pub fn start_reply(&mut self, mid: Id) {
        let Some(cid) = self.channel else { return };
        let Some(m) = self.s.messages.get(&cid).and_then(|l| l.msgs.iter().find(|m| m.id == mid)).cloned() else { return };
        self.reply_to = Some(mid);
        self.editing = None;
        self.reply_ping = m.author.id != self.s.me.id;
        if let Some(ui) = self.ui() {
            ui.set_editing(false);
            ui.set_reply_ping(self.reply_ping);
            ui.set_reply_name(ss(self.s.display_name(self.guild, m.author.id)));
            ui.invoke_focus_composer();
        }
    }

    pub fn cancel_composer(&mut self) {
        let Some(ui) = self.ui() else { return };
        if self.m.suggestions.row_count() > 0 {
            self.m.suggestions.set_vec(Vec::new());
            return;
        }
        if self.editing.take().is_some() {
            ui.set_editing(false);
            ui.set_composer_text(SharedString::new());
            return;
        }
        if self.reply_to.take().is_some() {
            ui.set_reply_name(SharedString::new());
            return;
        }
        if !self.files.is_empty() {
            self.files.clear();
            self.m.files.set_vec(Vec::new());
            return;
        }
        // Esc sem nada para cancelar: marca o canal como lido
        self.ack_current();
    }

    pub fn composer_edited(&mut self, text: String) {
        // indicador de digitação (no máximo a cada 8s)
        if self.cfg.send_typing && !text.is_empty() && self.editing.is_none() {
            let due = self.last_typing.map(|t| t.elapsed() > Duration::from_secs(8)).unwrap_or(true);
            if due {
                if let Some(c) = self.channel {
                    self.send(Cmd::Typing(c));
                    self.last_typing = Some(Instant::now());
                }
            }
        }
        self.update_suggestions(&text);
    }

    fn update_suggestions(&mut self, text: &str) {
        let token = text.rsplit(|c: char| c.is_whitespace()).next().unwrap_or("");
        let mut out: Vec<SuggestionItem> = Vec::new();
        let first = token.chars().next().unwrap_or(' ');
        let q = token.get(first.len_utf8()..).unwrap_or("").to_lowercase();
        let s = &self.s;
        let gid = self.guild;
        match first {
            '@' => {
                let mut seen = HashSet::new();
                let mut candidates: Vec<Id> = Vec::new();
                // autores recentes primeiro
                if let Some(l) = self.channel.and_then(|c| s.messages.get(&c)) {
                    for m in l.msgs.iter().rev() {
                        if seen.insert(m.author.id) {
                            candidates.push(m.author.id);
                        }
                    }
                }
                if let Some(c) = self.channel.and_then(|c| s.channels.get(&c)) {
                    for u in &c.recipient_ids {
                        if seen.insert(*u) {
                            candidates.push(*u);
                        }
                    }
                }
                if let Some(g) = gid {
                    for (gg, u) in s.members.keys() {
                        if *gg == g && seen.insert(*u) {
                            candidates.push(*u);
                        }
                    }
                }
                for uid in candidates {
                    if uid == s.me.id {
                        continue;
                    }
                    let name = s.display_name(gid, uid);
                    let uname = s.users.get(&uid).map(|u| u.username.clone()).unwrap_or_default();
                    if q.is_empty() || name.to_lowercase().contains(&q) || uname.to_lowercase().starts_with(&q) {
                        out.push(SuggestionItem {
                            label: ss(&name),
                            detail: ss(&uname),
                            insert: ss(format!("@{uname}")),
                            img: ss(s.avatar(gid, uid, 48)),
                            glyph: ss("u"),
                        });
                    }
                    if out.len() >= 8 {
                        break;
                    }
                }
                if let Some(g) = gid.and_then(|g| s.guilds.get(&g)) {
                    for r in g.roles.values() {
                        if out.len() >= 8 {
                            break;
                        }
                        if r.id != g.id && r.name.to_lowercase().starts_with(&q) && !q.is_empty() {
                            out.push(SuggestionItem { label: ss(format!("@{}", r.name)), detail: ss("cargo"), insert: ss(format!("@{}", r.name)), glyph: ss("@"), ..Default::default() });
                        }
                    }
                    for (w, d) in [("everyone", "Notifica todos"), ("here", "Notifica quem está online")] {
                        if w.starts_with(&q) && out.len() < 8 {
                            out.push(SuggestionItem { label: ss(format!("@{w}")), detail: ss(d), insert: ss(format!("@{w}")), glyph: ss("@"), ..Default::default() });
                        }
                    }
                }
            }
            '#' if gid.is_some() => {
                if let Some(g) = gid.and_then(|g| s.guilds.get(&g)) {
                    for cid in &g.channels {
                        let Some(c) = s.channels.get(cid) else { continue };
                        if c.kind == 4 || !s.can_view(c) {
                            continue;
                        }
                        let name = c.name.clone().unwrap_or_default();
                        if name.to_lowercase().contains(&q) {
                            out.push(SuggestionItem { label: ss(&name), detail: ss(if c.is_voice() { "voz" } else { "" }), insert: ss(format!("#{name}")), glyph: ss("#"), ..Default::default() });
                        }
                        if out.len() >= 8 {
                            break;
                        }
                    }
                }
            }
            ':' if q.len() >= 2 && !q.contains(':') => {
                if let Some(g) = gid.and_then(|g| s.guilds.get(&g)) {
                    for e in &g.emojis {
                        let n = e.name.clone().unwrap_or_default();
                        if n.to_lowercase().contains(&q) && e.available {
                            out.push(SuggestionItem { label: ss(format!(":{n}:")), detail: ss(&g.name), insert: ss(format!(":{n}:")), img: ss(e.url(48).unwrap_or_default()), glyph: ss("e") });
                        }
                        if out.len() >= 4 {
                            break;
                        }
                    }
                }
                for (n, e) in crate::emoji::search(&q, 8 - out.len().min(8)) {
                    out.push(SuggestionItem { label: ss(format!(":{n}:")), detail: SharedString::new(), insert: ss(e), glyph: ss(e), ..Default::default() });
                }
            }
            _ => {}
        }
        self.suggestion_kind = first;
        let changed = out.len() != self.m.suggestions.row_count();
        self.m.suggestions.set_vec(out);
        if changed {
            if let Some(ui) = self.ui() {
                ui.set_suggestion_index(0);
            }
        }
    }

    pub fn accept_suggestion(&mut self, i: usize) {
        let Some(s) = self.m.suggestions.row_data(i) else { return };
        let Some(ui) = self.ui() else { return };
        let text = ui.get_composer_text().to_string();
        let cut = text.rfind(|c: char| c.is_whitespace()).map(|p| p + 1).unwrap_or(0);
        let insert = s.insert.to_string();
        // registra a conversão para o formato do Discord no envio
        match self.suggestion_kind {
            '@' => {
                let label = s.label.to_string();
                let gid = self.guild;
                let raw = if insert == "@everyone" || insert == "@here" {
                    insert.clone()
                } else if let Some(r) = gid.and_then(|g| self.s.guilds.get(&g)).and_then(|g| g.roles.values().find(|r| format!("@{}", r.name) == label)) {
                    format!("<@&{}>", r.id)
                } else {
                    let uname = s.detail.to_string();
                    let uid = self.s.users.values().find(|u| u.username == uname).map(|u| u.id).unwrap_or(0);
                    format!("<@{uid}>")
                };
                self.mention_map.push((insert.clone(), raw));
            }
            '#' => {
                let name = insert.trim_start_matches('#').to_string();
                if let Some(c) = self.guild.and_then(|g| self.s.guilds.get(&g)).and_then(|g| {
                    g.channels.iter().filter_map(|c| self.s.channels.get(c)).find(|c| c.name.as_deref() == Some(&name))
                }) {
                    self.mention_map.push((insert.clone(), format!("<#{}>", c.id)));
                }
            }
            _ => {}
        }
        let new_text = format!("{}{} ", &text[..cut], insert);
        ui.set_composer_text(ss(new_text));
        ui.invoke_composer_cursor_end();
        self.m.suggestions.set_vec(Vec::new());
    }

    pub fn attach(&mut self) {
        #[cfg(all(feature = "file-dialog", not(target_os = "android")))]
        {
            let pick = || rfd::FileDialog::new().set_title("Anexar arquivos").pick_files().unwrap_or_default();
            #[cfg(target_os = "macos")]
            {
                let files = pick();
                self.add_files(files);
            }
            #[cfg(not(target_os = "macos"))]
            {
                std::thread::spawn(move || {
                    let files = pick();
                    let _ = slint::invoke_from_event_loop(move || with_app(move |a| a.add_files(files)));
                });
            }
        }
        #[cfg(any(not(feature = "file-dialog"), target_os = "android"))]
        self.toast("Anexar arquivos ainda não é suportado nesta versão");
    }

    pub fn add_files(&mut self, files: Vec<PathBuf>) {
        for f in files {
            if self.files.len() >= 10 {
                self.toast("Máximo de 10 anexos por mensagem");
                break;
            }
            let size = std::fs::metadata(&f).map(|m| m.len()).unwrap_or(0);
            if size > 10 * 1024 * 1024 && self.s.me.premium_type.unwrap_or(0) == 0 {
                self.toast(format!("{} passa de 10 MB (limite sem Nitro)", f.display()));
                continue;
            }
            self.m.files.push(ss(f.file_name().map(|n| n.to_string_lossy().to_string()).unwrap_or_default()));
            self.files.push(f);
        }
        if let Some(ui) = self.ui() {
            ui.invoke_focus_composer();
        }
    }

    pub fn remove_file(&mut self, i: usize) {
        if i < self.files.len() {
            self.files.remove(i);
            self.m.files.remove(i);
        }
    }

    // ================================================================== reações e emojis

    pub fn toggle_reaction(&mut self, mid: Id, key: String) {
        let Some(cid) = self.channel else { return };
        let Some(m) = self.s.messages.get_mut(&cid).and_then(|l| l.msgs.iter_mut().find(|m| m.id == mid)) else { return };
        let add = match m.reactions.iter_mut().position(|r| r.emoji.api_name() == key) {
            Some(i) => {
                let r = &mut m.reactions[i];
                let add = !r.me;
                r.me = add;
                if add {
                    r.count += 1;
                } else {
                    r.count = r.count.saturating_sub(1);
                    if r.count == 0 {
                        m.reactions.remove(i);
                    }
                }
                add
            }
            None => {
                let (name, id) = match key.rsplit_once(':') {
                    Some((n, id)) if id.parse::<Id>().is_ok() => (n.to_string(), id.parse().ok()),
                    _ => (key.clone(), None),
                };
                m.reactions.push(Reaction { count: 1, me: true, me_burst: false, emoji: Emoji { id, name: Some(name), animated: false, available: true } });
                true
            }
        };
        self.update_row(mid);
        self.send(Cmd::React { channel: cid, msg: mid, emoji: key, add });
    }

    pub fn open_emoji_picker(&mut self, target: Option<Id>) {
        self.emoji_target = target;
        self.fill_emojis("");
        if let Some(ui) = self.ui() {
            ui.set_show_emoji(true);
        }
    }

    pub fn fill_emojis(&mut self, q: &str) {
        let q = q.trim().trim_matches(':').to_lowercase();
        let mut out: Vec<EmojiItem> = Vec::new();
        let nitro = self.s.me.premium_type.unwrap_or(0) > 0;
        let mut guilds: Vec<Id> = self.guild.into_iter().collect();
        if nitro {
            guilds.extend(self.s.guild_order.iter().copied().filter(|g| Some(*g) != self.guild));
        }
        if q.is_empty() {
            for r in self.cfg.recent_emojis.iter().take(16) {
                let (glyph, img) = match r.rsplit_once(':') {
                    Some((_, id)) if id.parse::<Id>().is_ok() => (String::new(), format!("https://cdn.discordapp.com/emojis/{id}.webp?size=48")),
                    _ => (r.clone(), String::new()),
                };
                out.push(EmojiItem { name: ss(r), glyph: ss(glyph), img: ss(img), key: ss(r) });
            }
        }
        'g: for g in guilds {
            let Some(gd) = self.s.guilds.get(&g) else { continue };
            for e in &gd.emojis {
                let n = e.name.clone().unwrap_or_default();
                if !e.available || (!q.is_empty() && !n.to_lowercase().contains(&q)) {
                    continue;
                }
                out.push(EmojiItem { name: ss(&n), glyph: SharedString::new(), img: ss(e.url(48).unwrap_or_default()), key: ss(e.api_name()) });
                if out.len() > 120 {
                    break 'g;
                }
            }
        }
        let limit = 240usize.saturating_sub(out.len());
        if q.is_empty() {
            let mut seen = HashSet::new();
            for (n, e, _) in crate::emoji::EMOJIS.iter() {
                if out.len() >= 240 + 16 {
                    break;
                }
                if seen.insert(*e) {
                    out.push(EmojiItem { name: ss(n), glyph: ss(e), img: SharedString::new(), key: ss(e) });
                }
            }
        } else {
            for (n, e) in crate::emoji::search(&q, limit) {
                out.push(EmojiItem { name: ss(n), glyph: ss(e), img: SharedString::new(), key: ss(e) });
            }
        }
        self.m.emojis.set_vec(out);
    }

    pub fn pick_emoji(&mut self, key: String) {
        self.cfg.recent_emojis.retain(|k| *k != key);
        self.cfg.recent_emojis.insert(0, key.clone());
        self.cfg.recent_emojis.truncate(24);
        let Some(ui) = self.ui() else { return };
        ui.set_show_emoji(false);
        match self.emoji_target.take() {
            Some(mid) => {
                // não remove se já reagiu: só adiciona
                let already = self
                    .channel
                    .and_then(|c| self.s.messages.get(&c))
                    .and_then(|l| l.msgs.iter().find(|m| m.id == mid))
                    .map(|m| m.reactions.iter().any(|r| r.me && r.emoji.api_name() == key))
                    .unwrap_or(false);
                if !already {
                    self.toggle_reaction(mid, key);
                }
            }
            None => {
                let insert = match key.rsplit_once(':') {
                    Some((name, id)) if id.parse::<Id>().is_ok() => format!(":{name}:"),
                    _ => key,
                };
                let mut t = ui.get_composer_text().to_string();
                if !t.is_empty() && !t.ends_with(' ') {
                    t.push(' ');
                }
                t.push_str(&insert);
                t.push(' ');
                ui.set_composer_text(ss(t));
                ui.invoke_focus_composer();
                ui.invoke_composer_cursor_end();
            }
        }
        self.cfg.save();
    }

    // ================================================================== perfil

    pub fn open_profile(&mut self, uid: Id) {
        if uid == 0 {
            return;
        }
        let gid = self.guild;
        let s = &self.s;
        let p = s.presences.get(&uid).cloned().unwrap_or_default();
        let user = s.users.get(&uid).cloned().unwrap_or_default();
        let roles: Vec<RoleChip> = gid
            .and_then(|g| Some((s.members.get(&(g, uid))?, s.guilds.get(&g)?)))
            .map(|(m, g)| {
                let mut rs: Vec<&Role> = m.roles.iter().filter_map(|r| g.roles.get(r)).collect();
                rs.sort_by_key(|r| std::cmp::Reverse(r.position));
                rs.into_iter()
                    .map(|r| RoleChip { name: ss(&r.name), color: if r.color() == 0 { self.muted } else { util::rgb(r.color()) } })
                    .collect()
            })
            .unwrap_or_default();
        let member_since = gid
            .and_then(|g| s.members.get(&(g, uid)))
            .and_then(|m| m.joined_at.as_deref())
            .and_then(util::parse_ts)
            .map(|d| util::short_date(&d))
            .unwrap_or_default();
        let is_me = uid == s.me.id;
        let data = ProfileData {
            id: ss(uid.to_string()),
            name: ss(s.display_name(gid, uid)),
            username: ss(user.tag()),
            avatar: ss(s.avatar(gid, uid, 128)),
            banner_color: user.accent_color.map(util::rgb).unwrap_or(self.accent),
            pronouns: SharedString::new(),
            bio: StyledText::default(),
            has_bio: false,
            status: if is_me { self.my_status_code() } else { p.status as i32 },
            activity: ss(if is_me { s.my_custom.clone() } else { p.activity }),
            since: ss(util::short_date(&util::from_ms(snowflake_ms(uid)))),
            member_since: ss(member_since),
            roles: ModelRc::new(VecModel::from(roles)),
            mutual: SharedString::new(),
            bot: user.bot,
            is_friend: s.relationships.get(&uid).map(|r| r.0 == 1).unwrap_or(false),
            is_me,
            loading: true,
        };
        if let Some(ui) = self.ui() {
            ui.set_profile(data);
            ui.set_show_profile(true);
        }
        self.send(Cmd::Profile { user: uid, guild: gid });
    }

    fn on_profile(&mut self, p: UserProfile) {
        let Some(ui) = self.ui() else { return };
        let mut d = ui.get_profile();
        if d.id != p.user.id.to_string() {
            return;
        }
        self.s.add_user(p.user.clone());
        let bio = p.user_profile.as_ref().and_then(|x| x.bio.clone()).or(p.user.bio.clone()).unwrap_or_default();
        let pronouns = p.user_profile.as_ref().and_then(|x| x.pronouns.clone()).unwrap_or_default();
        let gid = self.guild;
        d.loading = false;
        d.has_bio = !bio.is_empty();
        d.bio = if bio.is_empty() { StyledText::default() } else {
            let accent = crate::theme::hex(self.accent);
            let muted = crate::theme::hex(self.muted);
            let res = Res { s: &self.s, guild: gid };
            markdown::styled(&bio, &markdown::Opts { resolver: &res, msg_id: 0, revealed_spoilers: true, accent: &accent, muted: &muted })
        };
        d.pronouns = ss(pronouns);
        if let Some(c) = p.user_profile.as_ref().and_then(|x| x.accent_color).or(p.user.accent_color) {
            d.banner_color = util::rgb(c);
        }
        let mut mutual = Vec::new();
        if !p.mutual_guilds.is_empty() {
            mutual.push(format!("{} servidor{} em comum", p.mutual_guilds.len(), if p.mutual_guilds.len() == 1 { "" } else { "es" }));
        }
        if let Some(n) = p.mutual_friends_count.filter(|n| *n > 0) {
            mutual.push(format!("{n} amigo{} em comum", if n == 1 { "" } else { "s" }));
        }
        if !p.connected_accounts.is_empty() {
            let acc: Vec<String> = p.connected_accounts.iter().take(5).map(|c| format!("{}: {}", c.kind, c.name)).collect();
            mutual.push(acc.join(" • "));
        }
        d.mutual = ss(mutual.join("\n"));
        ui.set_profile(d);
    }

    // ================================================================== ações diversas

    pub fn ask_delete(&mut self, cid: Id, mid: Id) {
        self.confirm = Some(Confirm::DeleteMessage(cid, mid));
        if let Some(ui) = self.ui() {
            ui.set_confirm_title(ss("Excluir mensagem"));
            ui.set_confirm_text(ss("Tem certeza de que deseja excluir esta mensagem? Não é possível desfazer."));
            ui.set_confirm_button(ss("Excluir"));
            ui.set_show_confirm(true);
        }
    }

    pub fn delete_message(&mut self, mid: Id) {
        let Some(cid) = self.channel else { return };
        // falhas locais somem direto
        if let Some(list) = self.s.messages.get_mut(&cid) {
            if let Some(pos) = list.msgs.iter().position(|m| m.id == mid && (m.local_failed || m.local_pending)) {
                list.msgs.remove(pos);
                self.render_messages(false);
                return;
            }
        }
        self.ask_delete(cid, mid);
    }

    pub fn confirm_ok(&mut self) {
        match self.confirm.take() {
            Some(Confirm::DeleteMessage(c, m)) => self.send(Cmd::Delete { channel: c, msg: m }),
            Some(Confirm::LeaveGuild(g)) => self.send(Cmd::LeaveGuild(g)),
            Some(Confirm::RemoveFriend(u)) => self.send(Cmd::Relationship { user: u, action: RelAction::Remove }),
            Some(Confirm::CloseDm(c)) => {
                self.s.private_channels.retain(|x| *x != c);
                if self.channel == Some(c) {
                    self.select_home();
                } else {
                    self.refresh_channels();
                }
                self.send(Cmd::CloseDm(c));
            }
            None => {}
        }
    }

    pub fn ask_input(&mut self, kind: InputKind, title: &str, label: &str, desc: &str, value: &str, confirm: &str) {
        self.input = Some(kind);
        if let Some(ui) = self.ui() {
            ui.set_input_title(ss(title));
            ui.set_input_label(ss(label));
            ui.set_input_description(ss(desc));
            ui.set_input_value(ss(value));
            ui.set_input_confirm(ss(confirm));
            ui.set_show_input(true);
        }
    }

    pub fn input_ok(&mut self, v: String) {
        match self.input.take() {
            Some(InputKind::Nick(g)) => self.send(Cmd::SetNick { guild: g, nick: v.trim().to_string() }),
            Some(InputKind::Invite) => {
                if !v.trim().is_empty() {
                    self.send(Cmd::JoinInvite(v));
                }
            }
            Some(InputKind::CustomStatus) => {
                self.s.my_custom = v.trim().to_string();
                self.refresh_me();
                self.push_presence();
                self.send(Cmd::SetStatus { status: self.status_str().into(), custom: Some(v.trim().to_string()) });
            }
            None => {}
        }
    }

    pub fn status_str(&self) -> &'static str {
        match self.my_status_code() {
            1 => "online",
            2 => "idle",
            3 => "dnd",
            _ => "invisible",
        }
    }

    pub fn set_status(&mut self, code: i32) {
        self.s.my_status = match code {
            1 => "online",
            2 => "idle",
            3 => "dnd",
            _ => "invisible",
        }
        .into();
        self.refresh_me();
        self.push_presence();
        self.send(Cmd::SetStatus { status: self.status_str().into(), custom: None });
        self.mark(DIRTY_MEMBERS);
    }

    fn push_presence(&self) {
        let activities = if self.s.my_custom.is_empty() {
            serde_json::json!([])
        } else {
            serde_json::json!([{ "name": "Custom Status", "type": 4, "state": self.s.my_custom }])
        };
        self.send(Cmd::Gateway(serde_json::json!({
            "op": 3,
            "d": { "status": self.status_str(), "since": 0, "activities": activities, "afk": false }
        })));
    }

    pub fn guild_action(&mut self, id: &str, action: &str) {
        let gid = parse_id(id);
        let name = self.s.guilds.get(&gid).map(|g| g.name.clone()).unwrap_or_default();
        match action {
            "read" => self.mark_guild_read(gid),
            "mute" | "unmute" => {
                let mute = action == "mute";
                if mute {
                    self.s.muted_guilds.insert(gid);
                } else {
                    self.s.muted_guilds.remove(&gid);
                }
                self.send(Cmd::MuteGuild { guild: gid, mute });
                self.refresh_guilds();
            }
            "nick" => {
                let cur = self.s.members.get(&(gid, self.s.me.id)).and_then(|m| m.nick.clone()).unwrap_or_default();
                self.ask_input(InputKind::Nick(gid), "Alterar apelido", "Apelido", &format!("Seu apelido em {name}. Deixe vazio para remover."), &cur, "Salvar");
            }
            "copy-id" => self.copy(&gid.to_string()),
            "leave" => {
                self.confirm = Some(Confirm::LeaveGuild(gid));
                if let Some(ui) = self.ui() {
                    ui.set_confirm_title(ss(format!("Sair de {name}")));
                    ui.set_confirm_text(ss("Você não poderá voltar a menos que seja convidado novamente."));
                    ui.set_confirm_button(ss("Sair do servidor"));
                    ui.set_show_confirm(true);
                }
            }
            _ => {}
        }
    }

    pub fn channel_action(&mut self, id: &str, action: &str) {
        let cid = parse_id(id);
        let Some(c) = self.s.channels.get(&cid).cloned() else { return };
        match action {
            "read" => {
                if let Some(last) = c.last_message_id {
                    self.s.ack(cid, last);
                    self.send(Cmd::Ack { channel: cid, msg: last, manual: false });
                    self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
                }
            }
            "mute" | "unmute" => {
                let mute = action == "mute";
                if mute {
                    self.s.muted_channels.insert(cid);
                } else {
                    self.s.muted_channels.remove(&cid);
                }
                self.send(Cmd::MuteChannel { guild: c.guild_id, channel: cid, mute });
                self.mark(DIRTY_GUILDS | DIRTY_CHANNELS);
            }
            "copy-link" => {
                let g = c.guild_id.map(|g| g.to_string()).unwrap_or_else(|| "@me".into());
                self.copy(&format!("https://discord.com/channels/{g}/{cid}"));
            }
            "copy-id" => self.copy(&cid.to_string()),
            "close" => {
                self.confirm = Some(Confirm::CloseDm(cid));
                if let Some(ui) = self.ui() {
                    let name = self.s.channel_name(&c);
                    ui.set_confirm_title(ss(if c.kind == 3 { format!("Sair de {name}") } else { "Fechar conversa".into() }));
                    ui.set_confirm_text(ss(if c.kind == 3 { "Você sairá do grupo." } else { "A conversa some da lista, mas o histórico continua no Discord." }));
                    ui.set_confirm_button(ss(if c.kind == 3 { "Sair do grupo" } else { "Fechar" }));
                    ui.set_show_confirm(true);
                }
            }
            _ => {}
        }
    }

    pub fn copy(&mut self, text: &str) {
        if let Some(ui) = self.ui() {
            ui.invoke_copy_to_clipboard(ss(text));
        }
        self.toast("Copiado para a área de transferência");
    }

    pub fn open_url(&mut self, url: &str) {
        if url == "app:background" {
            crate::platform::move_to_back();
        } else if let Some(id) = url.strip_prefix("user:") {
            self.open_profile(parse_id(id));
        } else if let Some(id) = url.strip_prefix("channel:") {
            self.select_channel(parse_id(id));
        } else if let Some(id) = url.strip_prefix("spoiler:") {
            let mid = parse_id(id);
            if !self.revealed.insert(mid) {
                self.revealed.remove(&mid);
            }
            self.update_row(mid);
        } else if url == "nav:prev" {
            self.navigate(-1);
        } else if url == "nav:next" {
            self.navigate(1);
        } else if let Some(rest) = url
            .strip_prefix("https://discord.com/channels/")
            .or_else(|| url.strip_prefix("https://ptb.discord.com/channels/"))
            .or_else(|| url.strip_prefix("https://canary.discord.com/channels/"))
        {
            // link interno de mensagem/canal
            let parts: Vec<&str> = rest.split('/').collect();
            let cid = parts.get(1).map(|c| parse_id(c)).unwrap_or(0);
            let mid = parts.get(2).map(|m| parse_id(m)).unwrap_or(0);
            if self.s.channels.contains_key(&cid) {
                if mid != 0 {
                    self.jump(mid, cid);
                } else {
                    self.select_channel(cid);
                }
            } else {
                crate::platform::open_url(url);
            }
        } else if url.starts_with("https://discord.gg/") || url.starts_with("https://discord.com/invite/") {
            let code = url.rsplit('/').next().unwrap_or("").to_string();
            self.ask_input(InputKind::Invite, "Entrar no servidor", "Convite", "Confirme o convite para entrar no servidor.", &code, "Entrar");
        } else if url.starts_with("http://") || url.starts_with("https://") {
            crate::platform::open_url(url);
        }
    }

    // ================================================================== troca rápida (Ctrl+K)

    pub fn switcher_query(&mut self, q: &str) {
        let q = q.trim().to_lowercase();
        let s = &self.s;
        let mut items: Vec<(i32, SwitchItem, (i32, Id))> = Vec::new();
        for cid in &s.private_channels {
            let Some(c) = s.channels.get(cid) else { continue };
            let name = s.channel_name(c);
            if !q.is_empty() && !name.to_lowercase().contains(&q) {
                continue;
            }
            let unread = s.is_unread(c);
            let icon = if c.kind == 1 { s.avatar(None, c.recipient_ids.first().copied().unwrap_or(0), 48) } else { String::new() };
            items.push((if unread { 0 } else { 2 }, SwitchItem { id: ss(cid.to_string()), kind: 1, label: ss(name), detail: ss("Mensagem direta"), icon: ss(icon), unread }, (1, *cid)));
        }
        for gid in &s.guild_order {
            let Some(g) = s.guilds.get(gid) else { continue };
            if !q.is_empty() && g.name.to_lowercase().contains(&q) {
                items.push((1, SwitchItem {
                    id: ss(gid.to_string()),
                    kind: 2,
                    label: ss(&g.name),
                    detail: ss("Servidor"),
                    icon: ss(g.icon.as_ref().map(|h| format!("https://cdn.discordapp.com/icons/{gid}/{h}.webp?size=48")).unwrap_or_default()),
                    unread: false,
                }, (2, *gid)));
            }
            if q.is_empty() {
                continue;
            }
            for cid in &g.channels {
                let Some(c) = s.channels.get(cid) else { continue };
                if c.kind == 4 || c.is_voice() || !c.name.as_deref().unwrap_or("").to_lowercase().contains(&q) || !s.can_view(c) {
                    continue;
                }
                let unread = s.is_unread(c);
                items.push((if unread { 1 } else { 3 }, SwitchItem {
                    id: ss(cid.to_string()),
                    kind: 0,
                    label: ss(c.name.clone().unwrap_or_default()),
                    detail: ss(&g.name),
                    icon: SharedString::new(),
                    unread,
                }, (0, *cid)));
                if items.len() > 200 {
                    break;
                }
            }
        }
        items.sort_by_key(|i| i.0);
        items.truncate(40);
        self.switch_targets = items.iter().map(|i| i.2).collect();
        self.m.switch.set_vec(items.into_iter().map(|i| i.1).collect::<Vec<_>>());
    }

    pub fn switcher_choose(&mut self, i: usize) {
        let Some((kind, id)) = self.switch_targets.get(i).copied() else { return };
        match kind {
            2 => self.select_guild(id),
            _ => self.select_channel(id),
        }
    }
}

/// Atualiza um VecModel só nas linhas que mudaram (evita perder a rolagem).
fn sync_model<T: Clone + PartialEq + 'static>(model: &VecModel<T>, items: Vec<T>) {
    let old = model.row_count();
    if old == 0 || items.len().abs_diff(old) > 40 {
        model.set_vec(items);
        return;
    }
    for (i, it) in items.iter().enumerate() {
        if i < old {
            if model.row_data(i).as_ref() != Some(it) {
                model.set_row_data(i, it.clone());
            }
        } else {
            model.push(it.clone());
        }
    }
    for i in (items.len()..old).rev() {
        model.remove(i);
    }
}

fn split_message(text: &str, max: usize) -> Vec<String> {
    if text.chars().count() <= max {
        return if text.is_empty() { Vec::new() } else { vec![text.to_string()] };
    }
    let mut out = Vec::new();
    let mut cur = String::new();
    for line in text.split_inclusive('\n') {
        if cur.chars().count() + line.chars().count() > max {
            if !cur.is_empty() {
                out.push(std::mem::take(&mut cur));
            }
            let mut l = line.to_string();
            while l.chars().count() > max {
                let cut: String = l.chars().take(max).collect();
                l = l.chars().skip(max).collect();
                out.push(cut);
            }
            cur = l;
        } else {
            cur.push_str(line);
        }
    }
    if !cur.trim().is_empty() {
        out.push(cur);
    }
    out
}
