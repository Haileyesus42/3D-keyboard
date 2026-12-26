package et.fidel.keyboard

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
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
import android.view.Choreographer
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.inputmethodservice.InputMethodService
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import et.fidel.engine.PersonalEntry
import et.fidel.engine.PersonalWords
import et.fidel.engine.EthiopianDate
import et.fidel.engine.EthiopianCalendar
import et.fidel.engine.EthiopianDateFormat
import et.fidel.engine.EthiopianDateFormatter
import et.fidel.engine.FidelAlphabet
import et.fidel.engine.FidelCompleter
import et.fidel.engine.Transliterator
import et.fidel.engine.Lexicon
import java.io.File
import java.text.BreakIterator
import java.util.BitSet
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

        /**
         * Words offered at a time. On the 1,000 most common words, tapping one as
         * soon as it shows saves 37% of the key presses with three, 40% with four
         * and 42% with five, which no longer fit the bar.
         */
        private const val SUGGESTIONS = 4

        /** Learned words are saved together this long after the first of them. */
        private const val SAVE_LEARNED_MS = 5_000L

        /** A cursor that moves this long after our last edit was moved by the user. */
        private const val OWN_EDIT_MS = 500L

        /** The bar's tools come back after this long without a key, so they never flicker between words. */
        private const val TOOLS_BACK_MS = 1_500L

        /** The globe pressed again this soon goes on to the next language. */
        private const val GLOBE_AGAIN_MS = 1_500L

        /** Two spaces this close together end the sentence. */
        private const val DOUBLE_SPACE_MS = 500L

        /** Marks that belong right after a word, before the space. */
        private const val CLOSING_MARKS = ".,?!:;።፣፤፥፦"

        /** Letters of one word; more are ignored. */
        private const val MAX_WORD = 80

        /** The letters of the alphabet but ኀ and ፐ, which are beside the space bar. */
        private val FIDEL_ROWS = listOf("ሀለሐመሠረሰሸቀበቨ", "ተቸየነኘአከኸወዐዘ", "ዠደጀገጠጨጰጸፀፈ")

        /** Typed by holding a key. ቐ is a letter of Tigrinya. */
        private val HELD_LETTERS = mapOf('ቀ' to 'ቐ')

        /** Longer text is pasted by the app itself, straight from the phone's clipboard. */
        private const val MAX_TYPED_PASTE = 100_000

        // Holding backspace: a pause, then a letter at a time, then whole words.
        private const val BACKSPACE_HOLD_MS = 400L
        private const val BACKSPACE_LETTER_MS = 50L
        private const val BACKSPACE_WORD_MS = 100L
        private const val BACKSPACE_LETTERS_BEFORE_WORDS = 20
        private const val TEXT_LOOKBACK = 64

        /** Characters besides letters and digits that belong to a word: Ge'ez numerals, marks. */
        private val WORD_CHARACTER_TYPES = setOf(
            Character.OTHER_NUMBER.toInt(),
            Character.LETTER_NUMBER.toInt(),
            Character.NON_SPACING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
        )

        /** The key to the second page of symbols. */
        private const val MORE_KEY = "፩፪፫"
        private val SYMBOLS = listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("@", "#", "$", "%", "&", "*", "-", "_", "+", "="),
            listOf("(", ")", "/", "\"", "'", ":", ";", "!", "?", "ብር"),
            listOf(MORE_KEY, "።", "፣", "፤", "፥", "፦", "«", "»", "⌫"),
        )
        private val MORE_SYMBOLS = listOf(
            listOf("፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱", "፲"),
            listOf("፳", "፴", "፵", "፶", "፷", "፸", "፹", "፺", "፻", "፼"),
            listOf("[", "]", "{", "}", "<", ">", "\\", "|", "~", "^"),
            listOf("?123", "`", "€", "£", "°", "×", "÷", "ቀን", "⌫"),
        )
    }

    private enum class Mode { AMHARIC, TIGRINYA, FIDEL, OROMO, ENGLISH, SYMBOLS }

    private val settings by lazy { KeyboardSettings(this) }
    private val store by lazy { EncryptedStore.getInstance(this) }
    private val amharicLexicon by lazy { Lexicon.loadDefault() }
    private val engine by lazy { Transliterator(amharicLexicon, wordList = AmharicWords::get) }
    private val tigrinyaEngine by lazy {
        Transliterator(
            Lexicon.loadTigrinyaDefault(),
            initialAGlottalOrder = FidelAlphabet.ORDER_A,
        )
    }
    private val fidelCompleter by lazy { FidelCompleter(amharicLexicon, AmharicWords::get) }
    private val englishLexicon by lazy { Lexicon.loadEnglishDefault() }
    private val oromoLexicon by lazy { Lexicon.loadOromoDefault() }

    private var prefs = KeyboardPrefs("system", 48, true, true, true, true, false, true, "system", false)
    private var palette = KeyboardTheme.palette(false)
    private var keyHeightPx = 0
    private var candidateHeightPx = 0
    private var rootView: View? = null
    private var candidateBar: LinearLayout? = null
    private var candidateRow: LinearLayout? = null
    private var emojiButton: TextView? = null
    private var voiceButton: TextView? = null
    private var body: KeyPad? = null
    private var tibebBand: View? = null

    /** Behind the system's navigation bar, below the keys. Only Android 15 and later give it a height. */
    private var barStrip: View? = null
    private var panel: KeyboardPanel? = null
    private var toolButtons: View? = null
    private var actionsDivider: View? = null
    private var candidateScroll: HorizontalScrollView? = null

    /** The emoji for the word being typed or just typed, at the end of the suggestions. */
    private var emojiChip: TextView? = null
    private val recent by lazy { RecentItems(this) }

    /** While set, the keys type into the emoji search instead of the app. */
    private var search: EmojiSearch? = null

    /** Suggestion chips, kept and refilled: building views for every letter cost more than reading it. */
    private val chips = ArrayList<TextView>()
    private var hintView: TextView? = null
    private var rowShowsChips = false
    private var shownVoiceState: String? = null

    private val clipboard by lazy { ClipboardHistory.getInstance(this) }

    /** Copied a moment ago: one tap in the bar pastes it. */
    private var pasteOffer: ClipboardHistory.Current? = null
    private var pasteChip: TextView? = null

    /** When a key was last pressed; 0 when none has been since the keyboard opened. */
    private var lastKeyAt = 0L
    private val bringToolsBack = Runnable {
        pasteOffer = clipboard.offer()
        renderCandidates(candidates)
    }

    /** The space before the cursor was added after a tapped suggestion, not typed. */
    private var autoSpace = false
    private var lastSpaceAt = 0L
    private var barScheduled = false
    private val drawBar = Choreographer.FrameCallback {
        barScheduled = false
        drawCandidates()
    }

    /** The top row of the Fidel keys while they are shown: digits, or the forms of the last letter. */
    private var formsRow: FormsRow? = null

    /** The letter keys tapped for the word being typed on the Fidel keys, and which of them had a form picked. */
    private val tappedLetters = StringBuilder()
    private val pickedForms = BitSet()
    private val orderTones = OrderTones()

    private var currentMode = Mode.AMHARIC

    /** The second page of symbols: Ge'ez numbers and rarer signs. */
    private var moreSymbols = false

    /** Shows big digits instead of the symbols page, in fields for numbers. */
    private var numberPad = false
    private var returnMode = Mode.AMHARIC

    /** Changing shift relabels the letter keys in place instead of rebuilding them. */
    private var shift = false
        set(value) {
            if (field == value) return
            field = value
            applyShift()
        }

    /** The languages by when they were last used, and where in them the globe key is while it is pressed repeatedly. */
    private var recentModes: List<Mode> = emptyList()
    private var globeRound: List<Mode> = emptyList()
    private var globeStep = 0
    private var lastGlobeAt = 0L

    /** While true, the bar lists every language instead of suggestions (the globe key was held). */
    private var languagePicker = false
    private val letterKeys = ArrayList<Pair<TextView, String>>()
    private val keyLooks = HashMap<Boolean, Drawable>()
    private var keyLookPalette: KeyboardPalette? = null
    private var shiftKey: TextView? = null

    /** The editor's cursor or selection, from onUpdateSelection; -1 when unknown. */
    private var selectionStart = -1
    private var selectionEnd = -1
    private val backspaceHold = BackspaceHold()

    /** What the key area shows now, so focusing a field skips an identical rebuild. */
    private var renderedBody: String? = null
    private var loadedMemoryGeneration = -1L
    private var sensitiveField = false
    private var learningAllowed = true
    private var latinBuffer = ""
    private var compositionPrevious: String? = null
    private var candidates: List<String> = emptyList()

    /** The user's own words by language. Main thread only. */
    private var personal: MutableMap<String, PersonalWords> = HashMap()
    private var loadingMemory = false
    private val learnedWhileLoading = ArrayList<LearnedWord>()

    /** Words typed since the last save, and how often. */
    private val unsaved = LinkedHashMap<LearnedWord, Int>()
    private val saveLearned = Runnable { saveLearnedWords() }

    /** The word before the cursor when it is known from typing; asking the app is a slow round trip. */
    private var lastWord: String? = null
    private var lastWordKnown = false
    private var lastEditAt = 0L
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

    /** Password and email fields type Latin letters as they are. */
    private val isRaw: Boolean get() = sensitiveField

    /** Every language, in the order they are listed, matching [KeyboardSettings.LANGUAGES]. */
    private val languageOrder = listOf(Mode.AMHARIC, Mode.TIGRINYA, Mode.FIDEL, Mode.OROMO, Mode.ENGLISH)

    private fun settingsCode(mode: Mode): String = when (mode) {
        Mode.AMHARIC -> "am"
        Mode.TIGRINYA -> "ti"
        Mode.FIDEL -> "fidel"
        Mode.OROMO -> "om"
        Mode.ENGLISH -> "en"
        Mode.SYMBOLS -> ""
    }

    private fun enabledModes(): List<Mode> =
        languageOrder.filter { settingsCode(it) in prefs.languages }.ifEmpty { listOf(Mode.AMHARIC) }

    private fun languageName(mode: Mode): String = when (mode) {
        Mode.AMHARIC -> "አማርኛ"
        Mode.TIGRINYA -> "ትግርኛ"
        Mode.FIDEL -> "ፊደል"
        Mode.OROMO -> "Oromoo"
        Mode.ENGLISH -> "English"
        Mode.SYMBOLS -> ""
    }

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

    private fun personalFor(mode: Mode = currentMode): PersonalWords =
        personal[languageCode(mode)] ?: PersonalWords.NONE

    override fun onCreate() {
        super.onCreate()
        LegacyCloudCleanup.purge(this)
        StickerSync.schedule(this)
        AmharicWords.preload()
        EmojiData.preload(this)
        prefs = settings.snapshot()
        recentModes = settings.recentLanguages().mapNotNull { code -> languageOrder.firstOrNull { settingsCode(it) == code } }
        currentMode = modesByUse().first()
        returnMode = currentMode
        palette = KeyboardTheme.palette(settings.isDark(this), prefs.keyboardStyle)
        keyHeightPx = keyHeight()
        candidateHeightPx = dp(46)
        reloadMemoryIfChanged()
        warmUp()
        clipboard.onChange = {
            pasteOffer = clipboard.offer()
            (panel as? ClipboardPanel)?.refresh() ?: renderCandidates(candidates)
        }
        clipboard.start()
    }

    override fun onCreateInputView(): View {
        val started = SystemClock.elapsedRealtime()
        prefs = settings.snapshot()
        palette = KeyboardTheme.palette(settings.isDark(this), prefs.keyboardStyle)
        keyHeightPx = keyHeight()
        val view = buildRoot()
        rootView = view
        applyWindowChrome()
        Log.i(TAG, "createInputView ${SystemClock.elapsedRealtime() - started} ms, keys ${prefs.keyHeightDp} dp")
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        val started = SystemClock.elapsedRealtime()
        super.onStartInputView(info, restarting)
        if (restarting && (panel != null || search != null) && isSameField(editorInfo, info)) {
            // Many apps restart the field after each emoji or sticker. The next
            // one is often from the same panel, so it stays open.
            editorInfo = info
            return
        }
        dropSearch()
        editorInfo = info
        val previous = prefs
        val previousPalette = palette
        prefs = settings.snapshot()
        palette = KeyboardTheme.palette(settings.isDark(this), prefs.keyboardStyle)
        keyHeightPx = keyHeight()

        sensitiveField = isSensitive(info)
        learningAllowed = prefs.learning && !sensitiveField && !hasNoPersonalisedLearning(info)
        reloadMemoryIfChanged()
        // Some apps restart the field while text is being deleted; keep going then.
        if (!restarting) backspaceHold.cancel()
        // A word still being typed when the field restarts stays as shown;
        // otherwise the next letter would replace it.
        if (latinBuffer.isNotEmpty()) currentInputConnection?.finishComposingText()
        latinBuffer = ""
        compositionPrevious = null
        candidates = emptyList()
        panel = null
        languagePicker = false
        lastWordKnown = false
        autoSpace = false
        lastSpaceAt = 0L
        lastKeyAt = 0L
        pasteOffer = clipboard.offer()
        selectionStart = info?.initialSelStart ?: -1
        selectionEnd = info?.initialSelEnd ?: -1

        if (sensitiveField) {
            currentMode = Mode.AMHARIC
            shift = false
        } else {
            // The language used last, also after a password or a restart of the
            // phone. One turned off in Settings is left for one still on.
            currentMode = modesByUse().first()
            returnMode = currentMode
        }
        numberPad = numberSigns() != null
        if (numberPad) {
            returnMode = currentMode
            currentMode = Mode.SYMBOLS
            shift = false
        }

        // A preference or theme change needs a fresh window tree. This is the
        // only expensive operation, and it never runs on a normal key press.
        if (rootView == null || previous.keyHeightDp != prefs.keyHeightDp || previousPalette != palette) {
            setInputView(buildRoot().also { rootView = it })
        } else {
            if (renderedBody != bodyState()) renderBody()
            updateCandidates()
        }
        applyWindowChrome()
        Log.i(TAG, "startInputView ${SystemClock.elapsedRealtime() - started} ms")
    }

    private fun isSameField(before: EditorInfo?, now: EditorInfo?): Boolean =
        before != null && now != null && before.packageName == now.packageName &&
            before.fieldId == now.fieldId && before.inputType == now.inputType

    override fun onFinishInput() {
        backspaceHold.cancel()
        dropSearch()
        // The base class finishes the word being typed, keeping it as shown.
        super.onFinishInput()
        selectionStart = -1
        selectionEnd = -1
        cancelVoiceRecording()
        latinBuffer = ""
        compositionPrevious = null
        candidates = emptyList()
        panel = null
        shift = false
        editorInfo = null
    }

    /**
     * The user put the cursor somewhere else, or selected text, while a word
     * was being typed: keep the word as shown and start afresh, so the next
     * letter lands at the cursor instead of replacing that word.
     */
    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        selectionStart = newSelStart
        selectionEnd = newSelEnd
        // The word before the cursor is another one once the user has moved it.
        if (SystemClock.uptimeMillis() - lastEditAt > OWN_EDIT_MS) {
            lastWordKnown = false
            autoSpace = false
        }
        // After our own edits the cursor sits at the end of the word being typed;
        // an address bar may add a selected completion right after it. Late updates
        // from before the word began show no word at all, so they do not count.
        val typing = candidatesStart >= 0 && candidatesEnd > candidatesStart
        if (latinBuffer.isNotEmpty() && typing && newSelStart != candidatesEnd) {
            latinBuffer = ""
            compositionPrevious = null
            candidates = emptyList()
            currentInputConnection?.finishComposingText()
            updateCandidates()
        }
    }

    override fun onWindowHidden() {
        backspaceHold.cancel()
        body?.cancelTouches()
        saveLearnedWords()
        StickerImages.clear()
        KeyTiming.report()
        cancelVoiceRecording()
        super.onWindowHidden()
    }

    override fun onDestroy() {
        cancelVoiceRecording()
        awaitingVoicePermission = false
        VoicePermissionBridge.clear()
        clipboard.stop()
        saveLearnedWords()
        // Lets the last words be saved; the process usually lives on.
        memoryExecutor.shutdown()
        Choreographer.getInstance().removeFrameCallback(drawBar)
        voiceExecutor.shutdownNow()
        mainHandler.removeCallbacksAndMessages(null)
        orderTones.release()
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    /**
     * Below the keys the phone shows its own navigation bar with the
     * hide-keyboard arrow. Samsung paints it white by default, and in the
     * keyboard's colour it read as an empty row of keys, so it is painted like
     * the system bar: black, with light icons.
     */
    private fun applyWindowChrome() {
        val dialogWindow = window?.window ?: return
        dialogWindow.navigationBarColor = Color.BLACK
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isNavigationBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(dialogWindow, dialogWindow.decorView)
            .isAppearanceLightNavigationBars = false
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

    /** Personal memory is read again only after it was edited in the app. */
    private fun reloadMemoryIfChanged() {
        val generation = settings.memoryGeneration()
        if (generation == loadedMemoryGeneration) return
        loadedMemoryGeneration = generation
        loadMemory()
    }

    private fun loadMemory() {
        loadingMemory = true
        learnedWhileLoading.clear()
        memoryExecutor.execute {
            val started = SystemClock.elapsedRealtime()
            val loaded = runCatching {
                store.allMemory(limit = 3000)
                    .map { PersonalEntry(it.latin, it.fidel, it.count, it.language) }
                    .groupBy { it.language }
                    .mapValuesTo(HashMap()) { PersonalWords(it.value) }
            }.getOrNull()
            Log.i(
                TAG,
                "Personal memory: ${loaded?.values?.sumOf { it.size } ?: "unreadable,"} words " +
                    "in ${SystemClock.elapsedRealtime() - started} ms",
            )
            mainHandler.post {
                loadingMemory = false
                if (loaded != null) {
                    // Words typed while the saved ones were being read count too.
                    for (word in learnedWhileLoading) {
                        loaded.getOrPut(word.language) { PersonalWords() }.learn(word.latin, word.fidel, word.language)
                    }
                    personal = loaded
                }
                learnedWhileLoading.clear()
            }
        }
    }

    private fun saveLearnedWords() {
        mainHandler.removeCallbacks(saveLearned)
        if (unsaved.isEmpty()) return
        val words = LinkedHashMap(unsaved)
        unsaved.clear()
        if (memoryExecutor.isShutdown) return
        memoryExecutor.execute {
            runCatching { store.learnAll(words) }.onFailure { Log.w(TAG, "Learned words were not saved", it) }
        }
    }

    private fun buildRoot(): View {
        // The theme or the screen's scale may have changed.
        keyLooks.clear()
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
        chips.clear()
        hintView = null
        pasteChip = null
        rowShowsChips = false
        shownVoiceState = null
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(candidateRow)
        }
        candidateScroll = scroll
        // Tools sit at the start of the bar while no word is being typed, and
        // step aside for suggestions as soon as one is.
        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                makeActionButton(null, R.drawable.ic_key_clipboard, "Clipboard") { openClipboardPanel() },
                LinearLayout.LayoutParams(dp(44), candidateHeightPx),
            )
            addView(
                makeActionButton(null, R.drawable.ic_key_calendar, "Ethiopian calendar") { openCalendarPanel() },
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
        // Outside the scrolling words, so it is always in sight and in one place.
        emojiChip = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.CENTER
            includeFontPadding = false
            visibility = View.GONE
            setTextColor(palette.keyText)
            background = pressableBackground(Color.TRANSPARENT, palette.keyPressed)
            setOnClickListener {
                feedback()
                commitSuggestedEmoji(text.toString())
            }
        }
        candidateBar.addView(emojiChip, LinearLayout.LayoutParams(dp(44), dp(38)))
        // A hairline separates suggestions from the bar's fixed actions.
        actionsDivider = View(this).apply { setBackgroundColor(palette.divider) }
        candidateBar.addView(
            actionsDivider,
            LinearLayout.LayoutParams(dp(1), dp(24)).apply { setMargins(dp(4), 0, dp(4), 0) },
        )
        voiceButton = makeActionButton(null, R.drawable.ic_key_mic, "Cloud voice typing") {
            onVoiceButton()
        }
        emojiButton = makeActionButton(null, R.drawable.ic_key_emoji, "Emoji and stickers") {
            openEmojiPanel()
        }
        candidateBar.addView(voiceButton, LinearLayout.LayoutParams(dp(46), candidateHeightPx))
        candidateBar.addView(emojiButton, LinearLayout.LayoutParams(dp(46), candidateHeightPx))
        this.candidateBar = candidateBar

        body = KeyPad(this)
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
        keepClearOfSystemBars(root)
        renderBody()
        updateCandidates()
        // The first bar is drawn right away, so the keyboard never opens with it empty.
        drawCandidates()
        return root
    }

    /**
     * From Android 15 on, windows run under the navigation bar, and a keyboard's
     * does too: without this the space bar would lie below the system's buttons.
     * Earlier versions keep the window clear of it themselves.
     */
    private fun keepClearOfSystemBars(root: LinearLayout) {
        barStrip = View(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(barStrip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        root.setOnApplyWindowInsetsListener { _, insets ->
            // The row with the arrow that hides the keyboard counts as a caption bar.
            val bars = insets.getInsets(WindowInsets.Type.navigationBars() or WindowInsets.Type.captionBar())
            val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
            leaveRoom(maxOf(bars.left, cutout.left), maxOf(bars.right, cutout.right), bars.bottom)
            insets
        }
        // Views added to a window that is already up are not told about its bars.
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = view.requestApplyInsets()
            override fun onViewDetachedFromWindow(view: View) = Unit
        })
    }

    /** A black strip below the keys, like the system's own bar on older phones, and free space beside a camera cutout. */
    private fun leaveRoom(left: Int, right: Int, bottom: Int) {
        val root = rootView ?: return
        if (root.paddingLeft != left || root.paddingRight != right) root.setPadding(left, 0, right, 0)
        val strip = barStrip ?: return
        if (strip.layoutParams.height != bottom) {
            strip.layoutParams.height = bottom
            strip.requestLayout()
        }
    }

    /** The chosen key height. A phone on its side has room for shorter keys only. */
    private fun keyHeight(): Int {
        val screen = resources.configuration
        val chosen = prefs.keyHeightDp
        if (screen.orientation != Configuration.ORIENTATION_LANDSCAPE) return dp(chosen)
        return dp(minOf(chosen, (screen.screenHeightDp * 0.11f).toInt().coerceAtLeast(38)))
    }

    /** Numbers and symbols have a fifth row, a little shorter so the keyboard hardly grows. */
    private fun symbolHeight(): Int = maxOf(minOf(keyHeightPx, dp(48)), keyHeightPx * 4 / 5)

    /** Letters grow with their keys. */
    private fun letterSize(): Float = (keyHeightPx / resources.displayMetrics.density * 0.43f).coerceIn(20f, 26f)

    private fun bodyState(): String = "$currentMode|$moreSymbols|${if (numberPad) numberSigns() else null}|$shift|$sensitiveField|${fieldKey()}|${panel != null}"

    /** The signs beside the digits in a field that takes only numbers, or null in any other field. */
    private fun numberSigns(): List<String>? = when ((editorInfo?.inputType ?: 0) and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_NUMBER -> listOf("-", ",", ".")
        InputType.TYPE_CLASS_PHONE -> listOf("+", "*", "#")
        InputType.TYPE_CLASS_DATETIME -> listOf("/", ":", "-")
        else -> null
    }

    /** The sign an address cannot do without, in the comma's place: @ for email, / for the web. */
    private fun fieldKey(): String {
        val type = editorInfo?.inputType ?: return ","
        if (type and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return ","
        return when (type and InputType.TYPE_MASK_VARIATION) {
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> "@"
            InputType.TYPE_TEXT_VARIATION_URI -> "/"
            else -> ","
        }
    }

    private fun renderBody() {
        val body = body ?: return
        body.removeAllViews()
        body.clearKeys()
        letterKeys.clear()
        shiftKey = null
        formsRow = null
        renderedBody = bodyState()
        val started = SystemClock.elapsedRealtime()
        val panel = panel
        if (panel != null) {
            body.addView(panel.view)
            candidateBar?.visibility = View.GONE
            tibebBand?.visibility = View.GONE
            return
        }
        candidateBar?.visibility = View.VISIBLE
        tibebBand?.visibility = View.VISIBLE
        // While searching, the search box and its results are in the bar's place.
        if (search != null) candidateBar?.visibility = View.GONE
        body.addView(
            when (currentMode) {
                Mode.AMHARIC, Mode.TIGRINYA -> buildQwerty(modernEthiopic = true)
                Mode.FIDEL -> buildFidelKeyboard()
                Mode.OROMO, Mode.ENGLISH -> buildQwerty(modernEthiopic = false)
                Mode.SYMBOLS -> if (numberPad) buildNumberPad() else buildSymbols()
            },
        )
        Log.i(TAG, "Keys built in ${SystemClock.elapsedRealtime() - started} ms")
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
            listOf("🌐", "?123", fieldKey(), " ", ".", "⏎"),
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
                    letterKeys += key to rawLabel
                    bindKey(key) { onCharacter(if (shift) rawLabel.uppercase() else rawLabel) }
                } else {
                    if (rawLabel == "⇧") shiftKey = key
                    bindFunctionKey(key, rawLabel)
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

    /**
     * Every letter of the alphabet on its own key, in the order children learn
     * it: ሀ ለ ሐ መ. A tap types the letter, and the row above the keys turns into
     * its forms. ኀ and ፐ, the least used, sit beside the space bar.
     */
    private fun buildFidelKeyboard(): View {
        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            setPadding(dp(2), dp(2), dp(2), dp(3))
        }
        val height = symbolHeight()
        fun row() = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height)
        }

        formsRow = FormsRow(this, digits = row().apply { addDigits(this) }, forms = row().apply { addForms(this) }).also {
            keyboard.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height))
        }
        for (letters in FIDEL_ROWS) {
            val row = row()
            for (letter in letters) row.addView(makeFidelKey(letter), keyParams(1f))
            if (letters === FIDEL_ROWS.last()) {
                val backspace = makeKey("⌫", true)
                bindFunctionKey(backspace, "⌫")
                row.addView(backspace, keyParams(1.2f))
            }
            keyboard.addView(row)
        }
        val bottom = row()
        val keys = listOf("🌐" to 1.15f, "?123" to 1.35f, "ፐ" to 1f, "፣" to 1f, " " to 3f, "።" to 1f, "ኀ" to 1f, "⏎" to 1.4f)
        for ((label, weight) in keys) {
            val key = if (FidelAlphabet.isFidel(label[0])) {
                makeFidelKey(label[0])
            } else {
                makeKey(label, label in setOf("?123", "🌐", "⏎")).also {
                    if (label == "?123") fitText(it, 15f, widest = 16)
                    bindFunctionKey(it, label)
                }
            }
            bottom.addView(key, keyParams(weight))
        }
        keyboard.addView(bottom)
        return keyboard
    }

    private fun makeFidelKey(letter: Char): TextView {
        val key = makeKey(letter.toString(), false)
        sizeLetter(key, widest = 24)
        key.contentDescription = "$letter, ${FidelAlphabet.spelling(FidelAlphabet.baseOf(letter), 0)}"
        val held = HELD_LETTERS[letter]
        if (held != null) (key as KeyView).setCorner(held.toString(), palette.hint, dp(9).toFloat())
        bindKey(key, order = 0, hold = held?.let { { holdFidel(it) } }) { tapFidel(letter) }
        return key
    }

    private fun addDigits(row: LinearLayout) = "1234567890".forEach { digit ->
        val key = makeKey(digit.toString(), false)
        sizeLetter(key, smaller = 2f, widest = 26)
        bindKey(key) { commitDirect(digit.toString()) }
        row.addView(key, keyParams(1f))
    }

    /** Eight places: the seven forms and the wa form, labelled when a letter is typed. */
    private fun addForms(row: LinearLayout) = repeat(8) { order ->
        val key = makeKey(FidelAlphabet.syllable(0x1200, order), false)
        sizeLetter(key, smaller = -1f, widest = 30)
        key.background = formBackground(order)
        bindKey(key, order = order) { pickForm(order) }
        row.addView(key, keyParams(1f))
    }

    /**
     * The keys are narrower and lower than the Latin ones. Large system text
     * makes their letters larger only as far as the widest, ጨ, still fits.
     */
    private fun sizeLetter(key: TextView, widest: Int, smaller: Float = 0f) =
        fitText(key, (symbolHeight() / resources.displayMetrics.density * 0.46f).coerceIn(19f, 24f) - smaller, widest)

    private fun fitText(key: TextView, size: Float, widest: Int) {
        val pixels = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size, resources.displayMetrics)
        key.setTextSize(TypedValue.COMPLEX_UNIT_PX, minOf(pixels, dp(widest).toFloat()))
    }

    /** Big digits for phone numbers, codes and amounts, as on a phone's dial pad. */
    private fun buildNumberPad(): View {
        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            setPadding(dp(2), dp(2), dp(2), dp(3))
        }
        val (first, second, third) = numberSigns() ?: listOf("-", ",", ".")
        val rows = listOf(
            listOf("1", "2", "3", "⌫"),
            listOf("4", "5", "6", first),
            listOf("7", "8", "9", second),
            listOf("ABC", "0", third, "⏎"),
        )
        rows.forEach { labels ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, keyHeightPx)
            }
            labels.forEach { label ->
                val function = label in setOf("⌫", "ABC", "⏎")
                val key = makeKey(label, function)
                if (function) bindFunctionKey(key, label) else bindKey(key) { commitDirect(label) }
                row.addView(key, keyParams(1f))
            }
            keyboard.addView(row)
        }
        return keyboard
    }

    /**
     * Digits and symbols. The first page has what everyone needs, the second
     * the Ge'ez numbers and the rest; between them every sign of an email
     * address, a web address or a password. Delete, enter, comma, space and
     * full stop stay where they are on the letters page.
     */
    private fun buildSymbols(): View {
        val keyboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = groundDrawable()
            setPadding(dp(2), dp(2), dp(2), dp(3))
        }
        val rows = if (moreSymbols) MORE_SYMBOLS else SYMBOLS
        val last = listOf("🌐", "ABC", ",", " ", ".", "⏎")
        (rows + listOf(last)).forEach { labels ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, symbolHeight(),
                )
            }
            labels.forEach { label ->
                val weight = when (label) {
                    " " -> 3.6f
                    MORE_KEY, "?123", "⌫" -> 1.35f
                    "⏎", "ABC" -> 1.4f
                    "🌐" -> 1.15f
                    else -> 1f
                }
                val function = label in setOf(MORE_KEY, "?123", "⌫", "⏎", "ABC", "🌐", "ቀን")
                val key = makeKey(label, function)
                if (function || labels === last) {
                    bindFunctionKey(key, label)
                } else {
                    bindKey(key) { if (label == ":") onColon() else commitDirect(label) }
                }
                row.addView(key, keyParams(weight))
            }
            keyboard.addView(row)
        }
        return keyboard
    }

    private fun makeKey(label: String, functionKey: Boolean): TextView {
        // The space bar always reads as a letter key, so its mode label shows.
        val function = functionKey && label != " "
        val raised = palette.style == KeyStyle.RAISED
        val ink = if (function) palette.functionKeyText else palette.keyText
        return KeyView(this, if (raised) keyDepthPx() else 0).apply {
            text = label
            textSize = if (label.length == 1) letterSize() else if (function) 15f else 17f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setTextColor(ink)
            isClickable = true
            isFocusable = true
            includeFontPadding = false
            contentDescription = keyDescription(label)
            background = if (raised) {
                raisedKey(function)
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
            if (label == "🌐") {
                setOnLongClickListener {
                    feedback()
                    showLanguagePicker()
                    true
                }
            }
            if (label == " ") {
                // The rubric mark: the active mode, in red (gold on Genna), on the space bar.
                val mode = modeLabel()
                text = if (palette.festive) gennaSpaceLabel(mode) else mode
                textSize = 13f
                setTextColor(palette.rubric)
                contentDescription = if (mode.isEmpty()) "Space" else "Space, $mode"
            }
        }
    }

    /** Keys of one kind share their looks: drawn up once for a theme, then copied for each key. */
    private fun raisedKey(function: Boolean): Drawable {
        if (keyLookPalette !== palette) {
            keyLookPalette = palette
            keyLooks.clear()
        }
        val look = keyLooks.getOrPut(function) {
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
        }
        // Without resources: with them Android would scale the sizes, which are already in pixels.
        return look.constantState?.newDrawable() ?: look
    }

    /**
     * A key that types the moment it is pressed; [hold] does more if the finger
     * stays. Screen readers click the view instead of touching it.
     */
    private fun bindKey(view: View, order: Int? = null, hold: (() -> Unit)? = null, action: () -> Unit) {
        view.setOnClickListener {
            feedback(order)
            action()
        }
        if (hold != null) {
            view.setOnLongClickListener {
                feedback(order)
                action()
                hold()
                true
            }
        }
        body?.add(KeyPad.Key(view, feedback = { feedback(order) }, action = action, hold = hold))
    }

    private fun bindFunctionKey(view: View, label: String) {
        when (label) {
            // Enter can send a message, so it waits for the finger to lift and can be slid off.
            "⏎" -> {
                bindForReaders(view, label)
                body?.add(KeyPad.Key(view, { feedback() }, { handleKey(label) }, actsOnRelease = true))
            }
            "🌐" -> {
                bindForReaders(view, label)
                body?.add(
                    KeyPad.Key(
                        view, { feedback() }, { handleKey(label) },
                        actsOnRelease = true, hold = { showLanguagePicker() },
                    ),
                )
            }
            "⌫" -> {
                bindForReaders(view, label)
                body?.add(
                    KeyPad.Key(view, { feedback() }, { backspaceHold.press() }, letGo = { backspaceHold.release() }),
                )
            }
            else -> bindKey(view) { handleKey(label) }
        }
    }

    private fun bindForReaders(view: View, label: String) = view.setOnClickListener {
        feedback()
        handleKey(label)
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
        palette.festive -> WeaveDrawable(palette.keyboardBackground, Color.argb(13, 255, 214, 170), dp(6))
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

    private fun onVoiceButton() {
        if (voiceBusy) {
            Toast.makeText(this, "Still transcribing…", Toast.LENGTH_SHORT).show()
            return
        }
        if (voiceRecording) {
            stopVoiceRecording()
            return
        }
        if (sensitiveField || !CloudBackend.isConfigured) return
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
        // Voice typing needs a Fidel server. Without one there is no button to tap in vain.
        button.visibility = if (sensitiveField || !CloudBackend.isConfigured) View.GONE else View.VISIBLE
        val state = when {
            voiceBusy -> "Transcribing"
            voiceRecording -> "Stop recording"
            else -> "Cloud voice typing"
        }
        // This runs for every letter; the icon only changes with the recording.
        if (state == shownVoiceState) return
        shownVoiceState = state
        button.text = if (voiceBusy) "…" else ""
        when {
            voiceBusy -> button.foreground = null
            voiceRecording -> setIcon(button, R.drawable.ic_key_stop, palette.rubric)
            else -> setIcon(button, R.drawable.ic_key_mic, palette.keyText)
        }
        button.contentDescription = state
        button.isEnabled = !voiceBusy
    }

    /**
     * Shows [items] in the bar with the next frame. Typing faster than the
     * screen draws updates it once, with the latest suggestions.
     */
    private fun renderCandidates(items: List<String>) {
        candidates = items
        search?.let { return it.update(if (latinBuffer.isEmpty()) emptyList() else items) }
        if (barScheduled) return
        barScheduled = true
        Choreographer.getInstance().postFrameCallback(drawBar)
    }

    private fun drawCandidates() {
        val row = candidateRow ?: return
        updateVoiceButton()
        if (languagePicker) {
            row.removeAllViews()
            rowShowsChips = false
            renderLanguages(row)
            return
        }
        actionsDivider?.visibility = View.VISIBLE
        emojiButton?.visibility = View.VISIBLE
        emojiChip?.let { chip ->
            val emoji = suggestedEmoji()
            chip.visibility = if (emoji == null) View.GONE else View.VISIBLE
            if (emoji != null) {
                setTextIfNew(chip, emoji)
                chip.contentDescription = "Emoji $emoji"
            }
        }
        // Tools and the paste button wait for a pause in typing, so the
        // suggestions keep the whole bar and stay where they are between words.
        val pausing = latinBuffer.isEmpty() &&
            (lastKeyAt == 0L || SystemClock.uptimeMillis() - lastKeyAt >= TOOLS_BACK_MS)
        toolButtons?.visibility = if (pausing && !sensitiveField) View.VISIBLE else View.GONE

        val hint = hintView ?: makeHint().also { hintView = it }
        val paste = pasteChip ?: makePasteChip().also { pasteChip = it }
        if (!rowShowsChips) {
            row.removeAllViews()
            row.addView(paste)
            row.addView(hint)
            for (chip in chips) row.addView(chip)
            rowShowsChips = true
        }
        val offer = pasteOffer.takeIf { pausing }
        paste.visibility = if (offer == null) View.GONE else View.VISIBLE
        if (offer != null) {
            // Never show a password, whether the app marked it or the field is private.
            val hidden = offer.sensitive || sensitiveField
            val text = if (hidden) ClipboardPanel.MASK else offer.text.take(80).trim().replace('\n', ' ')
            setTextIfNew(paste, text)
            paste.contentDescription = if (hidden) "Paste hidden text" else "Paste $text"
        }
        hint.visibility = if (candidates.isEmpty()) View.VISIBLE else View.GONE
        if (candidates.isEmpty()) setTextIfNew(hint, candidateHint())
        while (chips.size < candidates.size) {
            val chip = makeChip()
            chips += chip
            row.addView(chip)
        }
        chips.forEachIndexed { index, chip ->
            val candidate = candidates.getOrNull(index)
            chip.visibility = if (candidate == null) View.GONE else View.VISIBLE
            if (candidate == null) return@forEachIndexed
            // The letters exactly as typed, to keep an English word in Amharic text.
            val asTyped = isTransliterationMode && latinBuffer.isNotEmpty() && candidate == latinBuffer
            setTextIfNew(chip, candidate)
            // The first candidate is what the space bar will commit. On the Fidel keys that is the word as typed.
            chip.typeface = if (index == 0 && latinBuffer.isNotEmpty() && currentMode != Mode.FIDEL) mediumType else regularType
            chip.setTextColor(if (asTyped) palette.hint else palette.candidateText)
            chip.contentDescription = if (asTyped) "Keep as typed: $candidate" else "Candidate $candidate"
            chip.tag = candidate
        }
        candidateScroll?.scrollTo(0, 0)
    }

    private val mediumType by lazy { Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    private val regularType by lazy { Typeface.create("sans-serif", Typeface.NORMAL) }

    private fun setTextIfNew(view: TextView, text: String) {
        if (view.text?.toString() != text) view.text = text
    }

    private fun makeHint(): TextView = TextView(this).apply {
        textSize = 13f
        setTextColor(palette.hint)
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), 0, dp(8), 0)
    }

    private fun makePasteChip(): TextView = TextView(this).apply {
        textSize = 15f
        gravity = Gravity.CENTER_VERTICAL
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        // What is left between the tools and the mic, so a long text ends in … instead of being cut.
        maxWidth = (resources.displayMetrics.widthPixels - dp(256)).coerceIn(dp(96), dp(240))
        includeFontPadding = false
        setTextColor(palette.keyText)
        setPadding(dp(10), 0, dp(12), 0)
        compoundDrawablePadding = dp(6)
        val icon = ContextCompat.getDrawable(context, R.drawable.ic_key_clipboard)?.mutate()?.apply {
            setTint(palette.keyText)
            setBounds(0, 0, dp(18), dp(18))
        }
        setCompoundDrawablesRelative(icon, null, null, null)
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(palette.keyPressed, palette.divider, 1))
            addState(intArrayOf(), rounded(palette.panelCard, palette.divider, 1))
        }
        setOnClickListener {
            feedback()
            pasteOffer?.let { offer ->
                clipboard.offerUsed(offer)
                pasteOffer = null
                paste(offer.text)
            }
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(36),
        ).apply { setMargins(dp(4), 0, dp(4), 0) }
    }

    private fun makeChip(): TextView = TextView(this).apply {
        textSize = 17f
        gravity = Gravity.CENTER
        includeFontPadding = false
        setPadding(dp(9), dp(3), dp(9), dp(3))
        background = pressableBackground(Color.TRANSPARENT, palette.keyPressed)
        setOnClickListener {
            feedback()
            commitCandidate(it.tag as String)
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(34),
        ).apply { setMargins(dp(2), 0, dp(2), 0) }
    }

    /** A letter on the Fidel keys: its first form is typed at once, and the top row shows them all. */
    private fun tapFidel(letter: Char) {
        dismissLanguagePicker()
        globeRound = emptyList()
        if (latinBuffer.length >= MAX_WORD) return
        tappedLetters.setLength(latinBuffer.length)
        tappedLetters.append(letter)
        pickedForms.clear(latinBuffer.length)
        appendLatinWord(letter.toString())
    }

    /** A form in the top row takes the place of the letter before the cursor. */
    private fun pickForm(order: Int) {
        val last = latinBuffer.length - 1
        if (last < 0) return
        pickedForms.set(last)
        latinBuffer = latinBuffer.dropLast(1) + FidelAlphabet.syllable(FidelAlphabet.baseOf(tappedLetters[last]), order)
        updateComposing()
    }

    /** The key was held: the letter in its corner takes the place of the one just typed. */
    private fun holdFidel(letter: Char) {
        if (latinBuffer.isEmpty()) return
        latinBuffer = latinBuffer.dropLast(1)
        tapFidel(letter)
    }

    /** Words for the letters tapped so far. The word as typed is on the screen, and what space keeps. */
    private fun fidelWords(): List<String> =
        if (!prefs.suggestions) emptyList()
        else fidelCompleter.suggest(latinBuffer, pickedForms, compositionPrevious, personalFor(), SUGGESTIONS)

    private fun showForms() {
        val last = latinBuffer.length - 1
        if (formsRow?.show(tappedLetters.getOrNull(last), latinBuffer.lastOrNull()) == true) body?.keysChanged()
    }

    /**
     * One shade per form: the key colour deepens a step toward the ink from the
     * first to the seventh, so each keeps its tone on every letter. The wa form
     * stays plain, and the form in the text gets an ink ring.
     */
    private fun formBackground(order: Int): Drawable {
        val depth = if (order < 7) order * 0.03f else 0f
        fun shade(color: Int) = ColorUtils.blendARGB(color, palette.keyText, depth)
        if (palette.style == KeyStyle.RAISED) {
            return KeyArt.raisedKey(
                face = shade(palette.key),
                highlight = shade(palette.keyHighlight),
                pressedFace = palette.keyPressed,
                edge = palette.keyEdge,
                radiusPx = dp(9).toFloat(),
                depthPx = keyDepthPx(),
                onePx = dp(1),
                rimAlpha = if (palette.dark) 26 else 90,
                grain = Grain.tile(resources.displayMetrics.density, palette.dark),
                ring = palette.keyText,
                ringPx = dp(2),
            )
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(palette.keyPressed, palette.keyPressed, 0))
            addState(intArrayOf(android.R.attr.state_activated), rounded(shade(palette.key), palette.keyText, 2))
            addState(intArrayOf(), rounded(shade(palette.key), palette.key, 0))
        }
    }

    private fun candidateHint(): String = when {
        sensitiveField -> if (usesAmharic()) "🔒 ሚስጥራዊ ቦታ፦ አማራጮች የሉም" else "🔒 Private field: no suggestions"
        !prefs.suggestions -> if (usesAmharic()) "አማራጮች ጠፍተዋል" else "Suggestions are off"
        currentMode == Mode.SYMBOLS -> if (usesAmharic()) "ቁጥሮችና ምልክቶች" else "Numbers and symbols"
        currentMode == Mode.ENGLISH -> "Type in English"
        currentMode == Mode.OROMO -> "Type in Afaan Oromoo"
        currentMode == Mode.FIDEL -> if (usesAmharic()) "ፊደሉን ይንኩ፣ ከዚያ ቅርጹን ከላይ" else "Tap a letter, then its form above"
        else -> "በላቲን ፊደል ይጻፉ · type Latin letters"
    }

    private fun updateCandidates() {
        if (panel != null) return
        candidates = when {
            !prefs.suggestions || sensitiveField || currentMode == Mode.SYMBOLS -> emptyList()
            currentMode == Mode.FIDEL ->
                if (latinBuffer.isNotEmpty()) fidelWords() else engine.suggestions(previousWord(), limit = SUGGESTIONS)
            latinBuffer.isNotEmpty() -> {
                val translationEngine = transliterationEngine()
                if (translationEngine != null) {
                    withTyped(
                        translationEngine.candidates(
                            latinBuffer,
                            compositionPrevious,
                            personalFor(),
                            limit = SUGGESTIONS,
                        ),
                    )
                } else {
                    latinLexicon()?.complete(
                        latinBuffer,
                        compositionPrevious?.lowercase(),
                        limit = SUGGESTIONS,
                        caseSensitive = false,
                    ).orEmpty()
                }
            }
            !isTransliterationMode && latinLexicon() != null -> {
                val dictionary = latinLexicon()!!
                val previous = previousWord()?.lowercase()
                val predicted = if (previous == null) emptyList() else dictionary.predictNext(previous, 4)
                (predicted + dictionary.commonPhrases(4)).distinct().take(SUGGESTIONS)
            }
            isRaw -> emptyList()
            else -> transliterationEngine()?.suggestions(previousWord(), limit = SUGGESTIONS).orEmpty()
        }
        showForms()
        renderCandidates(candidates)
    }

    private fun onCharacter(label: String) {
        dismissLanguagePicker()
        globeRound = emptyList()
        when (currentMode) {
            Mode.AMHARIC, Mode.TIGRINYA -> {
                if (isRaw) {
                    commitDirect(label)
                } else {
                    appendLatin(label)
                }
            }
            Mode.ENGLISH, Mode.OROMO -> appendLatinWord(label)
            // Marks only: the letters have keys of their own kind, see tapFidel.
            Mode.FIDEL, Mode.SYMBOLS -> commitDirect(label)
        }
    }

    private fun appendLatin(letter: String) {
        if (latinBuffer.isEmpty()) compositionPrevious = previousWord()
        autoSpace = false
        if (latinBuffer.length >= MAX_WORD) return
        latinBuffer += letter
        updateComposing()
    }

    private fun appendLatinWord(letter: String) {
        if (latinBuffer.isEmpty()) compositionPrevious = previousWord()
        autoSpace = false
        if (latinBuffer.length >= MAX_WORD) return
        latinBuffer += letter
        shift = false
        updateComposing()
    }

    private fun updateComposing() {
        lastEditAt = SystemClock.uptimeMillis()
        val inputConnection = currentInputConnection
        if (latinBuffer.isEmpty()) {
            inputConnection?.setComposingText("", 1)
            compositionPrevious = null
            updateCandidates()
            return
        }
        val translationEngine = transliterationEngine()
        if (currentMode == Mode.FIDEL) {
            // The letter is certain, so it goes out before the words are looked up.
            inputConnection?.setComposingText(latinBuffer, 1)
            showForms()
            candidates = fidelWords()
        } else if (translationEngine != null) {
            val result = translationEngine.candidates(
                latinBuffer,
                compositionPrevious,
                personalFor(),
                limit = SUGGESTIONS,
            )
            candidates = withTyped(result)
            inputConnection?.setComposingText(result.firstOrNull() ?: latinBuffer, 1)
        } else {
            candidates = latinLexicon()?.complete(
                latinBuffer,
                compositionPrevious?.lowercase(),
                limit = SUGGESTIONS,
                caseSensitive = false,
            ).orEmpty()
            inputConnection?.setComposingText(latinBuffer, 1)
        }
        renderCandidates(candidates)
    }

    private fun commitCandidate(candidate: String) {
        if (latinBuffer.isNotEmpty()) {
            commitBufferWord(candidate, trailingSpace = true)
            autoSpace = true
        } else {
            feedbackNoop()
            currentInputConnection?.commitText("$candidate ", 1)
            rememberWord(candidate)
            autoSpace = true
            updateCandidates()
        }
    }

    /** The emoji that goes with the word being typed, or with the one just typed. */
    private fun suggestedEmoji(): String? {
        if (!prefs.suggestions || sensitiveField || currentMode == Mode.SYMBOLS) return null
        val tone = recent.tone
        // Asking the app what is before the cursor would be too slow here.
        if (latinBuffer.isEmpty()) return if (lastWordKnown) lastWord?.let { EmojiData.forWord(it, tone) } else null
        val best = candidates.firstOrNull()
        // On the Fidel keys the word typed is certain and the first suggestion a guess.
        if (currentMode == Mode.FIDEL) EmojiData.forWord(latinBuffer, tone)?.let { return it }
        best?.let { EmojiData.forWord(it, tone) }?.let { return it }
        EmojiData.forWord(latinBuffer, tone)?.let { return it }
        // Half a word may be on its way to one with an emoji. A whole one, like
        // እና (and), is not: the mother of እናቴ has no place there.
        val whole = when (currentMode) {
            Mode.AMHARIC -> best != null && AmharicWords.get()?.contains(best) == true
            Mode.FIDEL -> AmharicWords.get()?.contains(latinBuffer) == true
            Mode.TIGRINYA -> false
            else -> latinLexicon()?.lookup(latinBuffer.lowercase())?.isNotEmpty() == true
        }
        return if (whole) null else candidates.firstNotNullOfOrNull { EmojiData.forWord(it, tone) }
    }

    /** Takes the place of a word still being typed; after a finished word it is added. */
    private fun commitSuggestedEmoji(emoji: String) {
        currentInputConnection?.commitText("$emoji ", 1)
        latinBuffer = ""
        compositionPrevious = null
        shift = false
        candidates = emptyList()
        lastWordKnown = false
        lastEditAt = SystemClock.uptimeMillis()
        autoSpace = true
        if (learningAllowed) recent.useEmoji(emoji)
        updateCandidates()
    }

    private fun commitBufferWord(word: String, trailingSpace: Boolean) {
        val inputConnection = currentInputConnection ?: return
        feedbackNoop()
        inputConnection.commitText(word + if (trailingSpace) " " else "", 1)
        rememberWord(word)
        when {
            // A word kept in Latin letters is not an Amharic spelling to learn.
            isTransliterationMode -> if (!isRaw && word != latinBuffer) learn(latinBuffer, word, languageCode())
            // Typed in Fidel, there is no Latin spelling: only the word itself is kept.
            currentMode == Mode.FIDEL -> if (word.length > 1) learn(word, word, languageCode())
        }
        latinBuffer = ""
        compositionPrevious = null
        shift = false
        candidates = emptyList()
        updateCandidates()
    }

    private fun onSpace() {
        val now = SystemClock.uptimeMillis()
        if (latinBuffer.isNotEmpty()) {
            commitBufferWord(pendingWord(), trailingSpace = true)
            lastSpaceAt = now
            return
        }
        if (autoSpace) {
            // Tapping a suggestion already added the space; the habit of
            // pressing it too must not leave two.
            autoSpace = false
            lastSpaceAt = now
            return
        }
        val inputConnection = currentInputConnection ?: return
        val before = if (now - lastSpaceAt < DOUBLE_SPACE_MS && !sensitiveField && search == null) {
            inputConnection.getTextBeforeCursor(2, 0)
        } else {
            null
        }
        // Only right after a word: one letter, one space.
        if (before?.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
            val mode = if (currentMode == Mode.SYMBOLS) returnMode else currentMode
            val mark = if (mode == Mode.ENGLISH || mode == Mode.OROMO) "." else "።"
            inputConnection.beginBatchEdit()
            inputConnection.deleteSurroundingText(1, 0)
            inputConnection.commitText("$mark ", 1)
            inputConnection.endBatchEdit()
            lastSpaceAt = 0L
        } else {
            inputConnection.commitText(" ", 1)
            lastSpaceAt = now
        }
        lastEditAt = now
        updateCandidates()
    }

    /** Types [mark] after a word. The space a tapped suggestion added moves behind it. */
    private fun commitMark(mark: String) {
        val inputConnection = currentInputConnection ?: return
        if (autoSpace && inputConnection.getTextBeforeCursor(1, 0)?.toString() == " ") {
            inputConnection.beginBatchEdit()
            inputConnection.deleteSurroundingText(1, 0)
            inputConnection.commitText("$mark ", 1)
            inputConnection.endBatchEdit()
        } else {
            autoSpace = false
            inputConnection.commitText(mark, 1)
        }
        lastEditAt = SystemClock.uptimeMillis()
    }

    /**
     * What space commits in English: the letters typed. With "English
     * autocorrect" on it finishes the word they begin, but never stretches a
     * word that is already complete ("we" into "were") or a very short one.
     */
    private fun preferredEnglishWord(): String {
        val typed = latinBuffer
        if (!prefs.autocorrect || typed.length < 3) return typed
        if (englishLexicon.lookup(typed.lowercase()).isNotEmpty()) return typed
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
            val word = pendingWord()
            commitBufferWord(word, trailingSpace = false)
        }
        search?.let { return it.pickFirst() }
        if (!sendDefaultEditorAction(true)) {
            currentInputConnection?.commitText("\n", 1)
        }
        updateCandidates()
    }

    private fun onBackspace() {
        deleteBackward(byWord = false, firstPress = true)
    }

    /**
     * One backspace. A word being typed loses its last Fidel letter, vowel and
     * consonant together; selected text goes at once; otherwise the character
     * (or, held long enough, the word) before the cursor. Returns false when
     * there was nothing to delete.
     */
    private fun deleteBackward(byWord: Boolean, firstPress: Boolean): Boolean {
        dismissLanguagePicker()
        val inputConnection = currentInputConnection ?: return false
        if (latinBuffer.isNotEmpty()) {
            val letters = when {
                byWord -> latinBuffer.length
                isTransliterationMode && !isRaw -> transliterationEngine()?.lastSyllableLength(latinBuffer, pendingWord()) ?: 1
                else -> 1
            }
            latinBuffer = latinBuffer.dropLast(letters.coerceIn(1, latinBuffer.length))
            if (latinBuffer.isEmpty()) {
                compositionPrevious = null
                inputConnection.setComposingText("", 1)
                updateCandidates()
            } else {
                updateComposing()
            }
            return true
        }

        lastWordKnown = false
        autoSpace = false
        val selected = inputConnection.getSelectedText(0)
        if (!selected.isNullOrEmpty() || (search == null && selectionStart >= 0 && selectionStart != selectionEnd)) {
            inputConnection.commitText("", 1)
            // Forget it, so an app that reported it wrongly costs one press, not every one.
            selectionStart = -1
            selectionEnd = -1
            updateCandidates()
            return true
        }

        val before = inputConnection.getTextBeforeCursor(TEXT_LOOKBACK, 0)
        if (before != null && before.isEmpty()) {
            // Nothing before the cursor. Apps may still use the key, for example
            // to remove an address chip, so the first press goes to them. Terminals
            // and games take keys only and never report text: repeat it for them.
            val keysOnly = editorInfo?.inputType == InputType.TYPE_NULL
            if (firstPress || keysOnly) sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            if (firstPress) updateCandidates()
            return keysOnly
        }
        if (before != null) {
            val length = if (byWord) wordLengthBefore(before) else characterLengthBefore(before)
            inputConnection.deleteSurroundingText(length, 0)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // The app does not say what is there: delete one code point.
            inputConnection.deleteSurroundingTextInCodePoints(1, 0)
        } else {
            inputConnection.deleteSurroundingText(1, 0)
        }
        // While held, suggestions wait for the release: rebuilding the bar for
        // every letter would slow the deleting down.
        if (firstPress) updateCandidates()
        return true
    }

    /** The last character as a reader sees it: an emoji made of several code points counts as one. */
    private fun characterLengthBefore(text: CharSequence): Int {
        val characters = BreakIterator.getCharacterInstance()
        characters.setText(text.toString())
        val end = characters.last()
        val start = characters.previous()
        return if (start == BreakIterator.DONE) 1 else (end - start).coerceAtLeast(1)
    }

    /** The last word in [text] with the spaces after it, or one symbol; never 0. */
    private fun wordLengthBefore(text: CharSequence): Int {
        var start = text.length
        while (start > 0 && text[start - 1].isWhitespace()) start--
        if (start > 0 && isWordCharacter(text[start - 1])) {
            while (start > 0 && isWordCharacter(text[start - 1])) start--
        } else if (start > 0) {
            start -= characterLengthBefore(text.subSequence(0, start))
        }
        return (text.length - start).coerceAtLeast(1)
    }

    private fun isWordCharacter(char: Char): Boolean =
        char.isLetterOrDigit() || Character.getType(char) in WORD_CHARACTER_TYPES

    /**
     * Backspace deletes as soon as it is pressed and keeps going while held:
     * a letter at a time at first, then whole words, so holding it clears a
     * long message in a few seconds.
     */
    private inner class BackspaceHold : Runnable {
        private var held = false
        private var repeats = 0

        fun press() {
            cancel()
            held = true
            deleteBackward(byWord = false, firstPress = true)
            mainHandler.postDelayed(this, BACKSPACE_HOLD_MS)
        }

        override fun run() {
            if (!held) return
            repeats++
            val byWord = repeats > BACKSPACE_LETTERS_BEFORE_WORDS
            // Nothing more to delete: wait for the finger to lift.
            if (!deleteBackward(byWord, firstPress = false)) return
            mainHandler.postDelayed(this, if (byWord) BACKSPACE_WORD_MS else BACKSPACE_LETTER_MS)
        }

        fun release() {
            val repeated = held && repeats > 0
            cancel()
            if (repeated) updateCandidates()
        }

        fun cancel() {
            held = false
            repeats = 0
            mainHandler.removeCallbacks(this)
        }
    }

    private fun onPunctuation(label: String) {
        if (latinBuffer.isNotEmpty()) {
            val word = pendingWord()
            commitBufferWord(word, trailingSpace = false)
        }
        val mapped = if (
            label == "," && currentMode == Mode.AMHARIC && !isRaw && prefs.commaToFidel
        ) "፣" else label
        commitMark(mapped)
        updateCandidates()
    }

    /** Two colons are the old way to type the Ethiopic full stop. */
    private fun onColon() {
        val inputConnection = currentInputConnection
        val fidel = !sensitiveField && returnMode != Mode.ENGLISH && returnMode != Mode.OROMO
        if (fidel && inputConnection?.getTextBeforeCursor(1, 0)?.toString() == ":") {
            inputConnection.deleteSurroundingText(1, 0)
            inputConnection.commitText("።", 1)
        } else {
            commitDirect(":")
        }
    }

    private fun handleKey(label: String) {
        dismissLanguagePicker()
        if (label != "🌐") globeRound = emptyList()
        when (label) {
            "⇧" -> shift = !shift
            "⌫" -> onBackspace()
            MORE_KEY -> {
                moreSymbols = true
                renderBody()
            }
            "?123" -> {
                moreSymbols = false
                numberPad = false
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
            "@", "/" -> commitDirect(label)
            else -> onCharacter(label)
        }
    }

    /** The languages turned on in Settings, the one used last first. */
    private fun modesByUse(): List<Mode> {
        val enabled = enabledModes()
        return recentModes.filter { it in enabled } + (enabled - recentModes.toSet())
    }

    /**
     * The globe goes to the language used before this one, so the two somebody
     * switches between are always one press apart. Pressed again right away, it
     * goes on through the others.
     */
    private fun cycleLanguage() {
        val now = SystemClock.uptimeMillis()
        if (globeRound.isEmpty() || now - lastGlobeAt > GLOBE_AGAIN_MS) {
            globeRound = modesByUse()
            globeStep = 0
        }
        if (globeRound.size < 2) {
            // With one language on, the globe opens the full list instead of doing nothing.
            showLanguagePicker()
            return
        }
        lastGlobeAt = now
        globeStep = (globeStep + 1) % globeRound.size
        val mode = globeRound[globeStep]
        // The ones passed on the way were not used: they keep their places.
        remember(mode, before = globeRound)
        selectLanguage(mode)
    }

    private fun remember(mode: Mode, before: List<Mode> = modesByUse()) {
        recentModes = listOf(mode) + (before - mode)
        settings.setRecentLanguages(recentModes.map(::settingsCode))
    }

    private fun selectLanguage(mode: Mode) {
        languagePicker = false
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        currentMode = mode
        returnMode = mode
        shift = false
        panel = null
        renderBody()
        updateCandidates()
    }

    /** Holding the globe lists every language in the bar, for one tap to any of them. */
    private fun showLanguagePicker() {
        if (sensitiveField) return
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        languagePicker = true
        renderCandidates(candidates)
    }

    private fun dismissLanguagePicker() {
        if (!languagePicker) return
        languagePicker = false
        renderCandidates(candidates)
    }

    private fun renderLanguages(row: LinearLayout) {
        toolButtons?.visibility = View.GONE
        emojiChip?.visibility = View.GONE
        actionsDivider?.visibility = View.GONE
        voiceButton?.visibility = View.GONE
        emojiButton?.visibility = View.GONE
        val active = if (currentMode == Mode.SYMBOLS) returnMode else currentMode
        languageOrder.forEach { mode ->
            val chip = TextView(this).apply {
                text = languageName(mode)
                textSize = 16f
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(palette.candidateText)
                setPadding(dp(12), 0, dp(12), 0)
                background = if (mode == active) {
                    rounded(palette.key, palette.keyText, 2)
                } else {
                    pressableBackground(Color.TRANSPARENT, palette.keyPressed)
                }
                contentDescription = if (mode == active) "${languageName(mode)}, current" else "Type in ${languageName(mode)}"
                setOnClickListener {
                    feedback()
                    remember(mode)
                    selectLanguage(mode)
                }
            }
            row.addView(chip, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(34),
            ).apply { setMargins(dp(2), 0, dp(2), 0) })
        }
        candidateScroll?.scrollTo(0, 0)
    }

    /** Relabels the letter keys and the shift key for the current shift state. */
    private fun applyShift() {
        letterKeys.forEach { (key, letter) -> key.text = if (shift) letter.uppercase() else letter }
        shiftKey?.let { key ->
            setIcon(key, if (shift) R.drawable.ic_key_shift_on else R.drawable.ic_key_shift, palette.functionKeyText)
        }
        if (renderedBody != null) renderedBody = bodyState()
    }

    private fun flushPending(trailingSpace: Boolean) {
        if (latinBuffer.isEmpty()) return
        commitBufferWord(pendingWord(), trailingSpace)
    }

    /** What space, enter or punctuation commits: the best Fidel word, never the as-typed choice. */
    private fun pendingWord(): String = when {
        currentMode == Mode.ENGLISH -> preferredEnglishWord()
        isTransliterationMode -> candidates.firstOrNull { it != latinBuffer }
            ?: transliterationEngine()?.toFidel(latinBuffer, compositionPrevious)
            ?: latinBuffer
        else -> latinBuffer
    }

    /** Adds the letters as typed after the Fidel candidates. */
    private fun withTyped(fidel: List<String>): List<String> =
        if (latinBuffer.any { it.isLetter() } && latinBuffer !in fidel) fidel + latinBuffer else fidel

    private fun commitDirect(text: String) {
        languagePicker = false
        lastWordKnown = false
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        if (text.length == 1 && text[0] in CLOSING_MARKS) {
            commitMark(text)
        } else {
            autoSpace = false
            currentInputConnection?.commitText(text, 1)
        }
        updateCandidates()
    }

    /** Where text goes: the app, or the emoji search while it is open. */
    override fun getCurrentInputConnection(): InputConnection? = search?.connection ?: super.getCurrentInputConnection()

    /** For the emoji panel and the emoji search, which both write to the app itself. */
    private val emojiActions = object : EmojiStickerPanel.Actions, EmojiSearch.Actions {
        override fun feedback() = this@FidelInputMethodService.feedback()

        override fun typeEmoji(emoji: String) {
            appConnection()?.commitText(emoji, 1)
            if (search == null) {
                lastWordKnown = false
                autoSpace = false
            }
            lastEditAt = SystemClock.uptimeMillis()
            if (learningAllowed) recent.useEmoji(emoji)
        }

        override fun sendSticker(sticker: StickerItem) {
            StickerCommitter.send(this@FidelInputMethodService, appConnection(), currentInputEditorInfo, sticker)
            if (learningAllowed) recent.useSticker(sticker.file)
        }

        override fun search(stickersFirst: Boolean) = openSearch(stickersFirst)

        override fun backspace(pressed: Boolean) = if (pressed) backspaceHold.press() else backspaceHold.release()

        override fun closePanel() = this@FidelInputMethodService.closePanel()

        override fun closeSearch() = openEmojiPanel()
    }

    private fun appConnection(): InputConnection? = super.getCurrentInputConnection()

    private fun openEmojiPanel() {
        if (search == null && latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        val height = panelHeight()
        dropSearch()
        panel = EmojiStickerPanel(this, palette, recent, usesAmharic(), height, emojiActions)
        renderBody()
    }

    /** As tall as the keys and the bar a panel replaces, so nothing jumps. */
    private fun panelHeight(): Int {
        val keys = body?.height ?: 0
        val bar = if (panel == null) candidateHeightPx + (if (tibebBand != null) dp(8) else 0) else 0
        return if (keys > 0) keys + bar else dp(300)
    }

    private fun openSearch(stickersFirst: Boolean) {
        val root = rootView as? LinearLayout ?: return
        panel = null
        val search = EmojiSearch(this, palette, recent, usesAmharic(), stickersFirst, emojiActions)
        search.onCleared = {
            forgetTyping()
            updateCandidates()
        }
        forgetTyping()
        if (currentMode == Mode.SYMBOLS) currentMode = returnMode
        this.search = search
        root.addView(search.view, 0)
        renderBody()
    }

    /** Leaves the emoji search, if it is open; the keys type into the app again. */
    private fun dropSearch() {
        val closing = search ?: return
        search = null
        (closing.view.parent as? ViewGroup)?.removeView(closing.view)
        forgetTyping()
    }

    /** A word half typed in one place must not go on in another. */
    private fun forgetTyping() {
        latinBuffer = ""
        compositionPrevious = null
        candidates = emptyList()
        lastWordKnown = false
        autoSpace = false
        shift = false
        showForms()
    }

    private fun openClipboardPanel() {
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        panel = ClipboardPanel(
            context = this,
            palette = palette,
            history = clipboard,
            amharic = usesAmharic(),
            heightPx = panelHeight(),
            onPaste = { text ->
                panel = null
                renderBody()
                paste(text)
            },
            onEdit = { action -> currentInputConnection?.performContextMenuAction(action) },
            onTurnOn = {
                settings.setClipboard(true)
                prefs = settings.snapshot()
                clipboard.settingChanged()
            },
            onClose = { closePanel() },
        )
        renderBody()
    }

    /** Puts copied text at the cursor. */
    private fun paste(text: String) {
        if (latinBuffer.isNotEmpty()) flushPending(trailingSpace = false)
        if (text.length > MAX_TYPED_PASTE) {
            currentInputConnection?.performContextMenuAction(android.R.id.paste)
        } else {
            currentInputConnection?.commitText(text, 1)
        }
        lastWordKnown = false
        autoSpace = false
        updateCandidates()
    }

    /** The app's language, for the keyboard's own words. */
    private fun usesAmharic(): Boolean = when (prefs.appLanguage) {
        "am" -> true
        "en" -> false
        else -> resources.configuration.locales[0].language == "am"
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

    private fun closePanel() {
        if (panel == null) return
        panel = null
        lastKeyAt = 0L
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
        if (!learningAllowed || sensitiveField || search != null || latin.isBlank() || fidel.isBlank()) return
        if (fidel.contains(' ')) return
        val word = LearnedWord(latin, fidel, language)
        personal.getOrPut(language) { PersonalWords() }.learn(latin, fidel, language)
        if (loadingMemory) learnedWhileLoading += word
        // Saved together a little later, so typing never waits for the disk.
        if (unsaved.isEmpty()) mainHandler.postDelayed(saveLearned, SAVE_LEARNED_MS)
        unsaved[word] = (unsaved[word] ?: 0) + 1
    }

    /** The word before the cursor. Known from typing when possible, else read from the app. */
    private fun previousWord(): String? {
        if (!lastWordKnown) {
            lastWord = previousWordFromText()
            lastWordKnown = true
        }
        return lastWord
    }

    /** Remembers what was just typed as the word before the cursor. */
    private fun rememberWord(text: String) {
        lastWord = lastWordOf(text)
        lastWordKnown = true
        lastEditAt = SystemClock.uptimeMillis()
    }

    private fun previousWordFromText(): String? {
        val before = currentInputConnection?.getTextBeforeCursor(160, 0)?.toString() ?: return null
        return lastWordOf(before)
    }

    private fun lastWordOf(text: String): String? {
        val trimmed = text.trimEnd()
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
        MORE_KEY -> "Ge'ez numbers and more symbols"
        "ABC" -> "Letters"
        "🌐" -> "Switch language. Hold for every language"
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
     * Key feedback. With [order] set (0 = ሰ … 6 = ሶ) the key sound is that
     * order's note instead of the click, so each vowel has its own pitch.
     */
    private fun feedback(order: Int? = null) {
        lastKeyAt = SystemClock.uptimeMillis()
        mainHandler.removeCallbacks(bringToolsBack)
        mainHandler.postDelayed(bringToolsBack, TOOLS_BACK_MS)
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
