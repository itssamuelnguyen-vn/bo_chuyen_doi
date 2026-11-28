package com.samuelcruz.bochuyendoi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Bảng màu riêng (không lấy theo hình nền máy: màu hình nền làm mọi ô cùng một màu, khó nhận ra công cụ).
 * Mỗi công cụ còn có màu nhận diện riêng ([accent]).
 */
private val Light = lightColorScheme(
    primary = Color(0xFF0B5FA5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF545F71),
    secondaryContainer = Color(0xFFD8E3F8),
    background = Color(0xFFF7F9FC),
    surface = Color(0xFFF7F9FC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F4F9),
    surfaceContainer = Color(0xFFEBEFF5),
    surfaceContainerHigh = Color(0xFFE5E9F0),
    surfaceContainerHighest = Color(0xFFDFE3EA),
    onSurface = Color(0xFF181C22),
    onSurfaceVariant = Color(0xFF5A6270),
    outlineVariant = Color(0xFFD3D9E2),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA6C8FF),
    onPrimary = Color(0xFF00315F),
    primaryContainer = Color(0xFF004786),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = Color(0xFFBCC7DB),
    secondaryContainer = Color(0xFF3C4758),
    background = Color(0xFF101318),
    surface = Color(0xFF101318),
    surfaceContainerLowest = Color(0xFF0B0E12),
    surfaceContainerLow = Color(0xFF181B21),
    surfaceContainer = Color(0xFF1C2026),
    surfaceContainerHigh = Color(0xFF262A31),
    surfaceContainerHighest = Color(0xFF31353C),
    onSurface = Color(0xFFE0E2E9),
    onSurfaceVariant = Color(0xFFC0C6D2),
    outlineVariant = Color(0xFF41474F),
)

@Composable
fun BoChuyenDoiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

/** Màu nhận diện của một công cụ, chỉnh cho dễ đọc ở cả nền sáng lẫn tối. */
data class Accent(val base: Color) {
    /** Màu chữ / biểu tượng. */
    val content: Color @Composable @ReadOnlyComposable get() = if (isDark()) lerp(base, Color.White, 0.45f) else lerp(base, Color.Black, 0.3f)
    /** Nền nhạt (vòng tròn biểu tượng, thẻ kết quả). */
    val container: Color @Composable @ReadOnlyComposable get() = if (isDark()) lerp(base, Color.Black, 0.55f) else lerp(base, Color.White, 0.86f)
    val onContainer: Color @Composable @ReadOnlyComposable get() = if (isDark()) lerp(base, Color.White, 0.75f) else lerp(base, Color.Black, 0.55f)
}

@Composable
@ReadOnlyComposable
private fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
