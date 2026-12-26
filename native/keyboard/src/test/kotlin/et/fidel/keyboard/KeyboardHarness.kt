package et.fidel.keyboard

import android.app.Activity
import android.graphics.Rect
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.text.InputType
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputContentInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import et.fidel.engine.FidelAlphabet
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLog
import org.robolectric.util.ReflectionHelpers
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.cert.Certificate
import java.security.spec.AlgorithmParameterSpec
import java.time.Duration
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit
import javax.crypto.KeyGenerator
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey

/** The real keyboard under a real text field, with fingers. */
class KeyboardHarness(
    inputType: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE,
    /** The kinds of pictures the app takes, as WhatsApp and others say in their text fields. */
    private val pictureTypes: Array<String> = emptyArray(),
) {
    /** Pictures the keyboard sent to the app, as type to file name. */
    val received = ArrayList<Pair<String, String>>()
    val editor: EditText
    val service: FidelInputMethodService
    private val root: View
    private val fingers = LinkedHashMap<Int, Pair<Float, Float>>()
    private var downAt = 0L
    private var shown = intArrayOf(0, 0)

    init {
        FakeKeystore.install()
        // A new process: nothing kept in memory, only what is on disk.
        ReflectionHelpers.setStaticField(EncryptedStore::class.java, "instance", null)
        ReflectionHelpers.setStaticField(ClipboardHistory::class.java, "instance", null)
        // It remembers the folder of the test before.
        ReflectionHelpers.getStaticField<HashMap<*, *>>(FileProvider::class.java, "sCache").clear()
        ShadowLog.stream = System.out
        val activity = Robolectric.buildActivity(Activity::class.java).setup().visible().get()
        editor = EditText(activity).apply { this.inputType = inputType }
        service = Robolectric.buildService(FidelInputMethodService::class.java).create().get()
        // Robolectric stamps copied text with the time since start-up.
        ClipboardHistory.getInstance(service).clock = SystemClock::uptimeMillis
        root = service.onCreateInputView()
        activity.setContentView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(editor, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 200))
            addView(root, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        })
        editor.requestFocus()
        focus()
        waitForWords()
    }

    /** Opens the keyboard on the field, as Android does; [restarting] when the app starts the same field over. */
    fun focus(restarting: Boolean = false) {
        val info = EditorInfo()
        val connection = object : InputConnectionWrapper(editor.onCreateInputConnection(info), false) {
            override fun commitContent(content: InputContentInfo, flags: Int, options: Bundle?): Boolean {
                received += content.description.getMimeType(0) to content.contentUri.lastPathSegment.orEmpty()
                return true
            }
        }
        EditorInfoCompat.setContentMimeTypes(info, pictureTypes)
        ReflectionHelpers.setField(service, "mStartedInputConnection", connection)
        ReflectionHelpers.setField(service, "mInputEditorInfo", info)
        info.initialSelStart = editor.selectionStart
        info.initialSelEnd = editor.selectionEnd
        service.onStartInputView(info, restarting)
        settle()
    }

    private fun waitForWords() {
        val end = System.currentTimeMillis() + 20_000
        while (AmharicWords.get() == null && System.currentTimeMillis() < end) Thread.sleep(20)
        settle()
    }

    /** Runs what is due and tells the keyboard where the cursor is, as Android does after every edit. */
    fun settle() {
        shadowOf(Looper.getMainLooper()).idle()
        val start = editor.selectionStart
        val end = editor.selectionEnd
        service.onUpdateSelection(
            shown[0], shown[1], start, end,
            BaseInputConnection.getComposingSpanStart(editor.text), BaseInputConnection.getComposingSpanEnd(editor.text),
        )
        shown = intArrayOf(start, end)
        shadowOf(Looper.getMainLooper()).idle()
    }

    fun pause(milliseconds: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds))
        settle()
    }

    /** Lets background work (saving, loading) finish. */
    fun finishBackgroundWork(owner: Any = service, vararg executors: String = arrayOf("memoryExecutor")) {
        repeat(3) {
            for (name in executors) {
                val executor = ReflectionHelpers.getField<ExecutorService>(owner, name)
                if (!executor.isShutdown) executor.submit {}.get(10, TimeUnit.SECONDS)
            }
            settle()
        }
    }

    val text: String get() = editor.text.toString()

    // ---- Finding things ---------------------------------------------------

    fun visible(): List<TextView> = ArrayList<TextView>().also { collect(root, it) }

    private fun collect(view: View, into: MutableList<TextView>) {
        if (view.visibility != View.VISIBLE) return
        if (view is TextView) into += view
        if (view is ViewGroup) for (index in 0 until view.childCount) collect(view.getChildAt(index), into)
    }

    /** Every view on the keyboard, for panels made of more than text. */
    fun views(view: View = root): List<View> = when {
        view.visibility != View.VISIBLE -> emptyList()
        view is ViewGroup -> listOf(view) + (0 until view.childCount).flatMap { views(view.getChildAt(it)) }
        else -> listOf(view)
    }

    fun names(): List<String> = views().mapNotNull { it.contentDescription?.toString() }

    fun cell(name: String): View =
        views().firstOrNull { it.contentDescription?.toString() == name } ?: error("no \"$name\" in ${names()}")

    fun tapCell(name: String) {
        down(0, centre(cell(name)))
        up(0)
        settle()
    }

    fun hold(name: String) {
        down(0, centre(cell(name)))
        pause(700)
        up(0)
        settle()
    }

    /** Lets the emoji load, search and draw. */
    fun finishEmojiWork() {
        repeat(3) {
            EmojiData.worker.submit {}.get(30, TimeUnit.SECONDS)
            settle()
        }
        val pictures = StickerImages.workers as java.util.concurrent.ThreadPoolExecutor
        val end = System.currentTimeMillis() + 20_000
        while ((pictures.activeCount > 0 || pictures.queue.isNotEmpty()) && System.currentTimeMillis() < end) Thread.sleep(5)
        settle()
    }

    fun find(name: String): TextView? =
        visible().firstOrNull { it is KeyView && it.text.toString() == name }
            ?: visible().firstOrNull { it.contentDescription?.toString()?.startsWith(name) == true }
            ?: visible().firstOrNull { it !is KeyView && it.text.toString().startsWith(name) }

    fun view(name: String): TextView = find(name) ?: error("no \"$name\" in ${visible().map { "${it.text}|${it.contentDescription}" }}")

    fun suggestions(): List<String> =
        visible().filter { it.tag is String && it.contentDescription != null }.map { it.text.toString() }

    fun centreOf(view: View) = centre(view)

    private fun centre(view: View): Pair<Float, Float> {
        val at = IntArray(2)
        val origin = IntArray(2)
        view.getLocationInWindow(at)
        root.getLocationInWindow(origin)
        return (at[0] - origin[0] + view.width / 2f) to (at[1] - origin[1] + view.height / 2f)
    }

    // ---- Fingers ----------------------------------------------------------

    fun down(finger: Int, name: String) = down(finger, centre(view(name)))

    fun down(finger: Int, at: Pair<Float, Float>) {
        if (fingers.isEmpty()) downAt = SystemClock.uptimeMillis()
        fingers[finger] = at
        send(if (fingers.size == 1) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_POINTER_DOWN, finger)
        settle()
    }

    fun up(finger: Int, at: Pair<Float, Float>? = null) {
        if (at != null) fingers[finger] = at
        send(if (fingers.size == 1) MotionEvent.ACTION_UP else MotionEvent.ACTION_POINTER_UP, finger)
        fingers.remove(finger)
        settle()
    }

    private fun send(action: Int, finger: Int) {
        val ids = fingers.keys.toList()
        val properties = Array(ids.size) { index ->
            MotionEvent.PointerProperties().apply {
                id = ids[index]
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val places = Array(ids.size) { index ->
            MotionEvent.PointerCoords().apply {
                x = fingers.getValue(ids[index]).first
                y = fingers.getValue(ids[index]).second
                pressure = 1f
                size = 1f
            }
        }
        val event = MotionEvent.obtain(
            downAt, SystemClock.uptimeMillis(), action or (ids.indexOf(finger) shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
            ids.size, properties, places, 0, 0, 1f, 1f, 0, 0, 0, 0,
        )
        root.dispatchTouchEvent(event)
        event.recycle()
    }

    fun tap(name: String) {
        // Scrolls to it first when it is further down a panel.
        view(name).let { it.requestRectangleOnScreen(Rect(0, 0, it.width, it.height), true) }
        settle()
        down(0, name)
        up(0)
        // Views that are not keys click a moment after the finger lifts.
        settle()
    }

    fun tapAt(at: Pair<Float, Float>) {
        down(0, at)
        up(0)
    }

    fun between(left: String, right: String): Pair<Float, Float> {
        val a = view(left)
        val b = view(right)
        val rightEdge = centre(a).first + a.width / 2f
        val leftEdge = centre(b).first - b.width / 2f
        check(leftEdge > rightEdge) { "no gap between $left and $right" }
        return (rightEdge + leftEdge) / 2f to centre(a).second
    }

    /** Types letters; a space is the space bar. */
    fun type(letters: String) {
        for (letter in letters) tap(if (letter == ' ') "Space" else letter.toString())
    }

    /** Presses and lifts the globe, holding it for the list of languages. */
    fun holdGlobe() {
        down(0, "Switch language")
        pause(600)
        up(0)
    }

    fun useFidelKeys() {
        // It opens with them when they were used last.
        if (views().any { it is FormsRow }) return
        holdGlobe()
        tap("Type in ፊደል")
    }

    /** The key with [letter] itself on the Fidel keys, not the same letter among the forms above. */
    fun letterKey(letter: Char): View {
        val name = "$letter, ${FidelAlphabet.spelling(FidelAlphabet.baseOf(letter), 0)}"
        return views().firstOrNull { it is KeyView && it.contentDescription?.toString() == name } ?: error("no key $name in ${names()}")
    }

    fun tapLetter(letter: Char) {
        down(0, centre(letterKey(letter)))
        up(0)
    }

    /** Types on the Fidel keys: each letter, then its form in the top row unless it is the first. */
    fun typeFidel(text: String) {
        for (char in text) {
            if (!FidelAlphabet.isFidel(char)) {
                tap(if (char == ' ') "Space" else char.toString())
                continue
            }
            tapLetter(FidelAlphabet.baseOf(char).toChar())
            if (FidelAlphabet.orderOf(char) != 0) tap("Change to $char")
        }
    }

    /** What the top row of the Fidel keys shows. */
    fun topRow(): String {
        val row = views().first { it is FormsRow } as ViewGroup
        val shown = (0 until row.childCount).map { row.getChildAt(it) as ViewGroup }.single { it.visibility == View.VISIBLE }
        return (0 until shown.childCount).map { shown.getChildAt(it) as TextView }.filter { it.visibility == View.VISIBLE }.joinToString("") { it.text }
    }

    fun close() = service.onWindowHidden()
}

/** Stands in for the phone's secure hardware, which a computer does not have. */
object FakeKeystore {
    val keys = ConcurrentHashMap<String, SecretKey>()

    fun install() {
        // Security belongs to the whole computer process, but Robolectric loads
        // the classes again for tests with other settings (real graphics). A
        // store left by those knows other classes than ours and cannot be used.
        if (Security.getProvider("AndroidKeyStore") is FakeProvider) return
        Security.removeProvider("AndroidKeyStore")
        Security.addProvider(FakeProvider())
    }

    class FakeProvider : Provider("AndroidKeyStore", 1.0, "Test keys") {
        init {
            put("KeyStore.AndroidKeyStore", Store::class.java.name)
            put("KeyGenerator.AES", Generator::class.java.name)
        }
    }

    class Generator : KeyGeneratorSpi() {
        private var alias = ""
        override fun engineInit(random: SecureRandom?) = Unit
        override fun engineInit(size: Int, random: SecureRandom?) = Unit
        override fun engineInit(spec: AlgorithmParameterSpec?, random: SecureRandom?) {
            alias = (spec as KeyGenParameterSpec).keystoreAlias
        }
        override fun engineGenerateKey(): SecretKey =
            KeyGenerator.getInstance("AES", "SunJCE").apply { init(256) }.generateKey().also { keys[alias] = it }
    }

    class Store : KeyStoreSpi() {
        override fun engineGetKey(alias: String, password: CharArray?): Key? = keys[alias]
        override fun engineIsKeyEntry(alias: String) = keys.containsKey(alias)
        override fun engineContainsAlias(alias: String) = keys.containsKey(alias)
        override fun engineAliases(): Enumeration<String> = Collections.enumeration(keys.keys)
        override fun engineSize() = keys.size
        override fun engineLoad(stream: InputStream?, password: CharArray?) = Unit
        override fun engineDeleteEntry(alias: String) { keys.remove(alias) }
        override fun engineGetEntry(alias: String, protection: java.security.KeyStore.ProtectionParameter?) =
            keys[alias]?.let { java.security.KeyStore.SecretKeyEntry(it) }
        override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null
        override fun engineGetCertificate(alias: String): Certificate? = null
        override fun engineGetCreationDate(alias: String) = Date(0)
        override fun engineSetKeyEntry(alias: String, key: Key, password: CharArray?, chain: Array<out Certificate>?) = Unit
        override fun engineSetKeyEntry(alias: String, key: ByteArray, chain: Array<out Certificate>?) = Unit
        override fun engineSetCertificateEntry(alias: String, certificate: Certificate) = Unit
        override fun engineIsCertificateEntry(alias: String) = false
        override fun engineGetCertificateAlias(certificate: Certificate): String? = null
        override fun engineStore(stream: OutputStream?, password: CharArray?) = Unit
    }
}
