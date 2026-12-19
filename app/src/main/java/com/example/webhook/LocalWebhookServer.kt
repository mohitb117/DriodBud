package com.example.webhook

import android.util.Log
import com.example.model.BuddyMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException

private const val TAG = "LocalWebhookServer"

data class IncomingWebhookPayload(
    val source: String,
    val message: String,
    val mode: BuddyMode
)

data class WebhookServerState(
    val isRunning: Boolean = false,
    val lanIp: String = "127.0.0.1",
    val port: Int = 8765,
    val errorMessage: String? = null
) {
    val webhookUrl: String
        get() = "http://$lanIp:$port/webhook"
}

class LocalWebhookServer(
    private val onWebhookReceived: (IncomingWebhookPayload) -> Unit,
    private val currentModeProvider: () -> BuddyMode,
    private val secretProvider: () -> String
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _serverState = MutableStateFlow(
        WebhookServerState(lanIp = resolveLanIpAddress())
    )
    val serverState: StateFlow<WebhookServerState> = _serverState.asStateFlow()

    fun start(port: Int = 8765) {
        val safePort = port.coerceIn(1024, 65535)
        if (_serverState.value.isRunning && _serverState.value.port == safePort) {
            return
        }
        stop()

        val ip = resolveLanIpAddress()
        acceptJob = scope.launch {
            try {
                val socket = ServerSocket(safePort).apply {
                    reuseAddress = true
                }
                serverSocket = socket
                _serverState.value = WebhookServerState(
                    isRunning = true,
                    lanIp = ip,
                    port = safePort,
                    errorMessage = null
                )
                Log.d(TAG, "Listening on http://$ip:$safePort/webhook")

                while (isActive && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (e: SocketException) {
                        if (!isActive || socket.isClosed) break
                        throw e
                    }
                    launch { handleClient(client) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Webhook server error on port $safePort", e)
                _serverState.value = WebhookServerState(
                    isRunning = false,
                    lanIp = ip,
                    port = safePort,
                    errorMessage = e.localizedMessage ?: "Unable to start webhook server on port $safePort"
                )
            }
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
            // Ignore close errors
        }
        serverSocket = null
        _serverState.value = _serverState.value.copy(isRunning = false)
    }

    private fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
            val writer = OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8)

            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) {
                writeJsonResponse(writer, 400, "Bad Request", """{"error":"Malformed HTTP request"}""")
                return
            }
            val method = parts[0].uppercase()
            val path = parts[1].substringBefore("?")

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).trim().lowercase()
                    val value = line.substring(colon + 1).trim()
                    headers[key] = value
                }
            }

            if (method == "OPTIONS") {
                writeJsonResponse(writer, 200, "OK", """{"status":"ok"}""")
                return
            }

            if (method == "GET" && (path == "/health" || path == "/status" || path == "/")) {
                val modeName = currentModeProvider().name.lowercase()
                writeJsonResponse(
                    writer,
                    200,
                    "OK",
                    """{"status":"ok","app":"Android Buddy","mode":"$modeName"}"""
                )
                return
            }

            if (method != "POST") {
                writeJsonResponse(writer, 405, "Method Not Allowed", """{"error":"Use POST /webhook"}""")
                return
            }

            if (path != "/webhook" && path != "/") {
                writeJsonResponse(writer, 404, "Not Found", """{"error":"Endpoint not found. Use POST /webhook"}""")
                return
            }

            val expectedSecret = secretProvider().trim()
            if (expectedSecret.isNotEmpty()) {
                val suppliedSecret = headers["x-buddy-secret"]
                    ?: headers["authorization"]?.removePrefix("Bearer ")?.trim()
                if (suppliedSecret != expectedSecret) {
                    writeJsonResponse(writer, 401, "Unauthorized", """{"error":"Invalid X-Buddy-Secret header"}""")
                    return
                }
            }

            val contentLength = (headers["content-length"]?.toIntOrNull() ?: 0).coerceIn(0, 16_384)
            val bodyChars = CharArray(contentLength)
            var totalRead = 0
            while (totalRead < contentLength) {
                val read = reader.read(bodyChars, totalRead, contentLength - totalRead)
                if (read == -1) break
                totalRead += read
            }
            val bodyString = String(bodyChars, 0, totalRead).trim()

            try {
                val payload = parsePayload(bodyString)
                onWebhookReceived(payload)
                writeJsonResponse(
                    writer,
                    200,
                    "OK",
                    """{"status":"received","mode":"${payload.mode.name.lowercase()}","source":"${escapeJson(payload.source)}"}"""
                )
            } catch (e: Exception) {
                writeJsonResponse(
                    writer,
                    400,
                    "Bad Request",
                    """{"error":"${escapeJson(e.message ?: "Invalid JSON payload")}"}"""
                )
            }
        }
    }

    private fun parsePayload(rawBody: String): IncomingWebhookPayload {
        if (rawBody.isBlank()) {
            throw IllegalArgumentException("Request body cannot be empty")
        }
        return if (rawBody.startsWith("{")) {
            val json = JSONObject(rawBody)
            val message = json.optString("message", json.optString("text", "")).trim()
            if (message.isEmpty()) {
                throw IllegalArgumentException("JSON payload must include a non-empty 'message' field")
            }
            val source = json.optString("source", "Cross-Platform Webhook").trim()
                .ifBlank { "Cross-Platform Webhook" }
            val modeRaw = json.optString("mode", "ALERT")
            val mode = BuddyMode.fromRaw(modeRaw)
            IncomingWebhookPayload(
                source = source.take(60),
                message = message.take(400),
                mode = mode
            )
        } else {
            IncomingWebhookPayload(
                source = "Plaintext Webhook",
                message = rawBody.take(400),
                mode = BuddyMode.ALERT
            )
        }
    }

    private fun writeJsonResponse(
        writer: OutputStreamWriter,
        statusCode: Int,
        statusText: String,
        body: String
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        writer.write("HTTP/1.1 $statusCode $statusText\r\n")
        writer.write("Content-Type: application/json; charset=utf-8\r\n")
        writer.write("Access-Control-Allow-Origin: *\r\n")
        writer.write("Access-Control-Allow-Headers: Content-Type, X-Buddy-Secret, Authorization\r\n")
        writer.write("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
        writer.write("Content-Length: ${bytes.size}\r\n")
        writer.write("Connection: close\r\n\r\n")
        writer.write(body)
        writer.flush()
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")

    companion object {
        fun resolveLanIpAddress(): String {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces != null && interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    val addresses = iface.inetAddresses
                    while (addresses.hasMoreElements()) {
                        val addr = addresses.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val host = addr.hostAddress
                            if (!host.isNullOrBlank()) return host
                        }
                    }
                }
                "127.0.0.1"
            } catch (_: Exception) {
                "127.0.0.1"
            }
        }
    }
}
