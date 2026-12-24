package et.fidel.keyboard

import android.content.Context

/**
 * The emoji and stickers used last, the skin tone, and which of the two was
 * open. Kept on the phone only, never from password or private fields, and
 * cleared together with Personal memory.
 */
class RecentItems(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    /** Newest first. */
    fun emoji(): List<String> = list(KEY_EMOJI)

    fun stickers(): List<String> = list(KEY_STICKERS)

    fun useEmoji(emoji: String) = use(KEY_EMOJI, emoji, MAX_EMOJI)

    fun useSticker(file: String) = use(KEY_STICKERS, file, MAX_STICKERS)

    /** The tone picked last, 1 to 5, for every hand and person; 0 is yellow. */
    var tone: Int
        get() = prefs.getInt(KEY_TONE, 0).coerceIn(0, 5)
        set(value) = prefs.edit().putInt(KEY_TONE, value).apply()

    var stickersOpen: Boolean
        get() = prefs.getBoolean(KEY_STICKERS_OPEN, false)
        set(value) = prefs.edit().putBoolean(KEY_STICKERS_OPEN, value).apply()

    fun clear() = prefs.edit().remove(KEY_EMOJI).remove(KEY_STICKERS).apply()

    private fun list(key: String): List<String> =
        prefs.getString(key, null)?.split('\n')?.filter { it.isNotEmpty() }.orEmpty()

    private fun use(key: String, item: String, most: Int) {
        val items = listOf(item) + list(key).filter { it != item }
        prefs.edit().putString(key, items.take(most).joinToString("\n")).apply()
    }

    companion object {
        const val NAME = "fidel_recent"
        private const val KEY_EMOJI = "emoji"
        private const val KEY_STICKERS = "stickers"
        private const val KEY_TONE = "tone"
        private const val KEY_STICKERS_OPEN = "stickers_open"
        private const val MAX_EMOJI = 32
        private const val MAX_STICKERS = 12
    }
}
