package ru.gradeflow.app.sync

import org.json.JSONObject
import ru.gradeflow.app.data.GradeEntity
import ru.gradeflow.app.data.HomeworkEntity
import ru.gradeflow.app.data.QuarterGradeEntity
import ru.gradeflow.app.data.SubjectSummaryEntity

data class ParsedKiasuoData(
    val grades: List<GradeEntity>,
    val summaries: List<SubjectSummaryEntity>,
    val quarterGrades: List<QuarterGradeEntity>,
    val homework: List<HomeworkEntity>,
    val pageType: String
)

object KiasuoParser {

    val EXTRACTION_JS: String = """
        (function() {
            try {
                var url = window.location.href || '';
                var title = document.title || '';
                var bodyText = (document.body && document.body.innerText) ? document.body.innerText : '';
                var headings = [];
                var hEls = document.querySelectorAll('h1, h2, h3, [class*="title"], [class*="header"]');
                for (var h = 0; h < hEls.length; h++) {
                    var ht = (hEls[h].innerText || '').trim();
                    if (ht && ht.length < 80) headings.push(ht);
                }
                var tables = [];
                var tableEls = document.querySelectorAll('table');
                var rowLinks = [];
                for (var t = 0; t < tableEls.length; t++) {
                    var rows = [];
                    var linksForTable = [];
                    var trs = tableEls[t].querySelectorAll('tr');
                    for (var r = 0; r < trs.length; r++) {
                        var cells = [];
                        var tds = trs[r].querySelectorAll('th, td');
                        for (var c = 0; c < tds.length; c++) {
                            cells.push((tds[c].innerText || '').trim());
                        }
                        var anchors = trs[r].querySelectorAll('a[href]');
                        var rLinks = [];
                        for (var a = 0; a < anchors.length; a++) {
                            var href = anchors[a].href || '';
                            if (href && href.indexOf('javascript:') !== 0) {
                                rLinks.push({
                                    text: (anchors[a].innerText || 'Файл').trim() || 'Файл',
                                    url: href
                                });
                            }
                        }
                        if (cells.length > 0) {
                            rows.push(cells);
                            linksForTable.push(rLinks);
                        }
                    }
                    if (rows.length > 0) {
                        tables.push(rows);
                        rowLinks.push(linksForTable);
                    }
                }
                var allLinks = [];
                var allAnchors = document.querySelectorAll('a[href]');
                for (var al = 0; al < allAnchors.length; al++) {
                    var aHref = allAnchors[al].href || '';
                    if (aHref && aHref.indexOf('javascript:') !== 0) {
                        var parentText = (allAnchors[al].parentElement && allAnchors[al].parentElement.innerText) ? allAnchors[al].parentElement.innerText.trim().slice(0, 120) : '';
                        allLinks.push({
                            text: (allAnchors[al].innerText || 'Файл').trim() || 'Файл',
                            url: aHref,
                            ctx: parentText
                        });
                    }
                }
                return JSON.stringify({
                    url: url,
                    title: title,
                    headings: headings.slice(0, 20),
                    tables: tables,
                    rowLinks: rowLinks,
                    allLinks: allLinks.slice(0, 100),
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

    private fun isNonGradeColumn(header: String): Boolean {
        val h = header.lowercase()
        return h.contains("четв") || h.contains("полугод") || h.contains("итог") ||
            h.contains("всего") || h.contains("кол-во") || h.contains("количеств") ||
            h.contains("урок") || h.contains("пропуск") || h == "№" || h.contains("номер") ||
            h.contains("год")
    }

    private fun isAverageColumn(header: String): Boolean {
        val h = header.lowercase()
        return h.contains("средн") || h.contains("ср.") || h.contains("ср ") ||
            h.contains("балл") || h.contains("avg")
    }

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
        val headingsJson = root.optJSONArray("headings")
        val headingsText = buildString {
            if (headingsJson != null) {
                for (i in 0 until headingsJson.length()) {
                    append(headingsJson.optString(i, "")).append('\n')
                }
            }
        }
        val tablesJson = root.optJSONArray("tables")
        val rowLinksJson = root.optJSONArray("rowLinks")
        val allLinksJson = root.optJSONArray("allLinks")
        val now = System.currentTimeMillis()

        val grades = mutableListOf<GradeEntity>()
        val summaries = mutableListOf<SubjectSummaryEntity>()
        val quarterGrades = mutableListOf<QuarterGradeEntity>()
        val homework = mutableListOf<HomeworkEntity>()

        val isGradesUrl = url.contains("grade", ignoreCase = true) ||
            url.contains("mark", ignoreCase = true) ||
            url.contains("progress", ignoreCase = true) ||
            url.contains("uspev", ignoreCase = true)

        val isHomeworkPage = !isGradesUrl && (
            url.contains("homework", ignoreCase = true) ||
                url.contains("dz", ignoreCase = true) ||
                url.contains("task", ignoreCase = true) ||
                headingsText.contains("Домашнее задание", ignoreCase = true) ||
                headingsText.contains("Домашние задания", ignoreCase = true)
            )

        val isQuarterPage = !isHomeworkPage && (
            url.contains("quarter", ignoreCase = true) ||
                url.contains("itog", ignoreCase = true) ||
                headingsText.contains("Четвертные оценки", ignoreCase = true) ||
                headingsText.contains("Итоговые оценки", ignoreCase = true)
            )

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
                    val subject = cells.firstOrNull {
                        it.length >= 3 && !it.matches(MARK_REGEX) && FLOAT_REGEX.find(it) == null
                    } ?: continue

                    if (isHomeworkPage) {
                        val taskCell = cells.drop(1).firstOrNull {
                            it.length >= 2 && !DATE_REGEX.matches(it) && !it.matches(MARK_REGEX)
                        }
                        val dateCell = cells.firstOrNull { DATE_REGEX.containsMatchIn(it) } ?: "Актуально"
                        val linksArr = rowLinksJson?.optJSONArray(t)?.optJSONArray(r)
                        val attachmentsList = mutableListOf<String>()
                        if (linksArr != null) {
                            for (li in 0 until linksArr.length()) {
                                val lo = linksArr.optJSONObject(li) ?: continue
                                val lText = lo.optString("text", "Файл").replace("|", " ").replace("\n", " ")
                                val lUrl = lo.optString("url", "")
                                if (lUrl.isNotBlank()) attachmentsList.add("$lText|$lUrl")
                            }
                        }
                        if (!taskCell.isNullOrBlank()) {
                            homework.add(
                                HomeworkEntity(
                                    subject = subject,
                                    taskText = taskCell,
                                    dueDateText = dateCell,
                                    attachments = attachmentsList.joinToString("\n"),
                                    updatedAt = now
                                )
                            )
                        }
                    } else if (isQuarterPage || hasQuarterHeaders) {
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
                        val rowMarks = mutableListOf<Pair<String, String>>()
                        var personalAvg: Double? = null
                        var classAvg: Double? = null
                        var predicted: String? = null

                        for (c in 1 until cells.size) {
                            val cell = cells[c]
                            if (cell.isBlank()) continue
                            val header = headers.getOrNull(c).orEmpty()
                            when {
                                header.contains("прогноз", ignoreCase = true) -> {
                                    if (cell.matches(MARK_REGEX)) predicted = normalizeMark(cell)
                                }
                                header.contains("класс", ignoreCase = true) -> {
                                    classAvg = FLOAT_REGEX.find(cell)?.groupValues?.get(1)
                                        ?.replace(',', '.')?.toDoubleOrNull()
                                }
                                isAverageColumn(header) -> {
                                    val num = FLOAT_REGEX.find(cell)?.groupValues?.get(1)
                                        ?.replace(',', '.')?.toDoubleOrNull()
                                    if (personalAvg == null) personalAvg = num else if (classAvg == null) classAvg = num
                                }
                                isNonGradeColumn(header) -> {
                                    // Skip non-grade metadata columns (quarter number, lesson count, totals)
                                }
                                else -> {
                                    // If we already saw personalAvg in an earlier column and this column has no date header,
                                    // it is almost certainly a predicted/summary/class column, not a current grade!
                                    if (personalAvg != null && DATE_REGEX.find(header) == null && !header.contains("оцен", ignoreCase = true)) {
                                        if (cell.matches(MARK_REGEX) && predicted == null) {
                                            predicted = normalizeMark(cell)
                                        }
                                        continue
                                    }
                                    val lower = cell.lowercase()
                                    if (FLOAT_REGEX.containsMatchIn(cell) ||
                                        lower.contains("четв") ||
                                        lower.contains("балл") ||
                                        lower.contains("урок")
                                    ) {
                                        continue
                                    }
                                    val dateLabel = header.ifBlank { "Текущая" }
                                    cell.split(Regex("[\\s,;]+")).forEach { token ->
                                        if (token.matches(MARK_REGEX)) {
                                            rowMarks.add(normalizeMark(token) to dateLabel)
                                        }
                                    }
                                }
                            }
                        }

                        rowMarks.forEach { (mark, dateLabel) ->
                            grades.add(
                                GradeEntity(
                                    subject = subject,
                                    mark = mark,
                                    dateText = dateLabel,
                                    orderIndex = grades.size,
                                    updatedAt = now
                                )
                            )
                        }

                        if (rowMarks.isNotEmpty() || personalAvg != null) {
                            val computedAvg = personalAvg ?: computeNumericAverage(rowMarks.map { it.first })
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

        if (grades.isEmpty() && quarterGrades.isEmpty() && homework.isEmpty() && text.isNotBlank()) {
            if (isHomeworkPage) {
                parseHomeworkFromPlainText(text, allLinksJson, now, homework)
            } else {
                parseFromPlainText(text, isQuarterPage, now, grades, summaries, quarterGrades)
            }
        }

        if (grades.isEmpty() && summaries.isEmpty() && quarterGrades.isEmpty() && homework.isEmpty()) {
            return null
        }

        val pageType = when {
            homework.isNotEmpty() && grades.isEmpty() -> "homework"
            quarterGrades.isNotEmpty() && grades.isEmpty() -> "quarter"
            else -> "current"
        }

        return ParsedKiasuoData(
            grades = grades,
            summaries = summaries.distinctBy { it.subject },
            quarterGrades = quarterGrades,
            homework = homework,
            pageType = pageType
        )
    }

    private fun parseHomeworkFromPlainText(
        text: String,
        allLinksJson: org.json.JSONArray?,
        now: Long,
        homework: MutableList<HomeworkEntity>
    ) {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var currentSubject: String? = null
        var currentDate = "Актуально"

        val parsedLinks = mutableListOf<Triple<String, String, String>>()
        if (allLinksJson != null) {
            for (i in 0 until allLinksJson.length()) {
                val obj = allLinksJson.optJSONObject(i) ?: continue
                val lText = obj.optString("text", "Файл").replace("|", " ").replace("\n", " ")
                val lUrl = obj.optString("url", "")
                val ctx = obj.optString("ctx", "")
                if (lUrl.isNotBlank() && !lUrl.endsWith("#")) {
                    parsedLinks.add(Triple(lText, lUrl, ctx))
                }
            }
        }

        for (line in lines) {
            if (line.contains("Домашнее задание", ignoreCase = true) ||
                line.contains("КИАСУО", ignoreCase = true) ||
                line.contains("Госуслуги", ignoreCase = true)
            ) continue

            val dateMatch = DATE_REGEX.find(line)
            if (dateMatch != null && line.length <= 28) {
                currentDate = dateMatch.value
                continue
            }

            if (line.length in 3..42 && !line.contains(".") && !line.contains(":") && line.any { it.isLetter() }) {
                currentSubject = line
            } else if (currentSubject != null && line.length >= 2) {
                val matchingAttachments = parsedLinks
                    .filter { (_, _, ctx) ->
                        ctx.contains(currentSubject!!, ignoreCase = true) ||
                            ctx.contains(line.take(18), ignoreCase = true)
                    }
                    .map { (t, u, _) -> "$t|$u" }
                    .distinct()
                    .joinToString("\n")
                homework.add(
                    HomeworkEntity(
                        subject = currentSubject,
                        taskText = line,
                        dueDateText = currentDate,
                        attachments = matchingAttachments,
                        updatedAt = now
                    )
                )
                currentSubject = null
            }
        }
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
        var pendingDate = "Текущая"
        var skipNextSingleMark = false

        for (line in lines) {
            val lower = line.lowercase()
            if (lower.contains("четв") || lower.contains("полугод") ||
                lower.contains("успеваемость") || lower.contains("домашнее задание") ||
                lower.contains("киасуо") || lower.contains("госуслуги")
            ) {
                continue
            }
            if (lower.contains("прогноз") || lower.contains("итог") || lower.contains("класс")) {
                skipNextSingleMark = true
                continue
            }

            val dateMatch = DATE_REGEX.find(line)
            if (dateMatch != null && line.length < 32) {
                pendingDate = dateMatch.value
                continue
            }

            val floatMatch = FLOAT_REGEX.find(line)
            if (floatMatch != null && line.length < 16 && currentSubject != null) {
                val avg = floatMatch.groupValues[1].replace(',', '.').toDoubleOrNull()
                if (avg != null) {
                    val existing = summaries.firstOrNull { it.subject == currentSubject }
                    if (existing == null) {
                        summaries.add(
                            SubjectSummaryEntity(
                                subject = currentSubject,
                                personalAverage = avg,
                                classAverage = null,
                                predictedMark = null,
                                updatedAt = now
                            )
                        )
                    }
                }
                continue
            }

            if (line.length in 4..60 &&
                !line.matches(MARK_REGEX) &&
                line.any { it.isLetter() } &&
                !line.all { it.isDigit() || it == '.' || it == ',' } &&
                floatMatch == null
            ) {
                skipNextSingleMark = false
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

                if (!line.contains(":") && dateMatch == null) {
                    currentSubject = line
                }
            } else if (line.matches(MARK_REGEX) && currentSubject != null) {
                if (skipNextSingleMark) {
                    skipNextSingleMark = false
                    continue
                }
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
