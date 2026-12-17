//! Metrocord — cliente de Discord nativo, leve e rápido, com Material 3.
//! Roda no desktop (binário `metrocord`) e no Android (biblioteca nativa `libmetrocord.so`).

slint::include_modules!();

mod app;
mod config;
mod demo;
mod discord;
mod emoji;
mod images;
mod markdown;
mod notify;
mod platform;
mod render;
mod store;
mod theme;
mod util;

use std::sync::Arc;

use app::{with_app, InputKind};
use discord::types::Id;
use discord::{Cmd, RelAction};
use slint::ComponentHandle;

fn id(s: &str) -> Id {
    s.parse().unwrap_or(0)
}

/// Escolhe o renderizador. O software (padrão) mantém o uso de memória
/// em ~30 MB; o OpenGL carrega o driver (Mesa etc.), que custa >100 MB.
/// `SLINT_BACKEND` no ambiente tem prioridade.
#[cfg(not(target_os = "android"))]
fn select_backend(gpu: bool) {
    if std::env::var_os("SLINT_BACKEND").is_some() {
        return;
    }
    let renderer = if gpu { "femtovg" } else { "software" };
    let ok = slint::BackendSelector::new()
        .backend_name("winit".into())
        .renderer_name(renderer.into())
        .select();
    if ok.is_err() && gpu {
        let _ = slint::BackendSelector::new()
            .backend_name("winit".into())
            .renderer_name("software".into())
            .select();
    }
}

/// Ponto de entrada no Android: chamado pelo NativeActivity.
#[cfg(target_os = "android")]
#[unsafe(no_mangle)]
fn android_main(app: slint::android::AndroidApp) {
    platform::set_data_dir(app.internal_data_path());
    if let Err(e) = slint::android::init(app) {
        eprintln!("metrocord: falha ao iniciar o Slint: {e}");
        return;
    }
    if let Err(e) = run() {
        eprintln!("metrocord: {e}");
    }
}

/// Cria a janela e roda o laço de eventos até ela fechar.
pub fn run() -> Result<(), slint::PlatformError> {
    #[allow(deprecated)]
    let _ = rustls::crypto::ring::default_provider().install_default();

    let cfg = config::Config::load();
    #[cfg(not(target_os = "android"))]
    select_backend(cfg.gpu);
    let ui = AppWindow::new()?;
    ui.global::<Theme>().set_mobile(platform::mobile());
    if platform::mobile() {
        ui.set_drawer_open(true);
        platform::request_notification_permission();
        #[cfg(not(target_os = "android"))]
        ui.window().set_size(slint::LogicalSize::new(412.0, 892.0));
    }
    ui.set_gpu(cfg.gpu);

    // tema e preferências salvas
    ui.set_theme_mode(cfg.theme_mode);
    ui.set_seed(util::rgb(cfg.seed));
    ui.set_notifications(cfg.notifications);
    ui.set_notify_all_dms(cfg.notify_all_dms);
    ui.set_send_typing(cfg.send_typing);
    ui.set_show_members(cfg.show_members);
    ui.set_version(env!("CARGO_PKG_VERSION").into());
    {
        let t = ui.global::<Theme>();
        t.set_compact(cfg.compact);
        t.set_show_embeds(cfg.show_embeds);
        t.set_show_images(cfg.show_images);
        t.set_dev_mode(cfg.dev_mode);
        t.set_scale(cfg.scale.clamp(0.8, 1.4));
    }
    theme::apply(&ui, cfg.theme_mode, cfg.seed, ui.get_system_dark());

    // rede em thread separada; eventos voltam pela fila da UI
    let emit: discord::Emitter = Arc::new(|ev| {
        let _ = slint::invoke_from_event_loop(move || app::dispatch(ev));
    });
    let net = discord::spawn(emit);
    let app = app::install(&ui, net, cfg);
    app.borrow_mut().refresh_colors();

    wire(&ui);
    if std::env::var("METROCORD_DEMO").is_ok() {
        app.borrow_mut().cfg.last_guild = Some(2000);
        app.borrow_mut().last_channel.insert(2000, 3011);
        for ev in demo::events() {
            app::dispatch(ev);
        }
        // abre uma tela específica para conferência visual (METROCORD_DEMO=friends|settings|emoji|profile|switcher|light)
        let view = std::env::var("METROCORD_DEMO").unwrap_or_default();
        slint::Timer::single_shot(std::time::Duration::from_millis(600), move || {
            with_app(move |a| {
                let Some(ui) = a.ui.upgrade() else { return };
                match view.as_str() {
                    "friends" => a.select_home(),
                    "settings" => {
                        ui.set_show_settings(true);
                        ui.set_mem_usage(util::memory_usage().into());
                    }
                    "appearance" => {
                        ui.set_show_settings(true);
                    }
                    "emoji" => a.open_emoji_picker(None),
                    "profile" => a.open_profile(1001),
                    "switcher" => {
                        a.switcher_query("");
                        ui.set_show_switcher(true);
                    }
                    "dm" => a.select_channel(4002),
                    "chat" => ui.set_drawer_open(false),
                    "members" => {
                        ui.set_drawer_open(false);
                        ui.set_members_overlay(true);
                    }
                    _ => {}
                }
            })
        });
    } else {
        app.borrow_mut().start();
    }
    ui.run()?;
    with_app(|a| a.save_cfg());
    Ok(())
}

