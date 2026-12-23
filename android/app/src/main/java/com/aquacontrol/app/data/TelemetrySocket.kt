package com.aquacontrol.app.data

import com.aquacontrol.app.BuildConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * Live telemetry/alert stream over the backend WebSocket, exposed as a Flow.
 * Emits parsed [WsFrame]s. The consumer (ViewModel) reconnects by re-collecting.
 */
class TelemetrySocket(
    private val client: OkHttpClient = Network.okHttp,
    private val json: Json = Network.json,
    private val url: String = BuildConfig.WS_URL,
) {
    fun frames(): Flow<WsFrame> = callbackFlow {
        val request = Request.Builder().url(url).build()
        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { json.decodeFromString<WsFrame>(text) }
                    .onSuccess { trySend(it) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                close()
            }
        }
        val socket = client.newWebSocket(request, listener)
        awaitClose { socket.cancel() }
    }
}
