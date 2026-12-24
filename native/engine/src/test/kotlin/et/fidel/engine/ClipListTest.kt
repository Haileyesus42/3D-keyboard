package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipListTest {
    private val hour = ClipList.KEEP_MS
    private fun ClipList.texts() = items.map { it.text }

    @Test
    fun `newest first, and copying again moves an item up instead of repeating it`() {
        val list = ClipList().add("ሰላም", 1).add("0911 22 33 44", 2).add("ሰላም", 3)
        assertEquals(listOf("ሰላም", "0911 22 33 44"), list.texts())
    }

    @Test
    fun `pinned items stay on top and keep their pin when copied again`() {
        val list = ClipList().add("address", 1).add("b", 2).setPinned("address", true, 3).add("c", 4).add("address", 5)
        assertEquals(listOf("address", "c", "b"), list.texts())
        assertTrue(list.items.first().pinned)
    }

    @Test
    fun `an hour later only pinned items are left`() {
        val list = ClipList().add("old", 0).add("kept", 0).setPinned("kept", true, 0).add("new", hour / 2)
        assertEquals(listOf("kept", "new"), list.fresh(hour + 1).texts())
        assertEquals(listOf("kept"), list.fresh(2 * hour).texts())
    }

    @Test
    fun `unpinning an old item gives it a new hour`() {
        val list = ClipList().add("old", 0).setPinned("old", true, 0).setPinned("old", false, 5 * hour)
        assertEquals(listOf("old"), list.fresh(5 * hour + 1).texts())
    }

    @Test
    fun `blank and huge text is not kept, and the list stays short`() {
        var list = ClipList().add("  \n", 1).add("x".repeat(ClipList.MAX_LENGTH + 1), 1)
        assertTrue(list.items.isEmpty())
        repeat(50) { list = list.add("item $it", it.toLong()) }
        assertEquals(ClipList.MAX_UNPINNED, list.items.size)
        assertEquals("item 49", list.texts().first())
    }

    @Test
    fun `remove and clear`() {
        val list = ClipList().add("a", 1).add("b", 2).add("c", 3).setPinned("a", true, 4)
        assertEquals(listOf("a", "c"), list.remove("b").texts())
        assertEquals(listOf("a"), list.clearUnpinned().texts())
    }
}
