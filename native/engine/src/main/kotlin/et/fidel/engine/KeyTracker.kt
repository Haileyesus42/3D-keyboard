package et.fidel.engine

/**
 * Follows the fingers on the keys, so fast typing with two thumbs loses
 * nothing and keeps its order:
 *
 *  - a key acts the moment it is pressed, not when the finger lifts;
 *  - each finger is followed on its own, so the next key can be pressed
 *    before the last one is let go;
 *  - a key that acts on release (enter, the language key) acts early when
 *    another key is pressed, so it keeps its place in the text.
 *
 * It knows nothing about Android, so the order of events can be tested.
 */
class KeyTracker<K : Any>(private val keys: Keys<K>) {
    interface Keys<K> {
        /** The key under a point, or the nearest one. */
        fun at(x: Float, y: Float): K?
        fun actsOnRelease(key: K): Boolean

        /** Shows the key pressed. */
        fun down(key: K)

        /** Does what the key is for. */
        fun act(key: K)

        /** Shows the key released; always follows [down]. */
        fun up(key: K)
    }

    private class Touch<K>(val key: K, var done: Boolean)

    private val touches = LinkedHashMap<Int, Touch<K>>()

    fun press(finger: Int, x: Float, y: Float) {
        // A finger seen twice means its release was missed.
        touches.remove(finger)?.let { keys.up(it.key) }
        val key = keys.at(x, y) ?: return
        // Keys still waiting for their release were pressed first: they act first.
        for (touch in touches.values.toList()) finish(touch)
        val touch = Touch(key, done = !keys.actsOnRelease(key))
        touches[finger] = touch
        keys.down(key)
        if (touch.done) keys.act(key)
    }

    /** The finger lifted. A key that acts on release is let off by sliding to another key first. */
    fun release(finger: Int, x: Float, y: Float) {
        val touch = touches.remove(finger) ?: return
        if (!touch.done && keys.at(x, y) == touch.key) finish(touch)
        keys.up(touch.key)
    }

    /** [key] did something else while held, so its release does nothing. */
    fun markDone(key: K) {
        for (touch in touches.values) if (touch.key == key) touch.done = true
    }

    /** The system took the touch away: let every key go without acting. */
    fun cancel() {
        val open = touches.values.toList()
        touches.clear()
        for (touch in open) keys.up(touch.key)
    }

    private fun finish(touch: Touch<K>) {
        if (touch.done) return
        touch.done = true
        keys.act(touch.key)
    }

    companion object {
        /**
         * Which rectangle holds a point, or else the nearest one, so a thumb that
         * lands between two keys still types. [bounds] has left, top, right and
         * bottom for each key in turn. Returns -1 when there are none.
         */
        fun nearest(bounds: IntArray, x: Float, y: Float): Int {
            var best = -1
            var bestDistance = Float.MAX_VALUE
            for (index in 0 until bounds.size / 4) {
                val dx = maxOf(bounds[index * 4] - x, 0f, x - bounds[index * 4 + 2])
                val dy = maxOf(bounds[index * 4 + 1] - y, 0f, y - bounds[index * 4 + 3])
                val distance = dx * dx + dy * dy
                if (distance < bestDistance) {
                    best = index
                    bestDistance = distance
                }
            }
            return best
        }
    }
}
