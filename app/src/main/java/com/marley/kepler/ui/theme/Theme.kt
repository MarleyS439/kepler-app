package com.marley.kepler.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val KeplerViolet = Color(0xFF7A4FE0)
private val KeplerIndigo = Color(0xFF5A34B8)
private val KeplerDeep = Color(0xFF17122B)
private val KeplerCyan = Color(0xFF2FA8EE)
private val KeplerAmber = Color(0xFFFBA62B)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB69DF8),
    onPrimary = Color(0xFF240F5C),
    primaryContainer = KeplerIndigo,
    onPrimaryContainer = Color(0xFFEDE4FF),
    secondary = KeplerCyan,
    tertiary = KeplerAmber,
    background = Color(0xFF100E1B),
    surface = KeplerDeep,
)

private val LightColors = lightColorScheme(
    primary = KeplerIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBDDFF),
    onPrimaryContainer = Color(0xFF220B57),
    secondary = Color(0xFF0B6DA8),
    tertiary = Color(0xFFB86E00),
    background = Color(0xFFFBF9FF),
    surface = Color(0xFFF4F0FF),
)

@Composable
fun KeplerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
