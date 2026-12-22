package et.fidel.keyboard

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.DynamicDrawableSpan
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.ImageSpan
import androidx.core.graphics.ColorUtils
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputType
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.inputmethodservice.InputMethodService
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import et.fidel.engine.PersonalEntry
import et.fidel.engine.EthiopianDate
import et.fidel.engine.EthiopianCalendar
import et.fidel.engine.EthiopianDateFormat
import et.fidel.engine.EthiopianDateFormatter
import et.fidel.engine.Transliterator
import et.fidel.engine.Lexicon
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max

/**
 * The native IME. It is deliberately built with plain Android views: a React
 * Native root view is too heavy to start every time an edit field is focused.
 */
class FidelInputMethodService : InputMethodService() {
    private companion object {
        const val TAG = "FidelIME"

        /** The vowel each Fidel order carries, in order, then the wa form. */
        val ORDER_VOWELS = listOf("ä", "u", "i", "a", "e", "ə", "o", "wa")
    }

    private enum class Mode { AMHARIC, TIGRINYA, FIDEL, OROMO, ENGLISH, SYMBOLS }

    private val settings by lazy { KeyboardSettings(this) }
    private val store by lazy { EncryptedStore.getInstance(this) }
    private val engine by lazy { Transliterator.default() }
    private val tigrinyaEngine by lazy {
        Transliterator(
            Lexicon.loadTigrinyaDefault(),
            initialAGlottalOrder = et.fidel.engine.FidelAlphabet.ORDER_A,
        )
    }
    private val englishLexicon by lazy { Lexicon.loadEnglishDefault() }
    private val oromoLexicon by lazy { Lexicon.loadOromoDefault() }

    private var prefs = KeyboardPrefs("system", 48, true, true, true, true, true, true, "system", false)
    private var palette = KeyboardTheme.palette(false)
    private var keyHeightPx = 0
    private var candidateHeightPx = 0
    private var rootView: View? = null
    private var candidateBar: LinearLayout? = null
    private var candidateRow: LinearLayout? = null
    private var rawButton: TextView? = null
    private var emojiButton: TextView? = null
    private var voiceButton: TextView? = null
    private var body: LinearLayout? = null
    private var tibebBand: View? = null
    private var panel: KeyboardPanel? = null
    private var toolButtons: View? = null
    private var actionsDivider: View? = null
    private var candidateScroll: HorizontalScrollView? = null
    /** Orders of the Fidel consonant just typed, offered in the bar for one tap. */
    private var orderForms: List<String>? = null
    private var orderCommitted: String? = null
    private val orderTones = OrderTones()

    private var currentMode = Mode.AMHARIC
    private var returnMode = Mode.AMHARIC
    private var shift = false
    private var userRaw = false
    private var sensitiveField = false
    private var learningAllowed = true
    private var latinBuffer = ""
    private var compositionPrevious: String? = null
    private var candidates: List<String> = emptyList()

    @Volatile
    private var memory: List<PersonalEntry> = emptyList()
    private val memoryExecutor = Executors.newSingleThreadExecutor()
    private val voiceExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaRecorder: MediaRecorder? = null
    private var voiceFile: File? = null
    private var voiceRecording = false
    private var voiceBusy = false
    private var awaitingVoicePermission = false
    private var voiceLanguage: String? = null
    private var voiceAutoStop: Runnable? = null
    private var editorInfo: EditorInfo? = null

    private val isRaw: Boolean get() = sensitiveField || userRaw

    private val isTransliterationMode: Boolean
        get() = currentMode == Mode.AMHARIC || currentMode == Mode.TIGRINYA

    private fun transliterationEngine(mode: Mode = currentMode): Transliterator? = when (mode) {
        Mode.AMHARIC -> engine
        Mode.TIGRINYA -> tigrinyaEngine
        else -> null
    }

    private fun latinLexicon(mode: Mode = currentMode): Lexicon? = when (mode) {
        Mode.ENGLISH -> englishLexicon
        Mode.OROMO -> oromoLexicon
        else -> null
    }

    private fun languageCode(mode: Mode = currentMode): String = when (mode) {
        Mode.TIGRINYA -> "ti"
        else -> "am"
    }

    private fun personalFor(mode: Mode = currentMode) =
        memory.filter { it.language == languageCode(mode) }

    override fun onCreate() {
        super.onCreate()
        LegacyCloudCleanup.purge(this)
        prefs = settings.snapshot()
        palette = KeyboardTheme.palette(settings.isDark(this), prefs.keyboardStyle)
        keyHeightPx = dp(prefs.keyHeightDp)
        candidateHeightPx = dp(46)
        loadMemory()
        warmUp()
    }

    override fun onCreateInputView(): View {
        val started = SystemClock.elapsedRealtime()
        prefs = settings.snapshot()
        palette = KeyboardTheme.palette(settings.isDark(this), prefs.keyboardStyle)
        keyHeightPx = dp(prefs.keyHeightDp)
        val view = buildRoot()
        rootView = view
        applyWindowChrome()
        Log.i(TAG, "createInputView ${SystemClock.elapsedRealtime() - started} ms")
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        val started = SystemClock.elapsedRealtime()
        super.onStartInputView(info, restarting)
        editorInfo = info
        val previous = prefs
        val previousPalette = palette
        prefs = settings.snapshot()
        palette = KeyboardTheme.palette(settings.isDark(this), prefs.keyboardStyle)
        keyHeightPx = dp(prefs.keyHeightDp)

        sensitiveField = isSensitive(info)
        learningAllowed = prefs.learning && !sensitiveField && !hasNoPersonalisedLearning(info)
        loadMemory()
        latinBuffer = ""
        compositionPrevious = null
        candidates = emptyList()
        panel = null
        orderForms = null
        orderCommitted = null

        if (sensitiveField) {
            currentMode = Mode.AMHARIC
            shift = false
        } else if (currentMode == Mode.SYMBOLS) {
            currentMode = returnMode
        }

        // A preference or theme change needs a fresh window tree. This is the
        // only expensive operation, and it never runs on a normal key press.
        if (rootView == null || previous.keyHeightDp != prefs.keyHeightDp || previousPalette != palette) {
            setInputView(buildRoot().also { rootView = it })
        } else {
            renderBody()
            updateCandidates()
        }
        applyWindowChrome()
        Log.i(TAG, "startInputView ${SystemClock.elapsedRealtime() - started} ms")
    }

