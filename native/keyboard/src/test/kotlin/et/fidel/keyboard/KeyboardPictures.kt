package et.fidel.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.InputType
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers
import java.io.File

/** Draws the keyboard to build/keyboard-pictures, to look at a change without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [29], qualifiers = "w411dp-h807dp-xhdpi")
class KeyboardPictures {
    private fun KeyboardHarness.picture(name: String) {
        val root = ReflectionHelpers.getField<View>(this, "root")
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val folder = File("build/keyboard-pictures").apply { mkdirs() }
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun draw(style: String, theme: String, language: String) {
        val settings = KeyboardSettings(RuntimeEnvironment.getApplication())
        settings.setKeyboardStyle(style)
        settings.setTheme(theme)
        settings.setAppLanguage(language)
        with(KeyboardHarness()) {
            val phone = service.applicationContext.getSystemService(ClipboardManager::class.java)
            fun copy(text: String) {
                phone.setPrimaryClip(ClipData.newPlainText("", text))
                settle()
            }
            copy("ቦሌ መድኃኔዓለም አጠገብ፣ አዲስ አበባ")
            picture("$style-$theme-$language-1-bar")
            type("sela")
            picture("$style-$theme-$language-2-typing")
            repeat(2) { tap("Backspace") }
            pause(2_000)
            tap("Clipboard".takeIf { find(it) != null } ?: error("no clipboard button"))
            picture("$style-$theme-$language-3-off")
            tap(if (language == "am") "አብራ" else "Turn on")
            finishBackgroundWork(ClipboardHistory.getInstance(service), "executor")
            copy("0911 22 33 44")
            copy("https://maps.app.goo.gl/x7Qe1 is where we meet on Saturday at three, bring the documents and call me when you arrive")
            tap(if (language == "am") "ሰካ" else "Pin")
            copy("Commercial Bank of Ethiopia")
            picture("$style-$theme-$language-4-list")
        }
    }

    /** The emoji and sticker panel, skin tones, search, and an emoji offered while typing. */
    private fun drawEmoji(style: String, theme: String, language: String) {
        val settings = KeyboardSettings(RuntimeEnvironment.getApplication())
        settings.setKeyboardStyle(style)
        settings.setTheme(theme)
        settings.setAppLanguage(language)
        val am = language == "am"
        with(KeyboardHarness()) {
            finishEmojiWork()
            fun shot(name: String) {
                finishEmojiWork()
                picture("emoji-$style-$theme-$language-$name")
            }
            type("buna")
            shot("0-word")
            tap("Space")
            tapCell("Emoji and stickers")
            shot("1-emoji")
            tapCell(if (am) "እጆች እና ሰዎች" else "Hands and people")
            hold("👋")
            shot("2-tones")
            tapCell(if (am) "ስቲከሮች" else "Stickers")
            shot("3-stickers")
            tapCell(if (am) "ምግብ እና መጠጥ" else "Food and drink")
            shot("4-food")
            tapCell(if (am) "ፈልግ" else "Search")
            shot("5-search-empty")
            type("fikir")
            shot("6-search")
        }
    }

    @Test fun emojiGenna() = drawEmoji("genna", "light", "am")
    @Test fun emojiRaisedDay() = drawEmoji("raised", "light", "en")
    @Test fun emojiPlainNight() = drawEmoji("default", "dark", "am")

    /** The same keyboard with the old 48 dp keys and with the height that suits the screen. */
    @Test
    fun heights() {
        val settings = KeyboardSettings(RuntimeEnvironment.getApplication())
        settings.setKeyboardStyle("genna")
        with(KeyboardHarness()) { picture("height-new"); tap("Numbers and symbols"); picture("height-new-symbols") }
        settings.setKeyHeightDp(48)
        with(KeyboardHarness()) { picture("height-old") }
    }

    @Test
    fun symbols() {
        val settings = KeyboardSettings(RuntimeEnvironment.getApplication())
        for ((style, theme) in listOf("raised" to "light", "genna" to "light", "default" to "dark")) {
            settings.setKeyboardStyle(style)
            settings.setTheme(theme)
            with(KeyboardHarness()) {
                tap("Numbers and symbols")
                picture("symbols-1-$style-$theme")
                tap("Ge'ez numbers")
                picture("symbols-2-$style-$theme")
            }
        }
        with(KeyboardHarness(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)) { picture("email-default-dark") }
        settings.setKeyboardStyle("raised")
        settings.setTheme("light")
        with(KeyboardHarness(InputType.TYPE_CLASS_PHONE)) { picture("phone-raised-light") }
        settings.setAppLanguage("am")
        with(KeyboardHarness(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD)) { picture("pin-raised-light") }
    }

    /** The Fidel keys on a narrow phone: at rest, with the forms of a letter, and with words offered. */
    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun fidelKeys() {
        val settings = KeyboardSettings(RuntimeEnvironment.getApplication())
        for ((style, theme) in listOf("raised" to "light", "genna" to "light", "default" to "dark", "default" to "light")) {
            settings.setKeyboardStyle(style)
            settings.setTheme(theme)
            with(KeyboardHarness()) {
                useFidelKeys()
                picture("fidel-1-$style-$theme")
                tapLetter('ሀ')
                picture("fidel-2-$style-$theme")
                tap("Backspace")
                typeFidel("ሰላ")
                tapLetter('መ')
                picture("fidel-3-$style-$theme")
            }
        }
        // The largest text size that must still fit the keys.
        RuntimeEnvironment.setFontScale(1.3f)
        with(KeyboardHarness()) {
            tapLetter('ጨ')
            picture("fidel-4-large-text")
        }
        RuntimeEnvironment.setFontScale(1f)
    }

    @Test fun genna() = draw("genna", "light", "am")
    @Test fun raisedDay() = draw("raised", "light", "en")
    @Test fun plainNight() = draw("default", "dark", "am")
}
