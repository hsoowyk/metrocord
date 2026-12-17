//! Cliente REST + laço de serviço que despacha os comandos da UI.

use std::sync::Arc;
use std::time::Duration;

use base64::Engine;
use reqwest::{Method, StatusCode};
use serde_json::{json, Value};
use tokio::sync::{mpsc, Semaphore};
use tokio::task::JoinHandle;

use super::types::*;
use super::*;

pub const API: &str = "https://discord.com/api/v9";
pub const DEFAULT_BUILD_NUMBER: u64 = 480_000;
pub const CHROME_VERSION: &str = "142.0.0.0";

pub fn os_and_ua() -> (&'static str, String) {
    let (os, plat) = if cfg!(target_os = "windows") {
        ("Windows", "Windows NT 10.0; Win64; x64")
    } else if cfg!(target_os = "macos") {
        ("Mac OS X", "Macintosh; Intel Mac OS X 10_15_7")
    } else {
        ("Linux", "X11; Linux x86_64")
    };
    (
        os,
        format!("Mozilla/5.0 ({plat}) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/{CHROME_VERSION} Safari/537.36"),
    )
}

pub fn locale() -> String {
    std::env::var("LANG")
        .ok()
        .and_then(|l| l.split('.').next().map(|s| s.replace('_', "-")))
        .filter(|l| l.len() >= 2 && l != "C" && l != "POSIX")
        .unwrap_or_else(|| "pt-BR".into())
}

#[derive(Clone)]
pub struct Api {
    client: reqwest::Client,
    token: Option<Arc<str>>,
    super_props: Arc<str>,
    ua: Arc<str>,
}

impl Api {
    pub fn new(token: Option<String>) -> Self {
        let props = client_properties();
        let sp = base64::engine::general_purpose::STANDARD.encode(props.to_string());
        let (_, ua) = os_and_ua();
        let client = reqwest::Client::builder()
            .user_agent(ua.clone())
            .gzip(true)
            .connect_timeout(Duration::from_secs(15))
            .timeout(Duration::from_secs(120))
            .pool_max_idle_per_host(4);
        #[cfg(target_os = "android")]
        let client = client.tls_backend_preconfigured((*crate::platform::tls_config(&[b"h2", b"http/1.1"])).clone());
        let client = client
            .build()
            .expect("cliente http");
        Self { client, token: token.map(Into::into), super_props: sp.into(), ua: ua.into() }
    }

    pub fn user_agent(&self) -> &str {
        &self.ua
    }

    fn builder(&self, method: Method, path: &str) -> reqwest::RequestBuilder {
        let url = if path.starts_with("http") { path.to_string() } else { format!("{API}{path}") };
        let mut b = self
            .client
            .request(method, url)
            .header("X-Super-Properties", &*self.super_props)
            .header("X-Discord-Locale", locale())
            .header("X-Discord-Timezone", "America/Sao_Paulo")
            .header("Origin", "https://discord.com")
            .header("Referer", "https://discord.com/channels/@me");
        if let Some(t) = &self.token {
            b = b.header("Authorization", &**t);
        }
        b
    }

    /// Requisição JSON com tratamento de rate limit (429) e mensagens de erro do Discord.
    pub async fn req(&self, method: Method, path: &str, body: Option<Value>) -> Result<Value, String> {
        for _attempt in 0..4 {
            let mut b = self.builder(method.clone(), path);
            if let Some(body) = &body {
                b = b.json(body);
            }
            let resp = b.send().await.map_err(|e| format!("Erro de rede: {e}"))?;
            let status = resp.status();
            if status == StatusCode::TOO_MANY_REQUESTS {
                let v: Value = resp.json().await.unwrap_or(Value::Null);
                let secs = v["retry_after"].as_f64().unwrap_or(1.0).clamp(0.1, 30.0);
                tokio::time::sleep(Duration::from_secs_f64(secs)).await;
                continue;
            }
            if status == StatusCode::NO_CONTENT {
                return Ok(Value::Null);
            }
            let text = resp.text().await.map_err(|e| e.to_string())?;
            let v: Value = serde_json::from_str(&text).unwrap_or(Value::Null);
            if status.is_success() {
                return Ok(v);
            }
            return Err(describe_error(status, &v));
        }
        Err("Limite de requisições atingido, tente novamente".into())
    }

    pub async fn get(&self, path: &str) -> Result<Value, String> {
        self.req(Method::GET, path, None).await
    }

