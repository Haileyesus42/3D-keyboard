package et.fidel.keyboard

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Presses the real keys on Android 10, the reference phone's version, and reads the text editor. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w411dp-h807dp-xhdpi")
class TypingOnKeysTest {
    private val keyboard by lazy { KeyboardHarness() }

    @Test
    fun `latin letters become Fidel and space keeps the word`() = with(keyboard) {
        type("selam ")
        assertEquals("ሰላም ", text)
        type("endet neh ")
        assertEquals("ሰላም እንዴት ነህ ", text)
    }

    @Test
    fun `s and e write the same letter after sie was typed`() = with(keyboard) {
        type("sie se ")
        assertEquals("ሴ ሰ ", text)
        // Even when ሴ is then picked for the same two letters, twice.
        repeat(2) {
            type("se")
            tap("Candidate ሴ")
        }
        type("se ")
        assertEquals("ሴ ሰ ሴ ሴ ሰ ", text)
    }

    @Test
    fun `the Fidel keys show the letters that type each form`() = with(keyboard) {
        down(0, "Switch language")
        pause(600)
        up(0)
        tap("Type in ፊደል")
        tap("ሰ")
        assertEquals("ሰ", text)
        assertEquals(
            listOf("ሰ se", "ሱ su", "ሲ si", "ሳ sa", "ሴ sie", "ስ s", "ሶ so", "ሷ sua"),
            visible().map { it.text.toString() }.filter { '\n' in it }.map { it.replace('\n', ' ') },
        )
        tap("Change to ሴ")
        assertEquals("ሴ", text)
        for (letter in listOf("አ", "ነ", "መ")) tap(letter)
        assertEquals("ሴአነመ", text)
    }

    @Test
    fun `a key types while the finger is still down`() = with(keyboard) {
        down(0, "s")
        assertEquals("ስ", text)
        up(0)
        assertEquals("ስ", text)
    }

    @Test
    fun `two thumbs can overlap`() = with(keyboard) {
        down(0, "s"); down(1, "e"); up(0); down(0, "l"); up(1); down(1, "a"); down(2, "m")
        up(0); up(2); up(1)
        down(0, "Space"); up(0)
        assertEquals("ሰላም ", text)
    }

    @Test
    fun `a thumb between two keys still types one of them`() = with(keyboard) {
        tapAt(between("s", "d"))
        assertTrue("got \"$text\"", text == "ስ" || text == "ድ")
    }

    @Test
    fun `one backspace removes one Fidel letter`() = with(keyboard) {
        type("selam")
        val seen = List(3) { tap("Backspace"); text }
        assertEquals(listOf("ሰላ", "ሰ", ""), seen)
    }

    @Test
    fun `the holiday greeting comes out right the way people type it`() = with(keyboard) {
        type("enkuan aderesachihu ")
        assertEquals("እንኳን አደረሳችሁ ", text)
    }

    @Test
    fun `one backspace takes one letter, whether wa is part of it or not`() = with(keyboard) {
        type("enkua")
        assertEquals("እንኳ", text)
        tap("Backspace")
        assertEquals("እን", text)
        tap("Backspace")
        tap("Backspace")
        type("adwa")
        assertEquals("አድዋ", text)
        tap("Backspace")
        assertEquals("አድ", text)
    }

    @Test
    fun `holding backspace clears everything`() = with(keyboard) {
        editor.setText("ሰላም እንዴት ነህ ደህና ነኝ እግዚአብሔር ይመስገን ዛሬ ምን ትሰራለህ ነገ እንገናኛለን")
        editor.setSelection(editor.length())
        focus()
        down(0, "Backspace")
        pause(300)
        val early = text.length
        pause(6_000)
        up(0)
        assertTrue("one letter at first", early > 50)
        assertEquals("", text)
    }

    @Test
    fun `backspace deletes the selection, not the letter before it`() = with(keyboard) {
        editor.setText("ሰላም እንዴት ነህ")
        editor.setSelection(4, 8)
        focus()
        tap("Backspace")
        assertEquals("ሰላም  ነህ", text)
        editor.selectAll()
        settle()
        tap("Backspace")
        assertEquals("", text)
    }

