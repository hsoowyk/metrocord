//! Conexão WebSocket com suporte a proxy HTTP CONNECT (variáveis HTTPS_PROXY / https_proxy).

use base64::Engine;
use tokio::io::{AsyncReadExt, AsyncWriteExt};
use tokio::net::TcpStream;
use tokio_tungstenite::tungstenite::handshake::client::{Request, Response};
use tokio_tungstenite::{MaybeTlsStream, WebSocketStream};

pub type Ws = WebSocketStream<MaybeTlsStream<TcpStream>>;

fn proxy_for(host: &str) -> Option<String> {
    let p = std::env::var("HTTPS_PROXY").or_else(|_| std::env::var("https_proxy")).or_else(|_| std::env::var("ALL_PROXY")).ok()?;
    if p.is_empty() {
        return None;
    }
    let no = std::env::var("NO_PROXY").or_else(|_| std::env::var("no_proxy")).unwrap_or_default();
    if no.split(',').map(str::trim).any(|n| !n.is_empty() && (n == "*" || host == n.trim_start_matches('.') || host.ends_with(&format!(".{}", n.trim_start_matches(['.', '*']))))) {
        return None;
    }
    Some(p)
}

pub async fn connect(req: Request) -> Result<(Ws, Response), String> {
    let host = req.uri().host().unwrap_or("").to_string();
    let port = req.uri().port_u16().unwrap_or(443);
    let Some(proxy) = proxy_for(&host) else {
        #[cfg(not(target_os = "android"))]
        return tokio_tungstenite::connect_async(req).await.map_err(|e| e.to_string());
        #[cfg(target_os = "android")]
        {
            let stream = TcpStream::connect((host.as_str(), port)).await.map_err(|e| e.to_string())?;
            return tls(req, stream).await;
        }
    };
    let rest = proxy.split("://").nth(1).unwrap_or(&proxy).trim_end_matches('/');
    let (auth, addr) = match rest.rsplit_once('@') {
        Some((a, h)) => (Some(a.to_string()), h.to_string()),
        None => (None, rest.to_string()),
    };
    let mut stream = TcpStream::connect(&addr).await.map_err(|e| format!("proxy {addr}: {e}"))?;
    let mut connect = format!("CONNECT {host}:{port} HTTP/1.1\r\nHost: {host}:{port}\r\n");
    if let Some(a) = auth {
        connect.push_str(&format!("Proxy-Authorization: Basic {}\r\n", base64::engine::general_purpose::STANDARD.encode(a)));
    }
    connect.push_str("\r\n");
    stream.write_all(connect.as_bytes()).await.map_err(|e| e.to_string())?;
    let mut buf = Vec::with_capacity(512);
    let mut byte = [0u8; 1];
    while !buf.ends_with(b"\r\n\r\n") {
        if stream.read(&mut byte).await.map_err(|e| e.to_string())? == 0 || buf.len() > 8192 {
            return Err("proxy fechou a conexão".into());
        }
        buf.push(byte[0]);
    }
    let head = String::from_utf8_lossy(&buf);
    let status = head.split_whitespace().nth(1).unwrap_or("");
    if status != "200" {
        return Err(format!("proxy recusou CONNECT ({status})"));
    }
    tls(req, stream).await
}

async fn tls(req: Request, stream: TcpStream) -> Result<(Ws, Response), String> {
    #[cfg(target_os = "android")]
    let connector = Some(tokio_tungstenite::Connector::Rustls(crate::platform::tls_config(&[b"http/1.1"])));
    #[cfg(not(target_os = "android"))]
    let connector = None;
    tokio_tungstenite::client_async_tls_with_config(req, stream, None, connector).await.map_err(|e| e.to_string())
}
