package com.michel.becaradar.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michel.becaradar.R

// Letra Nunito (redondeada, como el nombre del logo). Licencia libre OFL: ver licencias/Nunito-OFL.txt
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

private fun estilo(tamano: Int, alto: Int, peso: FontWeight) =
    TextStyle(fontFamily = Nunito, fontWeight = peso, fontSize = tamano.sp, lineHeight = alto.sp)

// Tamaños de letra de la app.
val Typography = Typography(
    displaySmall = estilo(34, 42, FontWeight.ExtraBold),
    headlineLarge = estilo(30, 38, FontWeight.ExtraBold),
    headlineMedium = estilo(26, 34, FontWeight.ExtraBold),
    headlineSmall = estilo(22, 30, FontWeight.ExtraBold),
    titleLarge = estilo(20, 28, FontWeight.ExtraBold),
    titleMedium = estilo(17, 24, FontWeight.ExtraBold),
    titleSmall = estilo(15, 22, FontWeight.SemiBold),
    bodyLarge = estilo(16, 24, FontWeight.Normal),
    bodyMedium = estilo(15, 22, FontWeight.Normal),
    bodySmall = estilo(13, 18, FontWeight.Normal),
    labelLarge = estilo(15, 20, FontWeight.ExtraBold),
    labelMedium = estilo(13, 18, FontWeight.SemiBold),
    labelSmall = estilo(12, 16, FontWeight.SemiBold),
)

// Esquinas bien redondeadas, como en tu referencia.
val Formas = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
