package app.gurmangid.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Terracotta = Color(0xFFC8553D)
val Saffron = Color(0xFFF2C14E)
val Olive = Color(0xFF5B7F4A)
val Cream = Color(0xFFFFFBF5)

val ProteinColor = Color(0xFF3D7DC8)
val FatColor = Color(0xFFE0A030)
val CarbColor = Color(0xFF5B9F4A)
val KcalColor = Terracotta

private val Light = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD2),
    onPrimaryContainer = Color(0xFF3E0500),
    secondary = Color(0xFF9A6B00),
    secondaryContainer = Color(0xFFFFE8B5),
    onSecondaryContainer = Color(0xFF2E2000),
    tertiary = Olive,
    tertiaryContainer = Color(0xFFD9EDC9),
    onTertiaryContainer = Color(0xFF13200A),
    background = Cream,
    surface = Cream,
    surfaceVariant = Color(0xFFF4E9DF),
    surfaceContainer = Color(0xFFF8EFE6),
    surfaceContainerHigh = Color(0xFFF3E8DE),
    surfaceContainerLow = Color(0xFFFCF4EC),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB4A3),
    onPrimary = Color(0xFF5F1505),
    primaryContainer = Color(0xFF8A3A26),
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = Saffron,
    secondaryContainer = Color(0xFF5A4300),
    onSecondaryContainer = Color(0xFFFFE8B5),
    tertiary = Color(0xFFB0D39C),
    tertiaryContainer = Color(0xFF2F4A23),
    onTertiaryContainer = Color(0xFFD9EDC9),
    background = Color(0xFF1C1714),
    surface = Color(0xFF1C1714),
    surfaceVariant = Color(0xFF3A302A),
    surfaceContainer = Color(0xFF28211D),
    surfaceContainerHigh = Color(0xFF332A25),
    surfaceContainerLow = Color(0xFF231C19),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    )
}

@Composable
fun GurmanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        content = content,
    )
}
