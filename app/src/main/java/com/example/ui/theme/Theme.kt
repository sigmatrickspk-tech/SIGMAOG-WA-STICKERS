package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SigmaDarkColorScheme = darkColorScheme(
    primary = WhatsAppEmerald,
    onPrimary = Color(0xFF04210F),
    primaryContainer = EmeraldDark,
    onPrimaryContainer = EmeraldGlow,
    secondary = CyberGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = CyberGold,
    tertiary = HyperMagenta,
    onTertiary = Color.White,
    tertiaryContainer = MagentaContainer,
    onTertiaryContainer = Color(0xFFFFB2CF),
    background = ObsidianBg,
    onBackground = SoftWhite,
    surface = CarbonSurface,
    onSurface = SoftWhite,
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = MutedSlate,
    outline = OutlineCarbon,
    error = DangerRed,
    onError = Color.White
)

private val SigmaLightColorScheme = lightColorScheme(
    primary = Color(0xFF128C7E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F8E4),
    onPrimaryContainer = Color(0xFF04210F),
    secondary = Color(0xFFD98B00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF0C2),
    onSecondaryContainer = Color(0xFF3A2400),
    tertiary = HyperMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E7),
    onTertiaryContainer = Color(0xFF4A0823),
    background = LightBg,
    onBackground = DarkInk,
    surface = LightSurface,
    onSurface = DarkInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val SigmaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SigmaOGTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SigmaDarkColorScheme else SigmaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SigmaShapes,
        content = content
    )
}
