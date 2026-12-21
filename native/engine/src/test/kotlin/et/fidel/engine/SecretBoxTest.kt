package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

class SecretBoxTest {
    @Test
    fun `encrypt decrypt round trip`() {
        val key = SecretBox.generateKey()
        val plaintext = "ሰላም\npersonal memory"
        val first = SecretBox.encrypt(plaintext, key)
        val second = SecretBox.encrypt(plaintext, key)
        assertNotEquals("nonce must make ciphertext unique", first, second)
        assertEquals(plaintext, SecretBox.decrypt(first, key))
        assertEquals(plaintext, SecretBox.decrypt(second, key))
    }

    @Test
    fun `wrong key does not decrypt`() {
        val ciphertext = SecretBox.encrypt("secret", SecretBox.generateKey())
        assertThrows(AEADBadTagException::class.java) {
            SecretBox.decrypt(ciphertext, SecretBox.generateKey())
        }
    }
}
