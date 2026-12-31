package ru.gradeflow.app.ui

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.gradeflow.app.sync.KiasuoParser
import ru.gradeflow.app.sync.ParsedKiasuoData

private const val KIASUO_PWA_URL = "https://pwa.kiasuo.ru/"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun KiasuoWebViewScreen(
    initialUrl: String = KIASUO_PWA_URL,
    onClose: () -> Unit,
    onDataExtracted: (ParsedKiasuoData) -> Unit
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var progress by remember { mutableStateOf(0) }
    var statusBanner by remember { mutableStateOf("Войди через Госуслуги и открой «Успеваемость»") }
    var isExtracting by remember { mutableStateOf(false) }
    var lastRawDiag by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    fun triggerExtraction(wv: WebView?, isAuto: Boolean) {
        if (wv == null) return
        val url = wv.url.orEmpty()
        if (!url.contains("kiasuo.ru", ignoreCase = true) || url.contains("esia", ignoreCase = true)) {
            if (!isAuto) {
                statusBanner = "Сначала заверши вход на сайте КИАСУО"
            }
            return
        }
        isExtracting = true
        wv.evaluateJavascript(KiasuoParser.EXTRACTION_JS) { result ->
            scope.launch {
                val rawStr = result ?: ""
                lastRawDiag = "URL: $url\nRAW_LEN: ${rawStr.length}\nSNIP: ${rawStr.take(1500)}"
                val parsed = withContext(Dispatchers.Default) {
                    KiasuoParser.parseWebViewResult(rawStr)
                }
                isExtracting = false
                if (parsed != null) {
                    onDataExtracted(parsed)
                    statusBanner = "Сохранено (${parsed.pageType}): оценок ${parsed.grades.size}, четв. ${parsed.quarterGrades.size}, ДЗ ${parsed.homework.size}. Нажми сюда чтобы скопировать отчёт."
                } else if (!isAuto) {
                    statusBanner = "Не найдено (len=${rawStr.length}, ${url.take(40)}). Нажми сюда чтобы скопировать отчёт."
                }
            }
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    Scaffold(
        containerColor = palette.bgTop,
        topBar = {
            Surface(color = palette.surfaceCard) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = {
                                val wv = webViewRef
                                if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
                            }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = palette.textPrimary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Дневник КИАСУО",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    currentUrl,
                                    color = palette.textMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { webViewRef?.reload() }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Обновить", tint = palette.textPrimary)
                            }
                            Button(
                                onClick = { triggerExtraction(webViewRef, isAuto = false) },
                                enabled = !isExtracting,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Сохранить", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(onClick = onClose) {
                                Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = palette.textMuted)
                            }
                        }
                    }

                    if (progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth().height(2.dp),
                            color = palette.accent,
                            trackColor = palette.surfaceElevated
                        )
                    }

                    Surface(
                        color = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (lastRawDiag.isNotBlank()) {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("GradeFlow Diag", lastRawDiag))
                                    statusBanner = "Отчёт скопирован в буфер — вставь его в чат!"
                                }
                            }
                    ) {
                        Text(
                            text = statusBanner,
                            color = palette.accent,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    ) { padding ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            factory = { context ->
                WebView(context).apply {
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            return !(url.startsWith("https://") || url.startsWith("http://"))
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) {
                                currentUrl = url
                                statusBanner = when {
                                    url.contains("gosuslugi.ru", ignoreCase = true) ->
                                        "Авторизация через Госуслуги..."
                                    url.contains("kiasuo.ru", ignoreCase = true) ->
                                        "Загрузка КИАСУО..."
                                    else -> "Переход: $url"
                                }
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) currentUrl = url
                            CookieManager.getInstance().flush()
                            if (url != null && url.contains("pwa.kiasuo.ru", ignoreCase = true)) {
                                statusBanner = "Страница загружена. Если видны оценки — нажми «Сохранить»."
                                view?.postDelayed({
                                    triggerExtraction(view, isAuto = true)
                                }, 1400)
                            }
                        }
                    }

                    setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                        runCatching {
                            val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                            val request = DownloadManager.Request(Uri.parse(url)).apply {
                                setMimeType(mimetype)
                                val cookie = CookieManager.getInstance().getCookie(url)
                                if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
                                addRequestHeader("User-Agent", userAgent)
                                setTitle(fileName)
                                setDescription("Загрузка файла из КИАСУО")
                                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                            }
                            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                            dm.enqueue(request)
                            statusBanner = "Скачивание файла: $fileName"
                        }.onFailure {
                            statusBanner = "Не удалось скачать файл"
                        }
                    }

                    loadUrl(initialUrl)
                    webViewRef = this
                }
            }
        )
    }
}
