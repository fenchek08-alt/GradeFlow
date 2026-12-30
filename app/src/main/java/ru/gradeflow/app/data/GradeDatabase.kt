package ru.gradeflow.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GradeEntity::class,
        SubjectSummaryEntity::class,
        QuarterGradeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GradeDatabase : RoomDatabase() {
    abstract fun gradeDao(): GradeDao

    companion object {
        @Volatile
        private var INSTANCE: GradeDatabase? = null

        fun getInstance(context: Context): GradeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GradeDatabase::class.java,
                    "gradeflow.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class SyncPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "gradeflow_sync_prefs",
        Context.MODE_PRIVATE
    )

    var lastSyncTime: Long
        get() = prefs.getLong(KEY_LAST_SYNC_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC_TIME, value).apply()

    var lastSyncStatus: String
        get() = prefs.getString(KEY_LAST_SYNC_STATUS, "Дневник ещё не подключён")
            ?: "Дневник ещё не подключён"
        set(value) = prefs.edit().putString(KEY_LAST_SYNC_STATUS, value).apply()

    var isDemoData: Boolean
        get() = prefs.getBoolean(KEY_IS_DEMO, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_DEMO, value).apply()

    companion object {
        private const val KEY_LAST_SYNC_TIME = "last_sync_time"
        private const val KEY_LAST_SYNC_STATUS = "last_sync_status"
        private const val KEY_IS_DEMO = "is_demo"
    }
}
