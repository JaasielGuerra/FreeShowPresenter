package com.adapocalipsis.freeshowpresenter.screens

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.adapocalipsis.freeshowpresenter.api.FreeShowSocketClient

@Composable
fun DrawOverlay(socketClient: FreeShowSocketClient, color: String) {
    var size = IntSize.Zero

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(socketClient, color) {
                detectDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0 && size.height > 0) {
                            val x = (offset.x / size.width).coerceIn(0f, 1f)
                            val y = (offset.y / size.height).coerceIn(0f, 1f)
                            socketClient.sendPaintCoordinate(x, y, color)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            val x = (change.position.x / size.width).coerceIn(0f, 1f)
                            val y = (change.position.y / size.height).coerceIn(0f, 1f)
                            socketClient.sendPaintCoordinate(x, y, color)
                        }
                    },
                    onDragEnd = {
                        socketClient.sendStrokeEnd()
                    },
                    onDragCancel = {
                        socketClient.sendStrokeEnd()
                    }
                )
            }
    )
}
