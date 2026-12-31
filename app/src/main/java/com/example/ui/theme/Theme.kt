package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CoolTechLightColorScheme = lightColorScheme(
    primary = CoolBluePrimary,
    onPrimary = Color.White,
    primaryContainer = CoolBlueLight,
    onPrimaryContainer = CoolBlueDark,
    secondary = CoolBlueMedium,
    onSecondary = Color.White,
    secondaryContainer = CoolBlueTint,
    onSecondaryContainer = CoolTextPrimary,
    tertiary = CoolSuccess,
    onTertiary = Color.White,
    tertiaryContainer = CoolSuccessBg,
    onTertiaryContainer = CoolSuccess,
    background = CoolBackground,
    onBackground = CoolTextPrimary,
    surface = CoolSurface,
    onSurface = CoolTextPrimary,
    surfaceVariant = CoolSurfaceVariant,
    onSurfaceVariant = CoolTextSecondary,
    outline = CoolBorder,
    outlineVariant = CoolDivider,
    error = CoolError,
    onError = Color.White,
    errorContainer = CoolErrorBg,
    onErrorContainer = CoolError
)

val CoolTechShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CoolTechTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = CoolTechLightColorScheme,
        typography = CoolTechTypography,
        shapes = CoolTechShapes,
        content = content
    )
}
