package et.fidel.engine

/** Something the user copied. */
data class Clip(val text: String, val copiedAt: Long, val pinned: Boolean = false)

/**
 * What the clipboard panel lists: pinned items on top, then the rest, newest
 * first. Unpinned items go after an hour. Every change makes a new list, so
 * the panel, the bar and the file never see one half changed.
 */
class ClipList(items: List<Clip> = emptyList()) {
    val items: List<Clip> = items.sortedWith(compareByDescending<Clip> { it.pinned }.thenByDescending { it.copiedAt })

    /** Adds [text], or moves it up if it is already there. A pinned item stays pinned. */
    fun add(text: String, now: Long): ClipList {
        if (text.isBlank() || text.length > MAX_LENGTH) return this
        val pinned = items.any { it.pinned && it.text == text }
        return ClipList(items.filter { it.text != text } + Clip(text, now, pinned)).trimmed()
    }

    fun setPinned(text: String, pinned: Boolean, now: Long): ClipList = ClipList(
        // An item unpinned after its hour starts a new one instead of vanishing under the finger.
        items.map { if (it.text == text) it.copy(pinned = pinned, copiedAt = if (pinned) it.copiedAt else now) else it },
    ).trimmed()

    fun remove(text: String): ClipList = ClipList(items.filter { it.text != text })

    fun clearUnpinned(): ClipList = ClipList(items.filter { it.pinned })

    /** Without the unpinned items whose hour is over. */
    fun fresh(now: Long): ClipList {
        // A clock set back makes an item look newer than now; keep it no longer than an hour from here.
        val kept = items.filter { it.pinned || now - it.copiedAt in -KEEP_MS..KEEP_MS }
        return if (kept.size == items.size) this else ClipList(kept)
    }

    private fun trimmed(): ClipList {
        val pinned = items.filter { it.pinned }.take(MAX_PINNED)
        val rest = items.filter { !it.pinned }.take(MAX_UNPINNED)
        return if (pinned.size + rest.size == items.size) this else ClipList(pinned + rest)
    }

    companion object {
        const val KEEP_MS = 60 * 60 * 1000L
        const val MAX_UNPINNED = 20
        const val MAX_PINNED = 30

        /** Longer text can still be pasted from the phone's clipboard; it is just not kept. */
        const val MAX_LENGTH = 20_000
    }
}
