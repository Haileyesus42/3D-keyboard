package et.fidel.keyboard

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Digits and symbols: people sign in, pay and share links with this keyboard. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w411dp-h807dp-xhdpi")
class SymbolsTest {
    private val signs = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~"

    private fun field(variation: Int) = KeyboardHarness(InputType.TYPE_CLASS_TEXT or variation)

    /** Types a sign from whichever page has it. */
    private fun KeyboardHarness.sign(sign: Char) {
        if (find("Letters") == null) tap("Numbers and symbols")
        if (visible().none { it is KeyView && it.text.toString() == sign.toString() }) {
            tap(if (find("Ge'ez numbers") != null) "Ge'ez numbers" else "Numbers and symbols")
        }
        tap(sign.toString())
    }

    @Test
    fun `every sign and digit can be typed, in ordinary fields and passwords`() {
        for (variation in listOf(InputType.TYPE_TEXT_VARIATION_NORMAL, InputType.TYPE_TEXT_VARIATION_PASSWORD)) {
            with(field(variation)) {
                for (sign in signs + "0123456789") sign(sign)
                assertEquals(signs + "0123456789", text)
            }
        }
    }

    @Test
    fun `email fields have the at sign beside the letters`() = with(field(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)) {
        type("abebe")
        tap("@")
        type("mail")
        tap(".")
        type("com")
        assertEquals("abebe@mail.com", text)
    }

    @Test
    fun `web addresses have a slash there, and ordinary fields a comma`() {
        with(field(InputType.TYPE_TEXT_VARIATION_URI)) {
            assertNotNull(find("/"))
            assertNull(find("Comma"))
        }
        with(field(InputType.TYPE_TEXT_VARIATION_NORMAL)) {
            assertNotNull(find("Comma"))
            assertTrue(visible().none { it.text.toString() == "@" })
        }
    }

    @Test
    fun `moving from an email field to a message brings the comma back`() = with(field(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)) {
        assertNotNull(find("@"))
        editor.inputType = InputType.TYPE_CLASS_TEXT
        focus()
        assertNotNull(find("Comma"))
        assertTrue(visible().none { it.text.toString() == "@" })
    }

    @Test
    fun `fields for numbers open on big digits`() {
        val fields = mapOf(
            InputType.TYPE_CLASS_PHONE to "+251911*#",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED to "-1250.75",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD to "4096",
            InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME to "10:45",
        )
        for ((type, typed) in fields) {
            with(KeyboardHarness(type)) {
                for (key in typed) tap(key.toString())
                assertEquals(typed, text)
                tap("Backspace")
                assertEquals(typed.dropLast(1), text)
                assertNotNull(find("Enter"))
                // The letters are one tap away, and lead to every symbol.
                tap("Letters")
                assertNotNull(find("q"))
                tap("Numbers and symbols")
                assertNotNull(find("%"))
            }
        }
    }

    @Test
    fun `a message after a phone number opens on letters, in the same language`() = with(field(InputType.TYPE_TEXT_VARIATION_NORMAL)) {
        tap("Switch language")
        val language = visible().first { it.contentDescription?.startsWith("Space") == true }.contentDescription
        editor.inputType = InputType.TYPE_CLASS_PHONE
        focus()
        assertNotNull(find("7"))
        editor.inputType = InputType.TYPE_CLASS_TEXT
        focus()
        assertNotNull("the Fidel keys, one press of the globe away", find("ሀ"))
        assertEquals(language, visible().first { it.contentDescription?.startsWith("Space") == true }.contentDescription)
    }

    @Test
    fun `an at sign ends the word before it`() = with(field(InputType.TYPE_TEXT_VARIATION_NORMAL)) {
        type("selam")
        sign('@')
        assertEquals("ሰላም@", text)
    }

    @Test
    fun `the second page has the Ge'ez numbers and leads back`() = with(field(InputType.TYPE_TEXT_VARIATION_NORMAL)) {
        tap("Numbers and symbols")
        tap("Ge'ez numbers")
        for (number in listOf("፩", "፲", "፳", "፻", "፼")) tap(number)
        assertEquals("፩፲፳፻፼", text)
        tap("Letters")
        assertNotNull(find("q"))
        // It opens on the first page again.
        tap("Numbers and symbols")
        assertNotNull(find("@"))
    }

    @Test
    fun `delete, enter, comma and full stop stay in reach on both pages`() = with(field(InputType.TYPE_TEXT_FLAG_MULTI_LINE)) {
        tap("Numbers and symbols")
        repeat(2) { page ->
            for (key in listOf("Backspace", "Enter", "Comma", "Period", "Space", "Letters", "Switch language")) {
                assertNotNull("$key on page ${page + 1}", find(key))
            }
            if (page == 0) tap("Ge'ez numbers")
        }
        tap("፩")
        tap("Backspace")
        assertEquals("", text)
    }

    @Test
    fun `two colons are the Ethiopic full stop, except in passwords`() {
        with(field(InputType.TYPE_TEXT_VARIATION_NORMAL)) {
            tap("Numbers and symbols")
            tap(":")
            assertEquals(":", text)
            tap(":")
            assertEquals("።", text)
        }
        with(field(InputType.TYPE_TEXT_VARIATION_PASSWORD)) {
            tap("Numbers and symbols")
            tap(":")
            tap(":")
            assertEquals("::", text)
        }
    }
}
