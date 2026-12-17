//! Estado do cliente (vive na thread da UI). Aplica os eventos do gateway e calcula
//! permissões, nomes, cores e não-lidas.

use std::collections::{HashMap, HashSet};
use std::time::Instant;

use crate::discord::gateway::GwEvent;
use crate::discord::types::*;
use crate::markdown::Resolver;

pub const VIEW_CHANNEL: u64 = 1 << 10;
pub const SEND_MESSAGES: u64 = 1 << 11;
pub const MANAGE_MESSAGES: u64 = 1 << 13;
pub const ATTACH_FILES: u64 = 1 << 15;
pub const READ_HISTORY: u64 = 1 << 16;
pub const MENTION_EVERYONE: u64 = 1 << 17;
pub const ADD_REACTIONS: u64 = 1 << 6;
pub const ADMINISTRATOR: u64 = 1 << 3;
pub const CONNECT: u64 = 1 << 20;
pub const SEND_IN_THREADS: u64 = 1 << 38;
pub const ALL: u64 = u64::MAX;

#[derive(Default)]
pub struct GuildData {
    pub id: Id,
    pub name: String,
    pub icon: Option<String>,
    pub owner_id: Option<Id>,
    pub roles: HashMap<Id, Role>,
    pub channels: Vec<Id>,
    pub emojis: Vec<Emoji>,
    pub member_count: u32,
    pub online_count: u32,
    pub description: Option<String>,
    pub voice: HashMap<Id, VoiceState>, // user -> estado
    pub member_list: Vec<Option<MlEntry>>,
    pub member_list_groups: Vec<MemberListGroup>,
    pub member_list_channel: Option<Id>,
    pub unavailable: bool,
}

#[derive(Clone)]
pub enum MlEntry {
    Group(String, u32),
    Member(Id),
}

#[derive(Default)]
pub struct ChannelMessages {
    pub msgs: Vec<Message>,
    pub loaded: bool,
    pub has_more: bool,
    pub loading: bool,
    /// carregado a partir de um "pulo" (around) — não é o fim do canal
    pub detached: bool,
}

#[derive(Clone, Default)]
pub struct PresenceData {
    pub status: u8, // 0 offline, 1 online, 2 idle, 3 dnd
    pub activity: String,
}

pub fn status_code(s: &str) -> u8 {
    match s {
        "online" => 1,
        "idle" => 2,
        "dnd" => 3,
        _ => 0,
    }
}

#[derive(Default)]
pub struct Store {
    pub me: User,
    pub users: HashMap<Id, User>,
    pub guilds: HashMap<Id, GuildData>,
    pub guild_order: Vec<Id>,
    pub folders: Vec<GuildFolder>,
    pub channels: HashMap<Id, Channel>,
    pub private_channels: Vec<Id>,
    pub members: HashMap<(Id, Id), Member>,
    pub my_roles: HashMap<Id, Vec<Id>>,
    pub messages: HashMap<Id, ChannelMessages>,
    pub read: HashMap<Id, (Option<Id>, u32)>,
    pub presences: HashMap<Id, PresenceData>,
    pub relationships: HashMap<Id, (u8, Option<String>)>,
    pub typing: HashMap<Id, Vec<(Id, Instant)>>,
    pub muted_guilds: HashSet<Id>,
    pub muted_channels: HashSet<Id>,
    pub suppress_everyone: HashSet<Id>,
    pub my_status: String,
    pub my_custom: String,
    pub forum_threads: HashMap<Id, Vec<Id>>,
}

impl Store {
    pub fn add_user(&mut self, u: User) {
        if u.id == 0 {
            return;
        }
        match self.users.get_mut(&u.id) {
            Some(old) => {
                old.username = u.username;
                if u.global_name.is_some() {
                    old.global_name = u.global_name;
                }
                old.avatar = u.avatar;
                old.discriminator = u.discriminator;
                old.bot = u.bot;
            }
            None => {
                self.users.insert(u.id, u);
            }
        }
    }

    fn add_member(&mut self, gid: Id, mut m: Member) {
        let uid = m.uid();
        if uid == 0 {
            return;
        }
        if let Some(u) = m.user.take() {
            self.add_user(u);
        }
        if let Some(p) = m.presence.take() {
            self.set_presence(&p);
        }
        if uid == self.me.id {
            self.my_roles.insert(gid, m.roles.clone());
        }
        self.members.insert((gid, uid), m);
    }