    async fn send_message(
        &self,
        channel: Id,
        content: String,
        nonce: String,
        reply_to: Option<Id>,
        ping_reply: bool,
        files: Vec<std::path::PathBuf>,
        sticker: Option<Id>,
    ) -> Result<Message, String> {
        let mut payload = json!({
            "content": content,
            "nonce": nonce,
            "tts": false,
            "flags": 0,
            "mobile_network_type": "unknown",
        });
        if let Some(r) = reply_to {
            payload["message_reference"] = json!({ "message_id": r.to_string(), "channel_id": channel.to_string() });
            if !ping_reply {
                payload["allowed_mentions"] = json!({ "parse": ["users", "roles", "everyone"], "replied_user": false });
            }
        }
        if let Some(s) = sticker {
            payload["sticker_ids"] = json!([s.to_string()]);
        }
        let path = format!("/channels/{channel}/messages");
        let v = if files.is_empty() {
            self.req(Method::POST, &path, Some(payload)).await?
        } else {
            let mut atts = Vec::new();
            let mut form = reqwest::multipart::Form::new();
            for (i, f) in files.iter().enumerate() {
                let data = tokio::fs::read(f).await.map_err(|e| format!("Não foi possível ler {}: {e}", f.display()))?;
                let name = f.file_name().map(|n| n.to_string_lossy().to_string()).unwrap_or_else(|| "file".into());
                atts.push(json!({ "id": i, "filename": name }));
                form = form.part(format!("files[{i}]"), reqwest::multipart::Part::bytes(data).file_name(name));
            }
            payload["attachments"] = Value::Array(atts);
            form = form.text("payload_json", payload.to_string());
            let resp = self
                .builder(Method::POST, &path)
                .multipart(form)
                .send()
                .await
                .map_err(|e| format!("Erro no envio: {e}"))?;
            let status = resp.status();
            let v: Value = resp.json().await.unwrap_or(Value::Null);
            if !status.is_success() {
                return Err(describe_error(status, &v));
            }
            v
        };
        serde_json::from_value(v).map_err(|e| e.to_string())
    }
}

fn describe_error(status: StatusCode, v: &Value) -> String {
    if v.get("captcha_key").is_some() || v.get("captcha_sitekey").is_some() {
        return "O Discord pediu um captcha. Use o login por QR code ou por token.".into();
    }
    let mut msg = v["message"].as_str().unwrap_or("").to_string();
    // Erros de validação aninhados (ex.: login inválido)
    if let Some(errors) = v.get("errors") {
        fn first(v: &Value) -> Option<String> {
            if let Some(arr) = v.get("_errors").and_then(|e| e.as_array()) {
                return arr.first().and_then(|e| e["message"].as_str()).map(String::from);
            }
            v.as_object()?.values().find_map(first)
        }
        if let Some(m) = first(errors) {
            msg = m;
        }
    }
    if msg.is_empty() {
        format!("Erro HTTP {}", status.as_u16())
    } else {
        msg
    }
}

fn parse_msgs(v: Value) -> Vec<Message> {
    match v {
        Value::Array(a) => a.into_iter().filter_map(|m| serde_json::from_value(m).ok()).collect(),
        _ => Vec::new(),
    }
}

fn enc(s: &str) -> String {
    let mut out = String::new();
    for b in s.bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => out.push(b as char),
            _ => out.push_str(&format!("%{b:02X}")),
        }
    }
    out
}

