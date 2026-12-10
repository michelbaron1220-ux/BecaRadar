package com.michel.becaradar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Modo claro: naranja principal, morado de acento, fondo crema y tarjetas blancas.
private val EsquemaClaro = lightColorScheme(
    primary = Naranja,
    onPrimary = Color.White,
    primaryContainer = Durazno,
    onPrimaryContainer = DuraznoTexto,
    secondary = Morado,
    onSecondary = Color.White,
    secondaryContainer = Lila,
    onSecondaryContainer = LilaTexto,
    tertiary = Lavanda,
    onTertiary = LilaTexto,
    tertiaryContainer = Lila,
    onTertiaryContainer = LilaTexto,
    background = Crema,
    onBackground = Tinta,
    surface = Crema,
    onSurface = Tinta,
    surfaceVariant = Color.White,
    onSurfaceVariant = TintaSuave,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Borde,
    outlineVariant = Borde,
)

// Modo oscuro: los mismos colores, más claros para que se lean sobre fondo oscuro.
private val EsquemaOscuro = darkColorScheme(
    primary = NaranjaOscuro,
    onPrimary = Color(0xFF3A0F00),
    primaryContainer = Color(0xFF5E2410),
    onPrimaryContainer = Durazno,
    secondary = MoradoOscuro,
    onSecondary = Color(0xFF2A0E6B),
    secondaryContainer = Color(0xFF3E1F86),
    onSecondaryContainer = Lila,
    tertiary = Lavanda,
    onTertiary = Color(0xFF2A0E6B),
    tertiaryContainer = Color(0xFF3E1F86),
    onTertiaryContainer = Lila,
    background = FondoOscuro,
    onBackground = TextoOscuro,
    surface = FondoOscuro,
    onSurface = TextoOscuro,
    surfaceVariant = TarjetaOscura,
    onSurfaceVariant = TextoOscuroSuave,
    surfaceContainerLowest = TarjetaOscura,
    surfaceContainerLow = TarjetaOscura,
    surfaceContainer = TarjetaOscura,
    surfaceContainerHigh = TarjetaOscura,
    surfaceContainerHighest = TarjetaOscura,
    outline = Color(0xFF4A3F58),
    outlineVariant = Color(0xFF4A3F58),
)

// Tema de BecaRadar. Usa siempre los colores de la marca (no los automáticos de Android 12+).
@Composable
fun BecaRadarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        shapes = Formas,
        content = content,
    )
}
