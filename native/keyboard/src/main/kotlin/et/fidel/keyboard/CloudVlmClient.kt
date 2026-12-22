package et.fidel.keyboard

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Sends one document page to the Fidel OCR service. The service holds all
 * third-party provider credentials. The image is read locally and is only
 * uploaded by this call.
 */
object CloudVlmClient {
    fun extractText(context: Context, imageFile: File): String {
        if (!imageFile.exists()) throw IOException("Page image no longer exists")
        if (!CloudBackend.isConfigured) throw IOException("Cloud OCR service is unavailable")

        val url = URL(CloudBackend.ocrUrl())
        if (url.protocol != "https" && !CloudBackend.allowsCleartext) {
            throw IOException("Cloud OCR service must use https")
        }

        val mime = when (imageFile.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        val base64 = Base64.encodeToString(imageFile.readBytes(), Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("imageBase64", base64)
            put("mimeType", mime)
        }.toString()

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 120_000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) {
                val providerMessage = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }
                throw IOException("Cloud OCR failed (HTTP $code): ${providerMessage ?: body.take(240)}")
            }

            val text = JSONObject(body).optString("text").trim()
            if (text.isEmpty()) throw IOException("Cloud OCR returned no text")
            return text
        } finally {
            connection.disconnect()
        }
    }
}
