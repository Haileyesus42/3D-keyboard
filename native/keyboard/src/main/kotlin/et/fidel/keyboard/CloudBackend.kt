package et.fidel.keyboard

/**
 * The single network dependency for cloud features. All provider credentials
 * and model choices live on the server; the APK contains no API keys.
 */
object CloudBackend {
    val baseUrl: String = BuildConfig.FIDEL_BACKEND_URL.trim().trimEnd('/')

    val isLocalDevelopment: Boolean
        get() = baseUrl.startsWith("http://127.0.0.1") ||
            baseUrl.startsWith("http://localhost") ||
            baseUrl.startsWith("http://10.0.2.2")

    val allowsCleartext: Boolean
        get() = BuildConfig.DEBUG || isLocalDevelopment

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") || isLocalDevelopment ||
            (BuildConfig.DEBUG && baseUrl.startsWith("http://"))

    fun voiceUrl(): String = "$baseUrl/v1/voice/transcribe"

    fun ocrUrl(): String = "$baseUrl/v1/ocr"
}
