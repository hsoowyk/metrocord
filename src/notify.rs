//! Notificações na área de trabalho (opcional, feature "notifications").

pub fn show(title: &str, body: &str) {
    #[cfg(feature = "notifications")]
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
    #[cfg(not(feature = "notifications"))]
    {
        let _ = (title, body);
    }
}
