package ru.gradeflow.app.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ru.gradeflow.app.data.SyncPreferences
import java.util.concurrent.TimeUnit

object GradeSyncScheduler {
    private const val WORK_NAME = "gradeflow_kiasuo_sync"

    fun schedule(context: Context) {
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
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // KIASUO requires ESIA (Gosuslugi) authentication in an interactive WebView session.
        // Background worker preserves local Room data and updates check status if needed.
        val prefs = SyncPreferences(applicationContext)
        if (prefs.lastSyncTime == 0L) {
            prefs.lastSyncStatus = "Ожидается вход через КИАСУО"
        }
        return Result.success()
    }
}
