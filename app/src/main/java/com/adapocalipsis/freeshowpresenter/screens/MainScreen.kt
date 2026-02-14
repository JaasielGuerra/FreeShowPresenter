package com.adapocalipsis.freeshowpresenter.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.adapocalipsis.freeshowpresenter.api.FreeShowApiClient
import com.adapocalipsis.freeshowpresenter.api.FreeShowSocketClient

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MainScreen(
    serverIp: String,
    onSettingsClick: () -> Unit
) {
    val apiClient = remember(serverIp) { FreeShowApiClient(serverIp) }
    val socketClient = remember(serverIp) { FreeShowSocketClient(serverIp) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isDrawMode by remember { mutableStateOf(false) }
    var paintColor by remember { mutableStateOf("#ff0000") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val context = LocalContext.current
    val activity = context as? Activity

    DisposableEffect(isFullscreen) {
        val window = activity?.window ?: return@DisposableEffect onDispose {}
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullscreen) {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(isDrawMode) {
        if (isDrawMode) {
            socketClient.connect()
        } else {
            socketClient.disconnect()
        }
        onDispose {
            socketClient.disconnect()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        webViewClient = WebViewClient()
                        settings.javaScriptEnabled = true
                        settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        settings.domStorageEnabled = true
                        settings.builtInZoomControls = false
                        settings.displayZoomControls = false
                        settings.setSupportZoom(false)
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        loadUrl("http://$serverIp:5513")
                        webViewRef = this
                    }
                }
            )

            if (isDrawMode) {
                DrawOverlay(socketClient = socketClient, color = paintColor)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { apiClient.previousSlide { } },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(18.dp)
                )
                Text("Anterior", fontSize = 14.sp)
            }
            Button(
                onClick = { apiClient.nextSlide { } },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Text("Siguiente", fontSize = 14.sp)
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(18.dp)
                )
            }
            IconButton(
                onClick = { isDrawMode = !isDrawMode },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (isDrawMode) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Draw, contentDescription = "Modo dibujo")
            }
            if (isDrawMode) {
                // TODO: Habilitar cuando FreeShow soporte color desde el controller
                // Actualmente el color está hardcodeado a #ffffff en controllerTalk.ts
                // val colors = listOf(
                //     "#ff0000" to Color.Red,
                //     "#ffffff" to Color.White,
                //     "#000000" to Color.Black
                // )
                // colors.forEach { (hex, color) ->
                //     val isSelected = paintColor == hex
                //     Box(
                //         modifier = Modifier
                //             .size(32.dp)
                //             .clip(CircleShape)
                //             .background(color)
                //             .border(
                //                 width = if (isSelected) 3.dp else 1.dp,
                //                 color = if (isSelected) MaterialTheme.colorScheme.primary
                //                 else Color.Gray,
                //                 shape = CircleShape
                //             )
                //             .clickable { paintColor = hex }
                //     )
                // }
                IconButton(
                    onClick = { apiClient.clearDrawing() },
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Borrar dibujo")
                }
            }
            IconButton(
                onClick = { webViewRef?.reload() },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refrescar")
            }
            IconButton(
                onClick = { isFullscreen = !isFullscreen },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = "Pantalla completa"
                )
            }
            IconButton(
                onClick = onSettingsClick,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Configuracion")
            }
        }
    }
}
