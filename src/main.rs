//! Binário de desktop do Metrocord.

#![cfg_attr(all(not(debug_assertions), target_os = "windows"), windows_subsystem = "windows")]

fn main() -> Result<(), slint::PlatformError> {
    metrocord::run()
}
