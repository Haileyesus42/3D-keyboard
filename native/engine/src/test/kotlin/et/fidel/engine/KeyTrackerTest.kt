package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyTrackerTest {
    /** Keys 100 px wide in a row, 4 px apart: a b c, then enter. */
    private val names = listOf("a", "b", "c", "enter")
    private val bounds = names.indices.flatMap { listOf(it * 104, 0, it * 104 + 100, 50) }.toIntArray()
    private val log = mutableListOf<String>()

    private val tracker = KeyTracker(object : KeyTracker.Keys<String> {
        override fun at(x: Float, y: Float) = names.getOrNull(KeyTracker.nearest(bounds, x, y))
        override fun actsOnRelease(key: String) = key == "enter"
        override fun down(key: String) { log += "$key down" }
        override fun act(key: String) { log += "type $key" }
        override fun up(key: String) { log += "$key up" }
    })

    private fun x(key: String) = names.indexOf(key) * 104 + 50f
    private fun typed() = log.filter { it.startsWith("type") }.map { it.removePrefix("type ") }

    @Test
    fun `a key types on press, before the finger lifts`() {
        tracker.press(0, x("a"), 25f)
        assertEquals(listOf("a down", "type a"), log)
        tracker.release(0, x("a"), 25f)
        assertEquals(listOf("a down", "type a", "a up"), log)
    }

    @Test
    fun `overlapping thumbs keep the order the keys were pressed in`() {
        tracker.press(0, x("a"), 25f)
        tracker.press(1, x("b"), 25f)
        tracker.press(2, x("c"), 25f)
        tracker.release(2, x("c"), 25f)
        tracker.release(0, x("a"), 25f)
        tracker.release(1, x("b"), 25f)
        assertEquals(listOf("a", "b", "c"), typed())
    }

    @Test
    fun `enter acts on release, or as soon as the next key is pressed`() {
        tracker.press(0, x("enter"), 25f)
        assertEquals(emptyList<String>(), typed())
        tracker.press(1, x("a"), 25f)
        tracker.release(0, x("enter"), 25f)
        assertEquals(listOf("enter", "a"), typed())
    }

    @Test
    fun `sliding off enter, or a cancelled touch, does nothing`() {
        tracker.press(0, x("enter"), 25f)
        tracker.release(0, x("a"), 25f)
        tracker.press(0, x("enter"), 25f)
        tracker.cancel()
        assertEquals(emptyList<String>(), typed())
        assertEquals(2, log.count { it == "enter up" })
    }

    @Test
    fun `a held key that already acted does not act again`() {
        tracker.press(0, x("enter"), 25f)
        tracker.markDone("enter")
        tracker.release(0, x("enter"), 25f)
        assertEquals(emptyList<String>(), typed())
    }

    @Test
    fun `a touch in the gap or past the edge goes to the nearest key`() {
        assertEquals(0, KeyTracker.nearest(bounds, 101f, 25f))
        assertEquals(1, KeyTracker.nearest(bounds, 103f, 25f))
        assertEquals(3, KeyTracker.nearest(bounds, 900f, 80f))
        assertEquals(-1, KeyTracker.nearest(IntArray(0), 5f, 5f))
    }
}
