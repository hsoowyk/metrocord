//! Notificações na área de trabalho (opcional, feature "notifications").

#[allow(dead_code)]
pub fn show(title: &str, body: &str) {
    #[cfg(all(feature = "notifications", not(target_os = "android")))]
    {
        let (title, body) = (title.to_string(), body.to_string());
        std::thread::spawn(move || {
            let _ = notify_rust::Notification::new()
                .appname("Metrocord")
                .summary(&title)
                .body(&body)
                .timeout(notify_rust::Timeout::Milliseconds(6000))
                .show();
        });
    }
    #[cfg(any(not(feature = "notifications"), target_os = "android"))]
    {
        let _ = (title, body);
    }
}
