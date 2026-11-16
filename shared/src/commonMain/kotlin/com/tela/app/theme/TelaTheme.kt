package com.tela.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalTelaColors = staticCompositionLocalOf { LightTelaColors }
private val LocalTelaTypography = staticCompositionLocalOf<TelaTypography> {
    error("TelaTheme manquant")
}

object TelaTheme {
    val colors: TelaColors
        @Composable @ReadOnlyComposable get() = LocalTelaColors.current
    val typography: TelaTypography
        @Composable @ReadOnlyComposable get() = LocalTelaTypography.current
}

@Composable
fun TelaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalTelaColors provides if (darkTheme) DarkTelaColors else LightTelaColors,
        LocalTelaTypography provides telaTypography(),
        content = content,
    )
}