    override fun onFinishInput() {
        super.onFinishInput()
        cancelVoiceRecording()
        latinBuffer = ""
        compositionPrevious = null
        candidates = emptyList()
        panel = null
        shift = false
        editorInfo = null
    }

    override fun onWindowHidden() {
        cancelVoiceRecording()
        super.onWindowHidden()
    }

    override fun onDestroy() {
        cancelVoiceRecording()
        awaitingVoicePermission = false
        VoicePermissionBridge.clear()
        memoryExecutor.shutdownNow()
        voiceExecutor.shutdownNow()
        mainHandler.removeCallbacksAndMessages(null)
        orderTones.release()
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    /**
     * Samsung and other OEMs paint the area below the IME white by default.
     * Match it to the keyboard background and pick navigation icons that read
     * on it, otherwise the gesture bar and the hide-keyboard chevron look
     * detached from the keyboard.
     */
    private fun applyWindowChrome() {
        val dialogWindow = window?.window ?: return
        dialogWindow.navigationBarColor = palette.keyboardBackground
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isNavigationBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(dialogWindow, dialogWindow.decorView)
            .isAppearanceLightNavigationBars = !palette.dark
    }

    private fun warmUp() {
        // First-open latency is dominated by loading the lexicons and building
        // the view. Move the data loading off the critical path; the service is
        // usually created when the keyboard is enabled, well before a field is
        // focused.
        memoryExecutor.execute {
            runCatching {
                engine.suggestions(null, limit = 1)
                tigrinyaEngine.suggestions(null, limit = 1)
                englishLexicon.commonPhrases(limit = 1)
                oromoLexicon.commonPhrases(limit = 1)
            }
        }
    }

    private fun loadMemory() {
        memoryExecutor.execute {
            runCatching {
                store.allMemory(limit = 3000).map {
                    PersonalEntry(it.latin, it.fidel, it.count, it.language)
                }
            }.onSuccess { memory = it }
        }
    }

    private fun buildRoot(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val candidateBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // Transparent so the bar sits on the same textured ground as the keys.
            setPadding(dp(4), 0, dp(4), 0)
        }
        candidateRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            // Lets the order row stretch its cells across the whole bar.
            isFillViewport = true
            addView(candidateRow)
        }
        candidateScroll = scroll
        // Tools sit at the start of the bar while no word is being typed, and
        // step aside for suggestions as soon as one is.
        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                makeActionButton(null, R.drawable.ic_key_calendar, "Ethiopian calendar") { openCalendarPanel() },
                LinearLayout.LayoutParams(dp(44), candidateHeightPx),
            )
            addView(
                makeActionButton(null, R.drawable.ic_key_scan, "Scan text with the camera") { openScanner() },
                LinearLayout.LayoutParams(dp(44), candidateHeightPx),
            )
            addView(
                View(this@FidelInputMethodService).apply { setBackgroundColor(palette.divider) },
                LinearLayout.LayoutParams(dp(1), dp(24)).apply { setMargins(dp(4), 0, dp(2), 0) },
            )
        }
        toolButtons = tools
        candidateBar.addView(tools)
        candidateBar.addView(scroll, LinearLayout.LayoutParams(0, candidateHeightPx, 1f))
        // A hairline separates suggestions from the bar's fixed actions.
        actionsDivider = View(this).apply { setBackgroundColor(palette.divider) }
        candidateBar.addView(
            actionsDivider,
            LinearLayout.LayoutParams(dp(1), dp(24)).apply { setMargins(dp(4), 0, dp(4), 0) },
        )
        rawButton = makeActionButton("abc", null, "Toggle raw Latin mode") {
            if (!sensitiveField) {
                if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
                userRaw = !userRaw
                shift = false
                updateRawButton()
                renderBody()
                updateCandidates()
            }
        }
        voiceButton = makeActionButton(null, R.drawable.ic_key_mic, "Cloud voice typing") {
            onVoiceButton()
        }
        emojiButton = makeActionButton(null, R.drawable.ic_key_emoji, "Emoji and stickers") {
            if (panel == null) {
                panel = EmojiStickerPanel(
                    service = this,
                    palette = palette,
                    onEmoji = { insertEmoji(it) },
                    onSticker = { sendSticker(it) },
                    onClose = { closePanel() },
                )
                candidateBar?.visibility = View.GONE
                renderBody()
            } else {
                closePanel()
            }
        }
        candidateBar.addView(
            rawButton,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(32)).apply {
                setMargins(dp(2), 0, dp(4), 0)
            },
        )
        candidateBar.addView(voiceButton, LinearLayout.LayoutParams(dp(46), candidateHeightPx))
        candidateBar.addView(emojiButton, LinearLayout.LayoutParams(dp(46), candidateHeightPx))
        this.candidateBar = candidateBar

        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(candidateBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, candidateHeightPx,
        ))
        if (palette.festive) {
            tibebBand = View(this).apply { background = TibebBandDrawable(dp(14).toFloat()) }
            root.addView(tibebBand, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(8),
            ))
        }
        root.addView(body, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        renderBody()
        updateCandidates()
        return root
    }

    private fun renderBody() {
        val body = body ?: return
        body.removeAllViews()
        val panel = panel
        if (panel != null) {
            body.addView(panel.view)
            candidateBar?.visibility = View.GONE
            tibebBand?.visibility = View.GONE
            return
        }
        candidateBar?.visibility = View.VISIBLE
        tibebBand?.visibility = View.VISIBLE
        body.addView(
            when (currentMode) {
                Mode.AMHARIC, Mode.TIGRINYA -> buildQwerty(modernEthiopic = true)
                Mode.FIDEL -> buildFidelKeyboard()
                Mode.OROMO, Mode.ENGLISH -> buildQwerty(modernEthiopic = false)
                Mode.SYMBOLS -> buildSymbols()
            },
        )
    }

    private fun buildQwerty(modernEthiopic: Boolean): View {
        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            setPadding(dp(2), dp(2), dp(2), dp(3))
        }

        val rows = listOf(
            "qwertyuiop".map { it.toString() },
            "asdfghjkl".map { it.toString() },
            buildList {
                add("⇧")
                addAll("zxcvbnm".map { it.toString() })
                add("⌫")
            },
            // The globe sits bottom-left, right above the system hide-keyboard arrow.
            listOf("🌐", "?123", ",", " ", ".", "⏎"),
        )

        rows.forEachIndexed { rowIndex, labels ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, keyHeightPx,
                )
            }
            labels.forEach { rawLabel ->
                val isFunction = rawLabel in setOf("⇧", "⌫", "?123", "🌐", "⏎")
                val display = if (rawLabel.length == 1 && rawLabel[0].isLetter() && shift) {
                    rawLabel.uppercase()
                } else {
                    rawLabel
                }
                val weight = when (rawLabel) {
                    " " -> 3.6f
                    "⇧", "⌫" -> 1.35f
                    "⏎", "?123" -> 1.4f
                    "🌐" -> 1.15f
                    else -> 1f
                }
                val key = makeKey(display, isFunction)
                if (rawLabel.length == 1 && rawLabel[0].isLetter()) {
                    key.setOnClickListener {
                        feedback()
                        onCharacter(display)
                    }
                } else {
                    key.setOnClickListener {
                        feedback()
                        handleKey(rawLabel)
                    }
                }
                row.addView(key, keyParams(weight))
            }
            keyboard.addView(row)
            if (rowIndex == 0) {
                // Keep rounded punctuation labels from inheriting Latin caps.
                row.contentDescription = if (modernEthiopic) "Amharic Latin keyboard" else "English keyboard"
            }
        }
        return keyboard
    }

    private fun buildFidelKeyboard(): View {
        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            setPadding(dp(2), dp(2), dp(2), dp(3))
        }
        val rows = listOf(
            listOf(0x1200, 0x1208, 0x1210, 0x1218, 0x1228, 0x1230, 0x1238, 0x1240, 0x1260, 0x1268),
            listOf(0x1270, 0x1278, 0x1290, 0x1298, 0x12A8, 0x12B8, 0x12C8, 0x12D8, 0x12E0, 0x12E8),
            listOf(0x12F0, 0x1300, 0x1308, 0x1320, 0x1328, 0x1330, 0x1338, 0x1348, 0x1350),
        )

        rows.forEachIndexed { index, bases ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, keyHeightPx,
                )
            }
            bases.forEach { base ->
                // The ቀ key also exposes the Tigrinya ቐ row through its picker.
                val forms = if (base == 0x1240) {
                    et.fidel.engine.FidelAlphabet.row(base) + et.fidel.engine.FidelAlphabet.row(0x1250)
                } else {
                    et.fidel.engine.FidelAlphabet.row(base)
                }
                val key = makeKey(forms[0], false)
                key.contentDescription = "${forms[0]}, then pick another order above the keys"
                key.setOnClickListener {
                    feedback(order = 0)
                    typeFidel(forms)
                }
                row.addView(key, keyParams(1f))
            }
            if (index == 2) {
                val backspace = makeKey("⌫", true)
                backspace.setOnClickListener {
                    feedback()
                    onBackspace()
                }
                row.addView(backspace, keyParams(1.1f))
            }
            keyboard.addView(row)
        }

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, keyHeightPx,
            )
        }
        listOf("🌐" to 1.15f, "?123" to 1.35f, "፣" to 1f, "።" to 1f, " " to 3.6f, "⏎" to 1.4f)
            .forEach { (label, weight) ->
                val key = makeKey(label, label in setOf("?123", "🌐", "⏎"))
                key.setOnClickListener {
                    feedback()
                    handleKey(label)
                }
                bottom.addView(key, keyParams(weight))
            }
        keyboard.addView(bottom)
        return keyboard
    }

    private fun buildSymbols(): View {
        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            setPadding(dp(2), dp(2), dp(2), dp(3))
        }
        val rows = listOf(
            "1234567890".map { it.toString() },
            listOf("፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱", "፲"),
            listOf("፳", "፴", "፵", "፶", "፷", "፸", "፹", "፺", "፻", "፼"),
            listOf("።", "፣", "፤", "፥", "፦", "?", "!", ".", ",", ":"),
        )
        rows.forEach { labels ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, keyHeightPx,
                )
            }
            labels.forEach { label ->
                val key = makeKey(label, false)
                key.setOnClickListener {
                    feedback()
                    if (label in setOf(".", ",", ":", "?", "!")) onSymbol(label) else commitDirect(label)
                }
                row.addView(key, keyParams(1f))
            }
            keyboard.addView(row)
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, keyHeightPx,
            )
        }
        listOf("🌐" to 1.05f, "ABC" to 1.3f, "ቀን" to 1.15f, " " to 3.4f, "⌫" to 1.2f, "⏎" to 1.3f)
            .forEach { (label, weight) ->
                val key = makeKey(label, true)
                key.setOnClickListener {
                    feedback()
                    handleKey(label)
                }
                bottom.addView(key, keyParams(weight))
            }
        keyboard.addView(bottom)
        return keyboard
    }

    private fun makeKey(label: String, functionKey: Boolean): TextView {
        // The space bar always reads as a letter key, so its mode label shows.
        val function = functionKey && label != " "
        val raised = palette.style == KeyStyle.RAISED
        val ink = if (function) palette.functionKeyText else palette.keyText
        return KeyView(this, if (raised) keyDepthPx() else 0).apply {
            text = label
            textSize = if (label.length > 1 && function) 15f else 21f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setTextColor(ink)
            isClickable = true
            isFocusable = true
            includeFontPadding = false
            contentDescription = keyDescription(label)
            background = if (raised) {
                KeyArt.raisedKey(
                    face = if (function) palette.functionKey else palette.key,
                    highlight = if (function) palette.functionKeyHighlight else palette.keyHighlight,
                    pressedFace = if (function) palette.functionKeyPressed else palette.keyPressed,
                    edge = if (function) palette.functionKeyEdge else palette.keyEdge,
                    radiusPx = dp(9).toFloat(),
                    depthPx = keyDepthPx(),
                    onePx = dp(1),
                    // A bright rim outlines keys at night; keep it faint there.
                    rimAlpha = if (palette.dark) 26 else 90,
                    grain = Grain.tile(resources.displayMetrics.density, palette.dark),
                )
            } else {
                pressableBackground(
                    if (function) palette.functionKey else palette.key,
                    if (function) palette.functionKeyPressed else palette.keyPressed,
                )
            }
            setPadding(0, 0, 0, 0)
            iconFor(label)?.let { icon ->
                text = ""
                setIcon(this, icon, ink)
            }
            if (label == " ") {
                // The rubric mark: the active mode, in red, on the space bar.
                val mode = modeLabel()
                text = if (palette.festive) gennaSpaceLabel(mode) else mode
                textSize = 13f
                setTextColor(palette.rubric)
                contentDescription = if (mode.isEmpty()) "Space" else "Space, $mode"
            }
        }
    }

    private fun keyDepthPx(): Int = dp(4)

    /** The Genna star before the mode name on the space bar. */
    private fun gennaSpaceLabel(mode: String): CharSequence {
        val star = ContextCompat.getDrawable(this, R.drawable.ic_genna_star)?.mutate() ?: return mode
        val size = dp(16)
        star.setBounds(0, 0, size, size)
        val align = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            DynamicDrawableSpan.ALIGN_CENTER
        } else {
            DynamicDrawableSpan.ALIGN_BOTTOM
        }
        return SpannableString("*  $mode").apply {
            setSpan(ImageSpan(star, align), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun groundDrawable(): Drawable = when {
        palette.festive -> WeaveDrawable(palette.keyboardBackground, Color.argb(20, 120, 70, 30), dp(6))
        palette.style == KeyStyle.RAISED ->
            GrainyGround(palette.keyboardBackground, Grain.tile(resources.displayMetrics.density, palette.dark))
        else -> ColorDrawable(palette.keyboardBackground)
    }

    private fun keyParams(weight: Float): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
            setMargins(dp(2), dp(2), dp(2), dp(2))
        }

    private fun makeActionButton(
        label: String?,
        iconRes: Int?,
        description: String,
        onClick: () -> Unit,
    ): TextView =
        TextView(this).apply {
            gravity = Gravity.CENTER
            contentDescription = description
            isClickable = true
            if (iconRes != null) {
                text = ""
                setIcon(this, iconRes, palette.keyText)
                background = pressableBackground(Color.TRANSPARENT, palette.keyPressed)
            } else {
                // Text actions (the abc / ፊደል switch) read as a small pill.
                text = label
                textSize = 14f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(palette.functionKeyText)
                setPadding(dp(12), 0, dp(12), 0)
                background = pressableBackground(palette.functionKey, palette.functionKeyPressed)
            }
            setOnClickListener {
                feedback()
                onClick()
            }
        }

    /** Draws a vector icon centred on a key or bar button, tinted to [color]. */
    private fun setIcon(view: TextView, iconRes: Int, color: Int) {
        view.foreground = ContextCompat.getDrawable(this, iconRes)?.mutate()?.apply { setTint(color) }
        view.foregroundGravity = Gravity.CENTER
    }

    private fun iconFor(label: String): Int? = when (label) {
        "⇧" -> if (shift) R.drawable.ic_key_shift_on else R.drawable.ic_key_shift
        "⌫" -> R.drawable.ic_key_backspace
        "🌐" -> R.drawable.ic_key_globe
        "⏎" -> R.drawable.ic_key_enter
        else -> null
    }

    /** The active typing mode, shown on the space bar. */
    private fun modeLabel(): String = when (if (currentMode == Mode.SYMBOLS) returnMode else currentMode) {
        Mode.AMHARIC -> if (isRaw) "abc" else "አማርኛ"
        Mode.TIGRINYA -> if (isRaw) "abc" else "ትግርኛ"
        Mode.FIDEL -> "ፊደል"
        Mode.OROMO -> "Oromoo"
        Mode.ENGLISH -> "English"
        Mode.SYMBOLS -> ""
    }

    private fun updateRawButton() {
        val raw = rawButton ?: return
        raw.visibility = if (isTransliterationMode && !sensitiveField) View.VISIBLE else View.GONE
        raw.text = if (isRaw) "ፊደል" else "abc"
        raw.contentDescription = if (isRaw) "Switch back to Fidel" else "Raw Latin mode"
    }

    private fun onVoiceButton() {
        if (voiceBusy) {
            Toast.makeText(this, "Still transcribing…", Toast.LENGTH_SHORT).show()
            return
        }
        if (voiceRecording) {
            stopVoiceRecording()
            return
        }
        if (sensitiveField) return
        if (!CloudBackend.isConfigured) {
            Toast.makeText(
                this,
                "Cloud voice is unavailable in this build.",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        if (
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            awaitingVoicePermission = true
            VoicePermissionBridge.onGranted = {
                if (awaitingVoicePermission) {
                    awaitingVoicePermission = false
                    Toast.makeText(
                        this,
                        "Microphone ready. Tap the mic again to record.",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            VoicePermissionBridge.onDenied = {
                awaitingVoicePermission = false
                Toast.makeText(this, "Microphone permission is needed for voice typing.", Toast.LENGTH_LONG)
                    .show()
            }
            startActivity(
                Intent(this, VoicePermissionActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        showVoiceConsent()
    }

    private fun showVoiceConsent() {
        if (!CloudBackend.isConfigured || sensitiveField) return
        showImeDialog(
            AlertDialog.Builder(this)
                .setTitle("Upload audio to Fidel voice service?")
                .setMessage(
                    "This short recording will be sent to Fidel's voice service for " +
                        "transcription. It is deleted from this phone after the request.",
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Record") { _, _ -> startVoiceRecording() },
        )
    }

    private fun startVoiceRecording() {
        if (voiceRecording || voiceBusy || sensitiveField) return
        if (!CloudBackend.isConfigured) return
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = true)

        val file = File(cacheDir, "fidel-voice-${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            MediaRecorder()
        }
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(16_000)
            recorder.setAudioEncodingBitRate(64_000)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
        } catch (error: Exception) {
            Log.w(TAG, "voice recorder start failed", error)
            runCatching { recorder.release() }
            file.delete()
            Toast.makeText(this, "Could not start the microphone.", Toast.LENGTH_LONG).show()
            updateVoiceButton()
            return
        }

        mediaRecorder = recorder
        voiceFile = file
        voiceLanguage = voiceLanguageCode()
        voiceRecording = true
        Toast.makeText(this, "Listening… tap the mic again to stop.", Toast.LENGTH_SHORT).show()
        updateVoiceButton()

        val autoStop = Runnable { if (voiceRecording) stopVoiceRecording() }
        voiceAutoStop = autoStop
        mainHandler.postDelayed(autoStop, 60_000)
    }

    private fun stopVoiceRecording() {
        if (!voiceRecording) return
        voiceRecording = false
        voiceAutoStop?.let { mainHandler.removeCallbacks(it) }
        voiceAutoStop = null

        val recorder = mediaRecorder
        mediaRecorder = null
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }

        val file = voiceFile
        voiceFile = null
        if (file == null || !file.exists() || file.length() < 100L) {
            file?.delete()
            Toast.makeText(this, "Recording was too short.", Toast.LENGTH_SHORT).show()
            voiceBusy = false
            updateVoiceButton()
            return
        }

        voiceBusy = true
        updateVoiceButton()
        Toast.makeText(this, "Transcribing…", Toast.LENGTH_SHORT).show()
        val language = voiceLanguage
        voiceExecutor.execute {
            try {
                val text = CloudVoiceClient.transcribe(this, file, language)
                mainHandler.post {
                    voiceBusy = false
                    if (text.isNotBlank()) {
                        currentInputConnection?.commitText(text.trim() + " ", 1)
                    }
                    updateCandidates()
                    updateVoiceButton()
                }
            } catch (error: Exception) {
                Log.w(TAG, "cloud voice failed", error)
                val message = error.message?.take(180) ?: "Cloud voice failed"
                mainHandler.post {
                    voiceBusy = false
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    updateCandidates()
                    updateVoiceButton()
                }
            } finally {
                file.delete()
            }
        }
    }

    private fun cancelVoiceRecording() {
        voiceAutoStop?.let { mainHandler.removeCallbacks(it) }
        voiceAutoStop = null
        val recorder = mediaRecorder
        mediaRecorder = null
        if (voiceRecording) {
            runCatching { recorder?.stop() }
        }
        runCatching { recorder?.release() }
        voiceRecording = false
        voiceFile?.delete()
        voiceFile = null
        updateVoiceButton()
    }

    private fun voiceLanguageCode(): String? = when (currentMode) {
        Mode.AMHARIC, Mode.FIDEL -> "am"
        Mode.TIGRINYA -> "ti"
        Mode.OROMO -> "om"
        Mode.ENGLISH -> "en"
        Mode.SYMBOLS -> null
    }

    private fun updateVoiceButton() {
        val button = voiceButton ?: return
        button.visibility = if (sensitiveField) View.GONE else View.VISIBLE
        when {
            voiceBusy -> {
                button.foreground = null
                button.text = "…"
            }
            voiceRecording -> {
                button.text = ""
                setIcon(button, R.drawable.ic_key_stop, palette.rubric)
            }
            else -> {
                button.text = ""
                setIcon(button, R.drawable.ic_key_mic, palette.keyText)
            }
        }
        button.contentDescription = when {
            voiceBusy -> "Transcribing"
            voiceRecording -> "Stop recording"
            else -> "Cloud voice typing"
        }
        button.isEnabled = !voiceBusy
    }

    private fun renderCandidates(items: List<String>) {
        val row = candidateRow ?: return
        row.removeAllViews()
        updateRawButton()
        updateVoiceButton()
        val forms = orderForms
        if (forms != null) {
            renderOrders(row, forms)
            return
        }
        actionsDivider?.visibility = View.VISIBLE
        emojiButton?.visibility = View.VISIBLE
        toolButtons?.visibility = if (latinBuffer.isEmpty() && !sensitiveField) View.VISIBLE else View.GONE
        if (items.isEmpty()) {
            row.addView(TextView(this).apply {
                text = candidateHint()
                textSize = 13f
                setTextColor(palette.hint)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
            })
            return
        }
        items.forEachIndexed { index, candidate ->
            val chip = TextView(this).apply {
                text = candidate
                textSize = 17f
                // The first candidate is what the space bar will commit.
                if (index == 0 && latinBuffer.isNotEmpty()) {
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                gravity = Gravity.CENTER
                setTextColor(palette.candidateText)
                includeFontPadding = false
                setPadding(dp(10), dp(3), dp(10), dp(3))
                background = pressableBackground(Color.TRANSPARENT, palette.keyPressed)
                contentDescription = "Candidate $candidate"
                setOnClickListener {
                    feedback()
                    commitCandidate(candidate)
                }
            }
            row.addView(chip, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(34),
            ).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
    }

    /**
     * Types the first order at once, then lays every order of that consonant
     * across the bar, so any other order is one more tap.
     */
    private fun typeFidel(forms: List<String>) {
        commitDirect(forms[0])
        orderForms = forms.filter { Character.isDefined(it.codePointAt(0)) }
        orderCommitted = forms[0]
        renderCandidates(candidates)
    }

    /** Swaps the consonant just typed for the chosen order. */
    private fun pickOrder(form: String) {
        val typed = orderCommitted
        val inputConnection = currentInputConnection
        if (typed != null && inputConnection != null &&
            inputConnection.getTextBeforeCursor(typed.length, 0)?.toString() == typed
        ) {
            inputConnection.beginBatchEdit()
            inputConnection.deleteSurroundingText(typed.length, 0)
            inputConnection.commitText(form, 1)
            inputConnection.endBatchEdit()
        } else {
            // The cursor moved since the key was typed: add the order instead.
            inputConnection?.commitText(form, 1)
        }
        clearOrders()
        updateCandidates()
    }

    private fun clearOrders() {
        if (orderForms == null) return
        orderForms = null
        orderCommitted = null
    }

    private fun renderOrders(row: LinearLayout, forms: List<String>) {
        toolButtons?.visibility = View.GONE
        actionsDivider?.visibility = View.GONE
        voiceButton?.visibility = View.GONE
        emojiButton?.visibility = View.GONE
        rawButton?.visibility = View.GONE
        val fits = forms.size <= 8
        forms.forEachIndexed { index, form ->
            // The ቀ key carries a second row (ቐ); its orders repeat the vowels.
            val order = index % 8
            val vowel = ORDER_VOWELS[order]
            val label = SpannableString("$form\n$vowel").apply {
                val start = form.length + 1
                setSpan(AbsoluteSizeSpan(11, true), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(palette.hint), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val cell = TextView(this).apply {
                text = label
                textSize = 20f
                gravity = Gravity.CENTER
                includeFontPadding = false
                setLineSpacing(0f, 0.9f)
                setTextColor(palette.keyText)
                background = orderBackground(order, typed = index == 0)
                contentDescription = if (index == 0) "$form, $vowel, typed" else "Change to $form, $vowel"
                setOnClickListener {
                    feedback(order = order)
                    if (index == 0) {
                        clearOrders()
                        updateCandidates()
                    } else {
                        pickOrder(form)
                    }
                }
            }
            val params = if (fits) {
                LinearLayout.LayoutParams(0, dp(42), 1f)
            } else {
                LinearLayout.LayoutParams(dp(44), dp(42))
            }
            row.addView(cell, params.apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        candidateScroll?.scrollTo(0, 0)
    }

    /**
     * One shade per order: the key colour deepens a step toward the ink from
     * ä to o, so each order keeps the same tone on every consonant. The wa
     * form stays plain, and the order already typed gets an ink ring.
     */
    private fun orderBackground(order: Int, typed: Boolean): StateListDrawable {
        val depth = if (order < 7) order * 0.03f else 0f
        val face = ColorUtils.blendARGB(palette.key, palette.keyText, depth)
        fun shape(color: Int) = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(color)
            // A hairline keeps the deeper shades reading as keys on the ground.
            if (typed) setStroke(dp(2), palette.keyText) else setStroke(dp(1), palette.divider)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), shape(palette.keyPressed))
            addState(intArrayOf(), shape(face))
        }
    }

    private fun candidateHint(): String = when {
        sensitiveField -> "🔒 Private field — suggestions off"
        !prefs.suggestions -> "Suggestions off"
        currentMode == Mode.SYMBOLS -> "ፊደልና ቁጥሮች"
        isRaw -> "Raw mode — Latin letters as typed"
        currentMode == Mode.ENGLISH -> "Type in English"
        currentMode == Mode.OROMO -> "Type in Afaan Oromoo"
        else -> "በላቲን ፊደል ይጻፉ · type Latin letters"
    }

    private fun updateCandidates() {
        if (panel != null) return
        candidates = when {
            !prefs.suggestions || sensitiveField || currentMode == Mode.SYMBOLS -> emptyList()
            latinBuffer.isNotEmpty() -> {
                val translationEngine = transliterationEngine()
                if (translationEngine != null) {
                    translationEngine.candidates(
                        latinBuffer,
                        compositionPrevious,
                        personalFor(),
                        limit = 3,
                    )
                } else {
                    latinLexicon()?.complete(
                        latinBuffer,
                        compositionPrevious?.lowercase(),
                        limit = 3,
                        caseSensitive = false,
                    ).orEmpty()
                }
            }
            !isTransliterationMode && latinLexicon() != null -> {
                val dictionary = latinLexicon()!!
                val previous = previousWordFromText()?.lowercase()
                val predicted = if (previous == null) emptyList() else dictionary.predictNext(previous, 4)
                (predicted + dictionary.commonPhrases(4)).distinct().take(3)
            }
            isRaw -> emptyList()
            else -> transliterationEngine()?.suggestions(previousWordFromText(), limit = 3).orEmpty()
        }
        renderCandidates(candidates)
    }

    private fun onCharacter(label: String) {
        when (currentMode) {
            Mode.AMHARIC, Mode.TIGRINYA -> {
                if (isRaw) {
                    commitDirect(label)
                } else {
                    appendLatin(label)
                }
            }
            Mode.ENGLISH, Mode.OROMO -> appendLatinWord(label)
            Mode.FIDEL -> commitDirect(label)
            Mode.SYMBOLS -> commitDirect(label)
        }
    }

    private fun appendLatin(letter: String) {
        if (latinBuffer.isEmpty()) compositionPrevious = previousWordFromText()
        if (latinBuffer.length >= 80) return
        latinBuffer += letter
        updateComposing()
    }

    private fun appendLatinWord(letter: String) {
        if (latinBuffer.isEmpty()) compositionPrevious = previousWordFromText()
        if (latinBuffer.length >= 80) return
        latinBuffer += letter
        if (shift) {
            shift = false
            renderBody()
        }
        updateComposing()
    }

    private fun updateComposing() {
        val inputConnection = currentInputConnection
        if (latinBuffer.isEmpty()) {
            inputConnection?.setComposingText("", 1)
            compositionPrevious = null
            updateCandidates()
            return
        }
        val translationEngine = transliterationEngine()
        if (translationEngine != null) {
            val result = translationEngine.candidates(
                latinBuffer,
                compositionPrevious,
                personalFor(),
                limit = 3,
            )
            candidates = result
            inputConnection?.setComposingText(result.firstOrNull() ?: latinBuffer, 1)
        } else {
            candidates = latinLexicon()?.complete(
                latinBuffer,
                compositionPrevious?.lowercase(),
                limit = 3,
                caseSensitive = false,
            ).orEmpty()
            inputConnection?.setComposingText(latinBuffer, 1)
        }
        renderCandidates(candidates)
    }

    private fun commitCandidate(candidate: String) {
        if (latinBuffer.isNotEmpty()) {
            commitBufferWord(candidate, trailingSpace = true)
        } else {
            feedbackNoop()
            currentInputConnection?.commitText("$candidate ", 1)
            updateCandidates()
        }
    }

    private fun commitBufferWord(word: String, trailingSpace: Boolean) {
        val inputConnection = currentInputConnection ?: return
        feedbackNoop()
        inputConnection.commitText(word + if (trailingSpace) " " else "", 1)
        if (isTransliterationMode && !isRaw) learn(latinBuffer, word, languageCode())
        latinBuffer = ""
        compositionPrevious = null
        shift = false
        candidates = emptyList()
        updateCandidates()
    }

    private fun onSpace() {
        if (latinBuffer.isNotEmpty()) {
            val word = when {
                currentMode == Mode.ENGLISH -> preferredEnglishWord()
                isTransliterationMode -> candidates.firstOrNull()
                    ?: transliterationEngine()?.toFidel(latinBuffer, compositionPrevious)
                    ?: latinBuffer
                else -> latinBuffer
            }
            commitBufferWord(word, trailingSpace = true)
        } else {
            currentInputConnection?.commitText(" ", 1)
            updateCandidates()
        }
    }

    private fun preferredEnglishWord(): String {
        val typed = latinBuffer
        if (!prefs.autocorrect || typed.isEmpty()) return typed
        val completion = candidates.firstOrNull() ?: return typed
        if (completion.length <= typed.length || !completion.lowercase().startsWith(typed.lowercase())) {
            return typed
        }
        return if (typed.first().isUpperCase()) {
            completion.replaceFirstChar { it.uppercase() }
        } else {
            completion
        }
    }

    private fun onEnter() {
        if (latinBuffer.isNotEmpty()) {
            val word = when {
                currentMode == Mode.ENGLISH -> preferredEnglishWord()
                isTransliterationMode -> candidates.firstOrNull()
                    ?: transliterationEngine()?.toFidel(latinBuffer, compositionPrevious)
                    ?: latinBuffer
                else -> latinBuffer
            }
            commitBufferWord(word, trailingSpace = false)
        }
        if (!sendDefaultEditorAction(true)) {
            currentInputConnection?.commitText("\n", 1)
        }
        updateCandidates()
    }

    private fun onBackspace() {
        clearOrders()
        val inputConnection = currentInputConnection
        if (latinBuffer.isNotEmpty()) {
            latinBuffer = latinBuffer.substring(0, latinBuffer.offsetByCodePoints(latinBuffer.length, -1))
            if (latinBuffer.isEmpty()) {
                compositionPrevious = null
                inputConnection?.setComposingText("", 1)
                updateCandidates()
            } else {
                updateComposing()
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                inputConnection?.deleteSurroundingTextInCodePoints(1, 0)
            } else {
                inputConnection?.deleteSurroundingText(1, 0)
            }
            updateCandidates()
        }
    }

    private fun onPunctuation(label: String) {
        if (latinBuffer.isNotEmpty()) {
            val word = when {
                currentMode == Mode.ENGLISH -> preferredEnglishWord()
                isTransliterationMode -> candidates.firstOrNull()
                    ?: transliterationEngine()?.toFidel(latinBuffer, compositionPrevious)
                    ?: latinBuffer
                else -> latinBuffer
            }
            commitBufferWord(word, trailingSpace = false)
        }
        val mapped = if (
            label == "," && currentMode == Mode.AMHARIC && !isRaw && prefs.commaToFidel
        ) "፣" else label
        currentInputConnection?.commitText(mapped, 1)
        updateCandidates()
    }

    private fun onSymbol(label: String) {
        if (label == ":") {
            val inputConnection = currentInputConnection
            val before = inputConnection?.getTextBeforeCursor(1, 0)?.toString()
            if (before == ":" && returnMode != Mode.ENGLISH && returnMode != Mode.OROMO) {
                inputConnection?.deleteSurroundingText(1, 1)
                inputConnection?.commitText("።", 1)
            } else {
                inputConnection?.commitText(":", 1)
            }
            return
        }
        if (
            label == "," &&
            (returnMode == Mode.AMHARIC || returnMode == Mode.TIGRINYA) &&
            prefs.commaToFidel
        ) {
            commitDirect("፣")
            return
        }
        commitDirect(label)
    }

    private fun handleKey(label: String) {
        clearOrders()
        when (label) {
            "⇧" -> {
                shift = !shift
                renderBody()
            }
            "⌫" -> onBackspace()
            "?123" -> {
                if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
                returnMode = if (currentMode == Mode.SYMBOLS) returnMode else currentMode
                currentMode = Mode.SYMBOLS
                shift = false
                closePanel()
                renderBody()
                updateCandidates()
            }
            "ABC" -> {
                currentMode = returnMode
                shift = false
                renderBody()
                updateCandidates()
            }
            "🌐" -> cycleLanguage()
            "ቀን" -> commitDirect(
                EthiopianDateFormatter.format(
                    EthiopianCalendar.today(),
                    EthiopianDateFormat.ARABIC_NUMERALS,
                ),
            )
            " " -> onSpace()
            "⏎" -> onEnter()
            "," -> onPunctuation(",")
            "." -> onPunctuation(".")
            else -> onCharacter(label)
        }
    }

    private fun cycleLanguage() {
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        val base = if (currentMode == Mode.SYMBOLS) returnMode else currentMode
        currentMode = when (base) {
            Mode.AMHARIC -> Mode.TIGRINYA
            Mode.TIGRINYA -> Mode.FIDEL
            Mode.FIDEL -> Mode.OROMO
            Mode.OROMO -> Mode.ENGLISH
            Mode.ENGLISH -> Mode.AMHARIC
            Mode.SYMBOLS -> Mode.AMHARIC
        }
        returnMode = currentMode
        shift = false
        closePanel()
        renderBody()
        updateCandidates()
    }

    private fun flushPending(trailingSpace: Boolean) {
        if (latinBuffer.isEmpty()) return
        val word = when {
            currentMode == Mode.ENGLISH -> preferredEnglishWord()
            isTransliterationMode -> candidates.firstOrNull()
                ?: transliterationEngine()?.toFidel(latinBuffer, compositionPrevious)
                ?: latinBuffer
            else -> latinBuffer
        }
        commitBufferWord(word, trailingSpace)
    }

    private fun commitDirect(text: String) {
        clearOrders()
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        currentInputConnection?.commitText(text, 1)
        updateCandidates()
    }

    private fun insertEmoji(emoji: String) {
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        currentInputConnection?.commitText(emoji, 1)
        updateCandidates()
    }

    private fun sendSticker(item: StickerItem) {
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        StickerCommitter.send(this, item)
    }

    private fun openCalendarPanel() {
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        panel = CalendarPanel(
            context = this,
            palette = palette,
            onInsert = { text ->
                commitDirect(text)
                closePanel()
            },
            onClose = { closePanel() },
        )
        renderBody()
    }

    /** Opens Fidel's Scan screen with the camera; the text can be copied back from there. */
    private fun openScanner() {
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("fidelkeyboard://scan?capture=1")).apply {
            setPackage(packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            requestHideSelf(0)
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, "Open Fidel to scan", Toast.LENGTH_SHORT).show()
        }
    }

    private fun closePanel() {
        if (panel == null) return
        panel = null
        renderBody()
        updateCandidates()
    }

    /**
     * InputMethodService is not an Activity. Its AlertDialogs need the IME
     * window token and the dedicated input-method dialog type or the window
     * manager rejects them with BadTokenException.
     */
    private fun showImeDialog(builder: AlertDialog.Builder) {
        val dialog = builder.create()
        dialog.window?.setType(WindowManager.LayoutParams.TYPE_INPUT_METHOD)
        val token = this.window?.window?.attributes?.token
        if (token != null) {
            dialog.window?.attributes?.token = token
        }
        dialog.show()
    }

    private fun learn(latin: String, fidel: String, language: String) {
        if (!learningAllowed || sensitiveField || latin.isBlank() || fidel.isBlank()) return
        if (fidel.contains(' ')) return
        val existingCount = memory.firstOrNull {
            it.latin == latin && it.fidel == fidel && it.language == language
        }?.count ?: 0
        val memoryEntry = PersonalEntry(latin, fidel, existingCount + 1, language)
        val updated = memory.filterNot {
            it.latin == latin && it.fidel == fidel && it.language == language
        } + memoryEntry
        memory = updated.takeLast(3000)
        memoryExecutor.execute {
            runCatching { store.upsertMemory(latin, fidel, 1, language) }
        }
    }

    private fun previousWordFromText(): String? {
        val before = currentInputConnection?.getTextBeforeCursor(160, 0)?.toString() ?: return null
        val trimmed = before.trimEnd()
        if (trimmed.isEmpty()) return null
        val token = trimmed.substringAfterLast(' ')
        return token.trim { it in ".,!?;:\"'()[]{}።፣፤፥፦" }.ifEmpty { null }
    }

    private fun isSensitive(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    private fun hasNoPersonalisedLearning(info: EditorInfo?): Boolean =
        info != null && (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

    private fun keyDescription(label: String): String = when (label) {
        "⇧" -> "Shift"
        "⌫" -> "Backspace"
        "?123" -> "Numbers and symbols"
        "ABC" -> "Letters"
        "🌐" -> "Switch language"
        "ቀን" -> "Insert today's Ethiopian date"
        "⏎" -> "Enter"
        " " -> "Space"
        "," -> "Comma"
        "." -> "Period"
        else -> label
    }

    private fun pressableBackground(normal: Int, pressed: Int): StateListDrawable =
        StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(pressed, pressed, 0))
            addState(intArrayOf(), rounded(normal, normal, 0))
        }

    private fun rounded(color: Int, strokeColor: Int, strokeWidthDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(color)
            if (strokeWidthDp > 0) setStroke(dp(strokeWidthDp), strokeColor)
        }

    private fun feedbackNoop() = Unit

    /**
     * Key feedback. With [order] set (0 = ä … 6 = o) the key sound is that
     * order's note instead of the click, so each vowel has its own pitch.
     */
    private fun feedback(order: Int? = null) {
        if (prefs.vibration) {
            rootView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (prefs.sound) {
            if (order != null && order in 0..6) {
                orderTones.play(order)
            } else {
                rootView?.playSoundEffect(SoundEffectConstants.CLICK)
            }
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()
}
