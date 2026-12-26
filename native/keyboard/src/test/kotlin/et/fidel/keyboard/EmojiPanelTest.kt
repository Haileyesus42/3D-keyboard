package et.fidel.keyboard

import android.content.Context
import android.content.Intent
import android.text.InputType
import et.fidel.engine.Emoji
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [29], qualifiers = "w411dp-h807dp-xhdpi")
class EmojiPanelTest {
    private val app: Context = RuntimeEnvironment.getApplication()

    private fun keyboard(vararg pictureTypes: String) = KeyboardHarness(pictureTypes = arrayOf(*pictureTypes)).apply { finishEmojiWork() }

    private fun KeyboardHarness.openPanel() {
        tapCell("Emoji and stickers")
        finishEmojiWork()
    }

    @Test
    fun `every emoji the phone can draw is offered`() {
        keyboard()
        val catalog = EmojiData.catalog!!
        println("this computer draws ${catalog.all.size} emoji")
        assertTrue("${catalog.all.size}", catalog.all.size > 1000)
        assertEquals(9, catalog.groups.size)
    }

    @Test
    fun `tapping types emoji and remembers them`() = with(keyboard()) {
        openPanel()
        // A new user sees what everyone uses.
        tapCell("❤️")
        tapCell("🎉")
        assertEquals("❤️🎉", text)
        tapCell("Back to keys")
        assertEquals(listOf("🎉", "❤️"), RecentItems(app).emoji())
        openPanel()
        val cells = views().filterIsInstance<EmojiCell>().map { it.emoji }.take(16)
        assertEquals(listOf("🎉", "❤️"), cells.take(2))
        assertEquals("each only once", cells.distinct(), cells)
    }

    @Test
    fun `tabs jump to their group`() = with(keyboard()) {
        openPanel()
        for ((tab, emoji) in listOf("Flags" to "🏁", "Food and drink" to "🍇", "Animals and nature" to "🐵", "Smileys and feelings" to "😀")) {
            tapCell(tab)
            assertTrue("$tab shows ${names()}", emoji in names())
            assertTrue(cell(tab).isSelected)
        }
    }

    @Test
    fun `holding a hand offers skin tones, and the one picked stays`() = with(keyboard()) {
        openPanel()
        tapCell("Hands and people")
        hold("👋")
        assertEquals("holding types nothing", "", text)
        for (tone in Emoji.TONES) assertTrue("👋$tone" in names())
        tapCell("👋" + Emoji.TONES[3])
        assertEquals("👋🏾", text)
        assertEquals(4, RecentItems(app).tone)
        // Every other hand follows, and the tabs are back.
        tapCell("👌🏾")
        assertEquals("👋🏾👌🏾", text)
        tapCell("Flags")
        assertTrue("🏁" in names())
    }

    @Test
    fun `delete removes a whole emoji, and keeps going while held`() = with(keyboard()) {
        // Families and skin tones are one character on Android (checked on the
        // reference phone), but several in this computer's Java.
        editor.setText("ሰላም 🎉👍")
        editor.setSelection(editor.text.length)
        settle()
        openPanel()
        tapCell("Delete")
        assertEquals("ሰላም 🎉", text)
        tapCell("Delete")
        assertEquals("ሰላም ", text)
        hold("Delete")
        pause(400)
        assertEquals("", text)
    }

    @Test
    fun `stickers arrive as real stickers where the app takes them`() {
        with(keyboard("image/gif", "image/png", "image/webp.wasticker")) {
            openPanel()
            tapCell("Stickers")
            finishEmojiWork()
            tapCell("Hello")
            assertEquals(listOf("image/webp.wasticker" to "buni_hello.webp"), received)
            assertEquals(listOf("buni_hello.webp"), RecentItems(app).stickers())
            tapCell("Back to keys")
            // The panel opens again where it was left, with the sticker first.
            openPanel()
            assertTrue("Recent" in names())
            tapCell("Food and drink")
            finishEmojiWork()
            assertTrue("${names()}", "Injera platter" in names())
        }
    }

    @Test
    fun `the panel and the search stay open when the app restarts its field`() {
        with(keyboard("image/webp.wasticker")) {
            openPanel()
            tapCell("Stickers")
            finishEmojiWork()
            tapCell("Hello")
            focus(restarting = true)
            tapCell("Laughing")
            assertEquals(listOf("buni_hello.webp", "buni_laugh.webp"), received.map { it.second })
            tapCell("Search")
            type("bu")
            focus(restarting = true)
            type("na")
            finishEmojiWork()
            assertTrue("ቡና" in visible().map { it.text.toString() })
            assertTrue("☕" in names())
            assertEquals("", text)
            // Another field, or coming back later, starts with the keys.
            focus()
            assertTrue("q" in names())
            assertFalse("☕" in names())
            type("buna ")
            assertEquals("ቡና ", text)
        }
    }

