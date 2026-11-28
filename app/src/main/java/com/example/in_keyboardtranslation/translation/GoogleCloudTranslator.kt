package com.example.in_keyboardtranslation.translation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal data class CloudTranslation(val text: String, val detectedSource: String?)

internal suspend fun translateWithGoogleCloud(
    text: String,
    source: String?,
    target: String,
    apiKey: String
): CloudTranslation = withContext(Dispatchers.IO) {
    val body = JSONObject().apply {
        put("q", text)
        put("target", target)
        put("format", "text")
        if (source != null) put("source", source)
    }.toString().toByteArray(Charsets.UTF_8)

    val connection = URL("https://translation.googleapis.com/language/translate/v2")
        .openConnection() as HttpsURLConnection
    try {
        connection.requestMethod = "POST"
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        connection.setRequestProperty("X-Goog-Api-Key", apiKey)
        connection.setFixedLengthStreamingMode(body.size)
        connection.outputStream.use { it.write(body) }

        val status = connection.responseCode
        check(status in 200..299) {
            when (status) {
                401, 403 -> "Check your Google Cloud API key, Translation API access, and billing."
                429 -> "Google Cloud Translation quota reached. Try again later."
                else -> "Google Cloud Translation failed (HTTP $status)."
            }
        }
        val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val result = JSONObject(response).getJSONObject("data")
            .getJSONArray("translations").getJSONObject(0)
        CloudTranslation(
            text = result.getString("translatedText"),
            detectedSource = result.optString("detectedSourceLanguage").ifBlank { null }
        )
    } finally {
        connection.disconnect()
    }
}
