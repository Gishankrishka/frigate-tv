package com.frigate.tv.ui.main

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.SslErrorHandler
import android.net.http.SslError
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.frigate.tv.R
import com.frigate.tv.ui.theme.FrigateTVTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh

class MainActivity : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private var serverUrl: String = ""
    var webView: WebView? = null
    var showTopBar = true
    val handler = Handler(Looper.getMainLooper())
    val hideRunnable = Runnable { showTopBar = false }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        prefs = getSharedPreferences("frigate_tv_prefs", Context.MODE_PRIVATE)
        serverUrl = prefs.getString("server_url", "") ?: ""

        if (serverUrl.isBlank()) {
            showUrlDialog()
        } else {
            setContent { MainScreen(serverUrl = serverUrl, activity = this) }
        }
    }

    private fun showUrlDialog() {
        setContent {
            FrigateTVTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UrlDialog(onUrlSaved = { url ->
                        serverUrl = url
                        prefs.edit().putString("server_url", url).apply()
                        setContent { MainScreen(serverUrl = serverUrl, activity = this@MainActivity) }
                    })
                }
            }
        }
    }

    fun showSettingsDialog() {
        setContent {
            FrigateTVTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UrlDialog(onUrlSaved = { url ->
                        serverUrl = url
                        prefs.edit().putString("server_url", url).apply()
                        setContent { MainScreen(serverUrl = serverUrl, activity = this@MainActivity) }
                    }, currentUrl = serverUrl)
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val wv = webView
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (!showTopBar) {
                    showTopBar = true
                    resetHideTimer()
                }
                // Let WebView handle it too
                false
            }
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
                resetHideTimer()
                // Let WebView handle navigation
                false
            }
            KeyEvent.KEYCODE_BACK -> {
                if (wv?.canGoBack() == true) {
                    wv?.goBack()
                    resetHideTimer()
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }
            KeyEvent.KEYCODE_MENU -> {
                showSettingsDialog()
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    fun resetHideTimer() {
        if (showTopBar) {
            handler.removeCallbacks(hideRunnable)
            handler.postDelayed(hideRunnable, 3000)
        }
    }

    override fun onPause() {
        super.onPause()
        webView?.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onDestroy() {
        webView?.destroy()
        handler.removeCallbacks(hideRunnable)
        super.onDestroy()
    }
}

@Composable
fun UrlDialog(onUrlSaved: (String) -> Unit, currentUrl: String = "") {
    var url by remember { mutableStateOf(currentUrl.ifBlank { "https://" }) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.width(800.dp),
            elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(48.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (currentUrl.isBlank()) "FrigateTV Setup" else "Change Server URL",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enter your Frigate server URL (e.g., https://192.168.1.69:8971)",
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Server URL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                )
                Button(
                    onClick = { onUrlSaved(url.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = url.startsWith("http")
                ) {
                    Text(text = if (currentUrl.isBlank()) "Connect" else "Save", fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
fun MainScreen(serverUrl: String, activity: MainActivity) {
    val context = LocalContext.current
    val webView = remember { createWebView(context, serverUrl) }
    activity.webView = webView

    // Handle lifecycle via Compose DisposableEffect
    val lifecycleOwner = LocalContext.current as LifecycleOwner
    DisposableEffect(lifecycleOwner.lifecycle) {
        val observer = object : DefaultLifecycleObserver {
            override fun onPause(owner: LifecycleOwner) {
                webView.onPause()
            }
            override fun onResume(owner: LifecycleOwner) {
                webView.onResume()
            }
            override fun onDestroy(owner: LifecycleOwner) {
                webView.destroy()
                activity.handler.removeCallbacks(activity.hideRunnable)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Observe showTopBar state
    val showTopBar by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        // WebView
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize(),
            update = { /* WebView manages itself */ }
        )

        // Auto-hiding Top App Bar
        if (activity.showTopBar) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
            ) {
                TopAppBar(
                    modifier = Modifier.fillMaxSize(),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f)
                    ),
                    title = { Text("FrigateTV", fontSize = 20.sp) },
                    actions = {
                        IconButton(onClick = { webView.reload(); activity.resetHideTimer() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload")
                        }
                        IconButton(onClick = { activity.showSettingsDialog(); activity.resetHideTimer() }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createWebView(context: Context, serverUrl: String): WebView {
    val fullUrl = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
    Log.d("FrigateTV", "Creating WebView with URL: $fullUrl")
    return WebView(context).apply {
        layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.userAgentString = "Mozilla/5.0 (TV; FrigateTV) AppleWebKit/537.36"
        settings.setSupportZoom(true)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.javaScriptCanOpenWindowsAutomatically = true
        settings.mediaPlaybackRequiresUserGesture = false

        // Performance settings to prevent freezing
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH)

        // Enable viewport for better TV rendering
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
            settings.setLayoutAlgorithm(WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING)
        }

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().acceptThirdPartyCookies(this)

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                view.loadUrl(request.url.toString())
                return true
            }

            override fun onReceivedError(view: WebView, request: android.webkit.WebResourceRequest, error: android.webkit.WebResourceError) {
                // Only show error page for main frame errors, not sub-resources
                if (request.isForMainFrame) {
                    Log.e("FrigateTV", "WebView main frame error: ${error.description} (${error.errorCode})")
                    // Don't show error page - let the page handle it or retry
                    // The SSL handler proceeds automatically, so most errors are transient
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                Log.w("FrigateTV", "SSL Error: ${error.primaryError} - proceeding anyway for local network")
                handler.proceed()
            }

            override fun onReceivedHttpError(view: WebView, request: android.webkit.WebResourceRequest, errorResponse: android.webkit.WebResourceResponse) {
                if (request.isForMainFrame) {
                    Log.e("FrigateTV", "HTTP Error: ${errorResponse.statusCode} ${errorResponse.reasonPhrase}")
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                Log.d("FrigateTV", "Page finished loading: $url")
                super.onPageFinished(view, url)
            }
        }

        webChromeClient = WebChromeClient()

        loadUrl(fullUrl)
    }
}