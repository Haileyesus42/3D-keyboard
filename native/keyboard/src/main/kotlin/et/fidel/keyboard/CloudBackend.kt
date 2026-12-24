package et.fidel.keyboard

/**
 * The optional Fidel server, for voice typing and sticker updates. Builds name
 * one with FIDEL_BACKEND_URL; without it, which is how Fidel is published,
 * everything works on the phone alone. The APK never contains API keys.
 */
object CloudBackend {
    val baseUrl: String = BuildConfig.FIDEL_BACKEND_URL.trim().trimEnd('/')

    val isLocalDevelopment: Boolean
        get() = baseUrl.startsWith("http://127.0.0.1") ||
            baseUrl.startsWith("http://localhost") ||
            baseUrl.startsWith("http://10.0.2.2")

    val allowsCleartext: Boolean
        get() = BuildConfig.DEBUG || isLocalDevelopment

    // Fidel ships without a server. The keyboard then has no mic button, checks
    // for no stickers, and the release app does not even ask for internet access.
    val isConfigured: Boolean
        get() = !isPlaceholder && (
            baseUrl.startsWith("https://") || isLocalDevelopment ||
                (BuildConfig.DEBUG && baseUrl.startsWith("http://"))
            )

    /** True for the placeholder URL used when a build names no backend. */
    val isPlaceholder: Boolean
        get() = baseUrl.contains(".example.com") || baseUrl.contains(".example.org")

    fun voiceUrl(): String = "$baseUrl/v1/voice/transcribe"

    fun stickerManifestUrl(): String = "$baseUrl/v1/stickers/manifest"

    /** Resolves a URL from the sticker manifest: a path on this backend, or an https URL. */
    fun resolve(url: String): String? = when {
        url.startsWith("/") && !url.startsWith("//") -> "$baseUrl$url"
        url.startsWith("https://") -> url
        else -> null
    }
}