/// Laço principal da rede.
pub async fn service(mut rx: mpsc::UnboundedReceiver<Cmd>, emit: Emitter) {
    let cdn = reqwest::Client::builder()
        .user_agent(os_and_ua().1)
        .connect_timeout(Duration::from_secs(15))
        .timeout(Duration::from_secs(60))
        .pool_max_idle_per_host(6);
    #[cfg(target_os = "android")]
    let cdn = cdn.tls_backend_preconfigured((*crate::platform::tls_config(&[b"h2", b"http/1.1"])).clone());
    let cdn = cdn
        .build()
        .expect("cliente cdn");
    let img_sem = Arc::new(Semaphore::new(6));
    let anon = Api::new(None);
    let mut api: Option<Api> = None;
    let mut gw: Option<(mpsc::UnboundedSender<Value>, JoinHandle<()>)> = None;
    let mut qr: Option<JoinHandle<()>> = None;

    while let Some(cmd) = rx.recv().await {
        match cmd {
            Cmd::Connect(token) => {
                if let Some((_, h)) = gw.take() {
                    h.abort();
                }
                let a = Api::new(Some(token.clone()));
                api = Some(a.clone());
                let (gtx, grx) = mpsc::unbounded_channel();
                let h = tokio::spawn(gateway::run(token, a.user_agent().to_string(), grx, emit.clone()));
                gw = Some((gtx, h));
            }
            Cmd::Disconnect => {
                if let Some((_, h)) = gw.take() {
                    h.abort();
                }
                api = None;
            }
            Cmd::Gateway(v) => {
                if let Some((tx, _)) = &gw {
                    let _ = tx.send(v);
                }
            }
            Cmd::Image { key, url, max_w, max_h } => {
                let cdn = cdn.clone();
                let sem = img_sem.clone();
                let emit = emit.clone();
                tokio::spawn(async move {
                    let _permit = sem.acquire().await;
                    let buf = fetch_image(&cdn, &url, max_w, max_h).await;
                    emit(Event::Image { key, buf });
                });
            }
            Cmd::Login { login, password } => {
                let anon = anon.clone();
                let emit = emit.clone();
                tokio::spawn(async move {
                    let body = json!({ "login": login, "password": password, "undelete": false, "login_source": Value::Null, "gift_code_sku_id": Value::Null });
                    let r = match anon.req(Method::POST, "/auth/login", Some(body)).await {
                        Ok(v) => {
                            if let Some(t) = v["token"].as_str() {
                                LoginResult::Token(t.into())
                            } else if v["mfa"].as_bool() == Some(true) {
                                LoginResult::NeedMfa { ticket: v["ticket"].as_str().unwrap_or("").into() }
                            } else if v.get("user_id").is_some() && v["token"].is_null() {
                                LoginResult::Error("Confirme o login pelo e-mail enviado pelo Discord e tente de novo.".into())
                            } else {
                                LoginResult::Error("Resposta inesperada do Discord".into())
                            }
                        }
                        Err(e) => LoginResult::Error(e),
                    };
                    emit(Event::Login(r));
                });
            }
            Cmd::Mfa { ticket, code } => {
                let anon = anon.clone();
                let emit = emit.clone();
                tokio::spawn(async move {
                    let body = json!({ "code": code, "ticket": ticket, "login_source": Value::Null, "gift_code_sku_id": Value::Null });
                    let r = match anon.req(Method::POST, "/auth/mfa/totp", Some(body)).await {
                        Ok(v) => match v["token"].as_str() {
                            Some(t) => LoginResult::Token(t.into()),
                            None => LoginResult::Error("Código inválido".into()),
                        },
                        Err(e) => LoginResult::Error(e),
                    };
                    emit(Event::Login(r));
                });
            }
            Cmd::StartQr => {
                if let Some(h) = qr.take() {
                    h.abort();
                }
                qr = Some(tokio::spawn(remote_auth::run(anon.clone(), emit.clone())));
            }
            Cmd::CancelQr => {
                if let Some(h) = qr.take() {
                    h.abort();
                }
            }
            other => {
                let Some(api) = api.clone() else { continue };
                let emit = emit.clone();
                tokio::spawn(async move {
                    if let Err(e) = handle(api, other, &emit).await {
                        emit(Event::Toast(e));
                    }
                });
            }
        }
    }
}

