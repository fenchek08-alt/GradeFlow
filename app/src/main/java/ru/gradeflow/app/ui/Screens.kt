package ru.gradeflow.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.gradeflow.app.BuildConfig
import ru.gradeflow.app.data.GradeEntity
import ru.gradeflow.app.data.HomeworkEntity
import ru.gradeflow.app.data.QuarterGradeEntity
import ru.gradeflow.app.data.SubjectSummaryEntity
import ru.gradeflow.app.update.ReleaseInfo
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Immutable
data class SubjectUiModel(
    val subject: String,
    val metaText: String,
    val grades: List<GradeEntity>
)

@Immutable
data class QuarterSubjectUiModel(
    val subject: String,
    val quarters: List<QuarterGradeEntity>
)

@Immutable
data class StatsUiModel(
    val overallAvgText: String,
    val totalGrades: Int,
    val counts: List<Pair<Int, Float>>,
    val countNumbers: List<Int>,
    val subjectRankings: List<Pair<String, Double>>
)

@Composable
fun HomeTab(
    grades: List<GradeEntity>,
    summaries: List<SubjectSummaryEntity>,
    lastSyncTime: Long,
    lastSyncStatus: String,
    isDemoData: Boolean,
    isAutoSyncing: Boolean,
    hasActiveSession: Boolean,
    onSilentSync: () -> Unit,
    onOpenKiasuo: () -> Unit,
    onLoadDemo: () -> Unit
) {
    val palette = LocalAppPalette.current
    val overallAvgText by produceState("—", grades, summaries) {
        value = withContext(Dispatchers.Default) {
            val numeric = grades.mapNotNull { it.mark.toIntOrNull() }
            val avg = if (numeric.isNotEmpty()) {
                numeric.average()
            } else {
                summaries.mapNotNull { it.personalAverage }.takeIf { it.isNotEmpty() }?.average()
            }
            avg?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
        }
    }

    val recentGrades = remember(grades) { grades.take(15) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            ScreenHeader(
                title = "Добрый день",
                subtitle = if (isAutoSyncing) "Синхронизация..." else "GradeFlow"
            )
        }

        item(key = "avg_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceElevated),
                border = palette.cardBorderStroke(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("СРЕДНИЙ БАЛЛ", color = palette.textMuted, fontSize = 12.sp)
                        if (isDemoData) {
                            Surface(color = palette.surfaceCard, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    "ДЕМО",
                                    color = WarnYellow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        overallAvgText,
                        color = palette.accent,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (lastSyncTime > 0L) "Обновлено: ${formatTime(lastSyncTime)}"
                        else lastSyncStatus,
                        color = palette.textMuted,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hasActiveSession) {
                            Button(
                                onClick = onSilentSync,
                                enabled = !isAutoSyncing,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAutoSyncing) "Обновляем..." else "Обновить", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onOpenKiasuo,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f))
                            ) {
                                Text("КИАСУО", color = palette.accent)
                            }
                        } else {
                            Button(
                                onClick = onOpenKiasuo,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Подключить КИАСУО", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (recentGrades.isEmpty()) {
            item(key = "empty_home") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Оценки пока не загружены",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                        Text(
                            "Войди один раз через КИАСУО — дальше приложение будет обновлять оценки автоматически.",
                            color = palette.textMuted,
                            fontSize = 13.sp
                        )
                        OutlinedButton(
                            onClick = onLoadDemo,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Показать демо-оценки", color = palette.accent)
                        }
                    }
                }
            }
        } else {
            item(key = "recent_title") {
                Text(
                    "Последние отметки",
                    color = palette.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(recentGrades, key = { it.id }, contentType = { "grade_row" }) { grade ->
                GradeRow(grade, palette)
            }
        }
    }
}

