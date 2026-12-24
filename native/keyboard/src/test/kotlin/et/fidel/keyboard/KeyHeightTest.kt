package et.fidel.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLog
import org.robolectric.util.ReflectionHelpers
import java.io.PrintStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w411dp-h807dp-xhdpi")
class KeyHeightTest {
    private val app = RuntimeEnvironment.getApplication()
    private val settings = KeyboardSettings(app)
    private val stored = app.getSharedPreferences(KeyboardSettings.PREFS_NAME, Context.MODE_PRIVATE)
    private fun height() = settings.snapshot().keyHeightDp

    @Test
    fun `keys suit the screen`() {
        assertEquals("small phone, 5 inch", 52, KeyboardSettings.defaultKeyHeightDp(568))
        assertEquals("reference phone, swipe navigation", 60, KeyboardSettings.defaultKeyHeightDp(807))
        assertEquals("the same with navigation buttons", 56, KeyboardSettings.defaultKeyHeightDp(774))
        assertEquals("tablet", 60, KeyboardSettings.defaultKeyHeightDp(1200))
        assertEquals(60, height())
    }

    @Test
    fun `a height the user chose is kept, in this version and from earlier ones`() {
        stored.edit().putInt("key_height_dp", 52).commit()
        assertEquals(52, height())
        settings.set("keyHeightDp", 64.0)
        assertEquals(64, height())
        // Choosing the old default on purpose counts too.
        settings.set("keyHeightDp", 48)
        assertEquals(48, height())
    }

    @Test
    fun `the old default grows`() {
        stored.edit().putInt("key_height_dp", 48).commit()
        assertEquals(60, height())
    }

    @Test
    fun `the keys on screen have that height`() {
        val density = app.resources.displayMetrics.density
        with(KeyboardHarness()) {
            // Each key leaves 2 dp free above and below it.
            for (key in listOf("q", "s", "Backspace", "Space")) assertEquals(key, 56f, view(key).height / density, 0.6f)
            val letters = ReflectionHelpers.getField<View>(this, "root").height
            tap("Numbers and symbols")
            val symbols = ReflectionHelpers.getField<View>(this, "root").height
            assertTrue("symbols grow the keyboard by ${(symbols - letters) / density} dp", (symbols - letters) / density <= 17f)
        }
    }

    @Test
    fun `putting the keys up is quick, and complains about nothing`() {
        // Android used to log an error with its call stack for every raised key,
        // which made ?123 and the first tap on a field take up to 200 ms.
        for (style in listOf("raised", "genna", "default")) {
            settings.setKeyboardStyle(style)
            with(KeyboardHarness()) {
                val complaints = complaintsWhile {
                    tap("Numbers and symbols")
                    tap("Letters")
                    tapCell("Emoji and stickers")
                    tapCell("Back to keys")
                }
                assertTrue("$style: ${complaints.take(2)}", complaints.isEmpty())
                // Every key still has a look of its own, so pressing one does not press them all.
                val a = view("a").background
                val s = view("s").background
                assertTrue(a !== s)
                a.state = intArrayOf(android.R.attr.state_pressed)
                assertTrue(android.R.attr.state_pressed !in s.state)
            }
        }
    }

    /**
     * The warnings and errors [work] itself logs. Java closes the databases of
     * earlier tests whenever it likes, on a thread of its own, and warns about it.
     */
    private fun complaintsWhile(work: () -> Unit): List<String> {
        val here = Thread.currentThread()
        val complaints = ArrayList<String>()
        val before = ShadowLog.stream
        ShadowLog.stream = object : PrintStream(before, true) {
            override fun println(line: String?) {
                if (Thread.currentThread() === here && line != null && Regex("^[WEA]/").containsMatchIn(line)) complaints += line
                super.println(line)
            }
        }
        try { work() } finally { ShadowLog.stream = before }
        return complaints
    }

    @Test
    fun `complaints of the work itself are noticed, those of other threads are not`() {
        ShadowLog.stream = System.out
        val seen = complaintsWhile {
            android.util.Log.w("Here", "a warning")
            android.util.Log.i("Here", "only news")
            Thread { android.util.Log.w("Elsewhere", "tidying up") }.apply { start(); join() }
        }
        assertEquals(listOf("W/Here: a warning"), seen.map { it.trim() })
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a copied key looks exactly like the drawn one`() {
        settings.setKeyboardStyle("raised")
        settings.setTheme("light")
        with(KeyboardHarness()) {
            val palette = KeyboardTheme.palette(dark = false, style = "raised")
            val density = app.resources.displayMetrics.density
            val px = { dp: Int -> (dp * density + 0.5f).toInt() }
            val drawn = KeyArt.raisedKey(
                palette.key, palette.keyHighlight, palette.keyPressed, palette.keyEdge,
                radiusPx = px(9).toFloat(), depthPx = px(4), onePx = px(1), rimAlpha = 90, grain = Grain.tile(density, dark = false),
            )
            fun picture(drawable: Drawable, state: IntArray) = Bitmap.createBitmap(px(38), px(52), Bitmap.Config.ARGB_8888).also {
                drawable.setBounds(0, 0, it.width, it.height)
                drawable.state = state
                drawable.draw(Canvas(it))
            }
            for (state in listOf(intArrayOf(), intArrayOf(android.R.attr.state_pressed))) {
                assertTrue("state ${state.size}", picture(drawn, state).sameAs(picture(view("a").background, state)))
            }
        }
    }

    @Test
    fun `newer phones get room for the navigation bar below the keys`() {
        with(KeyboardHarness()) {
            val root = ReflectionHelpers.getField<View>(this, "root")
            fun bottom(name: String) = IntArray(2).also { view(name).getLocationInWindow(it) }[1] + view(name).height
            fun top() = IntArray(2).also { root.getLocationInWindow(it) }[1]
            val height = root.height
            val space = bottom("Space") - top()
            // What Android 15 reports: a 48 dp bar below, a camera cutout at the left when turned.
            ReflectionHelpers.callInstanceMethod<Unit>(
                service, "leaveRoom",
                ReflectionHelpers.ClassParameter.from(Int::class.java, 40),
                ReflectionHelpers.ClassParameter.from(Int::class.java, 0),
                ReflectionHelpers.ClassParameter.from(Int::class.java, 96),
            )
            settle()
            assertEquals("the keyboard grows by the bar", height + 96, root.height)
            assertEquals("the keys stay above it", space, bottom("Space") - top())
            assertEquals("the first key is beside the cutout", 40, root.paddingLeft)
            type("selam ")
            assertEquals("ሰላም ", text)
            // The panels keep clear of it too.
            tap("Emoji and stickers")
            assertEquals(height + 96, root.height)
        }
    }

    @Test
    @Config(qualifiers = "w846dp-h363dp-land-xhdpi")
    fun `on its side the keyboard leaves room for the text`() {
        with(KeyboardHarness()) {
            val share = ReflectionHelpers.getField<View>(this, "root").height / app.resources.displayMetrics.density / 363f
            assertTrue("takes ${(share * 100).toInt()}% of the screen", share < 0.62f)
        }
    }
}
