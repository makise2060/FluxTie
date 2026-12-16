package com.huanchengfly.tieba.post.im

import com.huanchengfly.tieba.post.api.models.protos.im.ImError
import com.huanchengfly.tieba.post.api.models.protos.im.ImUserInfo
import com.huanchengfly.tieba.post.api.models.protos.im.UpdateClientInfoResIdl
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.security.MessageDigest
import java.util.Base64
import kotlin.concurrent.thread

/**
 * 锁定 IM 握手与协议层关键回归点（#52）：
 * 1. OkHttp 5.x 会直接拒绝调用方在 Request.Builder 上设置的 Sec-WebSocket-Extensions；
 *    确认 ImConnection.buildOkHttpClient() 通过 NetworkInterceptor 正确注入 im_version=2.3 且握手成功。
 * 2. UpdateClientInfo 鉴权响应解析 userId / isUserAvailable / groupInfo。
 */
class ImConnectionTest {

    @Test
    fun `buildOkHttpClient injects im_version extension header without OkHttp ProtocolException`() = runBlocking {
        val capturedHeaders = mutableMapOf<String, String>()
        val server = ServerSocket(0)
        val port = server.localPort
        val serverThread = thread(isDaemon = true) {
            server.use { ss ->
                ss.accept().use { socket ->
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                    var line = reader.readLine()
                    while (!line.isNullOrEmpty()) {
                        val idx = line.indexOf(':')
                        if (idx > 0) {
                            capturedHeaders[line.substring(0, idx).trim().lowercase()] =
                                line.substring(idx + 1).trim()
                        }
                        line = reader.readLine()
                    }
                    val wsKey = capturedHeaders["sec-websocket-key"] ?: ""
                    val accept = Base64.getEncoder().encodeToString(
                        MessageDigest.getInstance("SHA-1")
                            .digest((wsKey + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").toByteArray())
                    )
                    val resp = buildString {
                        append("HTTP/1.1 101 Switching Protocols\r\n")
                        append("Upgrade: websocket\r\n")
                        append("Connection: Upgrade\r\n")
                        append("Sec-WebSocket-Accept: $accept\r\n")
                        append("Sec-WebSocket-Protocol: chat\r\n")
                        append("\r\n")
                    }
                    socket.getOutputStream().write(resp.toByteArray())
                    socket.getOutputStream().flush()
                    Thread.sleep(300)
                }
            }
        }

        val client = ImConnection.buildOkHttpClient()
        val opened = CompletableDeferred<Unit>()
        val ws = client.newWebSocket(
            Request.Builder()
                .url("ws://127.0.0.1:$port/")
                .header("Accept-Encoding", "gzip")
                .build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    opened.complete(Unit)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    opened.completeExceptionally(t)
                }
            },
        )
        try {
            withTimeout(5_000L) { opened.await() }
        } finally {
            ws.close(1000, null)
            client.dispatcher.executorService.shutdown()
            serverThread.join(1_000L)
        }

        assertEquals(ImConstants.HEADER_IM_VERSION, capturedHeaders["sec-websocket-extensions"])
    }

    @Test
    fun `parseUpdateClientInfo extracts userId and groups and validates isUserAvailable`() {
        val okPayload = UpdateClientInfoResIdl(
            error = ImError(errorno = 0L, errmsg = ""),
            data_ = UpdateClientInfoResIdl.DataRes(
                groupInfo = listOf(
                    UpdateClientInfoResIdl.GroupInfo(groupId = 999L, groupType = 6, lastMsgId = 12345L),
                ),
                userInfo = ImUserInfo(userId = 88888L, userName = "tester", portrait = "p"),
                isUserAvailable = 88888L,
            ),
        ).encode()

        val result = ImApi.parseUpdateClientInfo(okPayload)
        assertEquals(88888L, result.userId)
        assertEquals(1, result.groups.size)
        assertEquals(999L, result.groups[0].groupId)
        assertEquals(12345L, result.groups[0].lastMsgId)

        val badPayload = UpdateClientInfoResIdl(
            error = ImError(errorno = 0L, errmsg = ""),
            data_ = UpdateClientInfoResIdl.DataRes(
                userInfo = ImUserInfo(userId = 88888L),
                isUserAvailable = 1L,
            ),
        ).encode()
        var thrown: Throwable? = null
        try {
            ImApi.parseUpdateClientInfo(badPayload)
        } catch (e: ImException) {
            thrown = e
        }
        assertNotNull(thrown)
        assertTrue(thrown is ImException)
    }
}
