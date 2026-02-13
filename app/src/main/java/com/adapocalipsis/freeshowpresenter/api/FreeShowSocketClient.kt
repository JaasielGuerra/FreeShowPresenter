package com.adapocalipsis.freeshowpresenter.api

import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject

class FreeShowSocketClient(private val serverIp: String) {

    private var socket: Socket? = null

    fun connect() {
        if (socket?.connected() == true) return
        val opts = IO.Options().apply {
            reconnection = true
            forceNew = true
        }
        socket = IO.socket("http://$serverIp:5512", opts).apply {
            connect()
        }
    }

    fun disconnect() {
        socket?.disconnect()
        socket = null
    }

    fun sendPaintCoordinate(x: Float, y: Float, color: String = "#ff0000") {
        val data = JSONObject().apply {
            put("channel", "FOCUS")
            put("data", JSONObject().apply {
                put("offset", JSONObject().apply {
                    put("x", x.toDouble())
                    put("y", y.toDouble())
                })
                put("tool", "paint")
                put("color", color)
            })
        }
        socket?.emit("CONTROLLER", data)
    }

    fun sendStrokeEnd() {
        val data = JSONObject().apply {
            put("channel", "FOCUS")
            put("data", JSONObject().apply {
                put("offset", JSONObject.NULL)
            })
        }
        socket?.emit("CONTROLLER", data)
    }

}
