package et.fidel.engine

/** One emoji and the words that find it. */
class Emoji(
    val text: String,
    /** The emoji with ~ where a skin tone goes, or null when it takes none. */
    private val template: String?,
    /** Words chosen by hand, then those of Unicode. Kept as written and split when needed: there are 45 000. */
    private val chosenWords: String,
    private val otherWords: String,
) {
    val takesTone: Boolean get() = template != null
    val words: List<String> get() = split(chosenWords) + split(otherWords)

    /** How many of the first [words] were chosen by hand for this emoji. */
    val chosen: Int get() = split(chosenWords).size

    private fun split(text: String) = if (text.isEmpty()) emptyList() else text.split(' ')

    /** The emoji in skin tone 1 (light) to 5 (dark); 0 is the yellow it comes in. */
    fun withTone(tone: Int): String =
        if (template == null || tone !in 1..TONES.size) text else template.replace("~", TONES[tone - 1])

    companion object {
        val TONES = listOf("\uD83C\uDFFB", "\uD83C\uDFFC", "\uD83C\uDFFD", "\uD83C\uDFFE", "\uD83C\uDFFF")
    }
}

class EmojiGroup(val id: String, val emoji: List<Emoji>)

/** Every emoji of Unicode 17 by category, without the ones a phone cannot draw. */
class EmojiCatalog(val groups: List<EmojiGroup>, popular: List<String>) {
    val all: List<Emoji> = groups.flatMap { it.emoji }

    /** What people send most, for a new user's first look and for ordering search results. */
    val popular: List<Emoji>

    private val byText = all.associateBy { it.text }

    init {
        this.popular = popular.mapNotNull { byText[it] }
    }

    /** [emoji] in the skin tone 1 to 5, if it takes one. */
    fun inTone(emoji: String, tone: Int): String = if (tone == 0) emoji else byText[emoji]?.withTone(tone) ?: emoji

    private val index by lazy {
        val favourites = this.popular.toHashSet()
        WordIndex(all.map { it.words }, chosen = { all[it].chosen }) { all[it] in favourites }
    }

    /** Emoji for what was typed; [readings] has the most likely reading first. The first call builds the index. */
    fun search(readings: List<String>, limit: Int): List<Emoji> = index.find(readings, limit).map { all[it] }

    companion object {
        /** Reads assets/emoji/catalog.tsv, written by scripts/build-emoji.py. */
        fun parse(lines: Sequence<String>, canShow: (String) -> Boolean = { true }): EmojiCatalog {
            val groups = ArrayList<EmojiGroup>()
            var popular = emptyList<String>()
            var emoji = ArrayList<Emoji>()
            for (line in lines) {
                if (line.isEmpty() || line[0] == '#') {
                    // The keycap emoji #️⃣ starts with the comment sign.
                    if (line.length < 2 || line[1] == ' ') continue
                }
                if (line[0] == '@') {
                    if (line.startsWith("@popular\t")) {
                        popular = line.substringAfter('\t').split(' ')
                    } else {
                        emoji = ArrayList()
                        groups += EmojiGroup(line.substring(1), emoji)
                    }
                    continue
                }
                val first = line.indexOf('\t')
                val second = line.indexOf('\t', first + 1)
                val third = line.indexOf('\t', second + 1)
                val text = line.substring(0, first)
                if (!canShow(text)) continue
                emoji += Emoji(
                    text,
                    line.substring(first + 1, second).ifEmpty { null },
                    line.substring(second + 1, third),
                    line.substring(third + 1),
                )
            }
            return EmojiCatalog(groups.filter { it.emoji.isNotEmpty() }, popular)
        }
    }
}

/** The emoji to offer for a word while typing: ቡና gives ☕. From a list written by hand. */
class EmojiWords private constructor(private val emoji: HashMap<String, String>) {
    val size: Int get() = emoji.size

    /** The emoji for [word], also with one common letter before or after it: የቡና, በቤት, ቡናን, ልደትና. */
    fun find(word: String): String? {
        val key = WordIndex.key(word)
        emoji[key]?.let { return it }
        if (key.length < 3 || key[0] !in '\u1200'..'\u137F') return null
        if (key[0] in PREFIXES) emoji[key.substring(1)]?.let { return it }
        if (key.last() in SUFFIXES) emoji[key.substring(0, key.length - 1)]?.let { return it }
        return null
    }

    companion object {
        private const val PREFIXES = "የበለከ"
        private const val SUFFIXES = "ንምውና"

        /** Reads assets/emoji/suggestions.tsv; the first emoji the phone can draw is the one offered. */
        fun parse(lines: Sequence<String>, canShow: (String) -> Boolean = { true }): EmojiWords {
            val emoji = HashMap<String, String>(4096)
            for (line in lines) {
                if (line.isEmpty() || line[0] == '#') continue
                val tab = line.indexOf('\t')
                val shown = line.substring(tab + 1).split(' ').firstOrNull(canShow) ?: continue
                val key = WordIndex.key(line.substring(0, tab))
                if (key !in emoji) emoji[key] = shown
            }
            return EmojiWords(emoji)
        }
    }
}
