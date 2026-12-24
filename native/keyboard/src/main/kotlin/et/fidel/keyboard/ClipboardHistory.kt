package et.fidel.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.AtomicFile
import android.util.Log
import et.fidel.engine.Clip
import et.fidel.engine.ClipList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/**
 * What the user copied, for the clipboard panel and the paste button in the bar.
 *
 * Nothing is kept until the user turns it on. After that, text is kept for an
 * hour (pinned items until removed), encrypted like Personal memory and only on
 * this phone. Text an app marks as sensitive, such as a password, is never kept.
 *
 * Used on the main thread; the file is read and written in the background.
 */
class ClipboardHistory private constructor(context: Context) {
    /** What is on the phone's clipboard now. [copiedAt] is 0 when the phone does not say. */
    class Current(val text: String, val copiedAt: Long, val sensitive: Boolean)

    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(ClipboardManager::class.java)
    private val settings = KeyboardSettings(appContext)
    private val file = AtomicFile(File(appContext.noBackupFilesDir, "clipboard"))
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var list = ClipList()
    private var loaded = false
    private var listening = false
    private var usedOffer = 0L
    private val expire = Runnable { items() }

    /** The time copies are stamped with. Tests move it. */
    internal var clock: () -> Long = System::currentTimeMillis

    /** Called after the list, or the phone's clipboard, changed. */
    var onChange: (() -> Unit)? = null

    private val copied = ClipboardManager.OnPrimaryClipChangedListener {
        keepCurrent()
        onChange?.invoke()
    }

    val isOn: Boolean get() = settings.snapshot().clipboard

    fun start() {
        if (!listening) {
            manager?.addPrimaryClipChangedListener(copied)
            listening = true
        }
        settingChanged()
    }

    fun stop() {
        manager?.removePrimaryClipChangedListener(copied)
        listening = false
        onChange = null
    }

    /** Starts keeping copied text, or forgets everything, pinned items too, after it was turned off. */
    fun settingChanged() {
        when {
            !isOn -> {
                list = ClipList()
                loaded = false
                main.removeCallbacks(expire)
                executor.execute { file.delete() }
            }
            !loaded -> load()
        }
    }

    /** The kept items, without those whose hour is over. */
    fun items(): List<Clip> {
        val fresh = list.fresh(clock())
        if (fresh !== list) change(fresh)
        return list.items
    }

    fun setPinned(clip: Clip, pinned: Boolean) =
        change(list.setPinned(clip.text, pinned, clock()))

    /** Forgets an item, on the phone's own clipboard too, so it cannot come back. */
    fun remove(clip: Clip) {
        change(list.remove(clip.text))
        if (current()?.text == clip.text) clearPhoneClipboard()
    }

    fun clearUnpinned() {
        val pinned = list.items.filter { it.pinned }.map { it.text }
        change(list.clearUnpinned())
        if (current()?.text !in pinned) clearPhoneClipboard()
    }

    /** Text on the phone's clipboard now; null for pictures, or when there is none. */
    fun current(): Current? = runCatching {
        val description = manager?.primaryClipDescription ?: return null
        if (!hasText(description)) return null
        val text = manager.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text
        if (text.isNullOrBlank()) null else Current(text.toString(), description.timestamp, isSensitive(description))
    }.getOrNull()

    /** Text copied in the last two minutes and not pasted yet, to offer in the bar. */
    fun offer(): Current? = runCatching {
        // The description alone is cheap, so opening the keyboard stays fast when nothing is new.
        val description = manager?.primaryClipDescription ?: return null
        val age = clock() - description.timestamp
        if (!hasText(description) || description.timestamp == usedOffer || age !in 0..OFFER_MS) return null
        current()
    }.getOrNull()

    fun offerUsed(offer: Current) {
        usedOffer = offer.copiedAt
    }

    private fun hasText(description: ClipDescription) =
        description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
            description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)

    private fun isSensitive(description: ClipDescription) =
        description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true

    private fun keepCurrent() {
        if (!isOn) return
        val current = current() ?: return
        if (current.sensitive) return
        val now = clock()
        change(list.add(current.text, if (current.copiedAt > 0) current.copiedAt else now).fresh(now))
    }

    private fun clearPhoneClipboard() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                manager?.clearPrimaryClip()
            } else {
                manager?.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        }
    }

    private fun change(next: ClipList) {
        if (next === list) return
        list = next
        main.removeCallbacks(expire)
        if (list.items.any { !it.pinned }) main.postDelayed(expire, ClipList.KEEP_MS)
        // Before the file has been read, saving would lose what is in it.
        if (loaded) save()
    }

    private fun load() {
        executor.execute {
            val saved = runCatching { if (file.baseFile.exists()) read() else ClipList() }
                .onFailure { Log.w(TAG, "The clipboard file could not be read", it) }
                .getOrDefault(ClipList())
            main.post {
                if (!isOn || loaded) return@post
                // Text copied while the file was being read goes on top.
                val now = clock()
                val merged = list.items.asReversed().fold(saved) { kept, clip -> kept.add(clip.text, clip.copiedAt) }
                loaded = true
                list = ClipList()
                change(merged.fresh(now))
                keepCurrent()
                onChange?.invoke()
            }
        }
    }

    private fun read(): ClipList {
        val json = JSONArray(EncryptedStore.getInstance(appContext).open(String(file.readFully(), Charsets.UTF_8)))
        return ClipList(
            (0 until json.length()).map { index ->
                val item = json.getJSONObject(index)
                Clip(item.getString("text"), item.getLong("copiedAt"), item.optBoolean("pinned"))
            },
        )
    }

    private fun save() {
        val items = list.items
        executor.execute {
            runCatching {
                val json = JSONArray()
                for (item in items) {
                    json.put(JSONObject().put("text", item.text).put("copiedAt", item.copiedAt).put("pinned", item.pinned))
                }
                val sealed = EncryptedStore.getInstance(appContext).seal(json.toString()).toByteArray(Charsets.UTF_8)
                val stream = file.startWrite()
                try {
                    stream.write(sealed)
                    file.finishWrite(stream)
                } catch (error: Throwable) {
                    file.failWrite(stream)
                    throw error
                }
            }.onFailure { Log.w(TAG, "The clipboard file could not be written", it) }
        }
    }

    companion object {
        private const val TAG = "FidelIME"
        private const val OFFER_MS = 2 * 60 * 1000L

        @Volatile
        private var instance: ClipboardHistory? = null

        fun getInstance(context: Context): ClipboardHistory =
            instance ?: synchronized(this) {
                instance ?: ClipboardHistory(context).also { instance = it }
            }
    }
}
