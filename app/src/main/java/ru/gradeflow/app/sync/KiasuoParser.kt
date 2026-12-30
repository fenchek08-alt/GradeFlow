package ru.gradeflow.app.sync

import org.json.JSONObject
import ru.gradeflow.app.data.GradeEntity
import ru.gradeflow.app.data.QuarterGradeEntity
import ru.gradeflow.app.data.SubjectSummaryEntity

data class ParsedKiasuoData(
    val grades: List<GradeEntity>,
    val summaries: List<SubjectSummaryEntity>,
    val quarterGrades: List<QuarterGradeEntity>,
    val pageType: String
)

object KiasuoParser {

    /**
     * JavaScript snippet executed inside the KIASUO PWA WebView.
     * It reads only rendered DOM tables and visible text on pwa.kiasuo.ru
     * without touching credentials or tokens.
     */
    val EXTRACTION_JS: String = """
        (function() {
            try {
                var url = window.location.href || '';
                var title = document.title || '';
                var bodyText = (document.body && document.body.innerText) ? document.body.innerText : '';
                var tables = [];
                var tableEls = document.querySelectorAll('table');
                for (var t = 0; t < tableEls.length; t++) {
                    var rows = [];
                    var trs = tableEls[t].querySelectorAll('tr');
                    for (var r = 0; r < trs.length; r++) {
                        var cells = [];
                        var tds = trs[r].querySelectorAll('th, td');
                        for (var c = 0; c < tds.length; c++) {
                            cells.push((tds[c].innerText || '').trim());
                        }
                        if (cells.length > 0) rows.push(cells);
                    }
                    if (rows.length > 0) tables.push(rows);
                }
                return JSON.stringify({
                    url: url,
                    title: title,
                    tables: tables,
                    text: bodyText.slice(0, 40000)
                });
            } catch (e) {
                return JSON.stringify({ error: String(e) });
            }
        })();
    """.trimIndent()

    private val MARK_REGEX = Regex("^(?:[2-5]|[ННУУБЗ]|н|у|б|з|ОСВ|осв|Зач|зач|Н/А|н/а)$")
    private val DATE_REGEX = Regex("\\b(\\d{1,2}\\.\\d{1,2}(?:\\.\\d{2,4})?|\\d{1,2}\\s+[а-яА-ЯёЁ]+)\\b")
    private val FLOAT_REGEX = Regex("\\b([1-5][.,]\\d{1,2})\\b")

