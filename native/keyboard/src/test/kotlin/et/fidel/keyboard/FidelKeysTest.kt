package et.fidel.keyboard

import android.text.InputType
import android.view.View
import et.fidel.engine.FidelAlphabet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The keyboard with the letters of the alphabet: tap ሀ, then pick ሀ ሁ ሂ ሃ ሄ ህ ሆ above the keys. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w360dp-h740dp-xhdpi")
class FidelKeysTest {
    private val keyboard by lazy { KeyboardHarness().apply { useFidelKeys() } }

    @Test
    fun `a letter shows its seven forms, and one more tap picks one`() = with(keyboard) {
        assertEquals("1234567890", topRow())
        tapLetter('ሀ')
        assertEquals("ሀ", text)
        assertEquals("ሀሁሂሃሄህሆኋ", topRow())
        tap("Change to ሁ")
        assertEquals("ሁ", text)
        // A slip is put right with one tap.
        tap("Change to ሂ")
        assertEquals("ሂ", text)
        tap("Space")
        assertEquals("ሂ ", text)
        assertEquals("1234567890", topRow())
    }

    @Test
    fun `every letter of the alphabet has a key and all its forms`() = with(keyboard) {
        val alphabet = "ሀለሐመሠረሰሸቀበተቸኀነኘአከኸወዐዘዠየደጀገጠጨጰጸፀፈፐቨ"
        assertEquals(34, alphabet.length)
        for (letter in alphabet) {
            tapLetter(letter)
            val forms = topRow()
            val base = letter.code
            assertEquals("$letter", FidelAlphabet.row(base).take(if (FidelAlphabet.hasWa(base)) 8 else 7).joinToString(""), forms)
            for (form in forms.drop(1)) {
                tap("Change to $form")
                assertEquals("$form", text)
            }
            tap("Backspace")
            assertEquals("", text)
        }
    }

    @Test
    fun `whole sentences come out letter for letter`() = with(keyboard) {
        typeFidel("ሰላም ዓለም። ኃይሌ ሥራ ፀሐይ፣ ቋንቋ 2019 ኧረ ")
        assertEquals("ሰላም ዓለም። ኃይሌ ሥራ ፀሐይ፣ ቋንቋ 2019 ኧረ ", text)
    }

    @Test
    fun `letters alone offer the word`() = with(keyboard) {
        for (letter in "ሰለመ") tapLetter(letter)
        assertEquals("ሰለመ", text)
        assertTrue("${suggestions()}", "ሰላም" in suggestions())
        tap("Candidate ሰላም")
        assertEquals("ሰላም ", text)
        // The bar goes on with the words that often follow.
        typeFidel("ነ")
        tap(".".takeIf { find(it) != null } ?: "።")
        assertEquals("ሰላም ነ።", text)
    }

    @Test
    fun `space keeps exactly what was typed`() = with(keyboard) {
        for (letter in "ሰለመ") tapLetter(letter)
        tap("Space")
        assertEquals("ሰለመ ", text)
    }

    @Test
    fun `backspace takes one letter and shows the forms of the one before`() = with(keyboard) {
        typeFidel("ሰላም")
        assertEquals("መሙሚማሜምሞሟ", topRow())
        tap("Backspace")
        assertEquals("ሰላ", text)
        assertEquals("ለሉሊላሌልሎሏ", topRow())
        tap("Change to ል")
        assertEquals("ሰል", text)
        repeat(2) { tap("Backspace") }
        assertEquals("", text)
        assertEquals("1234567890", topRow())
    }

    @Test
    fun `the form in the text is the one marked`() = with(keyboard) {
        fun marked() = views().filter { it is KeyView && it.isActivated }.map { (it as KeyView).text.toString() }
        assertTrue(marked().isEmpty())
        tapLetter('ሰ')
        assertEquals(listOf("ሰ"), marked())
        tap("Change to ሳ")
        assertEquals(listOf("ሳ"), marked())
        // ሀ borrows ኋ from ኀ, and stays the letter whose forms are shown.
        tapLetter('ሀ')
        tap("Change to ኋ")
        assertEquals("ሳኋ", text)
        assertEquals("ሀሁሂሃሄህሆኋ", topRow())
        assertEquals(listOf("ኋ"), marked())
    }

