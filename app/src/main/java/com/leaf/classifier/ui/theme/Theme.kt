package com.leaf.classifier.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── Green palette ──────────────────────────────────────────────
val Green900  = Color(0xFF1B5E20)
val Green800  = Color(0xFF2E7D32)
val Green700  = Color(0xFF388E3C)
val Green600  = Color(0xFF43A047)
val Green400  = Color(0xFF66BB6A)
val Green200  = Color(0xFFA5D6A7)
val Green50   = Color(0xFFE8F5E9)

val Teal700   = Color(0xFF00796B)
val Teal200   = Color(0xFF80CBC4)

val OnGreen   = Color(0xFFFFFFFF)
val Surface   = Color(0xFFF1F8E9)
val OnSurface = Color(0xFF1B5E20)

// ── Light color scheme ─────────────────────────────────────────
private val LightColors = lightColorScheme(
    primary            = Green700,
    onPrimary          = OnGreen,
    primaryContainer   = Green200,
    onPrimaryContainer = Green900,
    secondary          = Teal700,
    onSecondary        = OnGreen,
    secondaryContainer = Teal200,
    onSecondaryContainer = Color(0xFF004D40),
    background         = Surface,
    onBackground       = OnSurface,
    surface            = Color(0xFFFFFFFF),
    onSurface          = OnSurface,
    surfaceVariant     = Green50,
    onSurfaceVariant   = Green800,
    outline            = Green600,
)

// ── App Theme ──────────────────────────────────────────────────
@Composable
fun LeafClassifierTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
