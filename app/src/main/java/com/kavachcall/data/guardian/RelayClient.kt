package com.kavachcall.data.guardian

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * HTTP client for the *optional* guardian relay. Sends only the minimal JSON payload
 * built by [GuardianPayload]. Never attaches audio or transcripts. TLS is required
 * (https only) unless the URL is a local development address.
 */
class RelayClient(
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 10_000,
) {

    sealed class Response {
        data class Success(val code: Int) : Response()
        data class Failure(val reason: String) : Response()
    }

    suspend fun postAlert(relayUrl: String, bearerToken: String, jsonBody: String): Response =
        withContext(Dispatchers.IO) {
            try {
                val url = URL(relayUrl.trim())
                require(isAllowedUrl(url)) {
                    "Relay URL must be https (or http://localhost for development)"
                }
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = connectTimeoutMs
                    readTimeout = readTimeoutMs
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    if (bearerToken.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $bearerToken")
                    }
                }
                conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) Response.Success(code)
                else Response.Failure("HTTP $code")
            } catch (e: IOException) {
                Response.Failure("network: ${e.javaClass.simpleName}")
            } catch (e: IllegalArgumentException) {
                Response.Failure(e.message ?: "invalid relay url")
            }
        }

    private fun isAllowedUrl(url: URL): Boolean {
        val host = url.host ?: return false
        if (url.protocol == "https") return true
        return url.protocol == "http" && (host == "localhost" || host == "127.0.0.1")
    }
}
