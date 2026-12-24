package et.fidel.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.PersistableBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], qualifiers = "w411dp-h807dp-xhdpi")
class ClipboardTest {
    private val keyboard by lazy { KeyboardHarness() }
    /** Robolectric tells only the listeners of the manager used; a phone tells them all. */
    private val phone get() = keyboard.service.applicationContext.getSystemService(ClipboardManager::class.java)
    private val history get() = ClipboardHistory.getInstance(keyboard.service)
    private val file get() = File(keyboard.service.noBackupFilesDir, "clipboard")

    private fun copy(text: String, sensitive: Boolean = false) {
        val clip = ClipData.newPlainText("", text)
        if (sensitive) {
            clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        }
        phone.setPrimaryClip(clip)
        keyboard.settle()
    }

    private fun turnOn() {
        keyboard.tap("Clipboard")
        keyboard.tap("Turn on")
        finish()
    }

    private fun finish() = keyboard.finishBackgroundWork(history, "executor")

    @Test
    fun `nothing is kept until it is turned on, but what was copied can be pasted`() = with(keyboard) {
        copy("0911 22 33 44")
        finish()
        assertFalse(file.exists())
        assertTrue(history.items().isEmpty())
        tap("Clipboard")
        assertNotNull(find("Turn on"))
        tap("Paste: 0911")
        assertEquals("0911 22 33 44", text)
        assertNotNull("back to the keys", find("s"))
    }

    @Test
    fun `turned on, it lists what is copied and pastes it with a tap`() = with(keyboard) {
        turnOn()
        assertNotNull(find("Nothing here yet"))
        copy("ቦሌ መድኃኔዓለም")
        copy("0911 22 33 44")
        assertEquals(listOf("0911 22 33 44", "ቦሌ መድኃኔዓለም"), history.items().map { it.text })
        tap("Paste: ቦሌ")
        assertEquals("ቦሌ መድኃኔዓለም", text)
    }

    @Test
    fun `items are encrypted on disk and survive a restart`() = with(keyboard) {
        turnOn()
        copy("secret address")
        finish()
        assertTrue(file.exists())
        assertFalse(file.readText().contains("secret"))

        val restarted = ClipboardHistory.getInstance(KeyboardHarness().service)
        keyboard.finishBackgroundWork(restarted, "executor")
        assertEquals(listOf("secret address"), restarted.items().map { it.text })
    }

    @Test
    fun `a copied password is never kept or shown`() = with(keyboard) {
        turnOn()
        tap("Back to keys")
        copy("hunter2", sensitive = true)
        assertTrue(history.items().isEmpty())
        assertNull(find("hunter2"))
        // It can still be pasted; the bar shows dots.
        tap("Paste hidden text")
        assertEquals("hunter2", text)
    }

    @Test
    fun `pinning, deleting and clearing`() = with(keyboard) {
        turnOn()
        copy("a"); copy("b"); copy("c")
        tap("Pin")
        assertEquals("c", history.items().single { it.pinned }.text)
        history.remove(history.items().first { it.text == "b" })
        tap("Clear unpinned")
        assertEquals(listOf("c"), history.items().map { it.text })
        tap("Delete")
        assertTrue(history.items().isEmpty())
        assertNull("deleted from the phone's clipboard too", history.current())
    }

    @Test
    fun `after an hour only pinned items are left`() = with(keyboard) {
        turnOn()
        copy("address")
        tap("Pin")
        copy("code 4471")
        pause(59 * 60 * 1000L)
        assertEquals(listOf("address", "code 4471"), history.items().map { it.text })
        pause(2 * 60 * 1000L)
        assertEquals(listOf("address"), history.items().map { it.text })
    }

    @Test
    fun `turning it off deletes everything`() = with(keyboard) {
        turnOn()
        copy("gone soon")
        finish()
        assertTrue(file.exists())
        KeyboardSettings(service).setClipboard(false)
        history.settingChanged()
        finish()
        assertFalse(file.exists())
        assertTrue(history.items().isEmpty())
    }

    @Test
    fun `the bar offers what was just copied, once`() = with(keyboard) {
        copy("Bole, Addis Ababa, near the airport")
        assertNotNull(find("Paste Bole"))
        tap("Paste Bole")
        assertEquals("Bole, Addis Ababa, near the airport", text)
        pause(2_000)
        assertNull(find("Paste Bole"))
    }

    @Test
    fun `select all, copy and cut work on the text field`() = with(keyboard) {
        type("selam ")
        pause(2_000)
        turnOn()
        tap("Select all")
        assertEquals(0 to 4, editor.selectionStart to editor.selectionEnd)
        tap("Cut")
        assertEquals("", text)
        assertEquals("ሰላም ", phone.primaryClip?.getItemAt(0)?.text.toString())
        phone.setPrimaryClip(phone.primaryClip!!)
        settle()
        assertNotNull(find("Paste: ሰላም"))
    }
}
