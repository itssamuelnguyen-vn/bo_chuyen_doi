package com.samuelcruz.bochuyendoi.ui.theme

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

private val Light = lightColorScheme(
    primary = Color(0xFF00658B),
    secondary = Color(0xFF4E616D),
    tertiary = Color(0xFF7E5700),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF7DD0FF),
    secondary = Color(0xFFB5C9D7),
    tertiary = Color(0xFFFFBA48),
)

/** Màu theo hình nền máy (Android 12+), nếu không thì xanh dương. */
@Composable
fun BoChuyenDoiTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = colors, content = content)
}
