package ru.gradeflow.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF121116)
val SurfaceCard = Color(0xFF211E27)
val SurfaceElevated = Color(0xFF2C2734)
val Purple = Color(0xFFD0BCFF)
val PurpleDark = Color(0xFF33234B)
val TextPrimary = Color(0xFFF4EFFA)
val TextMuted = Color(0xFFBDB6C8)
val GoodGreen = Color(0xFF9CE6A8)
val WarnYellow = Color(0xFFFFD580)
val BadRed = Color(0xFFFF9B9B)

@Composable
fun GradeFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            onPrimary = PurpleDark,
            background = Bg,
            surface = SurfaceCard,
            surfaceVariant = SurfaceElevated,
            onSurface = TextPrimary,
            secondary = Purple
        ),
        content = content
    )
}

fun markColor(mark: String): Color {
    return when (mark.trim()) {
        "5" -> GoodGreen
        "4" -> Purple
        "3" -> WarnYellow
        "2" -> BadRed
        else -> TextMuted
    }
}
