package et.fidel.keyboard

import android.content.Context
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sends one short recording to an OpenAI-compatible
 * /audio/transcriptions endpoint using the user's own key.
 *
 * Network and file I/O must run off the main thread. Audio is deleted by the
 * caller after the request finishes.
 */
object CloudVoiceClient {
    fun transcribe(
        context: Context,
        audioFile: File,
        settings: CloudSettings,
        language: String?,
    ): String {
        val apiKey = settings.apiKey() ?: throw IOException("Cloud voice API key is not configured")
        val url = URL(settings.endpoint())
        if (url.protocol != "https") throw IOException("Cloud voice endpoint must use https")

        val boundary = "----FidelVoice${System.currentTimeMillis()}"
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 90_000
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Accept", "application/json")
        }

        try {
            DataOutputStream(connection.outputStream.buffered()).use { output ->
                writeField(output, boundary, "model", settings.speechModel())
                writeField(output, boundary, "response_format", "json")
                language?.let { writeField(output, boundary, "language", it) }
                writeField(
                    output,
                    boundary,
                    "prompt",
                    "Transcribe the speech accurately. Use Ethiopic script for Amharic and Tigrinya, " +
                        "Latin script for Afaan Oromo and English, and include punctuation.",
                )

                output.writeBytes("--$boundary\r\n")
                output.writeBytes(
                    "Content-Disposition: form-data; name=\"file\"; filename=\"voice.m4a\"\r\n",
                )
                output.writeBytes("Content-Type: audio/mp4\r\n\r\n")
                audioFile.inputStream().use { input -> input.copyTo(output) }
                output.writeBytes("\r\n")
                output.writeBytes("--$boundary--\r\n")
            }

            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                val providerMessage = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }
                throw IOException("Cloud voice failed (HTTP $code): ${providerMessage ?: body.take(240)}")
            }

            val text = runCatching { JSONObject(body).optString("text") }.getOrNull()
                ?.trim()
                .orEmpty()
            if (text.isEmpty()) throw IOException("Cloud voice returned no text")
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun writeField(
        output: DataOutputStream,
        boundary: String,
        name: String,
        value: String,
    ) {
        output.writeBytes("--$boundary\r\n")
        output.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
        output.write(value.toByteArray(Charsets.UTF_8))
        output.writeBytes("\r\n")
    }
}