    fn set_presence(&mut self, p: &Presence) {
        let uid = p.uid();
        if uid == 0 {
            return;
        }
        let activity = p
            .activities
            .iter()
            .find(|a| a.kind == 4)
            .or_else(|| p.activities.first())
            .map(|a| a.describe())
            .unwrap_or_default();
        self.presences.insert(uid, PresenceData { status: status_code(&p.status), activity });
    }

    fn add_guild(&mut self, mut g: Guild) {
        g.normalize();
        let id = g.id;
        if g.unavailable && g.name.is_none() {
            self.guilds.entry(id).or_default().unavailable = true;
            return;
        }
        let mut gd = self.guilds.remove(&id).unwrap_or_default();
        gd.id = id;
        gd.unavailable = false;
        if let Some(n) = g.name {
            gd.name = n;
        }
        if g.icon.is_some() || gd.icon.is_none() {
            gd.icon = g.icon;
        }
        gd.owner_id = g.owner_id.or(gd.owner_id);
        gd.description = g.description;
        if !g.roles.is_empty() {
            gd.roles = g.roles.into_iter().map(|r| (r.id, r)).collect();
        }
        if !g.emojis.is_empty() {
            gd.emojis = g.emojis;
        }
        if let Some(c) = g.member_count {
            gd.member_count = c;
        }
        if !g.channels.is_empty() {
            gd.channels.clear();
            for c in g.channels {
                gd.channels.push(c.id);
                self.channels.insert(c.id, c);
            }
        }
        for t in g.threads {
            if !gd.channels.contains(&t.id) {
                gd.channels.push(t.id);
            }
            self.channels.insert(t.id, t);
        }
        for vs in g.voice_states {
            if vs.channel_id.is_some() {
                gd.voice.insert(vs.user_id, vs);
            }
        }
        self.guilds.insert(id, gd);
        for m in g.members {
            self.add_member(id, m);
        }
        for p in &g.presences {
            self.set_presence(p);
        }
        if !self.guild_order.contains(&id) {
            self.guild_order.push(id);
        }
    }

    pub fn apply_ready(&mut self, r: Ready) {
        *self = Store::default();
        self.me = r.user.clone();
        self.add_user(r.user);
        for u in r.users {
            self.add_user(u);
        }
        let guild_ids: Vec<Id> = r.guilds.iter().map(|g| g.id).collect();
        for g in r.guilds {
            self.add_guild(g);
        }
        for (i, list) in r.merged_members.into_iter().enumerate() {
            if let Some(&gid) = guild_ids.get(i) {
                for m in list {
                    self.add_member(gid, m);
                }
            }
        }
        for mut c in r.private_channels {
            for u in std::mem::take(&mut c.recipients) {
                c.recipient_ids.push(u.id);
                self.add_user(u);
            }
            self.private_channels.push(c.id);
            self.channels.insert(c.id, c);
        }
        for rel in r.relationships {
            let uid = rel.user.as_ref().map(|u| u.id).or(rel.user_id).unwrap_or(rel.id);
            if let Some(u) = rel.user {
                self.add_user(u);
            }
            self.relationships.insert(uid, (rel.kind, rel.nickname));
        }
        for e in r.read_state.into_vec() {
            if e.read_state_type == 0 {
                self.read.insert(e.id, (e.last_message_id, e.mention_count));
            }
        }
        for s in r.user_guild_settings.into_vec() {
            self.apply_guild_settings(s);
        }
        if let Some(us) = r.user_settings {
            self.apply_user_settings(us);
        }
        for p in &r.presences {
            self.set_presence(p);
        }
        // ordem dos servidores: pastas > posições > ordem do READY
        if !self.folders.is_empty() {
            let mut order: Vec<Id> = self.folders.iter().flat_map(|f| f.guild_ids.clone()).collect();
            for g in &self.guild_order {
                if !order.contains(g) {
                    order.insert(0, *g);
                }
            }
            self.guild_order = order.into_iter().filter(|g| self.guilds.contains_key(g)).collect();
        }
    }

