package et.fidel.keyboard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers
import java.io.File

/**
 * The keyboard as it appears in the store pictures, at 1.3 times their size.
 * scripts/store/build.py puts a headline and a chat above each one.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [29], qualifiers = "w411dp-h869dp-560dpi")
class StorePictures {
    private val app = RuntimeEnvironment.getApplication()

    private fun scene(name: String, language: String, style: String = "raised", theme: String = "light", play: KeyboardHarness.(am: Boolean) -> Unit) {
        val settings = KeyboardSettings(app)
        settings.setKeyboardStyle(style)
        settings.setTheme(theme)
        settings.setAppLanguage(language)
        // Each scene starts with the Latin keys, not with what the last one used.
        settings.setRecentLanguages(emptyList())
        with(KeyboardHarness()) {
            finishEmojiWork()
            play(language == "am")
            finishEmojiWork()
            val root = ReflectionHelpers.getField<View>(this, "root")
            val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            val folder = File("build/store-pictures").apply { mkdirs() }
            File(folder, "$name-$language.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun all(language: String) {
        scene("typing", language) { type("selam") }
        scene("fidel", language) {
            useFidelKeys()
            tapLetter('ሀ')
        }
        RecentItems(app).apply {
            for (file in listOf(
                "animal_gelada", "place_lalibela", "food_dorowot", "people_eskista_pair",
                "holiday_genna", "place_taxi", "people_ceremony", "buni_love",
            )) useSticker("$file.webp")
        }
        scene("stickers", language) { am ->
            tapCell("Emoji and stickers")
            tapCell(if (am) "ስቲከሮች" else "Stickers")
        }
        RecentItems(app).stickersOpen = false
        scene("search", language) { am ->
            tapCell("Emoji and stickers")
            tapCell(if (am) "ፈልግ" else "Search")
            type("ldet")
        }
        scene("languages", language) {
            down(0, "Switch language")
            pause(600)
            up(0)
        }
        scene("calendar", language) {
            tap("Ethiopian calendar")
            // The calendar opens on today's month: Genna when it is in it, else a day in the middle.
            val days = names().filter { Regex(""" \d+ ቀን \d{4}""") in it }
            tapCell(days.firstOrNull { "ታኅሣሥ 29 ቀን" in it } ?: days[days.size / 2])
        }
        scene("night", language, style = "genna") { type("melkam gena") }
        scene("private", language, style = "default", theme = "dark") { }
    }

    @Test fun english() = all("en")
    @Test fun amharic() = all("am")

    /** The keys of "selam" by themselves, for the wide banner. */
    @Test
    fun keys() {
        KeyboardSettings(app).run { setKeyboardStyle("raised"); setTheme("light") }
        with(KeyboardHarness()) {
            val px = { dp: Int -> (dp * app.resources.displayMetrics.density).toInt() }
            for (letter in "selam") {
                val key = ReflectionHelpers.callInstanceMethod<View>(
                    service, "makeKey",
                    ReflectionHelpers.ClassParameter.from(String::class.java, letter.toString()),
                    ReflectionHelpers.ClassParameter.from(Boolean::class.java, false),
                )
                key.measure(
                    View.MeasureSpec.makeMeasureSpec(px(50), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(px(58), View.MeasureSpec.EXACTLY),
                )
                key.layout(0, 0, key.measuredWidth, key.measuredHeight)
                val bitmap = Bitmap.createBitmap(key.width, key.height, Bitmap.Config.ARGB_8888)
                key.draw(Canvas(bitmap))
                File("build/store-pictures").mkdirs()
                File("build/store-pictures/key-$letter.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    @Test
    fun looks() {
        for ((style, theme) in listOf("raised" to "light", "default" to "light", "raised" to "dark", "genna" to "light")) {
            scene("look-$style-$theme", "am", style, theme) { type("selam") }
        }
    }
}
