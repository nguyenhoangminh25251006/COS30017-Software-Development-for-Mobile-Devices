package com.example.pulsesense.data.sensor

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * Biến thể B của thí nghiệm: giữ một kết nối WebSocket, ESP32 tự đẩy dữ liệu
 * mỗi 200 ms. callbackFlow chuyển API callback của OkHttp thành Flow; khi
 * collector bị huỷ, awaitClose đóng socket.
 */
class WebSocketSensorSource(
    private val client: OkHttpClient,
    private val wsUrl: String,
) : SensorSource {

    override val transport = Transport.WEBSOCKET

    override fun stream(): Flow<SensorUpdate> = callbackFlow {
        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                SensorFrameParser.parse(text)?.let { trySend(SensorUpdate.Frame(it)) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend(SensorUpdate.Error(t.message ?: "WebSocket failure"))
                close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }
        }
        val socket = client.newWebSocket(Request.Builder().url(wsUrl).build(), listener)
        awaitClose { socket.close(1000, "client closed") }
    }
}
