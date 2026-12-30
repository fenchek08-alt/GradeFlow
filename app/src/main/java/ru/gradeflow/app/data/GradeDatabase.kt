package ru.gradeflow.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GradeEntity::class,
        SubjectSummaryEntity::class,
        QuarterGradeEntity::class,
        HomeworkEntity::class
    ],
    version = 3,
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

    var themeId: String
        get() = prefs.getString(KEY_THEME_ID, "purple") ?: "purple"
        set(value) = prefs.edit().putString(KEY_THEME_ID, value).apply()

    /**
     * Auto-sync interval in minutes (0 = off, 5, 10, 15).
     */
    var autoSyncMinutes: Int
        get() = prefs.getInt(KEY_AUTO_SYNC_MINUTES, 10)
        set(value) = prefs.edit().putInt(KEY_AUTO_SYNC_MINUTES, value).apply()

    var hasActiveSession: Boolean
        get() = prefs.getBoolean(KEY_HAS_SESSION, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_SESSION, value).apply()

    var fontId: String
        get() = prefs.getString(KEY_FONT_ID, "default") ?: "default"
        set(value) = prefs.edit().putString(KEY_FONT_ID, value).apply()

    var iconId: String
        get() = prefs.getString(KEY_ICON_ID, "default") ?: "default"
        set(value) = prefs.edit().putString(KEY_ICON_ID, value).apply()

    var lastAppVersionCode: Int
        get() = prefs.getInt(KEY_LAST_APP_VERSION_CODE, 0)
        set(value) = prefs.edit().putInt(KEY_LAST_APP_VERSION_CODE, value).apply()

    var customBgPath: String
        get() = prefs.getString(KEY_CUSTOM_BG_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_BG_PATH, value).apply()

    var customTextColorHex: Long
        get() = prefs.getLong(KEY_CUSTOM_TEXT_COLOR, 0L)
        set(value) = prefs.edit().putLong(KEY_CUSTOM_TEXT_COLOR, value).apply()

    companion object {
        private const val KEY_LAST_SYNC_TIME = "last_sync_time"
        private const val KEY_LAST_SYNC_STATUS = "last_sync_status"
        private const val KEY_IS_DEMO = "is_demo"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_AUTO_SYNC_MINUTES = "auto_sync_minutes"
        private const val KEY_HAS_SESSION = "has_session"
        private const val KEY_FONT_ID = "font_id"
        private const val KEY_ICON_ID = "icon_id"
        private const val KEY_LAST_APP_VERSION_CODE = "last_app_version_code"
        private const val KEY_CUSTOM_BG_PATH = "custom_bg_path"
        private const val KEY_CUSTOM_TEXT_COLOR = "custom_text_color"
    }
}
