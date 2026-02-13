package com.adapocalipsis.freeshowpresenter.api

import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

class FreeShowApiClient(private val serverIp: String) {

    companion object {
        private val sharedClient = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .writeTimeout(2, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(5, 30, TimeUnit.SECONDS))
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val baseUrl get() = "http://$serverIp:5505"

    fun nextSlide(callback: (Boolean) -> Unit = {}) {
        fireAndForget("""{"action": "next_slide"}""")
    }

    fun previousSlide(callback: (Boolean) -> Unit = {}) {
        fireAndForget("""{"action": "previous_slide"}""")
    }

    fun clearDrawing() {
        fireAndForget("""{"action": "clear_drawing"}""")
    }

    fun testConnection(callback: (Boolean) -> Unit) {
        post("""{"action": "get_output"}""", callback)
    }

    private fun fireAndForget(json: String) {
        val body = json.toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(baseUrl)
            .post(body)
            .build()

        sharedClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                response.close()
            }
        })
    }

    private fun post(json: String, callback: (Boolean) -> Unit) {
        val body = json.toRequestBody(jsonMediaType)
        val request = Request.Builder()
            .url(baseUrl)
            .post(body)
            .build()

        sharedClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback(false)
            }

            override fun onResponse(call: Call, response: Response) {
                callback(response.isSuccessful)
                response.close()
            }
        })
    }
}
