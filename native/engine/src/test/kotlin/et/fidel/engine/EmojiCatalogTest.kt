package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Runs on the files the keyboard ships. */
class EmojiCatalogTest {
    private val folder = File("../keyboard/src/main/assets/emoji")
    private val catalog = File(folder, "catalog.tsv").useLines { EmojiCatalog.parse(it) }
    private val words = File(folder, "suggestions.tsv").useLines { EmojiWords.parse(it) }

    private fun first(vararg typed: String) = catalog.search(typed.toList(), 5).map { it.text }

    @Test
    fun `every emoji of Unicode 17 is there once`() {
        assertEquals(1914, catalog.all.size)
        assertEquals(1914, catalog.all.map { it.text }.toSet().size)
        assertEquals(
            listOf("smileys", "people", "nature", "food", "travel", "activities", "objects", "symbols", "flags"),
            catalog.groups.map { it.id },
        )
        assertTrue("the # key was read as a comment", catalog.all.any { it.text == "#️⃣" })
        assertTrue("popular: ${catalog.popular.size}", catalog.popular.size > 60)
    }

    @Test
    fun `skin tones go where Unicode puts them`() {
        fun emoji(text: String) = catalog.all.first { it.text == text }
        assertEquals("👋🏾", emoji("👋").withTone(4))
        assertEquals("👋", emoji("👋").withTone(0))
        assertEquals("☝🏽", emoji("☝️").withTone(3))
        assertEquals("🧑🏿‍⚕️", emoji("🧑‍⚕️").withTone(5))
        assertEquals("🧑🏾‍🤝‍🧑🏾", emoji("🧑‍🤝‍🧑").withTone(4))
        assertEquals("❤️", emoji("❤️").withTone(4))
        assertEquals(330, catalog.all.count { it.takesTone })
        for (emoji in catalog.all) for (tone in 1..5) assertTrue(emoji.text, '~' !in emoji.withTone(tone))
    }

    @Test
    fun `search works in Amharic, Tigrinya, Oromo and English`() {
        assertEquals("☕", first("ቡና").first())
        assertEquals("☕", first("buna").first())
        assertEquals("❤️", first("ፍቅር").first())
        assertEquals("❤️", first("love").first())
        assertEquals("🦁", first("አንበሳ").first())
        assertEquals("🦁", first("ኣንበሳ").first())
        assertEquals("🦁", first("leenca").first())
        assertEquals("🇪🇹", first("ኢትዮጵያ").first())
        assertTrue("🎂" in first("birthday"))
        assertTrue("🎂" in first("ልደት"))
        assertTrue("🇰🇪" in first("kenya"))
    }

    @Test
    fun `letters that sound the same find the same`() {
        for (spelling in listOf("ፀሐይ", "ጸሀይ", "ፀሃይ", "ጸሓይ")) assertEquals(spelling, "☀️", first(spelling).first())
        assertEquals(first("ሥራ"), first("ስራ"))
    }

    @Test
    fun `the beginning of a word is enough, and several words narrow it down`() {
        assertTrue("🎂" in first("birthd"))
        assertTrue("🐘" in first("eleph"))
        assertEquals("🔴", first("red circle").first())
        assertEquals("❤️", first("red heart").first())
        assertTrue(first("zzqx").isEmpty())
    }

    @Test
    fun `other readings come after the first`() {
        val both = catalog.search(listOf("ሰላም", "selam"), 20).map { it.text }
        assertEquals("👋", both.first())
    }

    @Test
    fun `words offer their emoji while typing`() {
        assertEquals("☕", words.find("ቡና"))
        assertEquals("☕", words.find("Buna"))
        assertEquals("❤️", words.find("ፍቅር"))
        assertEquals("🙏", words.find("አመሰግናለሁ"))
        assertEquals("🎂", words.find("ልደት"))
        assertEquals("🙏", words.find("galatoomaa"))
        assertEquals("🏠", words.find("በቤት"))
        assertEquals("☕", words.find("ቡናን"))
        assertEquals("🎂", words.find("የልደት"))
        assertNull(words.find("ነው"))
        assertNull(words.find("the"))
        assertNull(words.find("ይህ"))
        assertTrue(words.size > 1500)
    }

    @Test
    fun `an emoji the phone cannot draw is left out, and its word gets the next best`() {
        val old = { emoji: String -> emoji != "🫏" && emoji != "🫓" }
        assertEquals("🐴", File(folder, "suggestions.tsv").useLines { EmojiWords.parse(it, old) }.find("አህያ"))
        val catalog = File(folder, "catalog.tsv").useLines { EmojiCatalog.parse(it, old) }
        assertEquals(1912, catalog.all.size)
        assertNull(catalog.all.find { it.text == "🫏" })
        assertNotNull(catalog.all.find { it.text == "🐴" })
    }

    @Test
    fun `search is quick`() {
        catalog.search(listOf("warm"), 5)
        val started = System.nanoTime()
        repeat(200) { for (typed in listOf("f", "fi", "ፍቅ", "ፍቅር", "red heart", "s")) catalog.search(listOf(typed), 40) }
        val each = (System.nanoTime() - started) / 1e6 / 1200
        assertTrue("$each ms a search", each < 3)
    }
}
