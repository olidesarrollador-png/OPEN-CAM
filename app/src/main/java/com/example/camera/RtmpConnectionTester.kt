package com.example.camera

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI

sealed class RtmpProbeResult {
    data class Reachable(val host: String, val port: Int, val latencyMs: Long) : RtmpProbeResult()
    data class Failed(val reason: String) : RtmpProbeResult()
}

object RtmpConnectionTester {

    suspend fun testEndpoint(rawUrl: String): RtmpProbeResult = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return@withContext RtmpProbeResult.Failed("Introduce la URL del servidor RTMP/RTMPS.")
        }

        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: return@withContext RtmpProbeResult.Failed("La URL del servidor no tiene un formato válido.")

        val scheme = uri.scheme?.lowercase() ?: ""
        if (scheme !in listOf("rtmp", "rtmps", "srt")) {
            return@withContext RtmpProbeResult.Failed("El protocolo debe ser rtmp://, rtmps:// o srt://.")
        }

        val host = uri.host
        if (host.isNullOrBlank()) {
            return@withContext RtmpProbeResult.Failed("Falta el host del servidor en la URL.")
        }

        val port = if (uri.port > 0) {
            uri.port
        } else {
            when (scheme) {
                "rtmps" -> 443
                "srt" -> 9000
                else -> 1935
            }
        }

        val start = System.currentTimeMillis()
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 4500)
            }
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            RtmpProbeResult.Reachable(host = host, port = port, latencyMs = elapsed)
        }.getOrElse { ex ->
            RtmpProbeResult.Failed(
                ex.localizedMessage?.take(120) ?: "No se pudo conectar con $host:$port",
            )
        }
    }
}
