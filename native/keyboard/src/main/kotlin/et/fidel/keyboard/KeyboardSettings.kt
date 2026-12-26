package et.fidel.keyboard

import android.content.Context
import android.content.res.Configuration
import kotlin.math.roundToInt

data class KeyboardPrefs(
    val theme: String,
    val keyHeightDp: Int,
    val sound: Boolean,
    val vibration: Boolean,
    val learning: Boolean,
    val suggestions: Boolean,
    val autocorrect: Boolean,
    val commaToFidel: Boolean,
    val appLanguage: String,
    val onboardingDone: Boolean = false,
    /** default (flat), raised or genna. Raised is the out-of-the-box look. */
    val keyboardStyle: String = "raised",
    /** Languages the globe key switches between, in [KeyboardSettings.LANGUAGES] order. */
    val languages: List<String> = KeyboardSettings.DEFAULT_LANGUAGES,
    /** Keep copied text for the clipboard panel. Off until the user turns it on. */
    val clipboard: Boolean = false,
)

/** SharedPreferences shared by the IME, the widget, and the Expo module. */
class KeyboardSettings(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun snapshot(): KeyboardPrefs = KeyboardPrefs(
        theme = prefs.getString(KEY_THEME, "system") ?: "system",
        keyHeightDp = keyHeightDp(),
        sound = prefs.getBoolean(KEY_SOUND, true),
        vibration = prefs.getBoolean(KEY_VIBRATION, true),
        learning = prefs.getBoolean(KEY_LEARNING, true),
        suggestions = prefs.getBoolean(KEY_SUGGESTIONS, true),
        // Off unless chosen: the English list is too small to tell a finished
        // word from the start of a longer one.
        autocorrect = prefs.getBoolean(KEY_AUTOCORRECT, false),
        commaToFidel = prefs.getBoolean(KEY_COMMA, true),
        appLanguage = prefs.getString(KEY_APP_LANGUAGE, "system") ?: "system",
        onboardingDone = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
        keyboardStyle = prefs.getString(KEY_KEYBOARD_STYLE, "raised")
            ?.takeIf { it in KEYBOARD_STYLES } ?: "raised",
        languages = normalizeLanguages(prefs.getString(KEY_LANGUAGES, null)?.split(',')),
        clipboard = prefs.getBoolean(KEY_CLIPBOARD, false),
    )

    fun setClipboard(value: Boolean) = prefs.edit().putBoolean(KEY_CLIPBOARD, value).apply()

    fun setLanguages(values: List<String>) =
        prefs.edit().putString(KEY_LANGUAGES, normalizeLanguages(values).joinToString(",")).apply()

    /** The languages typed in, the latest first. The keyboard opens with the first of them. */
    fun recentLanguages(): List<String> = prefs.getString(KEY_RECENT_LANGUAGES, null)?.split(',').orEmpty()

    fun setRecentLanguages(values: List<String>) =
        prefs.edit().putString(KEY_RECENT_LANGUAGES, values.joinToString(",")).apply()

    /** Bumped by the app whenever Personal memory is edited there, so the IME reloads it. */
    fun memoryGeneration(): Long = prefs.getLong(KEY_MEMORY_GENERATION, 0L)

    fun bumpMemoryGeneration() =
        prefs.edit().putLong(KEY_MEMORY_GENERATION, memoryGeneration() + 1).apply()

    fun setTheme(value: String) = prefs.edit().putString(KEY_THEME, value).apply()
    fun setKeyHeightDp(value: Int) =
        prefs.edit().putInt(KEY_CHOSEN_HEIGHT, value.coerceIn(MIN_KEY_HEIGHT, MAX_KEY_HEIGHT)).apply()

    /** The height the user chose, or one that suits the screen. */
    private fun keyHeightDp(): Int {
        val chosen = prefs.getInt(KEY_CHOSEN_HEIGHT, 0)
        if (chosen > 0) return chosen.coerceIn(MIN_KEY_HEIGHT, MAX_KEY_HEIGHT)
        // Before, every phone had 48 dp keys unless the user changed them. A
        // changed height still counts; 48 was only the old default, and too small.
        val earlier = prefs.getInt(KEY_KEY_HEIGHT, OLD_KEY_HEIGHT)
        if (earlier != OLD_KEY_HEIGHT) return earlier.coerceIn(MIN_KEY_HEIGHT, MAX_KEY_HEIGHT)
        val screen = appContext.resources.configuration
        return defaultKeyHeightDp(maxOf(screen.screenHeightDp, screen.screenWidthDp))
    }
    fun setSound(value: Boolean) = prefs.edit().putBoolean(KEY_SOUND, value).apply()
    fun setVibration(value: Boolean) = prefs.edit().putBoolean(KEY_VIBRATION, value).apply()
    fun setLearning(value: Boolean) = prefs.edit().putBoolean(KEY_LEARNING, value).apply()
    fun setSuggestions(value: Boolean) = prefs.edit().putBoolean(KEY_SUGGESTIONS, value).apply()
    fun setAutocorrect(value: Boolean) = prefs.edit().putBoolean(KEY_AUTOCORRECT, value).apply()
    fun setCommaToFidel(value: Boolean) = prefs.edit().putBoolean(KEY_COMMA, value).apply()
    fun setAppLanguage(value: String) = prefs.edit().putString(KEY_APP_LANGUAGE, value).apply()
    fun setOnboardingDone(value: Boolean) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()
    fun setKeyboardStyle(value: String) =
        prefs.edit().putString(KEY_KEYBOARD_STYLE, value.takeIf { it in KEYBOARD_STYLES } ?: "raised").apply()

    fun isDark(context: Context = appContext): Boolean = when (prefs.getString(KEY_THEME, "system") ?: "system") {
        "dark" -> true
        "light" -> false
        else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    fun set(key: String, value: Any) {
        when (key) {
            "theme" -> setTheme(value.toString())
            "keyHeightDp" -> (value as? Number)?.let { setKeyHeightDp(it.toInt()) }
            "sound" -> setSound(value == true || value.toString() == "true")
            "vibration" -> setVibration(value == true || value.toString() == "true")
            "learning" -> setLearning(value == true || value.toString() == "true")
            "suggestions" -> setSuggestions(value == true || value.toString() == "true")
            "autocorrect" -> setAutocorrect(value == true || value.toString() == "true")
            "commaToFidel" -> setCommaToFidel(value == true || value.toString() == "true")
            "appLanguage" -> setAppLanguage(value.toString())
            "onboardingDone" -> setOnboardingDone(value == true || value.toString() == "true")
            "keyboardStyle" -> setKeyboardStyle(value.toString())
            "languages" -> setLanguages(
                (value as? List<*>)?.map { it.toString() } ?: value.toString().split(','),
            )
            "clipboard" -> setClipboard(value == true || value.toString() == "true")
            else -> error("Unknown keyboard setting: $key")
        }
    }

    companion object {
        const val PREFS_NAME = "fidel_keyboard"
        private const val KEY_THEME = "theme"
        /** Where versions with 48 dp keys kept the height. Read, never written. */
        private const val KEY_KEY_HEIGHT = "key_height_dp"
        private const val KEY_CHOSEN_HEIGHT = "chosen_key_height_dp"
        private const val OLD_KEY_HEIGHT = 48
        const val MIN_KEY_HEIGHT = 40
        const val MAX_KEY_HEIGHT = 72

        /**
         * About 7% of the height an app has on the screen: 52 dp keys on a small
         * phone and 60 on the 6-inch reference phone, or 56 if it had navigation
         * buttons, which take room. In steps of four, like the buttons in Settings.
         */
        fun defaultKeyHeightDp(screenHeightDp: Int): Int =
            (screenHeightDp * 0.072f / 4).roundToInt().times(4).coerceIn(52, 60)

        private const val KEY_SOUND = "sound"
        private const val KEY_VIBRATION = "vibration"
        private const val KEY_LEARNING = "learning"
        private const val KEY_SUGGESTIONS = "suggestions"
        private const val KEY_AUTOCORRECT = "autocorrect"
        private const val KEY_COMMA = "comma_to_fidel"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_KEYBOARD_STYLE = "keyboard_style"
        private const val KEY_LANGUAGES = "languages"
        private const val KEY_RECENT_LANGUAGES = "recent_languages"
        private const val KEY_MEMORY_GENERATION = "memory_generation"
        private const val KEY_CLIPBOARD = "clipboard"
        private val KEYBOARD_STYLES = setOf("default", "raised", "genna")

        /** Every typing language, in the order they are listed. The globe key starts with the one used before. */
        val LANGUAGES = listOf("am", "ti", "fidel", "om", "en")

        /** Amharic both ways, with Latin letters and with Fidel keys, so whoever wants the other finds it. */
        val DEFAULT_LANGUAGES = listOf("am", "fidel", "en")

        /** Known codes only, in [LANGUAGES] order, never empty. */
        fun normalizeLanguages(values: List<String>?): List<String> {
            val wanted = values.orEmpty().map { it.trim() }.toSet()
            return LANGUAGES.filter { it in wanted }.ifEmpty { DEFAULT_LANGUAGES }
        }
    }
}
