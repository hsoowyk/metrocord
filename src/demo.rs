//! Modo de demonstração (METROCORD_DEMO=1): injeta dados fictícios para testar a interface
//! sem conta do Discord.

use serde_json::json;

use crate::discord::gateway::GwEvent;
use crate::discord::Event;

pub fn events() -> Vec<Event> {
    let me = json!({"id": "1000", "username": "voce", "global_name": "Você", "discriminator": "0"});
    let users = json!([
        {"id": "1001", "username": "ana.dev", "global_name": "Ana", "discriminator": "0"},
        {"id": "1002", "username": "bruno", "global_name": "Bruno Rust", "discriminator": "0"},
        {"id": "1003", "username": "carla", "global_name": "Carla", "discriminator": "0"},
        {"id": "1004", "username": "metrobot", "global_name": "MetroBot", "discriminator": "0", "bot": true}
    ]);
    let roles = json!([
        {"id": "2000", "name": "@everyone", "permissions": "1071698660929", "position": 0},
        {"id": "2001", "name": "Moderação", "color": 0x3ba55c, "permissions": "8", "position": 2, "hoist": true},
        {"id": "2002", "name": "Rustáceos", "color": 0xe67e22, "permissions": "0", "position": 1, "hoist": true}
    ]);
    let ready = json!({
        "session_id": "demo",
        "user": me,
        "users": users,
        "guilds": [
            {
                "id": "2000", "name": "Rust Brasil", "owner_id": "1001", "member_count": 4821,
                "roles": roles,
                "emojis": [],
                "channels": [
                    {"id": "3000", "type": 4, "name": "Informações", "position": 0},
                    {"id": "3001", "type": 0, "name": "regras", "position": 0, "parent_id": "3000", "topic": "Leia antes de postar"},
                    {"id": "3002", "type": 5, "name": "anúncios", "position": 1, "parent_id": "3000", "last_message_id": "9100"},
                    {"id": "3010", "type": 4, "name": "Conversa", "position": 1},
                    {"id": "3011", "type": 0, "name": "geral", "position": 0, "parent_id": "3010", "topic": "Papo sobre Rust, Slint e afins 🦀", "last_message_id": "9020"},
                    {"id": "3012", "type": 0, "name": "ajuda", "position": 1, "parent_id": "3010", "last_message_id": "9200"},
                    {"id": "3013", "type": 15, "name": "projetos", "position": 2, "parent_id": "3010"},
                    {"id": "3020", "type": 4, "name": "Voz", "position": 2},
                    {"id": "3021", "type": 2, "name": "Sala de estudos", "position": 0, "parent_id": "3020"},
                    {"id": "3022", "type": 2, "name": "Jogos", "position": 1, "parent_id": "3020"}
                ],
                "voice_states": [
                    {"user_id": "1002", "channel_id": "3021", "self_mute": true},
                    {"user_id": "1003", "channel_id": "3021", "self_video": true}
                ]
            },
            {"id": "2100", "name": "Material Design", "channels": [{"id": "3101", "type": 0, "name": "geral", "last_message_id": "9300"}], "roles": [{"id": "2100", "name": "@everyone", "permissions": "1071698660929"}]},
            {"id": "2200", "name": "Jogatina", "channels": [{"id": "3201", "type": 0, "name": "geral"}], "roles": [{"id": "2200", "name": "@everyone", "permissions": "1071698660929"}]},
            {"id": "2300", "name": "Open Source", "channels": [{"id": "3301", "type": 0, "name": "geral", "last_message_id": "9400"}], "roles": [{"id": "2300", "name": "@everyone", "permissions": "1071698660929"}]}
        ],
        "merged_members": [[{"user_id": "1000", "roles": ["2002"]}], [], [], []],
        "private_channels": [
            {"id": "4001", "type": 1, "recipient_ids": ["1001"], "last_message_id": "9500"},
            {"id": "4002", "type": 3, "name": "Equipe do app", "recipient_ids": ["1001", "1002", "1003"], "last_message_id": "9501"}
        ],
        "relationships": [
            {"id": "1001", "type": 1, "user_id": "1001"},
            {"id": "1002", "type": 1, "user_id": "1002"},
            {"id": "1003", "type": 3, "user_id": "1003"}
        ],
        "read_state": {"entries": [
            {"id": "3011", "last_message_id": "9010", "mention_count": 0},
            {"id": "3012", "last_message_id": "9100", "mention_count": 2},
            {"id": "3002", "last_message_id": "9000", "mention_count": 0},
            {"id": "3101", "last_message_id": "9300"},
            {"id": "3301", "last_message_id": "9000", "mention_count": 1},
            {"id": "4001", "last_message_id": "9400", "mention_count": 1}
        ]},
        "user_guild_settings": {"entries": [{"guild_id": "2200", "muted": true, "channel_overrides": []}]},
        "user_settings": {"status": "online", "custom_status": {"text": "Escrevendo um cliente em Rust", "emoji_name": "🦀"}},
        "presences": []
    });
    let presences = json!({
        "merged_presences": {
            "friends": [
                {"user_id": "1001", "status": "online", "activities": [{"type": 0, "name": "RustRover"}]},
                {"user_id": "1002", "status": "idle", "activities": [{"type": 2, "name": "Spotify", "details": "Clair de Lune"}]},
                {"user_id": "1003", "status": "dnd", "activities": []},
                {"user_id": "1004", "status": "online", "activities": []}
            ],
            "guilds": []
        },
        "guilds": []
    });
    let now = chrono::Utc::now();
    let ts = |mins: i64| (now - chrono::Duration::minutes(mins)).to_rfc3339();
    let sf = |mins: i64| -> String { ((((now - chrono::Duration::minutes(mins)).timestamp_millis() - 1_420_070_400_000) as u64) << 22).to_string() };
    let a = json!({"id": "1001", "username": "ana.dev", "global_name": "Ana"});
    let b = json!({"id": "1002", "username": "bruno", "global_name": "Bruno Rust"});
    let c = json!({"id": "1003", "username": "carla", "global_name": "Carla"});
    let bot = json!({"id": "1004", "username": "metrobot", "global_name": "MetroBot", "bot": true});
    let me = json!({"id": "1000", "username": "voce", "global_name": "Você"});
    let id_m1 = sf(1500);
    let msgs = json!([
        {"id": sf(1500), "channel_id": "3011", "author": a, "content": "Bom dia, pessoal! Alguém já testou o **Slint 1.19** com o estilo *Material*?", "timestamp": ts(1500), "type": 0},
        {"id": sf(1499), "channel_id": "3011", "author": a, "content": "O `StyledText` novo deixa renderizar markdown direto 👀", "timestamp": ts(1499), "type": 0},
        {"id": sf(60), "channel_id": "3011", "author": {"id": "1003", "username": "carla"}, "content": "", "timestamp": ts(60), "type": 7},
        {"id": sf(45), "channel_id": "3011", "author": b, "content": "Testei sim! Ficou ~15 MB o binário com LTO e `opt-level = \"s\"`.\n> e a RAM ficou bem baixa\nhttps://slint.dev", "timestamp": ts(45), "type": 0,
         "reactions": [{"count": 3, "me": true, "emoji": {"name": "🔥"}}, {"count": 1, "me": false, "emoji": {"name": "🦀"}}],
         "embeds": [{"type": "rich", "title": "Slint | Declarative GUI for Rust, C++, JavaScript & Python", "url": "https://slint.dev", "description": "Build **fluid** native user interfaces for desktop, embedded and mobile.", "color": 0x2379f4, "provider": {"name": "slint.dev"},
           "fields": [{"name": "Licença", "value": "GPL / Royalty-free", "inline": true}, {"name": "Versão", "value": "1.19", "inline": true}]}]},
        {"id": sf(30), "channel_id": "3011", "author": c, "content": "<@1002> e o login por QR, funciona? ||spoiler: funciona||", "timestamp": ts(30), "type": 19,
         "message_reference": {"message_id": sf(45), "channel_id": "3011", "type": 0},
         "referenced_message": {"id": sf(45), "channel_id": "3011", "author": b, "content": "Testei sim! Ficou ~15 MB o binário com LTO", "timestamp": ts(45)}},
        {"id": sf(20), "channel_id": "3011", "author": bot, "content": "", "timestamp": ts(20), "type": 0,
         "poll": {"question": {"text": "Qual tema você prefere?"}, "answers": [{"answer_id": 1, "poll_media": {"text": "Escuro", "emoji": {"name": "🌙"}}}, {"answer_id": 2, "poll_media": {"text": "Claro", "emoji": {"name": "☀️"}}}, {"answer_id": 3, "poll_media": {"text": "AMOLED"}}],
           "expiry": (now + chrono::Duration::hours(20)).to_rfc3339(), "allow_multiselect": false,
           "results": {"is_finalized": false, "answer_counts": [{"id": 1, "count": 12, "me_voted": true}, {"id": 2, "count": 3, "me_voted": false}, {"id": 3, "count": 5, "me_voted": false}]}}},
        {"id": sf(5), "channel_id": "3011", "author": me, "content": "Ficou ótimo! Agora com `/shrug` e :rocket: atalhos 🚀\n```rust\nfn main() {\n    println!(\"olá, Metrocord\");\n}\n```", "timestamp": ts(5), "type": 0, "edited_timestamp": ts(4)},
        {"id": sf(2), "channel_id": "3011", "author": a, "content": "<@1000> dá uma olhada no PR quando puder 🙏 — <t:1765000000:R>", "timestamp": ts(2), "type": 0, "mentions": [{"id": "1000", "username": "voce"}],
         "attachments": [{"id": "1", "filename": "relatorio-memoria.pdf", "size": 284311, "url": "https://example.com/relatorio.pdf", "proxy_url": ""}]}
    ]);
    let _ = id_m1;
    let mut out = vec![
        Event::Gateway(GwEvent::Ready(Box::new(serde_json::from_value(ready).expect("ready demo")))),
        Event::Gateway(GwEvent::ReadySupplemental(Box::new(serde_json::from_value(presences).expect("supl demo")))),
    ];
    let mut list: Vec<crate::discord::types::Message> = serde_json::from_value(msgs).expect("msgs demo");
    list.reverse();
    out.push(Event::Messages { channel: 3011, before: None, around: None, msgs: list });
    out
}
