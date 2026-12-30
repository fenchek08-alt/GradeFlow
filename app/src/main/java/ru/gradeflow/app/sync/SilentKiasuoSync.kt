package ru.gradeflow.app.sync

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs a temporary, invisible 1dp WebView to silently refresh grades from KIASUO
 * using existing CookieManager cookies. Destroys itself immediately when done.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SilentKiasuoSyncRunner(
    isRunning: Boolean,
    onSuccess: (ParsedKiasuoData) -> Unit,
    onSessionExpired: () -> Unit,
    onFinished: () -> Unit
) {
    if (!isRunning) return

    val scope = rememberCoroutineScope()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var completed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                removeAllViews()
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = Modifier
            .size(1.dp)
            .alpha(0f),
        factory = { context ->
            WebView(context).apply {
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                cm.setAcceptThirdPartyCookies(this, true)

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (completed || url == null) return
                        if (url.contains("gosuslugi.ru", ignoreCase = true) ||
                            url.contains("esia", ignoreCase = true)
                        ) {
                            completed = true
                            onSessionExpired()
                            onFinished()
                            return
                        }
                        if (url.contains("pwa.kiasuo.ru", ignoreCase = true)) {
                            view?.postDelayed({
                                if (completed) return@postDelayed
                                view.evaluateJavascript(KiasuoParser.EXTRACTION_JS) { raw ->
                                    scope.launch {
                                        val parsed = withContext(Dispatchers.Default) {
                                            KiasuoParser.parseWebViewResult(raw ?: "")
                                        }
                                        if (!completed) {
                                            completed = true
                                            if (parsed != null) {
                                                onSuccess(parsed)
                                            }
                                            onFinished()
                                        }
                                    }
                                }
                            }, 2000)
                        }
                    }
                }

                loadUrl("https://pwa.kiasuo.ru/")
                webViewRef = this
            }
        }
    )
}
