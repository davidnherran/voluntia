package org.rise.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * RISE design language — inspired by Airbnb's calm, spacious, trustworthy feel but with its own
 * warm, human identity: pine green as the brand anchor, a warm terracotta for primary actions,
 * amber for celebration. Generous whitespace, soft rounded cards, clear type hierarchy. Built for
 * people under stress: large text, high contrast, obvious primary actions.
 */

// Brand palette — Airbnb-inspired: coral/salmon primary, navy as the deep brand tone, clean white.
private val Rausch = Color(0xFFFF5A5F)        // signature coral
private val RauschDeep = Color(0xFFE04852)
private val RauschSoft = Color(0xFFFFE4E4)    // light salmon container
private val Navy = Color(0xFF2B3A48)          // deep brand tone (headers, emphasis)
private val NavyDeep = Color(0xFF1E2A36)
private val NavySoft = Color(0xFFE8EDF1)      // light blue-gray container
private val Coral = Color(0xFFFF8A73)         // warm accent
private val Cloud = Color(0xFFFFFFFF)         // surface (white)
private val Mist = Color(0xFFF3F4F6)          // surface variant (light gray)
private val Ink = Color(0xFF222B31)
private val Muted = Color(0xFF6B7580)
private val Success = Color(0xFF0FA3A0)        // teal for verified/completed — not the old pine green
private val Warning = Color(0xFFCC7A1B)
private val Danger = Color(0xFFD64550)

// Extra semantic colors not in Material's scheme, exposed via a local.
data class RiseExtras(
    val amber: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val muted: Color,
    val brand: Color,
    val brandContainer: Color,
    val onBrandContainer: Color,
)

val LocalRiseExtras = staticCompositionLocalOf {
    RiseExtras(Coral, Success, Warning, Danger, Muted, Navy, NavySoft, NavyDeep)
}

private val LightColors = lightColorScheme(
    primary = Rausch,
    onPrimary = Color.White,
    primaryContainer = RauschSoft,
    onPrimaryContainer = Color(0xFF8F2E31),
    secondary = Navy,
    onSecondary = Color.White,
    secondaryContainer = NavySoft,
    onSecondaryContainer = NavyDeep,
    tertiary = Coral,
    onTertiary = Color(0xFF4A1B10),
    background = Cloud,
    onBackground = Ink,
    surface = Cloud,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = Muted,
    outline = Color(0xFFE2E4E8),
    outlineVariant = Color(0xFFEDEEF1),
    error = Danger,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7A7E),
    onPrimary = Color(0xFF4A1113),
    primaryContainer = Color(0xFF7A2C30),
    onPrimaryContainer = RauschSoft,
    secondary = Color(0xFF9FB2C2),
    onSecondary = Color(0xFF1E2A36),
    secondaryContainer = Color(0xFF324454),
    onSecondaryContainer = NavySoft,
    tertiary = Coral,
    onTertiary = Color(0xFF4A1B10),
    background = Color(0xFF161E26),
    onBackground = Color(0xFFECEFF2),
    surface = Color(0xFF161E26),
    onSurface = Color(0xFFECEFF2),
    surfaceVariant = Color(0xFF26313C),
    onSurfaceVariant = Color(0xFFAFBAC4),
    outline = Color(0xFF3A4650),
    outlineVariant = Color(0xFF26313C),
    error = Color(0xFFF2A6A6),
    onError = Color(0xFF3A0A0C),
)

private val RiseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val RiseType = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    )
}

@Composable
fun RiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val extras = if (darkTheme) {
        RiseExtras(Coral, Color(0xFF4FD1CE), Color(0xFFE0A64E), Color(0xFFF2A6A6),
            Color(0xFFAFBAC4), Color(0xFF9FB2C2), Color(0xFF324454), NavySoft)
    } else {
        RiseExtras(Coral, Success, Warning, Danger, Muted, Navy, NavySoft, NavyDeep)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalRiseExtras provides extras) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = RiseType,
            shapes = RiseShapes,
            content = content,
        )
    }
}

/** Convenience accessor for RISE's extra semantic colors. */
object RiseColors {
    val extras: RiseExtras
        @Composable get() = LocalRiseExtras.current
}