    pub fn apply_user_settings(&mut self, us: UserSettings) {
        if let Some(s) = us.status {
            self.my_status = s;
        }
        if let Some(cs) = us.custom_status {
            let text = cs.text.unwrap_or_default();
            self.my_custom = match cs.emoji_name {
                Some(e) if !e.is_empty() => format!("{e} {text}").trim().to_string(),
                _ => text,
            };
        }
        if !us.guild_folders.is_empty() {
            self.folders = us.guild_folders;
        }
    }

    fn apply_guild_settings(&mut self, s: UserGuildSettings) {
        let gid = s.guild_id.unwrap_or(0);
        if s.muted {
            self.muted_guilds.insert(gid);
        } else {
            self.muted_guilds.remove(&gid);
        }
        if s.suppress_everyone {
            self.suppress_everyone.insert(gid);
        }
        for o in s.channel_overrides {
            if o.muted {
                self.muted_channels.insert(o.channel_id);
            } else {
                self.muted_channels.remove(&o.channel_id);
            }
        }
    }

    pub fn display_name(&self, gid: Option<Id>, uid: Id) -> String {
        if let Some(g) = gid {
            if let Some(n) = self.members.get(&(g, uid)).and_then(|m| m.nick.clone()) {
                return n;
            }
        }
        if let Some((_, Some(nick))) = self.relationships.get(&uid) {
            if !nick.is_empty() {
                return nick.clone();
            }
        }
        self.users.get(&uid).map(|u| u.display_name().to_string()).unwrap_or_else(|| "Usuário desconhecido".into())
    }

    pub fn member_color(&self, gid: Option<Id>, uid: Id) -> u32 {
        let Some(g) = gid else { return 0 };
        let (Some(m), Some(gd)) = (self.members.get(&(g, uid)), self.guilds.get(&g)) else { return 0 };
        m.roles
            .iter()
            .filter_map(|r| gd.roles.get(r))
            .filter(|r| r.color() != 0)
            .max_by_key(|r| r.position)
            .map(|r| r.color())
            .unwrap_or(0)
    }

    pub fn avatar(&self, gid: Option<Id>, uid: Id, size: u32) -> String {
        if let Some(g) = gid {
            if let Some(h) = self.members.get(&(g, uid)).and_then(|m| m.avatar.clone()) {
                return format!("https://cdn.discordapp.com/guilds/{g}/users/{uid}/avatars/{h}.webp?size={size}");
            }
        }
        match self.users.get(&uid) {
            Some(u) => u.avatar_url(size),
            None => format!("https://cdn.discordapp.com/embed/avatars/{}.png", (uid >> 22) % 6),
        }
    }

    pub fn channel_name(&self, c: &Channel) -> String {
        if c.is_private() {
            if let Some(n) = c.name.as_ref().filter(|n| !n.is_empty()) {
                return n.clone();
            }
            let names: Vec<String> = c.recipient_ids.iter().map(|u| self.display_name(None, *u)).collect();
            if names.is_empty() {
                return "Grupo sem nome".into();
            }
            return names.join(", ");
        }
        c.name.clone().unwrap_or_default()
    }

    /// Permissões efetivas do usuário atual no canal.
    pub fn permissions(&self, channel: &Channel) -> u64 {
        let Some(gid) = channel.guild_id else { return ALL };
        let Some(g) = self.guilds.get(&gid) else { return ALL };
        if g.owner_id == Some(self.me.id) {
            return ALL;
        }
        let my_roles = self.my_roles.get(&gid).cloned().unwrap_or_default();
        let mut perms = g.roles.get(&gid).map(|r| r.permissions).unwrap_or(0);
        for r in &my_roles {
            if let Some(role) = g.roles.get(r) {
                perms |= role.permissions;
            }
        }
        if perms & ADMINISTRATOR != 0 {
            return ALL;
        }
        // threads herdam do canal pai
        let target = if channel.is_thread() {
            channel.parent_id.and_then(|p| self.channels.get(&p)).unwrap_or(channel)
        } else {
            channel
        };
        let ow = &target.permission_overwrites;
        if let Some(o) = ow.iter().find(|o| o.id == gid) {
            perms &= !o.deny;
            perms |= o.allow;
        }
        let (mut allow, mut deny) = (0u64, 0u64);
        for o in ow.iter().filter(|o| !o.is_member() && my_roles.contains(&o.id)) {
            allow |= o.allow;
            deny |= o.deny;
        }
        perms &= !deny;
        perms |= allow;
        if let Some(o) = ow.iter().find(|o| o.is_member() && o.id == self.me.id) {
            perms &= !o.deny;
            perms |= o.allow;
        }
        perms
    }