async fn handle(api: Api, cmd: Cmd, emit: &Emitter) -> Result<(), String> {
    match cmd {
        Cmd::LoadMessages { channel, before, around } => {
            let mut path = format!("/channels/{channel}/messages?limit=50");
            if let Some(b) = before {
                path.push_str(&format!("&before={b}"));
            }
            if let Some(a) = around {
                path.push_str(&format!("&around={a}"));
            }
            let msgs = parse_msgs(api.get(&path).await?);
            emit(Event::Messages { channel, before, around, msgs });
        }
        Cmd::Send { channel, content, nonce, reply_to, ping_reply, files, sticker } => {
            let result = api.send_message(channel, content, nonce.clone(), reply_to, ping_reply, files, sticker).await;
            emit(Event::SendResult { channel, nonce, result });
        }
        Cmd::Edit { channel, msg, content } => {
            api.req(Method::PATCH, &format!("/channels/{channel}/messages/{msg}"), Some(json!({ "content": content })))
                .await?;
        }
        Cmd::Delete { channel, msg } => {
            api.req(Method::DELETE, &format!("/channels/{channel}/messages/{msg}"), None).await?;
        }
        Cmd::React { channel, msg, emoji, add } => {
            let path = format!("/channels/{channel}/messages/{msg}/reactions/{}/@me?location=Message&type=0", enc(&emoji));
            api.req(if add { Method::PUT } else { Method::DELETE }, &path, None).await?;
        }
        Cmd::Typing(channel) => {
            let _ = api.req(Method::POST, &format!("/channels/{channel}/typing"), None).await;
        }
        Cmd::Ack { channel, msg, manual } => {
            let body = if manual { json!({ "manual": true, "mention_count": 0 }) } else { json!({ "token": Value::Null }) };
            let _ = api.req(Method::POST, &format!("/channels/{channel}/messages/{msg}/ack"), Some(body)).await;
        }
        Cmd::AckGuild(list) => {
            let states: Vec<Value> = list
                .iter()
                .map(|(c, m)| json!({ "channel_id": c.to_string(), "message_id": m.to_string(), "read_state_type": 0 }))
                .collect();
            for chunk in states.chunks(100) {
                api.req(Method::POST, "/read-states/ack-bulk", Some(json!({ "read_states": chunk }))).await?;
            }
        }
        Cmd::Pin { channel, msg, pin } => {
            let new = format!("/channels/{channel}/messages/pins/{msg}");
            let m = if pin { Method::PUT } else { Method::DELETE };
            if api.req(m.clone(), &new, None).await.is_err() {
                api.req(m, &format!("/channels/{channel}/pins/{msg}"), None).await?;
            }
            emit(Event::Toast(if pin { "Mensagem fixada".into() } else { "Mensagem desafixada".into() }));
        }
        Cmd::LoadPins(channel) => {
            let msgs = match api.get(&format!("/channels/{channel}/messages/pins?limit=50")).await {
                Ok(v) if v["items"].is_array() => v["items"]
                    .as_array()
                    .unwrap()
                    .iter()
                    .filter_map(|i| serde_json::from_value(i["message"].clone()).ok())
                    .collect(),
                _ => parse_msgs(api.get(&format!("/channels/{channel}/pins")).await?),
            };
            emit(Event::Pins { channel, msgs });
        }
        Cmd::Search { guild, channel, query, offset } => {
            let base = match (guild, channel) {
                (Some(g), _) => format!("/guilds/{g}/messages/search"),
                (None, Some(c)) => format!("/channels/{c}/messages/search"),
                _ => return Ok(()),
            };
            let path = format!("{base}?content={}&offset={offset}&include_nsfw=true", enc(&query));
            for _ in 0..5 {
                let v = api.get(&path).await?;
                if v["total_results"].is_null() && v["retry_after"].is_number() {
                    // índice ainda sendo construído (HTTP 202)
                    tokio::time::sleep(Duration::from_secs(2)).await;
                    continue;
                }
                let total = v["total_results"].as_u64().unwrap_or(0) as u32;
                let msgs = v["messages"]
                    .as_array()
                    .map(|groups| {
                        groups
                            .iter()
                            .filter_map(|g| g.as_array().and_then(|g| g.first()).cloned())
                            .filter_map(|m| serde_json::from_value(m).ok())
                            .collect()
                    })
                    .unwrap_or_default();
                emit(Event::Search { total, msgs, offset });
                break;
            }
        }
        Cmd::SetStatus { status, custom } => {
            let mut body = json!({ "status": status });
            if let Some(c) = custom {
                body["custom_status"] = if c.is_empty() { Value::Null } else { json!({ "text": c }) };
            }
            // a configuração JSON está obsoleta para algumas contas; o presence via gateway já cobre
            let _ = api.req(Method::PATCH, "/users/@me/settings", Some(body)).await;
        }
        Cmd::Profile { user, guild } => {
            let mut path = format!("/users/{user}/profile?with_mutual_guilds=true&with_mutual_friends_count=true");
            if let Some(g) = guild {
                path.push_str(&format!("&guild_id={g}"));
            }
            let v = api.get(&path).await?;
            let p: UserProfile = serde_json::from_value(v).map_err(|e| e.to_string())?;
            emit(Event::Profile(Box::new(p)));
        }
        Cmd::OpenDm(user) => {
            let v = api.req(Method::POST, "/users/@me/channels", Some(json!({ "recipients": [user.to_string()] }))).await?;
            let c: Channel = serde_json::from_value(v).map_err(|e| e.to_string())?;
            emit(Event::DmOpened(Box::new(c)));
        }
        Cmd::CloseDm(channel) => {
            api.req(Method::DELETE, &format!("/channels/{channel}?silent=false"), None).await?;
        }
        Cmd::Relationship { user, action } => {
            let path = format!("/users/@me/relationships/{user}");
            match action {
                RelAction::Accept => api.req(Method::PUT, &path, Some(json!({}))).await?,
                RelAction::Remove => api.req(Method::DELETE, &path, None).await?,
                RelAction::Block => api.req(Method::PUT, &path, Some(json!({ "type": 2 }))).await?,
            };
        }
        Cmd::AddFriend(username) => {
            api.req(Method::POST, "/users/@me/relationships", Some(json!({ "username": username.trim(), "discriminator": Value::Null })))
                .await?;
            emit(Event::Toast(format!("Pedido de amizade enviado para {username}")));
        }
        Cmd::LeaveGuild(g) => {
            api.req(Method::DELETE, &format!("/users/@me/guilds/{g}"), Some(json!({ "lurking": false }))).await?;
        }
        Cmd::JoinInvite(code) => {
            let code = code.trim().rsplit('/').next().unwrap_or("").to_string();
            api.req(Method::POST, &format!("/invites/{code}"), Some(json!({}))).await?;
            emit(Event::Toast("Você entrou no servidor".into()));
        }
        Cmd::PollVote { channel, msg, answers } => {
            let ids: Vec<String> = answers.iter().map(|a| a.to_string()).collect();
            api.req(Method::PUT, &format!("/channels/{channel}/polls/{msg}/answers/@me"), Some(json!({ "answer_ids": ids })))
                .await?;
        }
        Cmd::SetNick { guild, nick } => {
            api.req(Method::PATCH, &format!("/guilds/{guild}/members/@me"), Some(json!({ "nick": nick }))).await?;
            emit(Event::Toast("Apelido alterado".into()));
        }
        Cmd::LoadThreads(channel) => {
            let v = api
                .get(&format!("/channels/{channel}/threads/search?archived=false&sort_by=last_message_time&sort_order=desc&limit=25&offset=0"))
                .await?;
            let threads = v["threads"]
                .as_array()
                .map(|a| a.iter().filter_map(|t| serde_json::from_value(t.clone()).ok()).collect())
                .unwrap_or_default();
            emit(Event::Threads { channel, threads });
        }
        Cmd::MuteChannel { guild, channel, mute } => {
            let g = guild.map(|g| g.to_string()).unwrap_or_else(|| "@me".into());
            api.req(
                Method::PATCH,
                &format!("/users/@me/guilds/{g}/settings"),
                Some(json!({ "channel_overrides": { channel.to_string(): { "muted": mute } } })),
            )
            .await?;
        }
        Cmd::MuteGuild { guild, mute } => {
            api.req(Method::PATCH, &format!("/users/@me/guilds/{guild}/settings"), Some(json!({ "muted": mute }))).await?;
        }
        _ => {}
    }
    Ok(())
}