    fun parseWebViewResult(rawJsonResult: String): ParsedKiasuoData? {
        val cleaned = unquoteJsResult(rawJsonResult)
        if (cleaned.isBlank() || cleaned == "null") return null

        val root = runCatching { JSONObject(cleaned) }.getOrNull() ?: return null
        if (root.has("error")) return null

        val url = root.optString("url", "")
        if (!url.contains("kiasuo.ru", ignoreCase = true)) {
            return null
        }

        val text = root.optString("text", "")
        val tablesJson = root.optJSONArray("tables")
        val now = System.currentTimeMillis()

        val grades = mutableListOf<GradeEntity>()
        val summaries = mutableListOf<SubjectSummaryEntity>()
        val quarterGrades = mutableListOf<QuarterGradeEntity>()

        val isQuarterPage = url.contains("quarter", ignoreCase = true) ||
            url.contains("itog", ignoreCase = true) ||
            text.contains("Четвертные оценки", ignoreCase = true) ||
            text.contains("Итоговые оценки", ignoreCase = true)

        if (tablesJson != null && tablesJson.length() > 0) {
            for (t in 0 until tablesJson.length()) {
                val table = tablesJson.optJSONArray(t) ?: continue
                if (table.length() < 2) continue

                val headerRow = table.optJSONArray(0)
                val headers = mutableListOf<String>()
                if (headerRow != null) {
                    for (c in 0 until headerRow.length()) {
                        headers.add(headerRow.optString(c, "").trim())
                    }
                }

                val hasQuarterHeaders = headers.any {
                    it.contains("четверт", ignoreCase = true) ||
                        it.contains("полугод", ignoreCase = true) ||
                        it.matches(Regex("^[IІ1-4]+\\s*ч.*$", RegexOption.IGNORE_CASE))
                }

                for (r in 1 until table.length()) {
                    val row = table.optJSONArray(r) ?: continue
                    val cells = (0 until row.length()).map { row.optString(it, "").trim() }
                    if (cells.isEmpty()) continue
                    val subject = cells.firstOrNull { it.length >= 3 && !it.matches(MARK_REGEX) } ?: continue

                    if (isQuarterPage || hasQuarterHeaders) {
                        cells.forEachIndexed { idx, cell ->
                            if (idx > 0 && cell.matches(MARK_REGEX)) {
                                val qName = headers.getOrNull(idx)?.ifBlank { "Четверть $idx" }
                                    ?: "Четверть $idx"
                                quarterGrades.add(
                                    QuarterGradeEntity(
                                        subject = subject,
                                        quarterName = qName,
                                        mark = normalizeMark(cell),
                                        updatedAt = now
                                    )
                                )
                            }
                        }
                    } else {
                        val rowMarks = mutableListOf<String>()
                        var personalAvg: Double? = null
                        var classAvg: Double? = null
                        var predicted: String? = null

                        for (c in 1 until cells.size) {
                            val cell = cells[c]
                            val header = headers.getOrNull(c).orEmpty()
                            when {
                                header.contains("прогноз", ignoreCase = true) && cell.matches(MARK_REGEX) -> {
                                    predicted = normalizeMark(cell)
                                }
                                header.contains("класс", ignoreCase = true) -> {
                                    classAvg = FLOAT_REGEX.find(cell)?.groupValues?.get(1)
                                        ?.replace(',', '.')?.toDoubleOrNull()
                                }
                                header.contains("средн", ignoreCase = true) || header.contains("балл", ignoreCase = true) -> {
                                    val num = FLOAT_REGEX.find(cell)?.groupValues?.get(1)
                                        ?.replace(',', '.')?.toDoubleOrNull()
                                    if (personalAvg == null) personalAvg = num else if (classAvg == null) classAvg = num
                                }
                                else -> {
                                    cell.split(Regex("[\\s,;]+")).forEach { token ->
                                        if (token.matches(MARK_REGEX)) {
                                            rowMarks.add(normalizeMark(token))
                                        }
                                    }
                                }
                            }
                        }

                        rowMarks.forEachIndexed { idx, mark ->
                            grades.add(
                                GradeEntity(
                                    subject = subject,
                                    mark = mark,
                                    dateText = headers.getOrNull(idx + 1).orEmpty().ifBlank { "Текущая" },
                                    orderIndex = grades.size,
                                    updatedAt = now
                                )
                            )
                        }

                        if (rowMarks.isNotEmpty() || personalAvg != null) {
                            val computedAvg = personalAvg ?: computeNumericAverage(rowMarks)
                            summaries.add(
                                SubjectSummaryEntity(
                                    subject = subject,
                                    personalAverage = computedAvg,
                                    classAverage = classAvg,
                                    predictedMark = predicted,
                                    updatedAt = now
                                )
                            )
                        }
                    }
                }
            }
        }

        // Fallback text-based parser for card/list layouts used in PWA views
        if (grades.isEmpty() && quarterGrades.isEmpty() && text.isNotBlank()) {
            parseFromPlainText(text, isQuarterPage, now, grades, summaries, quarterGrades)
        }

        if (grades.isEmpty() && summaries.isEmpty() && quarterGrades.isEmpty()) {
            return null
        }

        val pageType = when {
            quarterGrades.isNotEmpty() && grades.isEmpty() -> "quarter"
            else -> "current"
        }

        return ParsedKiasuoData(
            grades = grades,
            summaries = summaries.distinctBy { it.subject },
            quarterGrades = quarterGrades,
            pageType = pageType
        )
    }

