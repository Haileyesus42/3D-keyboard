package et.fidel.keyboard

import android.content.Context
import android.graphics.Paint
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import et.fidel.engine.Emoji
import et.fidel.engine.EmojiCatalog
import et.fidel.engine.EmojiWords
import et.fidel.engine.WordIndex
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class StickerItem(
    val file: String,
    val nameAm: String,
    val nameEn: String,
    val group: String,
    val keywords: List<String>,
    /** Absolute path of a sticker downloaded by [StickerSync]; null for a bundled one. */
    val path: String? = null,
)

/**
 * The emoji, the stickers and the words that find them. Loaded once per
 * process on a background thread, so neither the keyboard nor a key press ever
 * waits for them.
 */
object EmojiData {
    private const val TAG = "FidelIME"
    private const val PREFS = "fidel_emoji"
    private const val KEY_PHONE = "phone"
    private const val KEY_MISSING = "missing"

    class Results(val emoji: List<Emoji>, val stickers: List<StickerItem>)

    /** Null until loaded, a moment after the keyboard first starts. */
    @Volatile
    var catalog: EmojiCatalog? = null
        private set

    @Volatile
    private var words: EmojiWords? = null
    private var stickerSet: Pair<List<StickerItem>, WordIndex>? = null
    private var started = false
    internal val worker: ExecutorService = Executors.newSingleThreadExecutor { task ->
        Thread(task, "fidel-emoji").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 2
        }
    }

    fun preload(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        worker.execute {
            val began = SystemClock.elapsedRealtime()
            runCatching {
                val missing = missing(app)
                val canShow = { emoji: String -> emoji !in missing }
                words = lines(app, "emoji/suggestions.tsv") { EmojiWords.parse(it, canShow) }
                catalog = lines(app, "emoji/catalog.tsv") { EmojiCatalog.parse(it, canShow) }
                Log.i(TAG, "Emoji: ${catalog?.all?.size}, ${missing.size} newer than this phone, in ${SystemClock.elapsedRealtime() - began} ms")
            }.onFailure {
                Log.w(TAG, "The emoji did not load", it)
                started = false
            }
        }
    }

    /** Runs [action] on the main thread once the emoji are there, at once if they already are. */
    fun whenReady(context: Context, action: () -> Unit) {
        if (catalog != null) return action()
        preload(context)
        worker.execute { onMain(action) }
    }

    /** The emoji to offer for a word being typed, with hands and people in [tone]. */
    fun forWord(word: String, tone: Int): String? = words?.find(word)?.let { catalog?.inTone(it, tone) ?: it }

    /** Finds emoji and stickers in the background. [readings] has the most likely one first. */
    fun search(context: Context, readings: List<String>, found: (Results) -> Unit) {
        preload(context)
        val app = context.applicationContext
        worker.execute {
            val results = runCatching {
                val (stickers, index) = stickerSet ?: stickers(app)
                    .let { all -> all to WordIndex(all.map { it.keywords }) }
                    .also { stickerSet = it }
                Results(
                    catalog?.search(readings, MAX_EMOJI).orEmpty(),
                    index.find(readings, MAX_STICKERS).map { stickers[it] },
                )
            }.getOrElse { Results(emptyList(), emptyList()) }
            onMain { found(results) }
        }
    }

    private fun onMain(action: () -> Unit) {
        Handler(Looper.getMainLooper()).post(action)
    }

    /** Search looks through the stickers of this moment; new downloads count from the next time. */
    fun forgetStickers() = worker.execute { stickerSet = null }

    /**
     * The stickers that came with the app, with the server's changes: a
     * downloaded sticker replaces the bundled one of the same name, and new
     * ones come first in their group.
     */
    fun stickers(context: Context): List<StickerItem> {
        val bundled = bundledStickers(context)
        val downloaded = StickerStore.load(context) ?: return bundled
        val names = downloaded.mapTo(HashSet()) { it.file }
        val order = bundled.map { it.group }.distinct()
        return (downloaded + bundled.filter { it.file !in names })
            .sortedBy { item -> order.indexOf(item.group).let { if (it < 0) order.size else it } }
    }

    fun bundledStickers(context: Context): List<StickerItem> = runCatching {
        lines(context, "stickers/catalog.tsv") { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
                val columns = line.split('\t')
                StickerItem(columns[0], columns[1], columns[2], columns[3], columns[4].split(','))
            }.toList()
        }
    }.getOrDefault(emptyList())

    private fun <T> lines(context: Context, asset: String, read: (Sequence<String>) -> T): T =
        context.assets.open(asset).bufferedReader().useLines(read)

    /** Emoji newer than this phone. Asked once per Android version: it takes a quarter of a second. */
    private fun missing(context: Context): Set<String> {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val size = context.assets.open("emoji/catalog.tsv").use { it.available() }
        val phone = "${Build.FINGERPRINT}/$size"
        if (saved.getString(KEY_PHONE, null) == phone) {
            return saved.getString(KEY_MISSING, "").orEmpty().split(' ').toHashSet()
        }
        val paint = Paint()
        val missing = lines(context, "emoji/catalog.tsv") { EmojiCatalog.parse(it) }.all
            .map { it.text }
            .filterNot { canDraw(paint, it) }
            .toHashSet()
        saved.edit().putString(KEY_PHONE, phone).putString(KEY_MISSING, missing.joinToString(" ")).apply()
        return missing
    }

    private fun canDraw(paint: Paint, emoji: String): Boolean {
        if (paint.hasGlyph(emoji)) return true
        // Fonts may know ♾ but not the pair "♾ as an emoji", which still draws ♾.
        val alone = emoji.length > 1 && emoji.last() == '\uFE0F' && emoji.codePointCount(0, emoji.length) == 2
        return alone && paint.hasGlyph(emoji.dropLast(1))
    }

    private const val MAX_EMOJI = 40
    private const val MAX_STICKERS = 24
}