fn wire(ui: &AppWindow) {
    // ---- login
    ui.on_login_email(|l, p| {
        with_app(move |a| {
            if let Some(ui) = a.ui.upgrade() {
                ui.set_login_busy(true);
                ui.set_login_error("".into());
            }
            a.send(Cmd::Login { login: l.to_string(), password: p.to_string() });
        })
    });
    ui.on_submit_mfa(|code| {
        with_app(move |a| {
            if let Some(t) = a.mfa_ticket.clone() {
                if let Some(ui) = a.ui.upgrade() {
                    ui.set_login_busy(true);
                }
                a.send(Cmd::Mfa { ticket: t, code: code.trim().replace(' ', "") });
            }
        })
    });
    ui.on_login_token(|t| with_app(move |a| a.login_with_token(t.to_string())));
    ui.on_start_qr(|| {
        with_app(|a| {
            if let Some(ui) = a.ui.upgrade() {
                ui.set_qr_image(slint::Image::default());
                ui.set_qr_avatar("".into());
                ui.set_qr_status("Preparando QR code…".into());
            }
            a.send(Cmd::StartQr);
        })
    });

    // ---- navegação
    ui.on_select_home(|| with_app(|a| a.select_home()));
    ui.on_select_guild(|g| with_app(move |a| a.select_guild(id(&g))));
    ui.on_toggle_folder(|f| {
        with_app(move |a| {
            let f = f.to_string();
            if !a.folder_open.remove(&f) {
                a.folder_open.insert(f);
            }
            a.refresh_guilds();
            a.save_cfg();
        })
    });
    ui.on_guild_action(|g, act| with_app(move |a| a.guild_action(&g, &act)));
    ui.on_add_server(|| {
        with_app(|a| a.ask_input(InputKind::Invite, "Entrar em um servidor", "Link ou código do convite", "Exemplo: https://discord.gg/abc123 ou abc123", "", "Entrar"))
    });
    ui.on_select_channel(|c| with_app(move |a| a.select_channel(id(&c))));
    ui.on_toggle_category(|c| {
        with_app(move |a| {
            let c = id(&c);
            if !a.collapsed.remove(&c) {
                a.collapsed.insert(c);
            }
            a.refresh_channels();
            a.save_cfg();
        })
    });
    ui.on_channel_action(|c, act| with_app(move |a| a.channel_action(&c, &act)));
    ui.on_open_friends(|| with_app(|a| a.select_home()));

    // ---- compositor
    ui.on_send(|| with_app(|a| a.send_composer()));
    ui.on_composer_edited(|t| with_app(move |a| a.composer_edited(t.to_string())));
    ui.on_composer_cancel(|| with_app(|a| a.cancel_composer()));
    ui.on_toggle_reply_ping(|| {
        with_app(|a| {
            a.reply_ping = !a.reply_ping;
            if let Some(ui) = a.ui.upgrade() {
                ui.set_reply_ping(a.reply_ping);
            }
        })
    });
    ui.on_attach(|| with_app(|a| a.attach()));
    ui.on_remove_file(|i| with_app(move |a| a.remove_file(i as usize)));
    // seta para cima com o campo vazio: edita a última mensagem (resposta síncrona)
    ui.on_up_pressed(|| app::try_app(|a| a.start_edit_last()).unwrap_or(false));
    ui.on_accept_suggestion(|i| with_app(move |a| a.accept_suggestion(i as usize)));
    ui.on_paste_image(|| false);
    ui.on_load_older(|| with_app(|a| a.load_older()));
    ui.on_messages_scrolled(|| {});
    ui.on_members_range(|a, b| with_app(move |app| app.members_range(a, b)));

    // ---- usuário
    ui.on_set_status(|s| with_app(move |a| a.set_status(s)));
    ui.on_set_custom_status(|cur| {
        with_app(move |a| a.ask_input(InputKind::CustomStatus, "Status personalizado", "O que você está fazendo?", "Deixe vazio para limpar. Emojis são permitidos.", &cur, "Salvar"))
    });

    // ---- amigos
    ui.on_friends_tab_changed(|_| with_app(|a| a.refresh_friends()));
    ui.on_friend_message(|u| with_app(move |a| a.send(Cmd::OpenDm(id(&u)))));
    ui.on_friend_accept(|u| with_app(move |a| a.send(Cmd::Relationship { user: id(&u), action: RelAction::Accept })));
    ui.on_friend_remove(|u| {
        with_app(move |a| {
            let uid = id(&u);
            let kind = a.s.relationships.get(&uid).map(|r| r.0).unwrap_or(0);
            if kind == 1 {
                a.confirm = Some(app::Confirm::RemoveFriend(uid));
                if let Some(ui) = a.ui.upgrade() {
                    ui.set_confirm_title(format!("Remover {}", a.s.display_name(None, uid)).into());
                    ui.set_confirm_text("Tem certeza de que deseja remover esta pessoa dos seus amigos?".into());
                    ui.set_confirm_button("Remover amizade".into());
                    ui.set_show_confirm(true);
                }
            } else {
                a.send(Cmd::Relationship { user: uid, action: RelAction::Remove });
            }
        })
    });
    ui.on_add_friend(|u| with_app(move |a| a.send(Cmd::AddFriend(u.to_string()))));

    // ---- painéis
    ui.on_open_pins(|| with_app(|a| a.open_pins()));
    ui.on_search(|q| with_app(move |a| a.do_search(q.to_string(), false)));
    ui.on_search_more(|| with_app(|a| a.do_search(String::new(), true)));
    ui.on_emoji_search(|q| with_app(move |a| a.fill_emojis(&q)));
    ui.on_emoji_pick(|k| with_app(move |a| a.pick_emoji(k.to_string())));
    ui.on_profile_message(|| {
        with_app(|a| {
            if let Some(ui) = a.ui.upgrade() {
                let uid = id(&ui.get_profile().id);
                // DM já aberta?
                let existing = a.s.private_channels.iter().copied().find(|c| {
                    a.s.channels.get(c).map(|c| c.kind == 1 && c.recipient_ids == vec![uid]).unwrap_or(false)
                });
                match existing {
                    Some(c) => {
                        a.guild = None;
                        a.select_channel(c);
                    }
                    None => a.send(Cmd::OpenDm(uid)),
                }
            }
        })
    });
    ui.on_profile_add_friend(|| {
        with_app(|a| {
            if let Some(ui) = a.ui.upgrade() {
                let uid = id(&ui.get_profile().id);
                if let Some(u) = a.s.users.get(&uid) {
                    a.send(Cmd::AddFriend(u.username.clone()));
                }
            }
        })
    });
    ui.on_switcher_query(|q| with_app(move |a| a.switcher_query(&q)));
    ui.on_switcher_choose(|i| with_app(move |a| a.switcher_choose(i as usize)));

    // ---- configurações
    ui.on_open_settings(|| {
        with_app(|a| {
            if let Some(ui) = a.ui.upgrade() {
                ui.set_mem_usage(util::memory_usage().into());
                ui.set_show_settings(true);
            }
        })
    });
    ui.on_logout(|| with_app(|a| a.logout()));
    ui.on_theme_changed(|| {
        with_app(|a| {
            let Some(ui) = a.ui.upgrade() else { return };
            let seed = ui.get_seed();
            a.cfg.theme_mode = ui.get_theme_mode();
            a.cfg.seed = (seed.red() as u32) << 16 | (seed.green() as u32) << 8 | seed.blue() as u32;
            theme::apply(&ui, a.cfg.theme_mode, a.cfg.seed, ui.get_system_dark());
            a.refresh_colors();
            a.render_messages(false);
            a.cfg.save();
        })
    });
    ui.on_settings_changed(|| {
        with_app(|a| {
            let Some(ui) = a.ui.upgrade() else { return };
            let t = ui.global::<Theme>();
            let compact_changed = a.cfg.compact != t.get_compact();
            a.cfg.compact = t.get_compact();
            a.cfg.show_embeds = t.get_show_embeds();
            a.cfg.show_images = t.get_show_images();
            a.cfg.dev_mode = t.get_dev_mode();
            a.cfg.scale = t.get_scale();
            a.cfg.notifications = ui.get_notifications();
            a.cfg.notify_all_dms = ui.get_notify_all_dms();
            a.cfg.send_typing = ui.get_send_typing();
            a.cfg.gpu = ui.get_gpu();
            a.cfg.show_members = ui.get_show_members();
            a.cfg.save();
            if compact_changed {
                a.render_messages(false);
            }
        })
    });
    ui.on_copy_token(|| {
        with_app(|a| {
            if let Some(t) = a.cfg.token.clone() {
                a.copy(&t);
            }
        })
    });
    ui.on_input_ok(|v| with_app(move |a| a.input_ok(v.to_string())));
    ui.on_confirm_ok(|| with_app(|a| a.confirm_ok()));

    // ---- ações globais (mensagens, links…)
    let act = ui.global::<Actions>();
    act.on_open_url(|u| with_app(move |a| a.open_url(&u)));
    act.on_reply(|m| with_app(move |a| a.start_reply(id(&m))));
    act.on_edit(|m| with_app(move |a| a.start_edit(id(&m))));
    act.on_delete(|m| with_app(move |a| a.delete_message(id(&m))));
    act.on_pin(|m, pin| {
        with_app(move |a| {
            if let Some(c) = a.channel {
                a.send(Cmd::Pin { channel: c, msg: id(&m), pin });
            }
        })
    });
    act.on_copy_text(|m| {
        with_app(move |a| {
            let mid = id(&m);
            let text = a.channel.and_then(|c| a.s.messages.get(&c)).and_then(|l| l.msgs.iter().find(|x| x.id == mid)).map(|x| x.content.clone());
            if let Some(t) = text {
                a.copy(&t);
            }
        })
    });
    act.on_copy(|t| with_app(move |a| a.copy(&t)));
    act.on_copy_link(|m| {
        with_app(move |a| {
            let Some(c) = a.channel else { return };
            let g = a.guild.map(|g| g.to_string()).unwrap_or_else(|| "@me".into());
            a.copy(&format!("https://discord.com/channels/{g}/{c}/{m}"));
        })
    });
    act.on_react(|m, k| with_app(move |a| a.toggle_reaction(id(&m), k.to_string())));
    act.on_pick_emoji(|m| with_app(move |a| a.open_emoji_picker(if m.is_empty() { None } else { Some(id(&m)) })));
    act.on_open_profile(|u| with_app(move |a| a.open_profile(id(&u))));
    act.on_open_image(|url, open, w, h| {
        with_app(move |a| {
            let Some(ui) = a.ui.upgrade() else { return };
            if url.is_empty() {
                a.open_url(&open);
                return;
            }
            // pede uma versão maior para o visualizador
            let (vw, vh) = util::fit(w as u32 * 4, h as u32 * 4, 1600, 1200);
            ui.set_image_url(url.clone());
            ui.set_image_open_url(open);
            ui.set_image_w(vw as i32);
            ui.set_image_h(vh as i32);
            ui.set_show_image(true);
        })
    });
    act.on_jump(|m, c| with_app(move |a| a.jump(id(&m), id(&c))));
    act.on_poll_vote(|m, opt| {
        with_app(move |a| {
            let Some(c) = a.channel else { return };
            let mid = id(&m);
            let Some(msg) = a.s.messages.get(&c).and_then(|l| l.msgs.iter().find(|x| x.id == mid)) else { return };
            let Some(poll) = &msg.poll else { return };
            let mine: Vec<u32> = poll.results.as_ref().map(|r| r.answer_counts.iter().filter(|x| x.me_voted).map(|x| x.id).collect()).unwrap_or_default();
            let opt = opt as u32;
            let answers = if mine.contains(&opt) {
                mine.into_iter().filter(|x| *x != opt).collect()
            } else if poll.allow_multiselect {
                let mut v = mine;
                v.push(opt);
                v
            } else {
                vec![opt]
            };
            a.send(Cmd::PollVote { channel: c, msg: mid, answers });
        })
    });
    act.on_retry(|m| with_app(move |a| a.retry(id(&m))));
    act.on_open_thread(|t| with_app(move |a| a.select_channel(id(&t))));
    act.on_mark_unread(|m| with_app(move |a| a.mark_unread(id(&m))));

}