    private fun parseFromPlainText(
        text: String,
        isQuarterPage: Boolean,
        now: Long,
        grades: MutableList<GradeEntity>,
        summaries: MutableList<SubjectSummaryEntity>,
        quarterGrades: MutableList<QuarterGradeEntity>
    ) {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var currentSubject: String? = null
        var pendingDate = "Недавно"

        for (line in lines) {
            val dateMatch = DATE_REGEX.find(line)
            if (dateMatch != null && line.length < 32) {
                pendingDate = dateMatch.value
            }

            if (line.length in 4..60 &&
                !line.matches(MARK_REGEX) &&
                !line.contains("Успеваемость", ignoreCase = true) &&
                !line.contains("КИАСУО", ignoreCase = true) &&
                !line.contains("Госуслуги", ignoreCase = true) &&
                line.any { it.isLetter() } &&
                !line.all { it.isDigit() || it == '.' || it == ',' }
            ) {
                val tokens = line.split(Regex("\\s+"))
                val trailingMarks = tokens.takeLastWhile { it.matches(MARK_REGEX) }
                if (trailingMarks.isNotEmpty() && tokens.size > trailingMarks.size) {
                    val subj = tokens.dropLast(trailingMarks.size).joinToString(" ")
                    if (subj.length >= 3) {
                        currentSubject = subj
                        if (isQuarterPage) {
                            trailingMarks.forEachIndexed { idx, mark ->
                                quarterGrades.add(
                                    QuarterGradeEntity(
                                        subject = subj,
                                        quarterName = "Четверть ${idx + 1}",
                                        mark = normalizeMark(mark),
                                        updatedAt = now
                                    )
                                )
                            }
                        } else {
                            trailingMarks.forEach { mark ->
                                grades.add(
                                    GradeEntity(
                                        subject = subj,
                                        mark = normalizeMark(mark),
                                        dateText = pendingDate,
                                        orderIndex = grades.size,
                                        updatedAt = now
                                    )
                                )
                            }
                            summaries.add(
                                SubjectSummaryEntity(
                                    subject = subj,
                                    personalAverage = computeNumericAverage(trailingMarks),
                                    classAverage = null,
                                    predictedMark = null,
                                    updatedAt = now
                                )
                            )
                        }
                        continue
                    }
                }

                // Potential standalone subject header
                if (!line.contains(":") && dateMatch == null && FLOAT_REGEX.find(line) == null) {
                    currentSubject = line
                }
            } else if (line.matches(MARK_REGEX) && currentSubject != null) {
                if (isQuarterPage) {
                    quarterGrades.add(
                        QuarterGradeEntity(
                            subject = currentSubject,
                            quarterName = "Итог",
                            mark = normalizeMark(line),
                            updatedAt = now
                        )
                    )
                } else {
                    grades.add(
                        GradeEntity(
                            subject = currentSubject,
                            mark = normalizeMark(line),
                            dateText = pendingDate,
                            orderIndex = grades.size,
                            updatedAt = now
                        )
                    )
                }
            }
        }
    }

    private fun computeNumericAverage(marks: List<String>): Double? {
        val nums = marks.mapNotNull { it.toIntOrNull() }
        if (nums.isEmpty()) return null
        return nums.average()
    }

    private fun normalizeMark(raw: String): String {
        val trimmed = raw.trim()
        return when (trimmed.lowercase()) {
            "н" -> "Н"
            "у" -> "У"
            "б" -> "Б"
            "з" -> "З"
            "осв" -> "ОСВ"
            "зач" -> "Зач"
            "н/а" -> "Н/А"
            else -> trimmed
        }
    }

    private fun unquoteJsResult(raw: String): String {
        val t = raw.trim()
        if (t.length >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            return runCatching {
                JSONObject("{\"v\":$t}").getString("v")
            }.getOrElse { t }
        }
        return t
    }
}
