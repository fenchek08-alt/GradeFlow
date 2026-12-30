package ru.gradeflow.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AppThemePalette(
    val id: String,
    val title: String,
    val bgTop: Color,
    val bgBottom: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val accent: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val cardBorder: Color?,
    val isGlass: Boolean = false
)

val AppThemes: List<AppThemePalette> = listOf(
    AppThemePalette(
        id = "purple",
        title = "Фиолетовая",
        bgTop = Color(0xFF121116),
        bgBottom = Color(0xFF121116),
        surfaceCard = Color(0xFF211E27),
        surfaceElevated = Color(0xFF2C2734),
        accent = Color(0xFFD0BCFF),
        onAccent = Color(0xFF33234B),
        textPrimary = Color(0xFFF4EFFA),
        textMuted = Color(0xFFBDB6C8),
        cardBorder = null
    ),
    AppThemePalette(
        id = "liquid_glass",
        title = "Жидкое стекло",
        bgTop = Color(0xFF0A1224),
        bgBottom = Color(0xFF1C1030),
        surfaceCard = Color(0x66222B42),
        surfaceElevated = Color(0x88303B5E),
        accent = Color(0xFF8BE9FD),
        onAccent = Color(0xFF07232E),
        textPrimary = Color(0xFFF5F8FF),
        textMuted = Color(0xFFB8C6E3),
        cardBorder = Color(0x3DFFFFFF),
        isGlass = true
    ),
    AppThemePalette(
        id = "green",
        title = "Изумрудная",
        bgTop = Color(0xFF0D1512),
        bgBottom = Color(0xFF101C17),
        surfaceCard = Color(0xFF192721),
        surfaceElevated = Color(0xFF22352D),
        accent = Color(0xFF7CE8A6),
        onAccent = Color(0xFF0A2E1A),
        textPrimary = Color(0xFFEEF7F2),
        textMuted = Color(0xFFA7C2B3),
        cardBorder = Color(0x1E7CE8A6)
    ),
    AppThemePalette(
        id = "red",
        title = "Рубиновая",
        bgTop = Color(0xFF180F12),
        bgBottom = Color(0xFF1F1217),
        surfaceCard = Color(0xFF2A1B20),
        surfaceElevated = Color(0xFF38232A),
        accent = Color(0xFFFF8A9B),
        onAccent = Color(0xFF3D0C17),
        textPrimary = Color(0xFFFAF0F2),
        textMuted = Color(0xFFCBB0B5),
        cardBorder = Color(0x1EFF8A9B)
    ),
    AppThemePalette(
        id = "gray",
        title = "Графитовая",
        bgTop = Color(0xFF151618),
        bgBottom = Color(0xFF1A1C1F),
        surfaceCard = Color(0xFF232529),
        surfaceElevated = Color(0xFF2E3137),
        accent = Color(0xFFC2C9D6),
        onAccent = Color(0xFF1B1D21),
        textPrimary = Color(0xFFF2F4F7),
        textMuted = Color(0xFFA4ABB7),
        cardBorder = Color(0x1AFFFFFF)
    ),
    AppThemePalette(
        id = "black",
        title = "AMOLED Чёрная",
        bgTop = Color(0xFF000000),
        bgBottom = Color(0xFF000000),
        surfaceCard = Color(0xFF111114),
        surfaceElevated = Color(0xFF1B1B20),
        accent = Color(0xFFD0BCFF),
        onAccent = Color(0xFF281840),
        textPrimary = Color(0xFFFFFFFF),
        textMuted = Color(0xFF9E9EA8),
        cardBorder = Color(0x1FFFFFFF)
    )
)

fun themeById(id: String): AppThemePalette {
    return AppThemes.firstOrNull { it.id == id } ?: AppThemes.first()
}

val LocalAppPalette = staticCompositionLocalOf { AppThemes.first() }

val GoodGreen = Color(0xFF9CE6A8)
val WarnYellow = Color(0xFFFFD580)
val BadRed = Color(0xFFFF9B9B)

@Composable
fun GradeFlowTheme(
    themeId: String = "purple",
    content: @Composable () -> Unit
) {
    val palette = themeById(themeId)
    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                background = palette.bgTop,
                surface = palette.surfaceCard,
                surfaceVariant = palette.surfaceElevated,
                onSurface = palette.textPrimary,
                secondary = palette.accent
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.bgTop, palette.bgBottom)
                        )
                    )
            ) {
                content()
            }
        }
    }
}

fun AppThemePalette.cardBorderStroke(): BorderStroke? {
    return cardBorder?.let { BorderStroke(1.dp, it) }
}

fun markColor(mark: String, accent: Color, muted: Color): Color {
    return when (mark.trim()) {
        "5" -> GoodGreen
        "4" -> accent
        "3" -> WarnYellow
        "2" -> BadRed
        else -> muted
    }
}
