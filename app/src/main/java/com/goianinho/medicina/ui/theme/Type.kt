package com.goianinho.medicina.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.goianinho.medicina.R

// Plus Jakarta Sans (OFL), 4 pesos estáticos no APK (§3.2 do spec)
val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

private fun estilo(tamanho: Int, peso: FontWeight, altura: Float? = null) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = peso,
    fontSize = tamanho.sp,
    lineHeight = if (altura != null) (tamanho * altura).sp else TextStyle.Default.lineHeight
)

val Typography = Typography(
    displaySmall = estilo(28, FontWeight.Bold, 1.2f),
    headlineSmall = estilo(24, FontWeight.Bold),
    titleLarge = estilo(20, FontWeight.Bold),
    titleMedium = estilo(17, FontWeight.Bold),
    titleSmall = estilo(16, FontWeight.Bold),
    bodyLarge = estilo(15, FontWeight.Normal, 1.45f),
    bodyMedium = estilo(14, FontWeight.Normal, 1.45f),
    bodySmall = estilo(13, FontWeight.Normal),
    labelLarge = estilo(15, FontWeight.SemiBold),
    labelMedium = estilo(13, FontWeight.SemiBold),
    labelSmall = estilo(12, FontWeight.Bold).copy(letterSpacing = 0.02.em)
)