    pub fn can_view(&self, c: &Channel) -> bool {
        self.permissions(c) & VIEW_CHANNEL != 0
    }

    pub fn is_muted(&self, c: &Channel) -> bool {
        self.muted_channels.contains(&c.id)
            || c.parent_id.map(|p| self.muted_channels.contains(&p)).unwrap_or(false)
    }

    pub fn is_unread(&self, c: &Channel) -> bool {
        let Some(last) = c.last_message_id else { return false };
        match self.read.get(&c.id) {
            Some((Some(r), _)) => last > *r,
            Some((None, _)) => true,
            None => c.is_private(),
        }
    }

    pub fn mentions(&self, cid: Id) -> u32 {
        self.read.get(&cid).map(|r| r.1).unwrap_or(0)
    }

    pub fn guild_unread(&self, gid: Id) -> (bool, u32) {
        let Some(g) = self.guilds.get(&gid) else { return (false, 0) };
        let mut unread = false;
        let mut mentions = 0;
        for cid in &g.channels {
            let Some(c) = self.channels.get(cid) else { continue };
            if c.kind == 4 || c.kind == 15 || c.kind == 16 {
                continue;
            }
            let m = self.mentions(*cid);
            if m > 0 && self.can_view(c) {
                mentions += m;
            }
            if !unread && !self.is_muted(c) && self.is_unread(c) && !c.is_thread() && self.can_view(c) {
                unread = true;
            }
        }
        (unread, mentions)
    }

    pub fn mentions_me(&self, m: &Message) -> bool {
        if m.author.id == self.me.id {
            return false;
        }
        if m.mentions.iter().any(|u| u.id == self.me.id) {
            return true;
        }
        if let Some(g) = m.guild_id.or_else(|| self.channels.get(&m.channel_id).and_then(|c| c.guild_id)) {
            if m.mention_everyone && !self.suppress_everyone.contains(&g) {
                return true;
            }
            if let Some(roles) = self.my_roles.get(&g) {
                if m.mention_roles.iter().any(|r| roles.contains(r)) {
                    return true;
                }
            }
        }
        false
    }

    pub fn ack(&mut self, cid: Id, mid: Id) {
        let e = self.read.entry(cid).or_insert((None, 0));
        if e.0.map(|x| mid >= x).unwrap_or(true) {
            e.0 = Some(mid);
        }
        e.1 = 0;
    }

    pub fn typing_names(&mut self, cid: Id) -> Vec<String> {
        let now = Instant::now();
        let gid = self.channels.get(&cid).and_then(|c| c.guild_id);
        let Some(list) = self.typing.get_mut(&cid) else { return Vec::new() };
        list.retain(|(_, t)| now.duration_since(*t).as_secs() < 10);
        let ids: Vec<Id> = list.iter().map(|(u, _)| *u).collect();
        ids.into_iter().filter(|u| *u != self.me.id).map(|u| self.display_name(gid, u)).collect()
    }

    fn message_list(&mut self, cid: Id) -> Option<&mut ChannelMessages> {
        self.messages.get_mut(&cid)
    }

