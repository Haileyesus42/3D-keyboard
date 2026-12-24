package et.fidel.engine

/**
 * Words the keyboard never offers by itself: insults and vulgar words.
 *
 * The Amharic list comes from Wikipedia, which writes about everything, so
 * "kit" on the way to ክትፎ used to offer something nobody wants on the screen
 * in front of their family. A word typed out in full is still written.
 */
object NotSuggested {
    private val words: Set<String> by lazy {
        val stream = NotSuggested::class.java.getResourceAsStream("/not-suggested.txt")
            ?: return@lazy emptySet()
        stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toHashSet()
        }
    }

    /** የ (of), በ (in), ለ (for) and their like are written onto the word. */
    private val PREFIXES = arrayOf("", "የ", "በ", "ለ", "ከ", "እንደ", "ስለ", "ወደ")

    /** The, plural, object and "and" are written onto its end. */
    private val ENDINGS = arrayOf(
        "", "ን", "ም", "ና", "ው", "ውን", "ውም", "ዋ", "ህ", "ሽ", "ዬ", "ነት", "ነትን",
        "ዎች", "ዎችን", "ዎችም", "ዎቹ", "ዎቹን",
    )

    fun has(word: String): Boolean {
        for (prefix in PREFIXES) {
            if (!word.startsWith(prefix)) continue
            for (ending in ENDINGS) {
                val end = word.length - ending.length
                if (end - prefix.length < 2 || !word.endsWith(ending)) continue
                if (word.substring(prefix.length, end) in words) return true
            }
        }
        return false
    }

    /** The words of the list themselves, for the tests. */
    internal fun all(): Set<String> = words
}
