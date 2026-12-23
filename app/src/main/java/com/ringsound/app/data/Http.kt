package com.ringsound.app.data

import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object Http {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val builder = Request.Builder().url(url).get()
        headers.forEach { (k, v) -> builder.header(k, v) }
        if (headers.keys.none { it.equals("User-Agent", true) }) {
            builder.header("User-Agent", UA)
        }
        client.newCall(builder.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return body
        }
    }

    fun postJson(url: String, json: String, headers: Map<String, String> = emptyMap()): String {
        val builder = Request.Builder()
            .url(url)
            .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
        headers.forEach { (k, v) -> builder.header(k, v) }
        if (headers.keys.none { it.equals("User-Agent", true) }) {
            builder.header("User-Agent", UA)
        }
        client.newCall(builder.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return body
        }
    }

    fun executeLx(
        url: String,
        method: String,
        headers: Map<String, String>,
        body: Any?,
        form: Any?,
        formData: Any?,
        timeoutMs: Int,
    ): LxHttpResponse {
        val timeout = if (timeoutMs > 0) timeoutMs.coerceAtMost(60_000) else 20_000
        val callClient = client.newBuilder()
            .callTimeout(timeout.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(timeout.toLong(), TimeUnit.MILLISECONDS)
            .build()
        val verb = method.uppercase()
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.header(k, v) }
        val payload = form ?: formData ?: body
        val requestBody = when {
            verb == "GET" || verb == "HEAD" -> null
            payload == null -> ByteArray(0).toRequestBody(null)
            payload is String -> payload.toRequestBody(contentType(headers))
            payload is JSONObject || payload is Map<*, *> -> encodeForm(payload)
            else -> payload.toString().toRequestBody(contentType(headers))
        }
        builder.method(verb, requestBody)
        callClient.newCall(builder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val parsed: Any = try {
                val trimmed = raw.trim()
                when {
                    trimmed.startsWith("{") -> JSONObject(trimmed)
                    trimmed.startsWith("[") -> JSONArray(trimmed)
                    else -> raw
                }
            } catch (_: Exception) {
                raw
            }
            val headerMap = mutableMapOf<String, String>()
            resp.headers.forEach { headerMap[it.first.lowercase()] = it.second }
            return LxHttpResponse(
                statusCode = resp.code,
                statusMessage = resp.message,
                headers = headerMap,
                body = parsed,
                rawBody = raw,
            )
        }
    }

    private fun contentType(headers: Map<String, String>) =
        (headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value
            ?: "text/plain; charset=utf-8").toMediaType()

    private fun encodeForm(payload: Any): okhttp3.RequestBody {
        val form = FormBody.Builder()
        val obj = when (payload) {
            is JSONObject -> payload
            is Map<*, *> -> JSONObject(payload)
            else -> JSONObject()
        }
        obj.keys().forEach { key ->
            form.add(key, obj.opt(key)?.toString().orEmpty())
        }
        return form.build()
    }

    const val UA = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 RingSound/1.0"
}

data class LxHttpResponse(
    val statusCode: Int,
    val statusMessage: String,
    val headers: Map<String, String>,
    val body: Any,
    val rawBody: String,
)
