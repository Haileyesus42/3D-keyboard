package et.fidel.keyboard

import android.content.Context
import android.content.res.Configuration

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
)

/** SharedPreferences shared by the IME, the widget, and the Expo module. */
class KeyboardSettings(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun snapshot(): KeyboardPrefs = KeyboardPrefs(
        theme = prefs.getString(KEY_THEME, "system") ?: "system",
        keyHeightDp = prefs.getInt(KEY_KEY_HEIGHT, 48).coerceIn(40, 64),
        sound = prefs.getBoolean(KEY_SOUND, true),
        vibration = prefs.getBoolean(KEY_VIBRATION, true),
        learning = prefs.getBoolean(KEY_LEARNING, true),
        suggestions = prefs.getBoolean(KEY_SUGGESTIONS, true),
        autocorrect = prefs.getBoolean(KEY_AUTOCORRECT, true),
        commaToFidel = prefs.getBoolean(KEY_COMMA, true),
        appLanguage = prefs.getString(KEY_APP_LANGUAGE, "system") ?: "system",
        onboardingDone = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
        keyboardStyle = prefs.getString(KEY_KEYBOARD_STYLE, "raised")
            ?.takeIf { it in KEYBOARD_STYLES } ?: "raised",
    )

    fun setTheme(value: String) = prefs.edit().putString(KEY_THEME, value).apply()
    fun setKeyHeightDp(value: Int) = prefs.edit().putInt(KEY_KEY_HEIGHT, value.coerceIn(40, 64)).apply()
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
            "keyHeightDp" -> setKeyHeightDp((value as? Number)?.toInt() ?: 48)
            "sound" -> setSound(value == true || value.toString() == "true")
            "vibration" -> setVibration(value == true || value.toString() == "true")
            "learning" -> setLearning(value == true || value.toString() == "true")
            "suggestions" -> setSuggestions(value == true || value.toString() == "true")
            "autocorrect" -> setAutocorrect(value == true || value.toString() == "true")
            "commaToFidel" -> setCommaToFidel(value == true || value.toString() == "true")
            "appLanguage" -> setAppLanguage(value.toString())
            "onboardingDone" -> setOnboardingDone(value == true || value.toString() == "true")
            "keyboardStyle" -> setKeyboardStyle(value.toString())
            else -> error("Unknown keyboard setting: $key")
        }
    }

    companion object {
        const val PREFS_NAME = "fidel_keyboard"
        private const val KEY_THEME = "theme"
        private const val KEY_KEY_HEIGHT = "key_height_dp"
        private const val KEY_SOUND = "sound"
        private const val KEY_VIBRATION = "vibration"
        private const val KEY_LEARNING = "learning"
        private const val KEY_SUGGESTIONS = "suggestions"
        private const val KEY_AUTOCORRECT = "autocorrect"
        private const val KEY_COMMA = "comma_to_fidel"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_KEYBOARD_STYLE = "keyboard_style"
        private val KEYBOARD_STYLES = setOf("default", "raised", "genna")
    }
}