    /// Aplica um evento do gateway. Retorna o que mudou, para a UI decidir o que redesenhar.
    pub fn apply(&mut self, ev: GwEvent) -> Change {
        use GwEvent::*;
        match ev {
            Ready(r) => {
                self.apply_ready(*r);
                Change::All
            }
            ReadySupplemental(s) => {
                for p in &s.merged_presences.friends {
                    self.set_presence(p);
                }
                for list in &s.merged_presences.guilds {
                    for p in list {
                        self.set_presence(p);
                    }
                }
                for g in s.guilds {
                    if let Some(gd) = self.guilds.get_mut(&g.id) {
                        for vs in g.voice_states {
                            if vs.channel_id.is_some() {
                                gd.voice.insert(vs.user_id, vs);
                            }
                        }
                    }
                }
                Change::All
            }
            Resumed => Change::None,
            MessageCreate(m) => {
                let m = *m;
                let cid = m.channel_id;
                if let Some(mem) = m.member.clone() {
                    if let Some(g) = m.guild_id {
                        let mut mem = mem;
                        mem.user = Some(m.author.clone());
                        self.add_member(g, mem);
                    }
                } else {
                    self.add_user(m.author.clone());
                }
                for u in &m.mentions {
                    self.add_user(u.clone());
                }
                let mine = m.author.id == self.me.id;
                let mentioned = self.mentions_me(&m);
                if let Some(c) = self.channels.get_mut(&cid) {
                    c.last_message_id = Some(m.id);
                }
                if mine {
                    self.ack(cid, m.id);
                } else if mentioned || self.channels.get(&cid).map(|c| c.is_private()).unwrap_or(false) {
                    self.read.entry(cid).or_insert((None, 0)).1 += 1;
                }
                // typing termina quando a pessoa envia
                if let Some(t) = self.typing.get_mut(&cid) {
                    t.retain(|(u, _)| *u != m.author.id);
                }
                // DM nova vai para o topo
                if let Some(pos) = self.private_channels.iter().position(|c| *c == cid) {
                    let c = self.private_channels.remove(pos);
                    self.private_channels.insert(0, c);
                }
                let nonce = m.nonce_str();
                let id = m.id;
                if let Some(list) = self.message_list(cid) {
                    if list.loaded && !list.detached {
                        if let Some(n) = &nonce {
                            if let Some(pos) = list.msgs.iter().position(|x| x.local_pending && x.nonce_str().as_ref() == Some(n)) {
                                list.msgs[pos] = m;
                                return Change::MessageReplaced(cid, pos);
                            }
                        }
                        if list.msgs.iter().any(|x| x.id == id) {
                            return Change::None;
                        }
                        list.msgs.push(m);
                        trim_history(list);
                        return Change::MessageAdded(cid, id, mentioned);
                    }
                }
                Change::NewMessageElsewhere(cid, id, mentioned)
            }
            MessageUpdate(u) => {
                let cid = u.channel_id;
                let Some(list) = self.message_list(cid) else { return Change::None };
                let Some(m) = list.msgs.iter_mut().find(|m| m.id == u.id) else { return Change::None };
                if let Some(c) = u.content {
                    m.content = c;
                }
                if u.edited_timestamp.is_some() {
                    m.edited_timestamp = u.edited_timestamp;
                }
                if let Some(e) = u.embeds {
                    m.embeds = e;
                }
                if let Some(a) = u.attachments {
                    m.attachments = a;
                }
                if let Some(p) = u.pinned {
                    m.pinned = p;
                }
                if let Some(mn) = u.mentions {
                    m.mentions = mn;
                }
                if let Some(p) = u.poll {
                    m.poll = Some(p);
                }
                Change::MessageChanged(cid, u.id)
            }
            MessageDelete { id, channel_id } => {
                if let Some(list) = self.message_list(channel_id) {
                    if let Some(pos) = list.msgs.iter().position(|m| m.id == id) {
                        list.msgs.remove(pos);
                        return Change::MessageRemoved(channel_id, pos);
                    }
                }
                Change::None
            }
            MessageDeleteBulk { ids, channel_id } => {
                if let Some(list) = self.message_list(channel_id) {
                    list.msgs.retain(|m| !ids.contains(&m.id));
                    return Change::Channel(channel_id);
                }
                Change::None
            }
            ReactionAdd(r) => self.reaction(r, 1),
            ReactionRemove(r) => self.reaction(r, -1),
            ReactionRemoveEmoji(r) => {
                let Some(list) = self.message_list(r.channel_id) else { return Change::None };
                let Some(m) = list.msgs.iter_mut().find(|m| m.id == r.message_id) else { return Change::None };
                m.reactions.retain(|x| x.emoji.api_name() != r.emoji.api_name());
                Change::MessageChanged(r.channel_id, r.message_id)
            }
            ReactionRemoveAll { channel_id, message_id } => {
                let Some(list) = self.message_list(channel_id) else { return Change::None };
                let Some(m) = list.msgs.iter_mut().find(|m| m.id == message_id) else { return Change::None };
                m.reactions.clear();
                Change::MessageChanged(channel_id, message_id)
            }
            TypingStart(t) => {
                if let (Some(g), Some(mem)) = (t.guild_id, t.member.clone()) {
                    self.add_member(g, mem);
                }
                let list = self.typing.entry(t.channel_id).or_default();
                list.retain(|(u, _)| *u != t.user_id);
                list.push((t.user_id, Instant::now()));
                Change::Typing(t.channel_id)
            }
            PresenceUpdate(p) => {
                if let Some(u) = &p.user {
                    if let Some(user) = self.users.get_mut(&u.id) {
                        if let Some(n) = &u.username {
                            user.username = n.clone();
                        }
                        if u.avatar.is_some() {
                            user.avatar = u.avatar.clone();
                        }
                        if u.global_name.is_some() {
                            user.global_name = u.global_name.clone();
                        }
                    }
                }
                self.set_presence(&p);
                Change::Presence(p.uid())
            }
            GuildCreate(g) => {
                let id = g.id;
                self.add_guild(*g);
                Change::Guild(id)
            }
            GuildUpdate(g) => {
                let mut g = *g;
                g.normalize();
                if let Some(gd) = self.guilds.get_mut(&g.id) {
                    if let Some(n) = g.name {
                        gd.name = n;
                    }
                    gd.icon = g.icon;
                    if !g.roles.is_empty() {
                        gd.roles = g.roles.into_iter().map(|r| (r.id, r)).collect();
                    }
                    gd.owner_id = g.owner_id.or(gd.owner_id);
                }
                Change::Guild(g.id)
            }
            GuildDelete { id, unavailable } => {
                if unavailable {
                    if let Some(g) = self.guilds.get_mut(&id) {
                        g.unavailable = true;
                    }
                } else {
                    self.guilds.remove(&id);
                    self.guild_order.retain(|g| *g != id);
                }
                Change::GuildRemoved(id)
            }
            ChannelCreate(c) | ChannelUpdate(c) => {
                let mut c = *c;
                let id = c.id;
                for u in std::mem::take(&mut c.recipients) {
                    c.recipient_ids.push(u.id);
                    self.add_user(u);
                }
                if let Some(old) = self.channels.get(&id) {
                    if c.last_message_id.is_none() {
                        c.last_message_id = old.last_message_id;
                    }
                }
                if let Some(g) = c.guild_id {
                    if let Some(gd) = self.guilds.get_mut(&g) {
                        if !gd.channels.contains(&id) {
                            gd.channels.push(id);
                        }
                    }
                    if c.is_thread() {
                        if let Some(p) = c.parent_id {
                            let list = self.forum_threads.entry(p).or_default();
                            if !list.contains(&id) {
                                list.insert(0, id);
                            }
                        }
                    }
                } else if c.is_private() && !self.private_channels.contains(&id) {
                    self.private_channels.insert(0, id);
                }
                let gid = c.guild_id;
                self.channels.insert(id, c);
                Change::ChannelList(gid)
            }
            ChannelDelete(c) => {
                self.channels.remove(&c.id);
                self.private_channels.retain(|x| *x != c.id);
                if let Some(g) = c.guild_id.and_then(|g| self.guilds.get_mut(&g)) {
                    g.channels.retain(|x| *x != c.id);
                }
                Change::ChannelList(c.guild_id)
            }
            ThreadListSync { guild_id, threads } => {
                for mut t in threads {
                    t.guild_id = Some(guild_id);
                    if let Some(g) = self.guilds.get_mut(&guild_id) {
                        if !g.channels.contains(&t.id) {
                            g.channels.push(t.id);
                        }
                    }
                    self.channels.insert(t.id, t);
                }
                Change::ChannelList(Some(guild_id))
            }
            GuildMemberUpdate { guild_id, member } => {
                let uid = member.uid();
                self.add_member(guild_id, *member);
                Change::Member(guild_id, uid)
            }
            GuildMembersChunk { guild_id, members, presences } => {
                for m in members {
                    self.add_member(guild_id, m);
                }
                for p in &presences {
                    self.set_presence(p);
                }
                Change::Members(guild_id)
            }
            MemberListUpdate(u) => self.member_list_update(*u),
            RoleUpsert { guild_id, role } => {
                if let Some(g) = self.guilds.get_mut(&guild_id) {
                    g.roles.insert(role.id, role);
                }
                Change::ChannelList(Some(guild_id))
            }
            RoleDelete { guild_id, role_id } => {
                if let Some(g) = self.guilds.get_mut(&guild_id) {
                    g.roles.remove(&role_id);
                }
                Change::ChannelList(Some(guild_id))
            }
            EmojisUpdate { guild_id, emojis } => {
                if let Some(g) = self.guilds.get_mut(&guild_id) {
                    g.emojis = emojis;
                }
                Change::None
            }
            MessageAck { channel_id, message_id } => {
                self.ack(channel_id, message_id);
                Change::Unread(channel_id)
            }
            RelationshipAdd(r) => {
                let uid = r.user.as_ref().map(|u| u.id).or(r.user_id).unwrap_or(r.id);
                if let Some(u) = r.user.clone() {
                    self.add_user(u);
                }
                let notify = r.kind == 3;
                self.relationships.insert(uid, (r.kind, r.nickname.clone()));
                Change::Relationships(if notify { Some(uid) } else { None })
            }
            RelationshipRemove(id) => {
                self.relationships.remove(&id);
                Change::Relationships(None)
            }
            UserUpdate(u) => {
                if u.id == self.me.id {
                    self.me = (*u).clone();
                }
                self.add_user(*u);
                Change::Me
            }
            UserSettingsUpdate(s) => {
                self.apply_user_settings(*s);
                Change::Me
            }
            UserGuildSettingsUpdate(s) => {
                let g = s.guild_id;
                self.apply_guild_settings(*s);
                Change::ChannelList(g)
            }
            VoiceStateUpdate(vs) => {
                let gid = vs.guild_id;
                if let Some(g) = gid.and_then(|g| self.guilds.get_mut(&g)) {
                    if let Some(m) = vs.member.clone() {
                        if let Some(u) = m.user.clone() {
                            self.users.entry(u.id).or_insert(u);
                        }
                    }
                    if vs.channel_id.is_some() {
                        g.voice.insert(vs.user_id, *vs);
                    } else {
                        g.voice.remove(&vs.user_id);
                    }
                }
                Change::ChannelList(gid)
            }
            ChannelPinsUpdate { channel_id } => Change::Pins(channel_id),
            PollVote { channel_id, message_id, user_id, answer_id, add } => {
                let me = self.me.id;
                let Some(list) = self.message_list(channel_id) else { return Change::None };
                let Some(m) = list.msgs.iter_mut().find(|m| m.id == message_id) else { return Change::None };
                let Some(poll) = m.poll.as_mut() else { return Change::None };
                let results = poll.results.get_or_insert_with(Default::default);
                match results.answer_counts.iter_mut().find(|a| a.id == answer_id) {
                    Some(a) => {
                        if add {
                            a.count += 1;
                        } else {
                            a.count = a.count.saturating_sub(1);
                        }
                        if user_id == me {
                            a.me_voted = add;
                        }
                    }
                    None if add => results.answer_counts.push(PollAnswerCount { id: answer_id, count: 1, me_voted: user_id == me }),
                    None => {}
                }
                Change::MessageChanged(channel_id, message_id)
            }
        }
    }

