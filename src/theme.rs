//! Gera o esquema de cores Material 3 a partir da cor-semente (Material You).

use material_colors::{color::Argb, theme::ThemeBuilder};
use slint::{Color, ComponentHandle};

use crate::{AppWindow, Theme};

fn c(a: Argb) -> Color {
    Color::from_argb_u8(a.alpha, a.red, a.green, a.blue)
}

pub fn apply(app: &AppWindow, mode: i32, seed: u32, system_dark: bool) {
    let theme = ThemeBuilder::with_source(Argb::from_u32(seed | 0xff00_0000)).build();
    let dark = match mode {
        1 | 3 => true,
        2 => false,
        _ => system_dark,
    };
    let s = if dark { &theme.schemes.dark } else { &theme.schemes.light };
    let t = app.global::<Theme>();
    t.set_dark(dark);
    t.set_primary(c(s.primary));
    t.set_on_primary(c(s.on_primary));
    t.set_primary_container(c(s.primary_container));
    t.set_on_primary_container(c(s.on_primary_container));
    t.set_secondary(c(s.secondary));
    t.set_on_secondary(c(s.on_secondary));
    t.set_secondary_container(c(s.secondary_container));
    t.set_on_secondary_container(c(s.on_secondary_container));
    t.set_tertiary(c(s.tertiary));
    t.set_tertiary_container(c(s.tertiary_container));
    t.set_on_tertiary_container(c(s.on_tertiary_container));
    t.set_error(c(s.error));
    t.set_on_error(c(s.on_error));
    t.set_error_container(c(s.error_container));
    t.set_on_error_container(c(s.on_error_container));
    t.set_on_surface(c(s.on_surface));
    t.set_on_surface_variant(c(s.on_surface_variant));
    t.set_outline(c(s.outline));
    t.set_outline_variant(c(s.outline_variant));
    t.set_inverse_surface(c(s.inverse_surface));
    t.set_inverse_on_surface(c(s.inverse_on_surface));
    t.set_inverse_primary(c(s.inverse_primary));
    if mode == 3 {
        // AMOLED: superfícies pretas, contêineres levemente elevados
        let black = Color::from_rgb_u8(0, 0, 0);
        t.set_surface(black);
        t.set_surface_container_lowest(black);
        t.set_surface_container_low(Color::from_rgb_u8(8, 8, 10));
        t.set_surface_container(Color::from_rgb_u8(14, 14, 17));
        t.set_surface_container_high(c(s.surface_container_low));
        t.set_surface_container_highest(c(s.surface_container));
    } else {
        t.set_surface(c(s.surface));
        t.set_surface_container_lowest(c(s.surface_container_lowest));
        t.set_surface_container_low(c(s.surface_container_low));
        t.set_surface_container(c(s.surface_container));
        t.set_surface_container_high(c(s.surface_container_high));
        t.set_surface_container_highest(c(s.surface_container_highest));
    }
}

pub fn hex(col: Color) -> String {
    format!("#{:02x}{:02x}{:02x}", col.red(), col.green(), col.blue())
}
