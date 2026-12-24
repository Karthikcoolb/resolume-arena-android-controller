package com.resolume.controller.data.network

import com.resolume.controller.data.model.ConnectionState
import com.resolume.controller.data.model.HostProfile
import com.resolume.controller.data.model.ResolumeComposition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.util.concurrent.TimeUnit

class ResolumeApiClient {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val emptyBody = "".toRequestBody(null)

    @Volatile
    private var activeWebSocket: WebSocket? = null

    suspend fun fetchComposition(profile: HostProfile): Result<ResolumeComposition> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = requestBuilder(profile, "${profile.baseHttpUrl()}/composition")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("HTTP ${resp.code}: ${resp.message}")
                    }
                    val body = resp.body?.string() ?: throw IOException("Empty response body")
                    ResolumeJsonParser.parseComposition(body)
                }
            }
        }

    suspend fun connectClip(profile: HostProfile, clipId: Long): Result<Unit> =
        postEmpty(profile, "${profile.baseHttpUrl()}/composition/clips/by-id/$clipId/connect")

    suspend fun connectColumn(profile: HostProfile, columnId: Long): Result<Unit> =
        postEmpty(profile, "${profile.baseHttpUrl()}/composition/columns/by-id/$columnId/connect")

    suspend fun clearLayer(profile: HostProfile, layerId: Long): Result<Unit> =
        postEmpty(profile, "${profile.baseHttpUrl()}/composition/layers/by-id/$layerId/clear")

    suspend fun disconnectAll(profile: HostProfile): Result<Unit> =
        postEmpty(profile, "${profile.baseHttpUrl()}/composition/disconnect-all")

    suspend fun setNumberParameter(profile: HostProfile, paramId: Long, value: Double): Result<Unit> {
        val ws = activeWebSocket
        if (ws != null) {
            val payload = buildJsonObject {
                put("action", "set")
                put("parameter", "/parameter/by-id/$paramId")
                put("value", value)
            }.toString()
            if (ws.send(payload)) {
                return Result.success(Unit)
            }
        }
        return putJson(
            profile,
            "${profile.baseHttpUrl()}/parameter/by-id/$paramId",
            buildJsonObject { put("value", value) }.toString()
        )
    }

    suspend fun setBoolParameter(profile: HostProfile, paramId: Long, value: Boolean): Result<Unit> {
        val ws = activeWebSocket
        if (ws != null) {
            val payload = buildJsonObject {
                put("action", "set")
                put("parameter", "/parameter/by-id/$paramId")
                put("value", value)
            }.toString()
            if (ws.send(payload)) {
                return Result.success(Unit)
            }
        }
        return putJson(
            profile,
            "${profile.baseHttpUrl()}/parameter/by-id/$paramId",
            buildJsonObject { put("value", value) }.toString()
        )
    }

    fun connectWebSocket(
        profile: HostProfile,
        onEvent: (ResolumeJsonParser.WsEvent) -> Unit,
        onStateChanged: (ConnectionState, String?) -> Unit
    ) {
        disconnectWebSocket()
        onStateChanged(ConnectionState.CONNECTING, null)

        val request = requestBuilder(profile, profile.webSocketUrl()).build()
        activeWebSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onStateChanged(ConnectionState.CONNECTED, null)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val event = ResolumeJsonParser.parseWebSocketMessage(text)
                if (event !is ResolumeJsonParser.WsEvent.Unknown) {
                    onEvent(event)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                if (activeWebSocket === webSocket) {
                    activeWebSocket = null
                }
                onStateChanged(ConnectionState.DISCONNECTED, reason.ifBlank { null })
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (activeWebSocket === webSocket) {
                    activeWebSocket = null
                }
                onStateChanged(ConnectionState.ERROR, t.localizedMessage ?: "WebSocket connection failed")
            }
        })
    }

    fun disconnectWebSocket() {
        activeWebSocket?.close(1000, "User disconnected")
        activeWebSocket = null
    }

    private suspend fun postEmpty(profile: HostProfile, url: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = requestBuilder(profile, url).post(emptyBody).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("HTTP ${resp.code}: ${resp.message}")
                    }
                }
            }
        }

    private suspend fun putJson(profile: HostProfile, url: String, jsonBody: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = jsonBody.toRequestBody(jsonMediaType)
                val req = requestBuilder(profile, url).put(body).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("HTTP ${resp.code}: ${resp.message}")
                    }
                }
            }
        }

    private fun requestBuilder(profile: HostProfile, url: String): Request.Builder {
        val builder = Request.Builder().url(url)
        if (profile.authToken.isNotBlank()) {
            builder.header("Authorization", "Bearer ${profile.authToken.trim()}")
        }
        return builder
    }
}
