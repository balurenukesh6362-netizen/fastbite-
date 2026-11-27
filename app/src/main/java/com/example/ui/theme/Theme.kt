package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FastBiteDarkColorScheme = darkColorScheme(
    primary = DarkOrangePrimary,
    onPrimary = DarkOrangeOnPrimary,
    primaryContainer = BiteEspresso,
    onPrimaryContainer = BiteOrangeLight,
    secondary = DarkBasilSecondary,
    onSecondary = DarkBasilOnSecondary,
    secondaryContainer = BasilGreenDark,
    onSecondaryContainer = BasilGreenLight,
    tertiary = DarkSaffronTertiary,
    onTertiary = DarkSaffronOnTertiary,
    tertiaryContainer = SaffronGoldDark,
    onTertiaryContainer = SaffronGoldLight,
    background = DarkEmberBackground,
    onBackground = DarkWarmText,
    surface = DarkEmberSurface,
    onSurface = DarkWarmText,
    surfaceVariant = DarkEmberContainer,
    onSurfaceVariant = DarkWarmMuted,
    surfaceContainerLow = DarkEmberSurface,
    surfaceContainer = DarkEmberContainer,
    surfaceContainerHigh = DarkEmberContainerHigh,
    outline = ColorTokens.DarkOutline,
    error = ColorTokens.DarkError,
    onError = ColorTokens.DarkOnError,
)

private object ColorTokens {
    val DarkOutline = androidx.compose.ui.graphics.Color(0xFF53453B)
    val DarkError = androidx.compose.ui.graphics.Color(0xFFFFB4AB)
    val DarkOnError = androidx.compose.ui.graphics.Color(0xFF690005)
}

private val FastBiteLightColorScheme = lightColorScheme(
    primary = BiteOrange,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = BiteOrangeLight,
    onPrimaryContainer = BiteEspresso,
    secondary = BasilGreen,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = BasilGreenLight,
    onSecondaryContainer = BasilGreenDark,
    tertiary = SaffronGold,
    onTertiary = androidx.compose.ui.graphics.Color.White,
    tertiaryContainer = SaffronGoldLight,
    onTertiaryContainer = SaffronGoldDark,
    background = IvoryBackground,
    onBackground = CharcoalInk,
    surface = CreamSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmContainer,
    onSurfaceVariant = MutedCocoa,
    surfaceContainerLow = WarmContainerLow,
    surfaceContainer = WarmContainer,
    surfaceContainerHigh = WarmContainerHigh,
    outline = WarmOutline,
    error = CrimsonError,
    onError = androidx.compose.ui.graphics.Color.White,
    errorContainer = CrimsonErrorLight,
)

val FastBiteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FastBiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) FastBiteDarkColorScheme else FastBiteLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FastBiteShapes,
        content = content
    )
}
