package com.pocketai.agent.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiClient {
    suspend fun complete(config: AiConfig, messages: List<AiMessage>): String = withContext(Dispatchers.IO) {
        require(config.isReady()) { "请先在“设置”中填写 API 地址、API Key 和模型名称。" }

        val base = config.baseUrl.trim().trimEnd('/')
        require(base.startsWith("https://")) { "API 地址必须使用 HTTPS。" }
        val endpoint = URL("$base/chat/completions")
        val payload = JSONObject().apply {
            put("model", config.model.trim())
            put("temperature", 0.4)
            put("messages", JSONArray().apply {
                messages.forEach { message ->
                    put(JSONObject().apply {
                        put("role", message.role)
                        put("content", message.content)
                    })
                }
            })
        }

        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching {
                    JSONObject(responseBody).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IllegalStateException("AI 接口返回 HTTP $status${if (detail.isNotBlank()) "：$detail" else ""}")
            }

            val root = JSONObject(responseBody)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            content.ifBlank { throw IllegalStateException("AI 接口没有返回可读取的文本内容。") }
        } finally {
            connection.disconnect()
        }
    }
}