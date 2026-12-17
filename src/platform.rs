//! Diferenças entre plataformas: onde guardar dados, abrir links, notificar
//! e quais certificados raiz usar. No Android tudo passa por JNI.

use std::path::PathBuf;
use std::sync::OnceLock;

/// Verdadeiro quando a interface deve se comportar como app de celular
/// (no desktop, `METROCORD_MOBILE=1` simula isso para testes).
pub fn mobile() -> bool {
    cfg!(target_os = "android") || std::env::var_os("METROCORD_MOBILE").is_some()
}

/// Manda o app para segundo plano (botão "voltar" na tela inicial).
pub fn move_to_back() {
    #[cfg(target_os = "android")]
    {
        let _ = android::move_to_back();
    }
}

static DATA_DIR: OnceLock<PathBuf> = OnceLock::new();

/// Define o diretório de dados (no Android, o diretório interno do app).
#[allow(dead_code)]
pub fn set_data_dir(dir: Option<PathBuf>) {
    if let Some(d) = dir {
        let _ = DATA_DIR.set(d);
    }
}

/// Diretório onde fica o `config.json`.
pub fn data_dir() -> Option<PathBuf> {
    if let Some(d) = DATA_DIR.get() {
        return Some(d.clone());
    }
    #[cfg(not(target_os = "android"))]
    {
        dirs::config_dir().map(|p| p.join("metrocord"))
    }
    #[cfg(target_os = "android")]
    {
        None
    }
}

/// Abre um link no navegador (ou no app que trata o link).
pub fn open_url(url: &str) {
    #[cfg(not(target_os = "android"))]
    {
        let _ = open::that_detached(url);
    }
    #[cfg(target_os = "android")]
    {
        if let Err(e) = android::open_url(url) {
            eprintln!("metrocord: não abriu {url}: {e}");
        }
    }
}

/// Mostra uma notificação do sistema.
pub fn notify(title: &str, body: &str, tag: u64) {
    #[cfg(target_os = "android")]
    {
        if let Err(e) = android::notify(title, body, tag) {
            eprintln!("metrocord: notificação falhou: {e}");
        }
    }
    #[cfg(not(target_os = "android"))]
    {
        let _ = tag;
        crate::notify::show(title, body);
    }
}

/// No Android 13+ é preciso pedir permissão para notificar.
pub fn request_notification_permission() {
    #[cfg(target_os = "android")]
    {
        if let Err(e) = android::request_notification_permission() {
            eprintln!("metrocord: pedido de permissão falhou: {e}");
        }
    }
}

/// Configuração TLS com os certificados raiz do sistema Android.
/// (O verificador padrão do reqwest precisa de código Java que um APK nativo não tem.)
#[cfg(target_os = "android")]
pub fn tls_config(alpn: &[&[u8]]) -> std::sync::Arc<rustls::ClientConfig> {
    use rustls_pki_types::CertificateDer;
    use rustls_pki_types::pem::PemObject;
    static ROOTS: OnceLock<std::sync::Arc<rustls::RootCertStore>> = OnceLock::new();
    let roots = ROOTS
        .get_or_init(|| {
            let mut store = rustls::RootCertStore::empty();
            // Android 14+ guarda as raízes no módulo APEX do Conscrypt; versões antigas, em /system.
            for dir in ["/apex/com.android.conscrypt/cacerts", "/system/etc/security/cacerts"] {
                let Ok(rd) = std::fs::read_dir(dir) else { continue };
                for entry in rd.flatten() {
                    let Ok(bytes) = std::fs::read(entry.path()) else { continue };
                    for cert in CertificateDer::pem_slice_iter(&bytes).flatten() {
                        let _ = store.add(cert);
                    }
                }
                if !store.is_empty() {
                    break;
                }
            }
            std::sync::Arc::new(store)
        })
        .clone();
    let mut cfg = rustls::ClientConfig::builder().with_root_certificates(roots).with_no_client_auth();
    cfg.alpn_protocols = alpn.iter().map(|p| p.to_vec()).collect();
    std::sync::Arc::new(cfg)
}

#[cfg(target_os = "android")]
mod android {
    use jni::objects::{JObject, JValue};
    use jni::{JNIEnv, JavaVM};

    type R<T> = Result<T, String>;

    fn with_env<T>(f: impl FnOnce(&mut JNIEnv, &JObject) -> jni::errors::Result<T>) -> R<T> {
        let ctx = ndk_context::android_context();
        let vm = unsafe { JavaVM::from_raw(ctx.vm().cast()) }.map_err(|e| e.to_string())?;
        let mut env = vm.attach_current_thread().map_err(|e| e.to_string())?;
        let activity = unsafe { JObject::from_raw(ctx.context().cast()) };
        let r = env.with_local_frame(32, |env| f(env, &activity));
        if env.exception_check().unwrap_or(false) {
            let _ = env.exception_describe();
            let _ = env.exception_clear();
        }
        r.map_err(|e| e.to_string())
    }

    fn sdk_int(env: &mut JNIEnv) -> jni::errors::Result<i32> {
        env.get_static_field("android/os/Build$VERSION", "SDK_INT", "I")?.i()
    }