    fn reaction(&mut self, r: ReactionEvent, delta: i32) -> Change {
        let me = self.me.id;
        let Some(list) = self.message_list(r.channel_id) else { return Change::None };
        let Some(m) = list.msgs.iter_mut().find(|m| m.id == r.message_id) else { return Change::None };
        let key = r.emoji.api_name();
        match m.reactions.iter().position(|x| x.emoji.api_name() == key) {
            Some(i) => {
                let re = &mut m.reactions[i];
                if r.user_id == me {
                    // atualização otimista já aplicada?
                    if (delta > 0) == re.me {
                        return Change::None;
                    }
                    re.me = delta > 0;
                }
                re.count = (re.count as i32 + delta).max(0) as u32;
                if re.count == 0 {
                    m.reactions.remove(i);
                }
            }
            None if delta > 0 => m.reactions.push(Reaction { count: 1, me: r.user_id == me, me_burst: false, emoji: r.emoji }),
            None => return Change::None,
        }
        Change::MessageChanged(r.channel_id, r.message_id)
    }

    fn member_list_update(&mut self, u: MemberListUpdate) -> Change {
        let gid = u.guild_id;
        let mut entries: Vec<(Option<usize>, MlEntry)> = Vec::new();
        let _ = &mut entries;
        let Some(mut list) = self.guilds.get_mut(&gid).map(|g| std::mem::take(&mut g.member_list)) else { return Change::None };
        let to_entry = |s: &mut Self, it: MemberListItem| -> Option<MlEntry> {
            if let Some(g) = it.group {
                return Some(MlEntry::Group(g.id, g.count));
            }
            let m = it.member?;
            let uid = m.uid();
            s.add_member(gid, m);
            Some(MlEntry::Member(uid))
        };
        for op in u.ops {
            match op.op.as_str() {
                "SYNC" => {
                    let start = op.range.map(|r| r[0] as usize).unwrap_or(0);
                    for (i, it) in op.items.into_iter().enumerate() {
                        let idx = start + i;
                        if list.len() <= idx {
                            list.resize(idx + 1, None);
                        }
                        list[idx] = to_entry(self, it);
                    }
                }
                "INSERT" => {
                    if let (Some(i), Some(it)) = (op.index, op.item) {
                        let i = i as usize;
                        let e = to_entry(self, it);
                        if i <= list.len() {
                            list.insert(i, e);
                        } else {
                            list.resize(i, None);
                            list.push(e);
                        }
                    }
                }
                "UPDATE" => {
                    if let (Some(i), Some(it)) = (op.index, op.item) {
                        let i = i as usize;
                        if list.len() <= i {
                            list.resize(i + 1, None);
                        }
                        list[i] = to_entry(self, it);
                    }
                }
                "DELETE" => {
                    if let Some(i) = op.index {
                        if (i as usize) < list.len() {
                            list.remove(i as usize);
                        }
                    }
                }
                "INVALIDATE" => {
                    if let Some([a, b]) = op.range {
                        for i in a as usize..=(b as usize).min(list.len().saturating_sub(1)) {
                            if i < list.len() {
                                list[i] = None;
                            }
                        }
                    }
                }
                _ => {}
            }
        }
        if let Some(g) = self.guilds.get_mut(&gid) {
            g.member_list = list;
            g.member_list_groups = u.groups;
            if u.member_count > 0 {
                g.member_count = u.member_count;
            }
            g.online_count = u.online_count;
        }
        Change::MemberList(gid)
    }
}