    @Test
    fun `other apps get a picture they can show, or the share sheet`() {
        val sticker = EmojiData.bundledStickers(app).first()
        fun type(vararg accepted: String) = StickerCommitter.typeFor(arrayOf(*accepted), sticker)
        assertEquals("image/webp", type("image/gif", "image/webp"))
        assertEquals("image/webp", type("image/*"))
        assertEquals("image/png", type("image/png", "image/jpeg"))
        assertNull(type("image/gif"))
        assertNull(type())
        with(keyboard("image/png")) {
            openPanel()
            tapCell("Stickers")
            finishEmojiWork()
            tapCell("Hello")
            assertEquals(listOf("image/png" to "buni_hello.png"), received)
        }
        with(keyboard()) {
            openPanel()
            finishEmojiWork()
            tapCell("Hello")
            assertTrue(received.isEmpty())
            val chooser = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
            assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        }
    }

    @Test
    fun `all bundled stickers are listed once, named, and can be read`() {
        val all = EmojiData.stickers(app)
        assertEquals(244, all.size)
        assertEquals(all.size, all.map { it.file }.distinct().size)
        assertEquals(13, all.map { it.group }.distinct().size)
        val files = app.assets.list("stickers")!!.filter { it.endsWith(".webp") }.toSet()
        assertEquals(files, all.map { it.file }.toSet())
        for (sticker in all) {
            assertTrue(sticker.file, sticker.nameAm.isNotBlank() && sticker.nameEn.isNotBlank() && sticker.keywords.size >= 2)
            val size = StickerImages.open(app, sticker).use { it.readBytes().size }
            assertTrue("${sticker.file}: $size", size in 1_000..100 * 1024)
        }
    }

    @Test
    fun `search types into its own box, in Amharic`() = with(keyboard()) {
        type("selam ")
        openPanel()
        tapCell("Search")
        type("buna")
        finishEmojiWork()
        assertEquals("the message is left alone", "ሰላም ", text)
        assertTrue("ቡና" in visible().map { it.text.toString() })
        assertTrue("${names()}", "☕" in names())
        assertTrue("stickers too", names().any { it == "Coffee" })
        tapCell("☕")
        assertEquals("ሰላም ☕", text)
        // Backspace works on the search, a letter at a time.
        tap("Backspace")
        assertTrue("ቡ" in visible().map { it.text.toString() })
        assertEquals("ሰላም ☕", text)
        tapCell("Back")
        tapCell("Back to keys")
        type(" buna ")
        assertEquals("ሰላም ☕ ቡና ", text)
    }

    @Test
    fun `search takes English, several words, and enter for the first result`() = with(keyboard()) {
        // Amharic, then the Fidel keys, then English.
        repeat(2) { tap("Switch language") }
        openPanel()
        tapCell("Search")
        type("red heart")
        finishEmojiWork()
        tap("Enter")
        assertEquals("❤️", text)
        tapCell("Clear")
        type("zzq")
        finishEmojiWork()
        assertTrue("Nothing found" in visible().map { it.text.toString() })
        tap("Enter")
        assertEquals("❤️", text)
    }

    @Test
    fun `words searched for are not learned`() = with(keyboard()) {
        openPanel()
        tapCell("Search")
        type("buna selam ")
        finishEmojiWork()
        tapCell("Back")
        tapCell("Back to keys")
        close()
        finishBackgroundWork()
        assertEquals(emptyList<String>(), EncryptedStore.getInstance(app).allMemory(10).map { it.fidel })
    }

    @Test
    fun `a word offers its emoji while typing`() = with(keyboard()) {
        type("buna")
        assertEquals("ቡና", text)
        tapCell("Emoji ☕")
        assertEquals("instead of the word being typed", "☕ ", text)
        type("buna ")
        tapCell("Emoji ☕")
        assertEquals("after a finished word", "☕ ቡና ☕ ", text)
        // The space came with the suggestion, so a full stop goes before it.
        tap(".")
        assertEquals("☕ ቡና ☕. ", text)
        assertFalse(names().any { it.startsWith("Emoji ☕") })
        type("ena")
        assertFalse("እና has none: ${names()}", names().any { it.startsWith("Emoji ") && it != "Emoji and stickers" })
    }

    @Test
    fun `password fields neither offer nor remember`() {
        with(KeyboardHarness(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD).apply { finishEmojiWork() }) {
            type("buna")
            assertFalse(names().any { it.startsWith("Emoji ☕") })
            openPanel()
            tapCell("😂")
            assertEquals("buna😂", text)
        }
        assertEquals(emptyList<String>(), RecentItems(app).emoji())
    }

    @Test
    fun `without a server there is no mic, and no scanner at all`() = with(keyboard()) {
        assertFalse(CloudBackend.isConfigured)
        assertFalse("${names()}", names().any { "voice" in it.lowercase() || "scan" in it.lowercase() })
    }

    @Test
    fun `a word on the Fidel keys offers its emoji too`() = with(keyboard()) {
        useFidelKeys()
        typeFidel("ቡና")
        tapCell("Emoji ☕")
        assertEquals("☕ ", text)
        typeFidel("ቡና ")
        tapCell("Emoji ☕")
        assertEquals("☕ ቡና ☕ ", text)
    }
}