    pub fn open_url(url: &str) -> R<()> {
        with_env(|env, activity| {
            let jurl = env.new_string(url)?;
            let uri = env
                .call_static_method("android/net/Uri", "parse", "(Ljava/lang/String;)Landroid/net/Uri;", &[JValue::Object(&jurl)])?
                .l()?;
            let action = env.new_string("android.intent.action.VIEW")?;
            let intent = env.new_object(
                "android/content/Intent",
                "(Ljava/lang/String;Landroid/net/Uri;)V",
                &[JValue::Object(&action), JValue::Object(&uri)],
            )?;
            // FLAG_ACTIVITY_NEW_TASK
            env.call_method(&intent, "addFlags", "(I)Landroid/content/Intent;", &[JValue::Int(0x1000_0000)])?;
            env.call_method(activity, "startActivity", "(Landroid/content/Intent;)V", &[JValue::Object(&intent)])?;
            Ok(())
        })
    }

    pub fn move_to_back() -> R<()> {
        with_env(|env, activity| {
            env.call_method(activity, "moveTaskToBack", "(Z)Z", &[JValue::Bool(1)])?;
            Ok(())
        })
    }

    pub fn request_notification_permission() -> R<()> {
        with_env(|env, activity| {
            if sdk_int(env)? < 33 {
                return Ok(());
            }
            let perm = env.new_string("android.permission.POST_NOTIFICATIONS")?;
            let granted = env
                .call_method(activity, "checkSelfPermission", "(Ljava/lang/String;)I", &[JValue::Object(&perm)])?
                .i()?;
            if granted == 0 {
                return Ok(());
            }
            let arr = env.new_object_array(1, "java/lang/String", &perm)?;
            env.call_method(activity, "requestPermissions", "([Ljava/lang/String;I)V", &[JValue::Object(&arr), JValue::Int(1)])?;
            Ok(())
        })
    }

    pub fn notify(title: &str, body: &str, tag: u64) -> R<()> {
        with_env(|env, activity| {
            const CHANNEL: &str = "mensagens";
            let svc = env.new_string("notification")?;
            let nm = env
                .call_method(activity, "getSystemService", "(Ljava/lang/String;)Ljava/lang/Object;", &[JValue::Object(&svc)])?
                .l()?;
            let ch_id = env.new_string(CHANNEL)?;
            // Canal de notificação (Android 8+); criar de novo é inofensivo.
            let ch_name = env.new_string("Mensagens")?;
            let channel = env.new_object(
                "android/app/NotificationChannel",
                "(Ljava/lang/String;Ljava/lang/CharSequence;I)V",
                &[JValue::Object(&ch_id), JValue::Object(&ch_name), JValue::Int(4)], // IMPORTANCE_HIGH
            )?;
            env.call_method(&nm, "createNotificationChannel", "(Landroid/app/NotificationChannel;)V", &[JValue::Object(&channel)])?;

            let builder = env.new_object(
                "android/app/Notification$Builder",
                "(Landroid/content/Context;Ljava/lang/String;)V",
                &[JValue::Object(activity), JValue::Object(&ch_id)],
            )?;
            let icon = env.get_static_field("android/R$drawable", "sym_action_chat", "I")?.i()?;
            let jt = env.new_string(title)?;
            let jb = env.new_string(body)?;
            env.call_method(&builder, "setSmallIcon", "(I)Landroid/app/Notification$Builder;", &[JValue::Int(icon)])?;
            env.call_method(&builder, "setContentTitle", "(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;", &[JValue::Object(&jt)])?;
            env.call_method(&builder, "setContentText", "(Ljava/lang/CharSequence;)Landroid/app/Notification$Builder;", &[JValue::Object(&jb)])?;
            env.call_method(&builder, "setAutoCancel", "(Z)Landroid/app/Notification$Builder;", &[JValue::Bool(1)])?;

            // Tocar na notificação traz o app de volta.
            let pm = env.call_method(activity, "getPackageManager", "()Landroid/content/pm/PackageManager;", &[])?.l()?;
            let pkg = env.call_method(activity, "getPackageName", "()Ljava/lang/String;", &[])?.l()?;
            let launch = env
                .call_method(&pm, "getLaunchIntentForPackage", "(Ljava/lang/String;)Landroid/content/Intent;", &[JValue::Object(&pkg)])?
                .l()?;
            if !launch.is_null() {
                // FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT
                let pi = env
                    .call_static_method(
                        "android/app/PendingIntent",
                        "getActivity",
                        "(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;",
                        &[JValue::Object(activity), JValue::Int(0), JValue::Object(&launch), JValue::Int(0x0400_0000 | 0x0800_0000)],
                    )?
                    .l()?;
                env.call_method(&builder, "setContentIntent", "(Landroid/app/PendingIntent;)Landroid/app/Notification$Builder;", &[JValue::Object(&pi)])?;
            }
            let notification = env.call_method(&builder, "build", "()Landroid/app/Notification;", &[])?.l()?;
            let id = (tag ^ (tag >> 32)) as i32;
            env.call_method(&nm, "notify", "(ILandroid/app/Notification;)V", &[JValue::Int(id), JValue::Object(&notification)])?;
            Ok(())
        })
    }
}