/// Mantém no máximo ~300 mensagens por canal na memória.
fn trim_history(list: &mut ChannelMessages) {
    if list.msgs.len() > 300 {
        let drop = list.msgs.len() - 250;
        list.msgs.drain(..drop);
        list.has_more = true;
    }
}

#[derive(Debug, Clone)]
pub enum Change {
    None,
    All,
    Guild(Id),
    GuildRemoved(Id),
    ChannelList(Option<Id>),
    Channel(Id),
    MessageAdded(Id, Id, bool),
    NewMessageElsewhere(Id, Id, bool),
    MessageChanged(Id, Id),
    MessageReplaced(Id, usize),
    MessageRemoved(Id, usize),
    Typing(Id),
    Presence(Id),
    Member(Id, Id),
    Members(Id),
    MemberList(Id),
    Unread(Id),
    Relationships(Option<Id>),
    Me,
    Pins(Id),
}

/// Resolver de menções para o markdown.
pub struct Res<'a> {
    pub s: &'a Store,
    pub guild: Option<Id>,
}

impl Resolver for Res<'_> {
    fn user(&self, id: Id) -> Option<String> {
        if self.s.users.contains_key(&id) || self.guild.map(|g| self.s.members.contains_key(&(g, id))).unwrap_or(false) {
            Some(self.s.display_name(self.guild, id))
        } else {
            None
        }
    }
    fn channel(&self, id: Id) -> Option<String> {
        self.s.channels.get(&id).map(|c| self.s.channel_name(c))
    }
    fn role(&self, id: Id) -> Option<(String, u32)> {
        let g = self.guild?;
        self.s.guilds.get(&g)?.roles.get(&id).map(|r| (r.name.clone(), r.color()))
    }
}