/// Baixa, decodifica e reduz uma imagem para no máximo `max_w`×`max_h`.
async fn fetch_image(
    cdn: &reqwest::Client,
    url: &str,
    max_w: u32,
    max_h: u32,
) -> Option<slint::SharedPixelBuffer<slint::Rgba8Pixel>> {
    let resp = cdn.get(url).send().await.ok()?;
    if !resp.status().is_success() {
        return None;
    }
    let bytes = resp.bytes().await.ok()?;
    if bytes.len() > 25 * 1024 * 1024 {
        return None;
    }
    tokio::task::spawn_blocking(move || {
        let img = image::load_from_memory(&bytes).ok()?;
        let (w, h) = (img.width(), img.height());
        let scale = (max_w as f32 / w as f32).min(max_h as f32 / h as f32).min(1.0);
        let img = if scale < 1.0 {
            let nw = ((w as f32 * scale).round() as u32).max(1);
            let nh = ((h as f32 * scale).round() as u32).max(1);
            image::DynamicImage::ImageRgba8(image::imageops::thumbnail(&img, nw, nh))
        } else {
            img
        };
        let rgba = img.into_rgba8();
        Some(slint::SharedPixelBuffer::clone_from_slice(rgba.as_raw(), rgba.width(), rgba.height()))
    })
    .await
    .ok()
    .flatten()
}
