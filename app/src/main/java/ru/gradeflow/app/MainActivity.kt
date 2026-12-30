package ru.gradeflow.app

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import ru.gradeflow.app.data.GradeDatabase
import ru.gradeflow.app.data.GradeEntity
import ru.gradeflow.app.data.HomeworkEntity
import ru.gradeflow.app.data.QuarterGradeEntity
import ru.gradeflow.app.data.SubjectSummaryEntity
import ru.gradeflow.app.data.SyncPreferences
import ru.gradeflow.app.sync.GradeSyncScheduler
import ru.gradeflow.app.sync.ParsedKiasuoData
import ru.gradeflow.app.sync.SilentKiasuoSyncRunner
import ru.gradeflow.app.ui.AppIcons
import ru.gradeflow.app.ui.GradeFlowTheme
import ru.gradeflow.app.ui.GradesTab
import ru.gradeflow.app.ui.HomeTab
import ru.gradeflow.app.ui.HomeworkTab
import ru.gradeflow.app.ui.KiasuoWebViewScreen
import ru.gradeflow.app.ui.LocalAppPalette
import ru.gradeflow.app.ui.SettingsTab
import ru.gradeflow.app.ui.StatsTab
import ru.gradeflow.app.ui.cardBorderStroke
import ru.gradeflow.app.update.AppUpdater
import ru.gradeflow.app.update.ReleaseInfo
import ru.gradeflow.app.update.UpdateCheckResult

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GradeSyncScheduler.schedule(this)
        setContent {
            GradeFlowRoot()
        }
    }
}

