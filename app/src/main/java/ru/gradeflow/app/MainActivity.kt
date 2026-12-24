package ru.gradeflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.*
import java.util.concurrent.TimeUnit

private val Bg = Color(0xFF121116)
private val Surface = Color(0xFF211E27)
private val Surface2 = Color(0xFF2C2734)
private val Purple = Color(0xFFD0BCFF)
private val Muted = Color(0xFFBDB6C8)

data class Grade(val subject: String, val date: String, val mark: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        GradeSyncScheduler.schedule(this)
        setContent { GradeFlowApp() }
    }
}

@Composable
fun GradeFlowApp() {
    var selectedTab by remember { mutableStateOf(0) }
    val demoGrades = listOf(
        Grade("Биология", "23 декабря", "У"),
        Grade("География", "10 декабря", "3"),
        Grade("Алгебра", "15 декабря", "5"),
        Grade("Физика", "12 декабря", "4"),
        Grade("Русский язык", "11 декабря", "5")
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            onPrimary = Color(0xFF33234B),
            background = Bg,
            surface = Surface,
            onSurface = Color(0xFFF4EFFA),
            secondary = Purple
        )
    ) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Surface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Главная") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.MenuBook, null) },
                        label = { Text("Оценки") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.BarChart, null) },
                        label = { Text("Статистика") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Settings, null) },
                        label = { Text("Настройки") }
                    )
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("GradeFlow", color = Purple, fontSize = 14.sp)
                            Text(
                                when (selectedTab) {
                                    0 -> "Добрый день"
                                    1 -> "Мои оценки"
                                    2 -> "Статистика"
                                    else -> "Настройки"
                                },
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(Icons.Default.School, null, tint = Purple, modifier = Modifier.size(30.dp))
                    }
                }
                if (selectedTab == 0 || selectedTab == 2) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Surface2),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(22.dp)) {
                                Text("СРЕДНИЙ БАЛЛ", color = Muted, fontSize = 12.sp)
                                Text("—", color = Purple, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                                Text("Появится после подключения дневника", color = Muted)
                            }
                        }
                    }
                }
                if (selectedTab == 0 || selectedTab == 1) {
                    item { Text("Последние отметки", fontSize = 20.sp, fontWeight = FontWeight.SemiBold) }
                    items(demoGrades) { grade ->
                        GradeRow(grade)
                    }
                    item {
                        Text(
                            "Это демонстрационные данные. Реальные оценки появятся после подключения официального способа синхронизации КИАСУО.",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }
                }
                if (selectedTab == 3) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Surface),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Синхронизация", fontWeight = FontWeight.SemiBold)
                                Text("Плановая проверка: каждые 15 минут", color = Muted)
                                Text("Статус: источник данных ещё не подключён", color = Purple)
                                Text("Пароль от Госуслуг приложение не запрашивает.", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeRow(grade: Grade) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(grade.subject, fontWeight = FontWeight.Medium)
                Text(grade.date, color = Muted, fontSize = 12.sp)
            }
            Surface(color = Surface2, shape = RoundedCornerShape(14.dp)) {
                Text(grade.mark, color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
    }
}

/**
 * The scheduler is ready, but the KIASUO data adapter is intentionally not implemented yet.
 * Do not put ESIA/Gosuslugi passwords or session secrets into source code.
 */
object GradeSyncScheduler {
    private const val WORK_NAME = "gradeflow_kiasuo_sync"

    fun schedule(context: android.content.Context) {
        val request = PeriodicWorkRequestBuilder<GradeSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

class GradeSyncWorker(
    appContext: android.content.Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // TODO: connect only through an official/authorized KIASUO integration.
        // For now, keep existing local data untouched.
        return Result.success()
    }
}