    @Test
    fun `holding ቀ types the ቐ of Tigrinya`() = with(keyboard) {
        down(0, centreOf(letterKey('ቀ')))
        assertEquals("ቀ", text)
        pause(600)
        up(0)
        assertEquals("ቐ", text)
        assertEquals("ቐቑቒቓቔቕቖቛ", topRow())
        tap("Change to ቕ")
        assertEquals("ቕ", text)
    }

    @Test
    fun `two thumbs can overlap`() = with(keyboard) {
        down(0, centreOf(letterKey('ሰ')))
        down(1, centreOf(letterKey('ለ')))
        up(0)
        down(0, "Change to ላ")
        up(1)
        down(1, centreOf(letterKey('መ')))
        up(0)
        up(1)
        assertEquals("ሰላመ", text)
    }

    @Test
    fun `new words are remembered and offered on both keyboards`() = with(keyboard) {
        typeFidel("ሐጎስዬ ")
        assertFalse("ሐጎስዬ" in AmharicWords.get()!!)
        for (letter in "ሐገሰ") tapLetter(letter)
        assertTrue("${suggestions()}", "ሐጎስዬ" in suggestions())
        repeat(3) { tap("Backspace") }
        close()
        finishBackgroundWork()
        assertEquals(listOf("ሐጎስዬ"), EncryptedStore.getInstance(service).allMemory().map { it.fidel })
    }

    @Test
    fun `the keyboard opens the way it was left`() {
        keyboard.typeFidel("ሰላም ")
        // The phone was restarted: nothing is left but what is saved.
        val restarted = KeyboardHarness()
        assertEquals("1234567890", restarted.topRow())
        // A password needs Latin letters; the next field has the Fidel keys again.
        restarted.editor.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        restarted.focus()
        restarted.type("abc")
        assertEquals("abc", restarted.text)
        restarted.editor.setText("")
        restarted.editor.inputType = InputType.TYPE_CLASS_TEXT
        restarted.focus()
        restarted.typeFidel("ሰላም ")
        assertEquals("ሰላም ", restarted.text)
    }

    @Test
    fun `the globe goes back and forth between the two languages in use`() {
        val keyboard = KeyboardHarness()
        with(keyboard) {
            fun language() = view("Space").contentDescription.toString().substringAfter(", ")
            assertEquals("አማርኛ", language())
            // The Fidel keys are on from the start: one press away.
            tap("Switch language")
            assertEquals("ፊደል", language())
            tap("Switch language")
            assertEquals("English", language())
            tap("Switch language")
            assertEquals("አማርኛ", language())
            // English and Fidel in turn: the third language does not get in the way.
            holdGlobe()
            tap("Type in English")
            holdGlobe()
            tap("Type in ፊደል")
            repeat(3) {
                typeFidel("ሰ ")
                tap("Switch language")
                assertEquals("English", language())
                type("a ")
                tap("Switch language")
                assertEquals("ፊደል", language())
            }
        }
    }

    @Test
    fun `suggestions can be turned off`() {
        KeyboardSettings(RuntimeEnvironment.getApplication()).setSuggestions(false)
        with(KeyboardHarness()) {
            useFidelKeys()
            for (letter in "ሰለመ") tapLetter(letter)
            assertEquals(emptyList<String>(), suggestions())
            assertEquals("መሙሚማሜምሞሟ", topRow())
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h807dp-xhdpi")
    fun `on the reference phone it is as tall as the Latin keys`() {
        val latin = KeyboardHarness()
        fun View.keysHeight() = (this as KeyPad).height
        val before = latin.views().first { it is KeyPad }.keysHeight()
        latin.useFidelKeys()
        assertEquals(before, latin.views().first { it is KeyPad }.keysHeight())
    }
}