@Composable
fun GradeFlowRoot() {
    val context = LocalContext.current
    val db = remember { GradeDatabase.getInstance(context) }
    val dao = remember { db.gradeDao() }
    val prefs = remember { SyncPreferences(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val grades by dao.observeAllGrades().collectAsState(initial = emptyList())
    val summaries by dao.observeSubjectSummaries().collectAsState(initial = emptyList())
    val quarterGrades by dao.observeQuarterGrades().collectAsState(initial = emptyList())
    val homework by dao.observeHomework().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }
    var showKiasuoBrowser by remember { mutableStateOf(false) }
    var browserStartUrl by remember { mutableStateOf("https://pwa.kiasuo.ru/") }
    var lastSyncTime by remember { mutableLongStateOf(prefs.lastSyncTime) }
    var lastSyncStatus by remember { mutableStateOf(prefs.lastSyncStatus) }
    var isDemoData by remember { mutableStateOf(prefs.isDemoData) }
    var currentThemeId by remember { mutableStateOf(prefs.themeId) }
    var currentFontId by remember { mutableStateOf(prefs.fontId) }
    var currentIconId by remember { mutableStateOf(prefs.iconId) }
    var customBgPath by remember { mutableStateOf(prefs.customBgPath) }
    var customTextColorHex by remember { mutableLongStateOf(prefs.customTextColorHex) }
    var autoSyncMinutes by remember { mutableIntStateOf(prefs.autoSyncMinutes) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(context.filesDir, "custom_bg.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        dest.absolutePath
                    }.getOrNull()
                }
                if (savedPath != null) {
                    prefs.customBgPath = savedPath
                    customBgPath = savedPath
                    snackbarHostState.showSnackbar("Фон обновлён")
                }
            }
        }
    }
    var hasActiveSession by remember { mutableStateOf(prefs.hasActiveSession) }
    var isAutoSyncing by remember { mutableStateOf(false) }

    var updateStatus by remember { mutableStateOf("") }
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }

    fun saveParsedData(parsed: ParsedKiasuoData) {
        scope.launch {
            when (parsed.pageType) {
                "homework" -> dao.replaceHomework(parsed.homework)
                "quarter" -> dao.replaceQuarterGrades(parsed.quarterGrades)
                else -> {
                    dao.replaceCurrentGrades(parsed.grades, parsed.summaries)
                    if (parsed.quarterGrades.isNotEmpty()) {
                        dao.replaceQuarterGrades(parsed.quarterGrades)
                    }
                    if (parsed.homework.isNotEmpty()) {
                        dao.replaceHomework(parsed.homework)
                    }
                }
            }
            val now = System.currentTimeMillis()
            prefs.lastSyncTime = now
            prefs.lastSyncStatus = "Синхронизировано с КИАСУО"
            prefs.isDemoData = false
            prefs.hasActiveSession = true
            lastSyncTime = now
            lastSyncStatus = prefs.lastSyncStatus
            isDemoData = false
            hasActiveSession = true
        }
    }

    LaunchedEffect(autoSyncMinutes, hasActiveSession) {
        if (!hasActiveSession) return@LaunchedEffect
        val versionChanged = prefs.lastAppVersionCode != BuildConfig.VERSION_CODE
        if (versionChanged) {
            prefs.lastAppVersionCode = BuildConfig.VERSION_CODE
            if (!showKiasuoBrowser) {
                isAutoSyncing = true
            }
        }
        if (autoSyncMinutes <= 0) return@LaunchedEffect
        val elapsedMs = System.currentTimeMillis() - lastSyncTime
        if (elapsedMs > 2 * 60_000L && !showKiasuoBrowser) {
            isAutoSyncing = true
        }
        while (true) {
            delay(autoSyncMinutes * 60_000L)
            if (hasActiveSession && !showKiasuoBrowser && !isAutoSyncing) {
                isAutoSyncing = true
            }
        }
    }

    GradeFlowTheme(
        themeId = currentThemeId,
        fontId = currentFontId,
        customBgPath = customBgPath,
        customTextColorHex = customTextColorHex
    ) {
        val palette = LocalAppPalette.current

        if (showKiasuoBrowser) {
            KiasuoWebViewScreen(
                initialUrl = browserStartUrl,
                onClose = {
                    showKiasuoBrowser = false
                    browserStartUrl = "https://pwa.kiasuo.ru/"
                },
                onDataExtracted = { parsed -> saveParsedData(parsed) }
            )
            return@GradeFlowTheme
        }

        SilentKiasuoSyncRunner(
            isRunning = isAutoSyncing,
            onSuccess = { parsed -> saveParsedData(parsed) },
            onSessionExpired = {
                prefs.hasActiveSession = false
                prefs.lastSyncStatus = "Сессия истекла — войдите заново"
                hasActiveSession = false
                lastSyncStatus = prefs.lastSyncStatus
            },
            onFinished = { isAutoSyncing = false }
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = palette.textPrimary,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                val navShape = RoundedCornerShape(28.dp)
                val border = palette.cardBorderStroke()
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .clip(navShape)
                        .background(
                            if (palette.isGlass) Color(0x24FFFFFF) else palette.surfaceCard,
                            navShape
                        )
                        .then(
                            if (border != null) Modifier.border(border, navShape) else Modifier
                        )
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        contentColor = palette.textPrimary,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text("Главная", fontSize = 11.sp, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                            label = { Text("Оценки", fontSize = 11.sp, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                            label = { Text("ДЗ", fontSize = 11.sp, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            label = { Text("Стат.", fontSize = 11.sp, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            label = { Text("Опции", fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (selectedTab) {
                    0 -> HomeTab(
                        grades = grades,
                        summaries = summaries,
                        lastSyncTime = lastSyncTime,
                        lastSyncStatus = lastSyncStatus,
                        isDemoData = isDemoData,
                        isAutoSyncing = isAutoSyncing,
                        hasActiveSession = hasActiveSession,
                        onSilentSync = { if (!isAutoSyncing) isAutoSyncing = true },
                        onOpenKiasuo = { showKiasuoBrowser = true },
                        onLoadDemo = {
                            scope.launch {
                                val demoGrades = listOf(
                                    GradeEntity(subject = "Алгебра", mark = "5", dateText = "15 декабря", orderIndex = 0),
                                    GradeEntity(subject = "Алгебра", mark = "4", dateText = "12 декабря", orderIndex = 1),
                                    GradeEntity(subject = "Русский язык", mark = "5", dateText = "11 декабря", orderIndex = 2),
                                    GradeEntity(subject = "Физика", mark = "4", dateText = "12 декабря", orderIndex = 3),
                                    GradeEntity(subject = "Биология", mark = "У", dateText = "23 декабря", orderIndex = 4),
                                    GradeEntity(subject = "География", mark = "3", dateText = "10 декабря", orderIndex = 5)
                                )
                                val demoSummaries = listOf(
                                    SubjectSummaryEntity("Алгебра", 4.50, 4.10, "5"),
                                    SubjectSummaryEntity("Русский язык", 5.00, 4.25, "5"),
                                    SubjectSummaryEntity("Физика", 4.00, 3.85, "4"),
                                    SubjectSummaryEntity("География", 3.00, 3.70, "3")
                                )
                                val demoQuarters = listOf(
                                    QuarterGradeEntity(subject = "Алгебра", quarterName = "1 четв.", mark = "5"),
                                    QuarterGradeEntity(subject = "Алгебра", quarterName = "2 четв.", mark = "4"),
                                    QuarterGradeEntity(subject = "Русский язык", quarterName = "1 четв.", mark = "5")
                                )
                                val demoHomework = listOf(
                                    HomeworkEntity(subject = "Алгебра", taskText = "§14, № 412, 415 (а, б)", dueDateText = "На завтра"),
                                    HomeworkEntity(subject = "Физика", taskText = "Подготовить лабораторную работу №3", dueDateText = "Четверг"),
                                    HomeworkEntity(subject = "Русский язык", taskText = "Упр. 184, повторить правила", dueDateText = "Пятница")
                                )
                                dao.replaceCurrentGrades(demoGrades, demoSummaries)
                                dao.replaceQuarterGrades(demoQuarters)
                                dao.replaceHomework(demoHomework)
                                prefs.isDemoData = true
                                prefs.lastSyncStatus = "Демо-режим"
                                isDemoData = true
                                lastSyncStatus = prefs.lastSyncStatus
                            }
                        }
                    )
                    1 -> GradesTab(
                        grades = grades,
                        summaries = summaries,
                        quarterGrades = quarterGrades,
                        onOpenKiasuo = { showKiasuoBrowser = true }
                    )
                    2 -> HomeworkTab(
                        homework = homework,
                        onToggleDone = { id, done ->
                            scope.launch { dao.setHomeworkDone(id, done) }
                        },
                        onOpenKiasuo = {
                            browserStartUrl = "https://pwa.kiasuo.ru/"
                            showKiasuoBrowser = true
                        },
                        onOpenLink = { url ->
                            if (url.contains("kiasuo.ru", ignoreCase = true)) {
                                browserStartUrl = url
                                showKiasuoBrowser = true
                            } else {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        }
                    )
                    3 -> StatsTab(
                        grades = grades,
                        summaries = summaries
                    )
                    else -> SettingsTab(
                        lastSyncTime = lastSyncTime,
                        lastSyncStatus = lastSyncStatus,
                        isDemoData = isDemoData,
                        currentThemeId = currentThemeId,
                        currentFontId = currentFontId,
                        currentIconId = currentIconId,
                        customBgPath = customBgPath,
                        customTextColorHex = customTextColorHex,
                        autoSyncMinutes = autoSyncMinutes,
                        updateStatus = updateStatus,
                        availableRelease = availableRelease,
                        downloadProgress = downloadProgress,
                        onSelectTheme = { id ->
                            prefs.themeId = id
                            currentThemeId = id
                        },
                        onSelectFont = { id ->
                            prefs.fontId = id
                            currentFontId = id
                        },
                        onSelectIcon = { id ->
                            prefs.iconId = id
                            currentIconId = id
                            val pm = context.packageManager
                            AppIcons.forEach { option ->
                                val state = if (option.id == id) {
                                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                } else {
                                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                                }
                                pm.setComponentEnabledSetting(
                                    ComponentName(context, option.aliasClass),
                                    state,
                                    PackageManager.DONT_KILL_APP
                                )
                            }
                            scope.launch {
                                snackbarHostState.showSnackbar("Значок обновлён")
                            }
                        },
                        onPickCustomBg = {
                            pickPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearCustomBg = {
                            runCatching { File(context.filesDir, "custom_bg.jpg").delete() }
                            prefs.customBgPath = ""
                            customBgPath = ""
                        },
                        onSelectTextColor = { hex ->
                            prefs.customTextColorHex = hex
                            customTextColorHex = hex
                        },
                        onSelectAutoSync = { mins ->
                            prefs.autoSyncMinutes = mins
                            autoSyncMinutes = mins
                        },
                        onCheckUpdates = {
                            scope.launch {
                                updateStatus = "Проверяю обновления..."
                                availableRelease = null
                                AppUpdater.checkForUpdate()
                                    .onSuccess { res ->
                                        when (res) {
                                            is UpdateCheckResult.Available -> {
                                                availableRelease = res.release
                                                updateStatus = "Доступна новая версия: ${res.release.tagName}"
                                            }
                                            is UpdateCheckResult.UpToDate -> {
                                                updateStatus = "Установлена последняя версия (${res.currentTag})"
                                            }
                                            is UpdateCheckResult.Unavailable -> {
                                                updateStatus = res.reason
                                            }
                                        }
                                    }
                                    .onFailure { err ->
                                        updateStatus = "Ошибка проверки: ${err.message}"
                                    }
                            }
                        },
                        onInstallUpdate = { rel ->
                            scope.launch {
                                downloadProgress = 0f
                                updateStatus = "Скачивание ${rel.tagName}..."
                                AppUpdater.downloadAndInstall(context, rel.apkUrl) { p ->
                                    downloadProgress = p
                                }
                                    .onSuccess {
                                        downloadProgress = null
                                        updateStatus = "Запущен установщик APK"
                                    }
                                    .onFailure { err ->
                                        downloadProgress = null
                                        updateStatus = "Ошибка загрузки: ${err.message}"
                                    }
                            }
                        },
                        onOpenKiasuo = { showKiasuoBrowser = true },
                        onClearGrades = {
                            scope.launch {
                                dao.clearAll()
                                prefs.lastSyncTime = 0L
                                prefs.lastSyncStatus = "Данные очищены"
                                prefs.isDemoData = false
                                lastSyncTime = 0L
                                lastSyncStatus = prefs.lastSyncStatus
                                isDemoData = false
                                snackbarHostState.showSnackbar("Локальные данные удалены")
                            }
                        },
                        onResetBrowserSession = {
                            CookieManager.getInstance().removeAllCookies(null)
                            CookieManager.getInstance().flush()
                            prefs.hasActiveSession = false
                            hasActiveSession = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Сессия браузера сброшена")
                            }
                        }
                    )
                }
            }
        }
    }
}