@Composable
fun GradesTab(
    grades: List<GradeEntity>,
    summaries: List<SubjectSummaryEntity>,
    quarterGrades: List<QuarterGradeEntity>,
    onOpenKiasuo: () -> Unit
) {
    val palette = LocalAppPalette.current
    var mode by remember { mutableIntStateOf(0) }

    val subjectModels by produceState(emptyList(), grades, summaries) {
        value = withContext(Dispatchers.Default) {
            val grouped = grades.groupBy { it.subject }
            val summaryMap = summaries.associateBy { it.subject }
            (grouped.keys + summaryMap.keys).distinct().sorted().map { subj ->
                val list = grouped[subj].orEmpty()
                val sum = summaryMap[subj]
                val avg = sum?.personalAverage ?: list.mapNotNull { it.mark.toIntOrNull() }
                    .takeIf { it.isNotEmpty() }?.average()
                val meta = buildList {
                    avg?.let { add("Ср. балл: ${String.format(Locale.US, "%.2f", it)}") }
                    sum?.classAverage?.let { add("Класс: ${String.format(Locale.US, "%.2f", it)}") }
                    sum?.predictedMark?.let { add("Прогноз: $it") }
                }.joinToString(" • ")
                SubjectUiModel(subject = subj, metaText = meta, grades = list)
            }
        }
    }

    val quarterModels by produceState(emptyList(), quarterGrades) {
        value = withContext(Dispatchers.Default) {
            val grouped = quarterGrades.groupBy { it.subject }
            grouped.keys.sorted().map { subj ->
                QuarterSubjectUiModel(subject = subj, quarters = grouped[subj].orEmpty())
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "grades_header") {
            ScreenHeader(title = "Мои оценки", subtitle = "GradeFlow")
        }

        item(key = "grades_switcher") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = { Text("Успеваемость") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("Четвертные") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (mode == 0) {
            if (subjectModels.isEmpty()) {
                item(key = "empty_current") {
                    EmptySectionCard(
                        title = "Нет данных об успеваемости",
                        body = "Открой КИАСУО, перейди в «Успеваемость» и нажми «Сохранить».",
                        palette = palette,
                        onOpenKiasuo = onOpenKiasuo
                    )
                }
            } else {
                items(subjectModels, key = { it.subject }, contentType = { "subject_card" }) { model ->
                    SubjectGradesCard(model = model, palette = palette)
                }
            }
        } else {
            if (quarterModels.isEmpty()) {
                item(key = "empty_quarter") {
                    EmptySectionCard(
                        title = "Нет четвертных оценок",
                        body = "Открой раздел «Четвертные оценки» в КИАСУО и нажми «Сохранить».",
                        palette = palette,
                        onOpenKiasuo = onOpenKiasuo
                    )
                }
            } else {
                items(quarterModels, key = { it.subject }, contentType = { "quarter_card" }) { model ->
                    QuarterSubjectCard(model = model, palette = palette)
                }
            }
        }
    }
}

@Immutable
data class HomeworkDayUiModel(
    val dayIndex: Int,
    val title: String,
    val dateLabel: String,
    val items: List<HomeworkEntity>
)

@Immutable
data class HomeworkWeekUiModel(
    val weekStart: LocalDate,
    val label: String,
    val days: List<HomeworkDayUiModel>
)

private val DAY_NAMES_RU = listOf(
    "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
)
private val SHORT_MONTHS_RU = mapOf(
    1 to "янв", 2 to "фев", 3 to "мар", 4 to "апр", 5 to "май", 6 to "июн",
    7 to "июл", 8 to "авг", 9 to "сен", 10 to "окт", 11 to "ноя", 12 to "дек"
)
private val FULL_MONTHS_RU = mapOf(
    "январ" to 1, "феврал" to 2, "март" to 3, "апрел" to 4, "ма" to 5, "июн" to 6,
    "июл" to 7, "август" to 8, "сентябр" to 9, "октябр" to 10, "ноябр" to 11, "декабр" to 12
)

private fun parseHomeworkDate(raw: String): LocalDate? {
    val today = LocalDate.now()
    val lower = raw.trim().lowercase()
    if (lower.contains("сегодня")) return today
    if (lower.contains("завтра")) return today.plusDays(1)

    Regex("(\\d{1,2})\\.(\\d{1,2})(?:\\.(\\d{2,4}))?").find(lower)?.let { m ->
        val day = m.groupValues[1].toIntOrNull() ?: return@let
        val month = m.groupValues[2].toIntOrNull() ?: return@let
        val yearRaw = m.groupValues[3].toIntOrNull()
        val year = when {
            yearRaw == null && today.monthValue >= 11 && month <= 2 -> today.year + 1
            yearRaw == null -> today.year
            yearRaw < 100 -> 2000 + yearRaw
            else -> yearRaw
        }
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    Regex("(\\d{1,2})\\s+([а-яё]+)").find(lower)?.let { m ->
        val day = m.groupValues[1].toIntOrNull() ?: return@let
        val monthWord = m.groupValues[2]
        val month = FULL_MONTHS_RU.entries.firstOrNull { monthWord.startsWith(it.key) }?.value
            ?: return@let
        val year = if (today.monthValue >= 11 && month <= 2) today.year + 1 else today.year
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    return null
}

private fun formatShortDate(d: LocalDate): String {
    return "${d.dayOfMonth} ${SHORT_MONTHS_RU[d.monthValue] ?: ""}"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeworkTab(
    homework: List<HomeworkEntity>,
    onToggleDone: (Long, Boolean) -> Unit,
    onOpenKiasuo: () -> Unit
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val currentWeekStart = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    val weeks by produceState(emptyList(), homework) {
        value = withContext(Dispatchers.Default) {
            val byDate = homework.groupBy { item ->
                parseHomeworkDate(item.dueDateText) ?: today
            }
            val defaultWindow = (-2L..2L).map { currentWeekStart.plusWeeks(it) }
            val weekStarts = (byDate.keys.map {
                it.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            } + defaultWindow).distinct().sorted()

            weekStarts.map { ws ->
                val we = ws.plusDays(6)
                val label = "${formatShortDate(ws)} — ${formatShortDate(we)}"
                val days = (0..6).mapNotNull { offset ->
                    val d = ws.plusDays(offset.toLong())
                    val dayItems = byDate[d].orEmpty()
                    if (offset == 6 && dayItems.isEmpty()) null
                    else HomeworkDayUiModel(
                        dayIndex = offset,
                        title = DAY_NAMES_RU[offset],
                        dateLabel = formatShortDate(d),
                        items = dayItems
                    )
                }
                HomeworkWeekUiModel(weekStart = ws, label = label, days = days)
            }
        }
    }

    var selectedWeekIdx by remember(weeks) {
        val idx = weeks.indexOfFirst { it.weekStart == currentWeekStart }.coerceAtLeast(0)
        mutableIntStateOf(idx)
    }
    val activeWeek = weeks.getOrNull(selectedWeekIdx)

    var expandedDayIdx by remember(selectedWeekIdx, activeWeek) {
        val todayOffset = (today.dayOfWeek.value - 1).takeIf { it in 0..5 } ?: 0
        val defaultIdx = activeWeek?.days?.firstOrNull { it.dayIndex == todayOffset && it.items.isNotEmpty() }?.dayIndex
            ?: activeWeek?.days?.firstOrNull { it.items.isNotEmpty() }?.dayIndex
            ?: todayOffset
        mutableIntStateOf(defaultIdx)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hw_header") {
            ScreenHeader(title = "Домашнее задание", subtitle = "GradeFlow")
        }

        if (activeWeek != null) {
            item(key = "hw_week_picker") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceElevated),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (selectedWeekIdx > 0) selectedWeekIdx-- },
                            enabled = selectedWeekIdx > 0
                        ) {
                            Icon(
                                Icons.Default.ChevronLeft,
                                contentDescription = "Предыдущая неделя",
                                tint = if (selectedWeekIdx > 0) palette.accent else palette.textMuted.copy(alpha = 0.4f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                activeWeek.label,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Text(
                                if (activeWeek.weekStart == currentWeekStart) "Текущая неделя" else "Выбранная неделя",
                                color = palette.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(
                            onClick = { if (selectedWeekIdx < weeks.lastIndex) selectedWeekIdx++ },
                            enabled = selectedWeekIdx < weeks.lastIndex
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "Следующая неделя",
                                tint = if (selectedWeekIdx < weeks.lastIndex) palette.accent else palette.textMuted.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            items(activeWeek.days, key = { it.dayIndex }, contentType = { "hw_day" }) { day ->
                val isExpanded = expandedDayIdx == day.dayIndex
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = Shape22,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedDayIdx = if (isExpanded) -1 else day.dayIndex
                        }
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    day.title,
                                    color = if (isExpanded) palette.accent else palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    day.dateLabel,
                                    color = palette.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (day.items.isNotEmpty()) {
                                    Text(
                                        "${day.items.size}",
                                        color = palette.onAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .background(palette.accent, CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(
                                    if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.textMuted
                                )
                            }
                        }

                        if (isExpanded) {
                            HorizontalDivider(color = palette.surfaceElevated)
                            if (day.items.isEmpty()) {
                                Text(
                                    "На этот день заданий нет",
                                    color = palette.textMuted,
                                    fontSize = 13.sp
                                )
                            } else {
                                day.items.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleDone(item.id, !item.isDone) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Checkbox(
                                            checked = item.isDone,
                                            onCheckedChange = { onToggleDone(item.id, it) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = palette.accent,
                                                checkmarkColor = palette.onAccent,
                                                uncheckedColor = palette.textMuted
                                            )
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                item.subject,
                                                color = palette.accent,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                item.taskText,
                                                color = if (item.isDone) palette.textMuted else palette.textPrimary,
                                                fontSize = 13.sp,
                                                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                            val links = remember(item.attachments, item.taskText) {
                                                val fromAttachments = item.attachments.lines()
                                                    .mapNotNull { line ->
                                                        val parts = line.split("|", limit = 2)
                                                        if (parts.size == 2 && parts[1].isNotBlank()) parts[0] to parts[1] else null
                                                    }
                                                val fromText = Regex("https?://\\S+").findAll(item.taskText)
                                                    .map { "Ссылка" to it.value.trimEnd('.', ',', ')', ';') }
                                                    .toList()
                                                (fromAttachments + fromText).distinctBy { it.second }
                                            }
                                            if (links.isNotEmpty()) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.padding(top = 4.dp)
                                                ) {
                                                    links.forEach { (label, url) ->
                                                        Surface(
                                                            color = palette.surfaceElevated,
                                                            shape = Shape10,
                                                            modifier = Modifier.clickable {
                                                                runCatching {
                                                                    context.startActivity(
                                                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                                    )
                                                                }
                                                            }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.AttachFile,
                                                                    contentDescription = null,
                                                                    tint = palette.accent,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Text(
                                                                    label.take(24),
                                                                    color = palette.accent,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (homework.isEmpty()) {
            item(key = "empty_hw") {
                EmptySectionCard(
                    title = "Домашних заданий пока нет",
                    body = "Открой КИАСУО, перейди во вкладку «Домашнее задание» и нажми «Сохранить» — задания разложатся по неделям и дням.",
                    palette = palette,
                    onOpenKiasuo = onOpenKiasuo
                )
            }
        }
    }
}

@Composable
fun StatsTab(
    grades: List<GradeEntity>,
    summaries: List<SubjectSummaryEntity>
) {
    val palette = LocalAppPalette.current
    val stats by produceState<StatsUiModel?>(null, grades, summaries) {
        value = withContext(Dispatchers.Default) {
            val numeric = grades.mapNotNull { it.mark.toIntOrNull() }
            val overallAvgText = if (numeric.isNotEmpty()) {
                String.format(Locale.US, "%.2f", numeric.average())
            } else {
                "—"
            }
            val total = numeric.size.coerceAtLeast(1).toFloat()
            val marks = listOf(5, 4, 3, 2)
            val countNums = marks.map { m -> numeric.count { it == m } }
            val counts = marks.zip(countNums.map { it.toFloat() / total })

            val grouped = grades.groupBy { it.subject }
            val subjects = (grouped.keys + summaries.map { it.subject }).distinct()
            val rankings = subjects.mapNotNull { subj ->
                val fromSummary = summaries.firstOrNull { it.subject == subj }?.personalAverage
                val fromMarks = grouped[subj]?.mapNotNull { it.mark.toIntOrNull() }
                    ?.takeIf { it.isNotEmpty() }?.average()
                val avg = fromSummary ?: fromMarks
                if (avg != null) subj to avg else null
            }.sortedByDescending { it.second }

            StatsUiModel(
                overallAvgText = overallAvgText,
                totalGrades = grades.size,
                counts = counts,
                countNumbers = countNums,
                subjectRankings = rankings
            )
        }
    }

    val model = stats ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stats_header") {
            ScreenHeader(title = "Статистика", subtitle = "GradeFlow")
        }

        item(key = "stats_summary") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceElevated),
                border = palette.cardBorderStroke(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ОБЩИЙ СРЕДНИЙ БАЛЛ", color = palette.textMuted, fontSize = 11.sp)
                        Text(
                            model.overallAvgText,
                            color = palette.accent,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Всего оценок", color = palette.textMuted, fontSize = 12.sp)
                        Text(
                            "${model.totalGrades}",
                            color = palette.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item(key = "stats_dist") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = palette.cardBorderStroke(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Распределение оценок",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    model.counts.forEachIndexed { idx, (mark, fraction) ->
                        val c = model.countNumbers[idx]
                        val mColor = markColor(mark.toString(), palette.accent, palette.textMuted)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "$mark",
                                color = mColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(18.dp)
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = mColor,
                                trackColor = palette.surfaceElevated,
                                modifier = Modifier.weight(1f).height(8.dp)
                            )
                            Text("$c", color = palette.textMuted, fontSize = 13.sp, modifier = Modifier.width(28.dp))
                        }
                    }
                }
            }
        }

        if (model.subjectRankings.isNotEmpty()) {
            item(key = "stats_ranking_title") {
                Text(
                    "Рейтинг предметов",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(model.subjectRankings, key = { it.first }, contentType = { "ranking_row" }) { (subject, avg) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            subject,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            String.format(Locale.US, "%.2f", avg),
                            color = when {
                                avg >= 4.5 -> GoodGreen
                                avg >= 3.5 -> palette.accent
                                avg >= 2.5 -> WarnYellow
                                else -> BadRed
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Immutable
data class AppIconOption(
    val id: String,
    val title: String,
    val aliasClass: String,
    val bgColor: Color,
    val fgColor: Color
)

val AppIcons: List<AppIconOption> = listOf(
    AppIconOption("default", "Классик", "ru.gradeflow.app.MainActivityDefault", Color(0xFF1E192B), Color(0xFFD0BCFF)),
    AppIconOption("glass", "Кристалл", "ru.gradeflow.app.MainActivityGlass", Color(0xFF182444), Color(0xFFE6EEFF)),
    AppIconOption("neon", "Неон", "ru.gradeflow.app.MainActivityNeon", Color(0xFF000000), Color(0xFF9CE6A8)),
    AppIconOption("sunset", "Закат", "ru.gradeflow.app.MainActivitySunset", Color(0xFF511845), Color(0xFFFFB478)),
    AppIconOption("cyber", "Кибер", "ru.gradeflow.app.MainActivityCyber", Color(0xFF0B0B1A), Color(0xFFFF5CA8)),
    AppIconOption("gold", "Золотой", "ru.gradeflow.app.MainActivityGold", Color(0xFF12100E), Color(0xFFFFD369))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(
    lastSyncTime: Long,
    lastSyncStatus: String,
    isDemoData: Boolean,
    currentThemeId: String,
    currentFontId: String,
    currentIconId: String,
    customBgPath: String,
    customTextColorHex: Long,
    autoSyncMinutes: Int,
    updateStatus: String,
    availableRelease: ReleaseInfo?,
    downloadProgress: Float?,
    onSelectTheme: (String) -> Unit,
    onSelectFont: (String) -> Unit,
    onSelectIcon: (String) -> Unit,
    onPickCustomBg: () -> Unit,
    onClearCustomBg: () -> Unit,
    onSelectTextColor: (Long) -> Unit,
    onSelectAutoSync: (Int) -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: (ReleaseInfo) -> Unit,
    onOpenKiasuo: () -> Unit,
    onClearGrades: () -> Unit,
    onResetBrowserSession: () -> Unit
) {
    val palette = LocalAppPalette.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Основные, 1 = Оформление

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header") {
            ScreenHeader(title = "Настройки", subtitle = "GradeFlow")
        }

        item(key = "settings_subtabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text("Основные") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text("Оформление") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (subTab == 1) {
            item(key = "settings_theme") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Тема и цвета",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppThemes.forEach { theme ->
                                val selected = theme.id == currentThemeId
                                Surface(
                                    color = if (selected) palette.surfaceElevated else palette.bgTop.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.accent else theme.swatchColor.copy(alpha = 0.4f)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.clickable { onSelectTheme(theme.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(theme.swatchColor)
                                        )
                                        Text(
                                            theme.title,
                                            color = palette.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "settings_font") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Шрифт интерфейса",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppFonts.forEach { font ->
                                val selected = font.id == currentFontId
                                Surface(
                                    color = if (selected) palette.surfaceElevated else palette.bgTop.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.textMuted.copy(alpha = 0.25f)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.clickable { onSelectFont(font.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "Аа 5",
                                            color = palette.accent,
                                            fontFamily = font.family,
                                            fontWeight = if (font.isBold) FontWeight.ExtraBold else FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            font.title,
                                            color = palette.textPrimary,
                                            fontFamily = font.family,
                                            fontWeight = if (font.isBold) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "settings_custom_bg") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Свой фон и цвет текста",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPickCustomBg,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (customBgPath.isNotBlank()) "Сменить фото" else "Загрузить фото")
                            }
                            if (customBgPath.isNotBlank()) {
                                OutlinedButton(
                                    onClick = onClearCustomBg,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Сбросить", color = BadRed)
                                }
                            }
                        }
                        Text("Цвет текста:", color = palette.textMuted, fontSize = 12.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppTextColorPresets.forEach { (hex, label) ->
                                val selected = customTextColorHex == hex
                                Surface(
                                    color = if (selected) palette.surfaceElevated else palette.bgTop.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.textMuted.copy(alpha = 0.3f)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.clickable { onSelectTextColor(hex) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (hex != 0L) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                            )
                                        }
                                        Text(label, color = palette.textPrimary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "settings_icon") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                    border = palette.cardBorderStroke(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Значок приложения",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                        Text(
                            "Иконка на рабочем столе обновится через пару секунд.",
                            color = palette.textMuted,
                            fontSize = 12.sp
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 3
                        ) {
                            AppIcons.forEach { icon ->
                                val selected = icon.id == currentIconId
                                Surface(
                                    color = if (selected) palette.surfaceElevated else palette.bgTop.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) palette.accent else icon.fgColor.copy(alpha = 0.35f)
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectIcon(icon.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(icon.bgColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = when (icon.id) {
                                                    "glass" -> Icons.Default.AutoAwesome
                                                    "neon" -> Icons.Default.School
                                                    "sunset" -> Icons.Default.WbTwilight
                                                    "cyber" -> Icons.Default.Bolt
                                                    "gold" -> Icons.Default.WorkspacePremium
                                                    else -> Icons.Default.TrendingUp
                                                },
                                                contentDescription = null,
                                                tint = icon.fgColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            icon.title,
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "settings_sync") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = palette.cardBorderStroke(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Синхронизация с КИАСУО",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                    Text("Статус: $lastSyncStatus", color = palette.accent, fontSize = 13.sp)
                    if (lastSyncTime > 0L) {
                        Text("Последнее обновление: ${formatTime(lastSyncTime)}", color = palette.textMuted, fontSize = 13.sp)
                    }
                    if (isDemoData) {
                        Text("Сейчас отображаются демонстрационные данные.", color = WarnYellow, fontSize = 12.sp)
                    }

                    Text("Автообновление:", color = palette.textMuted, fontSize = 12.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Выкл", 5 to "5 мин", 10 to "10 мин", 15 to "15 мин").forEach { (mins, label) ->
                            FilterChip(
                                selected = autoSyncMinutes == mins,
                                onClick = { onSelectAutoSync(mins) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }

                    Button(
                        onClick = onOpenKiasuo,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Открыть дневник КИАСУО", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "settings_update") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = palette.cardBorderStroke(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Обновление приложения",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                    Text(
                        "Версия: ${BuildConfig.VERSION_NAME} (сборка ${BuildConfig.VERSION_CODE})",
                        color = palette.textMuted,
                        fontSize = 13.sp
                    )
                    if (updateStatus.isNotBlank()) {
                        Text(updateStatus, color = palette.accent, fontSize = 13.sp)
                    }
                    if (downloadProgress != null) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            color = palette.accent,
                            trackColor = palette.surfaceElevated,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = downloadProgress == null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Проверить", color = palette.accent)
                        }
                        if (availableRelease != null && availableRelease.isNewer) {
                            Button(
                                onClick = { onInstallUpdate(availableRelease) },
                                enabled = downloadProgress == null,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Установить ${availableRelease.tagName}", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item(key = "settings_security") {
            Card(
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = palette.cardBorderStroke(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Безопасность и данные",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                    Text(
                        "Приложение не запрашивает и не хранит пароль от Госуслуг. Вход выполняется на официальном сайте КИАСУО.",
                        color = palette.textMuted,
                        fontSize = 13.sp
                    )
                    OutlinedButton(
                        onClick = onResetBrowserSession,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Выйти из сессии браузера (cookies)", color = palette.textPrimary)
                    }
                    OutlinedButton(
                        onClick = onClearGrades,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = BadRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Очистить сохранённые данные", color = BadRed)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ScreenHeader(title: String, subtitle: String) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(subtitle, color = palette.accent, fontSize = 14.sp)
            Text(
                title,
                color = palette.textPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Icon(Icons.Default.School, contentDescription = null, tint = palette.accent, modifier = Modifier.size(30.dp))
    }
}

private val Shape22 = RoundedCornerShape(22.dp)
private val Shape14 = RoundedCornerShape(14.dp)
private val Shape12 = RoundedCornerShape(12.dp)
private val Shape10 = RoundedCornerShape(10.dp)

@Composable
private fun GradeRow(grade: GradeEntity, palette: AppThemePalette) {
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
        border = palette.cardBorderStroke(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = Shape22,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Text(grade.subject, color = palette.textPrimary, fontWeight = FontWeight.Medium)
                Text(grade.dateText, color = palette.textMuted, fontSize = 12.sp)
            }
            Text(
                grade.mark,
                color = markColor(grade.mark, palette.accent, palette.textMuted),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(palette.surfaceElevated, Shape14)
                    .padding(horizontal = 15.dp, vertical = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectGradesCard(
    model: SubjectUiModel,
    palette: AppThemePalette
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
        border = palette.cardBorderStroke(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = Shape22,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(model.subject, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    if (model.metaText.isNotEmpty()) {
                        Text(model.metaText, color = palette.textMuted, fontSize = 12.sp)
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = palette.textMuted
                )
            }

            if (model.grades.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    model.grades.forEach { g ->
                        Text(
                            g.mark,
                            color = markColor(g.mark, palette.accent, palette.textMuted),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .background(palette.surfaceElevated, Shape10)
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (expanded && model.grades.isNotEmpty()) {
                HorizontalDivider(color = palette.surfaceElevated)
                model.grades.forEach { g ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(g.dateText, color = palette.textMuted, fontSize = 12.sp)
                        Text(
                            g.mark,
                            color = markColor(g.mark, palette.accent, palette.textMuted),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuarterSubjectCard(
    model: QuarterSubjectUiModel,
    palette: AppThemePalette
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
        border = palette.cardBorderStroke(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = Shape22,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(model.subject, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                model.quarters.forEach { q ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(palette.surfaceElevated, Shape12)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(q.quarterName, color = palette.textMuted, fontSize = 11.sp)
                        Text(
                            q.mark,
                            color = markColor(q.mark, palette.accent, palette.textMuted),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySectionCard(
    title: String,
    body: String,
    palette: AppThemePalette,
    onOpenKiasuo: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
        border = palette.cardBorderStroke(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(body, color = palette.textMuted, fontSize = 13.sp)
            Button(
                onClick = onOpenKiasuo,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
            ) {
                Text("Открыть КИАСУО", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private val TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.getDefault())
        .withZone(ZoneId.systemDefault())

private fun formatTime(millis: Long): String {
    return TIME_FORMATTER.format(Instant.ofEpochMilli(millis))
}
