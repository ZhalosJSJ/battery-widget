package com.fotogasto.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Claro = lightColorScheme(
    primary = Color(0xFF0B6B4F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE8DC),
    onPrimaryContainer = Color(0xFF06382A),
    secondary = Color(0xFF0B6B4F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE8DC),
    onSecondaryContainer = Color(0xFF06382A),
    background = Color(0xFFF5F7F6),
    onBackground = Color(0xFF17211D),
    surface = Color(0xFFF5F7F6),
    onSurface = Color(0xFF17211D),
    surfaceVariant = Color(0xFFE3E9E6),
    onSurfaceVariant = Color(0xFF52605A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFF3F1),
    surfaceContainer = Color(0xFFEAEFEC),
    surfaceContainerHigh = Color(0xFFE5EBE8),
    surfaceContainerHighest = Color(0xFFDFE6E2),
    outline = Color(0xFF7C8A84),
    outlineVariant = Color(0xFFCCD5D1),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF5CC79C),
    onPrimary = Color(0xFF00291C),
    primaryContainer = Color(0xFF134D3A),
    onPrimaryContainer = Color(0xFFCDE8DC),
    secondary = Color(0xFF5CC79C),
    onSecondary = Color(0xFF00291C),
    secondaryContainer = Color(0xFF134D3A),
    onSecondaryContainer = Color(0xFFCDE8DC),
    background = Color(0xFF101614),
    onBackground = Color(0xFFE4EAE7),
    surface = Color(0xFF101614),
    onSurface = Color(0xFFE4EAE7),
    surfaceVariant = Color(0xFF2A332F),
    onSurfaceVariant = Color(0xFFA7B4AE),
    surfaceContainerLowest = Color(0xFF181F1C),
    surfaceContainerLow = Color(0xFF181F1C),
    surfaceContainer = Color(0xFF1C2421),
    surfaceContainerHigh = Color(0xFF242D29),
    surfaceContainerHighest = Color(0xFF2D3733),
    outline = Color(0xFF7F8D87),
    outlineVariant = Color(0xFF36413C),
)

/** Cifras de ancho fijo, para que los montos queden alineados en columna. */
fun TextStyle.cifras() = copy(fontFeatureSettings = "tnum")

private val Letras = Typography().run {
    copy(
        displayMedium = displayMedium.copy(fontSize = 44.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun TemaFotogasto(oscuro: Boolean = isSystemInDarkTheme(), contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (oscuro) Oscuro else Claro, typography = Letras, content = contenido)
}
