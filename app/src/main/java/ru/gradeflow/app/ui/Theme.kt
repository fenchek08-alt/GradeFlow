package ru.gradeflow.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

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
        id = "sunset",
        title = "Закат",
        swatchColor = Color(0xFFFFB478),
        bgTop = Color(0xFF1A1016),
        bgBottom = Color(0xFF26131A),
        surfaceCard = Color(0xFF2D1922),
        surfaceElevated = Color(0xFF3C222D),
        accent = Color(0xFFFFB478),
        onAccent = Color(0xFF381906),
        textPrimary = Color(0xFFFFF4EE),
        textMuted = Color(0xFFD1B3AA),
        cardBorder = Color(0x26FFB478)
    ),
    AppThemePalette(
        id = "cyber",
        title = "Киберпанк",
        swatchColor = Color(0xFFFF5CA8),
        bgTop = Color(0xFF0A0A18),
        bgBottom = Color(0xFF130F28),
        surfaceCard = Color(0xFF18162E),
        surfaceElevated = Color(0xFF232042),
        accent = Color(0xFFFF5CA8),
        onAccent = Color(0xFF33061D),
        textPrimary = Color(0xFFF7F4FF),
        textMuted = Color(0xFFB3AFD4),
        cardBorder = Color(0x2EFF5CA8)
    ),
    AppThemePalette(
        id = "sapphire",
        title = "Сапфировая",
        swatchColor = Color(0xFF7BB4FF),
        bgTop = Color(0xFF0A121F),
        bgBottom = Color(0xFF0E1B30),
        surfaceCard = Color(0xFF152238),
        surfaceElevated = Color(0xFF1E304D),
        accent = Color(0xFF7BB4FF),
        onAccent = Color(0xFF071F3D),
        textPrimary = Color(0xFFF0F6FF),
        textMuted = Color(0xFFA5BBD6),
        cardBorder = Color(0x247BB4FF)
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

@Immutable
data class AppFontOption(
    val id: String,
    val title: String,
    val family: FontFamily,
    val isBold: Boolean = false
)

val AppFonts: List<AppFontOption> = listOf(
    AppFontOption("default", "Стандарт", FontFamily.Default),
    AppFontOption("soft", "Мягкий", FontFamily.SansSerif),
    AppFontOption("bold", "Толстенький", FontFamily.SansSerif, isBold = true),
    AppFontOption("serif", "Книжный", FontFamily.Serif),
    AppFontOption("mono", "Моно (Код)", FontFamily.Monospace)
)

fun fontById(id: String): AppFontOption {
    return AppFonts.firstOrNull { it.id == id } ?: AppFonts.first()
}

val AppTextColorPresets: List<Pair<Long, String>> = listOf(
    0L to "Авто",
    0xFFFFFFFFL to "Белый",
    0xFFD6DAE6L to "Серебро",
    0xFFFFF0D4L to "Кремовый",
    0xFFB8F5CEL to "Мята",
    0xFFBDE0FFL to "Небо",
    0xFFFFD1E3L to "Розовый"
)

private fun buildAppTypography(option: AppFontOption): Typography {
    val base = Typography()
    val f = option.family
    val w = if (option.isBold) FontWeight.SemiBold else null
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = f, fontWeight = w ?: base.displayLarge.fontWeight),
        displayMedium = base.displayMedium.copy(fontFamily = f, fontWeight = w ?: base.displayMedium.fontWeight),
        displaySmall = base.displaySmall.copy(fontFamily = f, fontWeight = w ?: base.displaySmall.fontWeight),
        headlineLarge = base.headlineLarge.copy(fontFamily = f, fontWeight = w ?: base.headlineLarge.fontWeight),
        headlineMedium = base.headlineMedium.copy(fontFamily = f, fontWeight = w ?: base.headlineMedium.fontWeight),
        headlineSmall = base.headlineSmall.copy(fontFamily = f, fontWeight = w ?: base.headlineSmall.fontWeight),
        titleLarge = base.titleLarge.copy(fontFamily = f, fontWeight = w ?: base.titleLarge.fontWeight),
        titleMedium = base.titleMedium.copy(fontFamily = f, fontWeight = w ?: base.titleMedium.fontWeight),
        titleSmall = base.titleSmall.copy(fontFamily = f, fontWeight = w ?: base.titleSmall.fontWeight),
        bodyLarge = base.bodyLarge.copy(fontFamily = f, fontWeight = w ?: base.bodyLarge.fontWeight),
        bodyMedium = base.bodyMedium.copy(fontFamily = f, fontWeight = w ?: base.bodyMedium.fontWeight),
        bodySmall = base.bodySmall.copy(fontFamily = f, fontWeight = w ?: base.bodySmall.fontWeight),
        labelLarge = base.labelLarge.copy(fontFamily = f, fontWeight = w ?: base.labelLarge.fontWeight),
        labelMedium = base.labelMedium.copy(fontFamily = f, fontWeight = w ?: base.labelMedium.fontWeight),
        labelSmall = base.labelSmall.copy(fontFamily = f, fontWeight = w ?: base.labelSmall.fontWeight)
    )
}

val LocalAppPalette = staticCompositionLocalOf { AppThemes.first() }

val GoodGreen = Color(0xFF9CE6A8)
val WarnYellow = Color(0xFFFFD580)
val BadRed = Color(0xFFFF9B9B)

@Composable
fun GradeFlowTheme(
    themeId: String = "purple",
    fontId: String = "default",
    customBgPath: String = "",
    customTextColorHex: Long = 0L,
    content: @Composable () -> Unit
) {
    val basePalette = themeById(themeId)
    val palette = remember(basePalette, customTextColorHex, customBgPath) {
        val withText = if (customTextColorHex != 0L) {
            basePalette.copy(textPrimary = Color(customTextColorHex))
        } else {
            basePalette
        }
        if (customBgPath.isNotBlank()) {
            withText.copy(
                surfaceCard = withText.surfaceCard.copy(alpha = 0.72f),
                surfaceElevated = withText.surfaceElevated.copy(alpha = 0.80f)
            )
        } else {
            withText
        }
    }
    val font = fontById(fontId)
    val typography = remember(font.id) { buildAppTypography(font) }

    val customBgBitmap by produceState<ImageBitmap?>(null, customBgPath) {
        value = if (customBgPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(customBgPath)
                    if (!file.exists()) return@runCatching null
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    val maxDim = maxOf(opts.outWidth, opts.outHeight)
                    var sample = 1
                    while (maxDim / sample > 1600) sample *= 2
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            null
        }
    }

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
                        if (palette.isGlass && customBgBitmap == null) {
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
                val bmp = customBgBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f))
                    )
                }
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
