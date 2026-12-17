//! Login por QR code (remote auth gateway v2), igual ao app oficial.

use std::time::Duration;

use base64::Engine;
use futures_util::{SinkExt, StreamExt};
use reqwest::Method;
use rsa::{pkcs8::EncodePublicKey, Oaep, RsaPrivateKey};
use serde_json::{json, Value};
use sha2::{Digest, Sha256};
use tokio_tungstenite::tungstenite::{client::IntoClientRequest, protocol::Message as WsMsg};

use super::http::Api;
use super::*;

const URL: &str = "wss://remote-auth-gateway.discord.gg/?v=2";

pub async fn run(api: Api, emit: Emitter) {
    match session(&api, &emit).await {
        Ok(()) => {}
        Err(e) => emit(Event::Qr(QrEvent::Error(e))),
    }
}

async fn session(api: &Api, emit: &Emitter) -> Result<(), String> {
    let b64 = base64::engine::general_purpose::STANDARD;
    let key = tokio::task::spawn_blocking(|| RsaPrivateKey::new(&mut rand::thread_rng(), 2048))
        .await
        .map_err(|e| e.to_string())?
        .map_err(|e| e.to_string())?;
    let spki = key
        .to_public_key()
        .to_public_key_der()
        .map_err(|e| e.to_string())?;
    let decrypt = |data: &str| -> Result<Vec<u8>, String> {
        let raw = b64.decode(data).map_err(|e| e.to_string())?;
        key.decrypt(Oaep::new::<Sha256>(), &raw).map_err(|e| e.to_string())
    };

    let mut req = URL.into_client_request().map_err(|e| e.to_string())?;
    req.headers_mut().insert("Origin", "https://discord.com".parse().unwrap());
    req.headers_mut().insert("User-Agent", api.user_agent().parse().unwrap());
    let (ws, _) = super::ws::connect(req).await.map_err(|e| format!("QR: {e}"))?;
    let (mut tx, mut rx) = ws.split();
    let mut hb = tokio::time::interval(Duration::from_secs(3600));
    let mut started = false;

    loop {
        tokio::select! {
            _ = hb.tick(), if started => {
                tx.send(WsMsg::text(json!({"op": "heartbeat"}).to_string())).await.map_err(|e| e.to_string())?;
            }
            msg = rx.next() => {
                let Some(msg) = msg else { return Err("Conexão do QR encerrada".into()) };
                let msg = msg.map_err(|e| e.to_string())?;
                let text = match msg {
                    WsMsg::Text(t) => t.to_string(),
                    WsMsg::Close(_) => {
                        emit(Event::Qr(QrEvent::Cancelled));
                        return Ok(());
                    }
                    _ => continue,
                };
                let v: Value = serde_json::from_str(&text).map_err(|e| e.to_string())?;
                match v["op"].as_str().unwrap_or("") {
                    "hello" => {
                        let ms = v["heartbeat_interval"].as_u64().unwrap_or(41250);
                        hb = tokio::time::interval_at(tokio::time::Instant::now() + Duration::from_millis(ms), Duration::from_millis(ms));
                        started = true;
                        tx.send(WsMsg::text(json!({"op": "init", "encoded_public_key": b64.encode(spki.as_bytes())}).to_string()))
                            .await
                            .map_err(|e| e.to_string())?;
                    }
                    "nonce_proof" => {
                        let nonce = decrypt(v["encrypted_nonce"].as_str().unwrap_or(""))?;
                        let proof = base64::engine::general_purpose::URL_SAFE_NO_PAD.encode(Sha256::digest(&nonce));
                        tx.send(WsMsg::text(json!({"op": "nonce_proof", "proof": proof}).to_string()))
                            .await
                            .map_err(|e| e.to_string())?;
                    }
                    "pending_remote_init" => {
                        let fp = v["fingerprint"].as_str().unwrap_or("");
                        emit(Event::Qr(QrEvent::Code(format!("https://discord.com/ra/{fp}"))));
                    }
                    "pending_ticket" => {
                        let payload = decrypt(v["encrypted_user_payload"].as_str().unwrap_or(""))?;
                        let payload = String::from_utf8_lossy(&payload).to_string();
                        // formato: id:discriminador:avatar:username
                        let parts: Vec<&str> = payload.splitn(4, ':').collect();
                        let (id, avatar, name) = (
                            parts.first().copied().unwrap_or(""),
                            parts.get(2).copied().unwrap_or(""),
                            parts.get(3).copied().unwrap_or("").to_string(),
                        );
                        let avatar_url = (!avatar.is_empty() && avatar != "0")
                            .then(|| format!("https://cdn.discordapp.com/avatars/{id}/{avatar}.png?size=128"));
                        emit(Event::Qr(QrEvent::Scanned { username: name, avatar_url }));
                    }
                    "pending_login" => {
                        let ticket = v["ticket"].as_str().unwrap_or("");
                        let r = api
                            .req(Method::POST, "/users/@me/remote-auth/login", Some(json!({"ticket": ticket})))
                            .await?;
                        let enc = r["encrypted_token"].as_str().ok_or("Resposta sem token")?;
                        let token = String::from_utf8_lossy(&decrypt(enc)?).to_string();
                        emit(Event::Qr(QrEvent::Token(token)));
                        return Ok(());
                    }
                    "pending_finish" => {
                        // protocolo antigo
                        let enc = v["encrypted_token"].as_str().unwrap_or("");
                        let token = String::from_utf8_lossy(&decrypt(enc)?).to_string();
                        emit(Event::Qr(QrEvent::Token(token)));
                        return Ok(());
                    }
                    "cancel" => {
                        emit(Event::Qr(QrEvent::Cancelled));
                        return Ok(());
                    }
                    _ => {}
                }
            }
        }
    }
}
