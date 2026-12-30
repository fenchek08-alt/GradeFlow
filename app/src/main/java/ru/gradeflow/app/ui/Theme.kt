package ru.gradeflow.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Immutable
data class AppThemePalette(
    val id: String,
    val title: String,
    val swatchColor: Color,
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
        swatchColor = Color(0xFFD0BCFF),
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
        swatchColor = Color(0xFFE8F0FF),
        bgTop = Color(0xFF0B0E17),
        bgBottom = Color(0xFF131624),
        surfaceCard = Color(0x16FFFFFF),
        surfaceElevated = Color(0x24FFFFFF),
        accent = Color(0xFFE6EEFF),
        onAccent = Color(0xFF101524),
        textPrimary = Color(0xFFFFFFFF),
        textMuted = Color(0xFFC5CEE0),
        cardBorder = Color(0x47FFFFFF),
        isGlass = true
    ),
    AppThemePalette(
        id = "teal",
        title = "Бирюзовая",
        swatchColor = Color(0xFF6BE6F2),
        bgTop = Color(0xFF0B1418),
        bgBottom = Color(0xFF0E1B21),
        surfaceCard = Color(0xFF17262E),
        surfaceElevated = Color(0xFF1F333D),
        accent = Color(0xFF6BE6F2),
        onAccent = Color(0xFF062429),
        textPrimary = Color(0xFFEEF8FA),
        textMuted = Color(0xFFA2C0C7),
        cardBorder = Color(0x246BE6F2)
    ),
    AppThemePalette(
        id = "green",
        title = "Изумрудная",
        swatchColor = Color(0xFF7CE8A6),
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
        swatchColor = Color(0xFFFF8A9B),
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
        swatchColor = Color(0xFFC2C9D6),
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
        swatchColor = Color(0xFF2A2A32),
        bgTop = Color(0xFF000000),
        bgBottom = Color(0xFF000000),
        surfaceCard = Color(0xFF101014),
        surfaceElevated = Color(0xFF1A1A20),
        accent = Color(0xFFD0BCFF),
        onAccent = Color(0xFF281840),
        textPrimary = Color(0xFFFFFFFF),
        textMuted = Color(0xFF9E9EA8),
        cardBorder = Color(0x24FFFFFF)
    )
)

fun themeById(id: String): AppThemePalette {
    return AppThemes.firstOrNull { it.id == id } ?: AppThemes.first()
}

val LocalAppPalette = staticCompositionLocalOf { AppThemes.first() }

val GoodGreen = Color(0xFF9CE6A8)
val WarnYellow = Color(0xFFFFD580)
val BadRed = Color(0xFFFF9B9B)

@Immutable
data class AppFontOption(
    val id: String,
    val title: String,
    val family: FontFamily
)

val AppFonts: List<AppFontOption> = listOf(
    AppFontOption("default", "Стандарт", FontFamily.Default),
    AppFontOption("sans", "Мягкий", FontFamily.SansSerif),
    AppFontOption("serif", "Книжный", FontFamily.Serif),
    AppFontOption("mono", "Моно (Код)", FontFamily.Monospace),
    AppFontOption("cursive", "Рукописный", FontFamily.Cursive)
)

fun fontById(id: String): AppFontOption {
    return AppFonts.firstOrNull { it.id == id } ?: AppFonts.first()
}

private fun buildAppTypography(family: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family)
    )
}

@Composable
fun GradeFlowTheme(
    themeId: String = "purple",
    fontId: String = "default",
    content: @Composable () -> Unit
) {
    val palette = themeById(themeId)
    val font = fontById(fontId)
    val typography = remember(font.id) { buildAppTypography(font.family) }

    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalContentColor provides palette.textPrimary
    ) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                background = palette.bgTop,
                onBackground = palette.textPrimary,
                surface = palette.surfaceCard,
                surfaceVariant = palette.surfaceElevated,
                onSurface = palette.textPrimary,
                onSurfaceVariant = palette.textMuted,
                secondary = palette.accent
            ),
            typography = typography
        ) {
            val bgBrush = remember(palette.bgTop, palette.bgBottom) {
                Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgBottom))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBrush)
                    .then(
                        if (palette.isGlass) {
                            Modifier.drawWithCache {
                                val b1 = Brush.radialGradient(
                                    colors = listOf(Color(0x4D5B6EE1), Color.Transparent),
                                    center = Offset(size.width * 0.15f, size.height * 0.15f),
                                    radius = size.width * 0.75f
                                )
                                val b2 = Brush.radialGradient(
                                    colors = listOf(Color(0x408F5FE8), Color.Transparent),
                                    center = Offset(size.width * 0.88f, size.height * 0.48f),
                                    radius = size.width * 0.70f
                                )
                                val b3 = Brush.radialGradient(
                                    colors = listOf(Color(0x3370B8FF), Color.Transparent),
                                    center = Offset(size.width * 0.30f, size.height * 0.86f),
                                    radius = size.width * 0.65f
                                )
                                onDrawBehind {
                                    drawRect(b1)
                                    drawRect(b2)
                                    drawRect(b3)
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                content()
            }
        }
    }
}

private val GlassBorderStroke = BorderStroke(
    1.dp,
    Brush.linearGradient(
        colors = listOf(
            Color(0x66FFFFFF),
            Color(0x18FFFFFF),
            Color(0x38FFFFFF)
        )
    )
)

fun AppThemePalette.cardBorderStroke(): BorderStroke? {
    return if (isGlass) {
        GlassBorderStroke
    } else {
        cardBorder?.let { BorderStroke(1.dp, it) }
    }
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
