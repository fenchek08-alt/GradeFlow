package ru.gradeflow.app

import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import ru.gradeflow.app.data.GradeDatabase
import ru.gradeflow.app.data.GradeEntity
import ru.gradeflow.app.data.QuarterGradeEntity
import ru.gradeflow.app.data.SubjectSummaryEntity
import ru.gradeflow.app.data.SyncPreferences
import ru.gradeflow.app.sync.GradeSyncScheduler
import ru.gradeflow.app.ui.Bg
import ru.gradeflow.app.ui.GradeFlowTheme
import ru.gradeflow.app.ui.GradesTab
import ru.gradeflow.app.ui.HomeTab
import ru.gradeflow.app.ui.KiasuoWebViewScreen
import ru.gradeflow.app.ui.SettingsTab
import ru.gradeflow.app.ui.StatsTab
import ru.gradeflow.app.ui.SurfaceCard

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GradeSyncScheduler.schedule(this)
        setContent {
            GradeFlowTheme {
                GradeFlowRoot()
            }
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

    var selectedTab by remember { mutableIntStateOf(0) }
    var showKiasuoBrowser by remember { mutableStateOf(false) }
    var lastSyncTime by remember { mutableLongStateOf(prefs.lastSyncTime) }
    var lastSyncStatus by remember { mutableStateOf(prefs.lastSyncStatus) }
    var isDemoData by remember { mutableStateOf(prefs.isDemoData) }

    if (showKiasuoBrowser) {
        KiasuoWebViewScreen(
            onClose = { showKiasuoBrowser = false },
            onDataExtracted = { parsed ->
                scope.launch {
                    if (parsed.pageType == "quarter") {
                        dao.replaceQuarterGrades(parsed.quarterGrades)
                    } else {
                        dao.replaceCurrentGrades(parsed.grades, parsed.summaries)
                        if (parsed.quarterGrades.isNotEmpty()) {
                            dao.replaceQuarterGrades(parsed.quarterGrades)
                        }
                    }
                    val now = System.currentTimeMillis()
                    prefs.lastSyncTime = now
                    prefs.lastSyncStatus = "Синхронизировано с КИАСУО"
                    prefs.isDemoData = false
                    lastSyncTime = now
                    lastSyncStatus = prefs.lastSyncStatus
                    isDemoData = false
                }
            }
        )
        return
    }

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = SurfaceCard) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Главная") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    label = { Text("Оценки") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text("Статистика") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Настройки") }
                )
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
                            dao.replaceCurrentGrades(demoGrades, demoSummaries)
                            dao.replaceQuarterGrades(demoQuarters)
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
                2 -> StatsTab(
                    grades = grades,
                    summaries = summaries
                )
                else -> SettingsTab(
                    lastSyncTime = lastSyncTime,
                    lastSyncStatus = lastSyncStatus,
                    isDemoData = isDemoData,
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
                            snackbarHostState.showSnackbar("Локальные оценки удалены")
                        }
                    },
                    onResetBrowserSession = {
                        CookieManager.getInstance().removeAllCookies(null)
                        CookieManager.getInstance().flush()
                        scope.launch {
                            snackbarHostState.showSnackbar("Сессия браузера сброшена")
                        }
                    }
                )
            }
        }
    }
}
