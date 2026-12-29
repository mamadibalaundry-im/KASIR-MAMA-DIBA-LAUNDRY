package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val SoftBlueSerenityScheme = lightColorScheme(
    primary = SkyPrimary,
    onPrimary = PureWhite,
    primaryContainer = SkyLight,
    onPrimaryContainer = NavyDeep,
    secondary = NavySoft,
    onSecondary = PureWhite,
    secondaryContainer = ColorTokens.SecondaryContainer,
    onSecondaryContainer = NavyDeep,
    tertiary = EmeraldPrimary,
    onTertiary = PureWhite,
    background = SkyMist,
    onBackground = NavyDeep,
    surface = PureWhite,
    onSurface = NavyDeep,
    surfaceVariant = SkyLight,
    onSurfaceVariant = SlateText,
    outline = SlateBorder,
    outlineVariant = IceBorder,
    error = PayUnpaid,
    onError = PureWhite,
    errorContainer = PayUnpaidBg,
    onErrorContainer = PayUnpaid,
)

private object ColorTokens {
    val SecondaryContainer = androidx.compose.ui.graphics.Color(0xFFDBEAFE)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MamaDibaTheme(
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.8f, 1.5f),
    )
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = SoftBlueSerenityScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
