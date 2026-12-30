package ru.gradeflow.app.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import ru.gradeflow.app.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val isNewer: Boolean
)

sealed class UpdateCheckResult {
    data class Available(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentTag: String) : UpdateCheckResult()
    data class Unavailable(val reason: String) : UpdateCheckResult()
}

object AppUpdater {
    private const val REPO = "fenchek08-alt/GradeFlow"

    suspend fun checkForUpdate(): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://api.github.com/repos/$REPO/releases?per_page=1").openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "GradeFlow-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            if (code == 404) {
                return@runCatching UpdateCheckResult.Unavailable(
                    "Репозиторий приватный или релизы ещё не опубликованы. Сделай репозиторий публичным на GitHub, чтобы скачивать обновления в приложении."
                )
            }
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API HTTP $code")
            }

            val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
            val array = JSONArray(jsonStr)
            if (array.length() == 0) {
                return@runCatching UpdateCheckResult.Unavailable("Релизы пока не опубликованы на GitHub.")
            }

            val release = array.getJSONObject(0)
            val tagName = release.optString("tag_name", "")
            val title = release.optString("name", tagName).ifBlank { tagName }
            val notes = release.optString("body", "")
            val assets = release.optJSONArray("assets") ?: JSONArray()

            var apkUrl = ""
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }

            if (apkUrl.isBlank()) {
                return@runCatching UpdateCheckResult.Unavailable("В последнем релизе ($tagName) нет APK-файла.")
            }

            val isNewer = isRemoteVersionNewer(tagName, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
            if (isNewer) {
                UpdateCheckResult.Available(
                    ReleaseInfo(
                        tagName = tagName,
                        title = title,
                        notes = notes,
                        apkUrl = apkUrl,
                        apkSizeBytes = apkSize,
                        isNewer = true
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(tagName)
            }
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "GradeFlow-update.apk")
            if (outFile.exists()) outFile.delete()

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "GradeFlow-Android/${BuildConfig.VERSION_NAME}")
            }

            val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }

            withContext(Dispatchers.Main) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    private fun isRemoteVersionNewer(
        remoteTag: String,
        localVersionName: String,
        localVersionCode: Int
    ): Boolean {
        val cleanRemote = remoteTag.trim().removePrefix("v").removePrefix("V")
        if (cleanRemote.startsWith("build-")) {
            val remoteBuild = cleanRemote.removePrefix("build-").toIntOrNull() ?: return false
            return remoteBuild > localVersionCode
        }
        val remoteParts = cleanRemote.split(".").mapNotNull { it.toIntOrNull() }
        val localParts = localVersionName.trim().split(".").mapNotNull { it.toIntOrNull() }
        if (remoteParts.isEmpty() || localParts.isEmpty()) {
            return cleanRemote != localVersionName && cleanRemote.isNotBlank()
        }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
