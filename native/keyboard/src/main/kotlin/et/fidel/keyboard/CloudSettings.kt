package et.fidel.keyboard

import android.content.Context
import android.net.Uri

data class CloudVoiceConfig(
    val baseUrl: String,
    val speechModel: String,
    val hasApiKey: Boolean,
)

/**
 * Provider configuration for cloud voice typing. The base URL and model are
 * ordinary preferences; the user's API key is stored in EncryptedStore, which
 * encrypts it with a key held by the Android Keystore.
 */
class CloudSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("fidel_cloud", Context.MODE_PRIVATE)
    private val secrets = EncryptedStore.getInstance(context)

    fun baseUrl(): String = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: DEFAULT_BASE_URL

    fun speechModel(): String = prefs.getString(KEY_SPEECH_MODEL, DEFAULT_SPEECH_MODEL)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: DEFAULT_SPEECH_MODEL

    fun apiKey(): String? = secrets.getSecret(SECRET_VOICE_API_KEY)?.takeIf { it.isNotBlank() }

    fun hasApiKey(): Boolean = apiKey() != null

    fun snapshot(): CloudVoiceConfig = CloudVoiceConfig(
        baseUrl = baseUrl(),
        speechModel = speechModel(),
        hasApiKey = hasApiKey(),
    )

    fun isConfigured(): Boolean =
        baseUrl().startsWith("https://") && speechModel().isNotBlank() && hasApiKey()

    fun host(): String = Uri.parse(baseUrl()).host ?: baseUrl()

    fun save(baseUrl: String, speechModel: String, apiKey: String?): CloudVoiceConfig {
        val cleanBase = baseUrl.trim().trimEnd('/')
        require(cleanBase.startsWith("https://")) { "Base URL must start with https://" }
        require(speechModel.isNotBlank()) { "Speech model must not be empty" }
        prefs.edit()
            .putString(KEY_BASE_URL, cleanBase)
            .putString(KEY_SPEECH_MODEL, speechModel.trim())
            .apply()
        if (!apiKey.isNullOrBlank()) {
            secrets.putSecret(SECRET_VOICE_API_KEY, apiKey.trim())
        }
        return snapshot()
    }

    fun clearApiKey() {
        secrets.deleteSecret(SECRET_VOICE_API_KEY)
    }

    fun endpoint(): String =
        if (baseUrl().endsWith("/audio/transcriptions")) {
            baseUrl()
        } else {
            baseUrl().trimEnd('/') + "/audio/transcriptions"
        }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.openai.com/v1"
        const val DEFAULT_SPEECH_MODEL = "whisper-1"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_SPEECH_MODEL = "speech_model"
        private const val SECRET_VOICE_API_KEY = "cloud_voice_api_key"
    }
}
