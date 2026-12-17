package app.metrocord.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.metrocord.Client

private val BrandDark = darkColorScheme(
    primary = Color(0xFFBEC2FF), onPrimary = Color(0xFF1D2678), primaryContainer = Color(0xFF353E90), onPrimaryContainer = Color(0xFFE0E0FF),
    secondary = Color(0xFFC5C4DD), onSecondary = Color(0xFF2E2F42), secondaryContainer = Color(0xFF444559), onSecondaryContainer = Color(0xFFE1E0F9),
    tertiary = Color(0xFFE8B9D5), onTertiary = Color(0xFF46263B), tertiaryContainer = Color(0xFF5F3C52), onTertiaryContainer = Color(0xFFFFD8EE),
    background = Color(0xFF131318), onBackground = Color(0xFFE4E1E9), surface = Color(0xFF131318), onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF46464F), onSurfaceVariant = Color(0xFFC7C5D0), outline = Color(0xFF918F9A), outlineVariant = Color(0xFF46464F),
    surfaceContainerLowest = Color(0xFF0E0E13), surfaceContainerLow = Color(0xFF1B1B21), surfaceContainer = Color(0xFF1F1F25),
    surfaceContainerHigh = Color(0xFF2A292F), surfaceContainerHighest = Color(0xFF35343A),
)

private fun ColorScheme.amoled() = copy(
    background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0C), surfaceContainer = Color(0xFF111114),
    surfaceContainerHigh = Color(0xFF18181C), surfaceContainerHighest = Color(0xFF202025),
)

@Composable
fun MetrocordTheme(content: @Composable () -> Unit) {
    val p = Client.prefs
    val dark = when (p.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    val dynamic = p.dynamicColor && Build.VERSION.SDK_INT >= 31
    var scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(ctx)
        dynamic -> dynamicLightColorScheme(ctx)
        dark -> BrandDark
        else -> expressiveLightColorScheme()
    }
    if (dark && p.amoled) scheme = scheme.amoled()
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
}