    @Test
    fun `moving the cursor while a word is typed keeps that word`() = with(keyboard) {
        type("selam")
        pause(1_000)
        editor.setSelection(0)
        settle()
        type("ne ")
        assertEquals("ነ ሰላም", text)
    }

    @Test
    fun `two quick spaces end the sentence once`() = with(keyboard) {
        type("selam  ")
        assertEquals("ሰላም። ", text)
        type("  ")
        assertEquals("ሰላም።   ", text)
    }

    @Test
    fun `slow spaces stay spaces`() = with(keyboard) {
        type("selam ")
        pause(900)
        type(" ")
        assertEquals("ሰላም  ", text)
    }

    @Test
    fun `a mark after a tapped suggestion comes before the space`() = with(keyboard) {
        type("sela")
        val pick = suggestions().first { it == "ሰላም" }
        tap("Candidate $pick")
        assertEquals("ሰላም ", text)
        tap(".")
        assertEquals("ሰላም. ", text)
        // The habit of pressing space after a suggestion must not add a second one.
        type("sela")
        tap("Candidate $pick")
        type(" ")
        assertEquals("ሰላም. ሰላም ", text)
    }

    @Test
    fun `the globe goes to English, where space keeps what was typed`() = with(keyboard) {
        tap("Switch language")
        type("hi we ")
        assertEquals("hi we ", text)
        tap("Switch language")
        type("selam ")
        assertEquals("hi we ሰላም ", text)
    }

    @Test
    fun `holding the globe lists the languages and changes nothing`() = with(keyboard) {
        down(0, "Switch language")
        pause(600)
        assertNotNull(find("Type in ትግርኛ"))
        up(0)
        assertNotNull("still listed after letting go", find("Type in ትግርኛ"))
        tap("Type in English")
        type("ok ")
        assertEquals("ok ", text)
    }

    @Test
    fun `enter waits for the finger to lift`() = with(keyboard) {
        type("selam")
        down(0, "Enter")
        assertEquals("ሰላም", text)
        up(0)
        assertEquals("ሰላም\n", text)
    }

    @Test
    fun `changing the layout under a finger keeps the other thumb working`() = with(keyboard) {
        down(0, "Numbers and symbols")
        down(1, "5")
        up(0)
        up(1)
        assertEquals("5", text)
    }

    @Test
    fun `tools step aside while typing and come back after a pause`() = with(keyboard) {
        assertNotNull(find("Clipboard"))
        type("selam ")
        assertNull("no flicker between words", find("Clipboard"))
        pause(1_600)
        assertNotNull(find("Clipboard"))
    }

    @Test
    fun `password fields type plain letters and show no suggestions`() {
        val password = KeyboardHarness(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        password.type("selam")
        assertEquals("selam", password.text)
        assertTrue(password.suggestions().isEmpty())
        assertNull(password.find("Clipboard"))
    }

    @Test
    fun `typed words are learned, saved together and still known after a restart`() = with(keyboard) {
        type("hirutiye hirutiye ")
        close()
        finishBackgroundWork()
        val saved = EncryptedStore.getInstance(service).allMemory()
        assertEquals(1, saved.size)
        assertEquals(2, saved.single().count)
        assertEquals("hirutiye", saved.single().latin)

        // A new keyboard reads them back and completes them.
        val restarted = KeyboardHarness()
        restarted.finishBackgroundWork()
        restarted.type("hirut")
        assertTrue("${restarted.suggestions()}", saved.single().fidel in restarted.suggestions())
    }

    @Test
    fun `suggestions keep the letters as typed for an English word`() = with(keyboard) {
        type("ok")
        assertEquals("ok", suggestions().last())
        tap("Keep as typed: ok")
        assertEquals("ok ", text)
        assertFalse(text.any { it in '\u1200'..'\u137F' })
    }
}
