package et.fidel.keyboard

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import et.fidel.engine.SecretBox
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.util.UUID
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

data class MemoryRecord(
    val id: Long,
    val latin: String,
    val fidel: String,
    val count: Int,
    val updatedAt: Long,
    /** "am" for Amharic, "ti" for Tigrinya. Older rows default to Amharic. */
    val language: String = "am",
)

/** A word the user typed, and how often since it was last saved. */
data class LearnedWord(val latin: String, val fidel: String, val language: String)

data class EventRecord(
    val id: String,
    val title: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val repeatYearly: Boolean,
    val reminderHour: Int?,
    val reminderMinute: Int?,
)

/**
 * SQLite with every personal payload encrypted by an AES-256-GCM key that
 * never leaves the Android Keystore. Row ids and timestamps are the only
 * plaintext metadata.
 */
class EncryptedStore private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val helper = DbHelper(appContext)
    private val key: SecretKey by lazy { loadOrCreateKey() }

    /**
     * Learned words by row, decrypted once per process. Every decryption is a
     * round trip to the secure hardware, so reading the whole table again to
     * save one word made typing slower with each word learned.
     */
    private var memoryRows: MutableMap<Long, MemoryRecord>? = null

    @Synchronized
    fun allMemory(limit: Int = 5000): List<MemoryRecord> =
        memoryRows().values.sortedByDescending { it.updatedAt }.take(limit)

    private fun memoryRows(): MutableMap<Long, MemoryRecord> = memoryRows ?: readMemory().also { memoryRows = it }

    private fun readMemory(): MutableMap<Long, MemoryRecord> {
        val rows = LinkedHashMap<Long, MemoryRecord>()
        helper.readableDatabase.query(
            TABLE_MEMORY,
            arrayOf(COL_ID, COL_CIPHERTEXT, COL_UPDATED_AT),
            null, null, null, null, null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val updatedAt = cursor.getLong(2)
                // A row that cannot be read is skipped, never deleted.
                runCatching { SecretBox.decrypt(cursor.getString(1), key) }.getOrNull()?.let { plain ->
                    runCatching {
                        val json = JSONObject(plain)
                        rows[id] = MemoryRecord(
                            id = id,
                            latin = json.getString("latin"),
                            fidel = json.getString("fidel"),
                            count = json.optInt("count", 1),
                            updatedAt = updatedAt,
                            language = json.optString("language", "am"),
                        )
                    }
                }
            }
        }
        return rows
    }

    /** Saves the words typed since the last call, in one write. */
    @Synchronized
    fun learnAll(words: Map<LearnedWord, Int>) {
        if (words.isEmpty()) return
        val database = helper.writableDatabase
        try {
            database.beginTransaction()
            try {
                for ((word, times) in words) upsertMemory(word.latin, word.fidel, times, word.language)
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
        } catch (error: Throwable) {
            // Nothing was saved: read the table again next time instead of trusting memory.
            memoryRows = null
            throw error
        }
    }

    @Synchronized
    fun upsertMemory(
        latin: String,
        fidel: String,
        delta: Int = 1,
        language: String = "am",
    ): MemoryRecord {
        val rows = memoryRows()
        val existing = rows.values
            .filter { it.latin == latin && it.fidel == fidel && it.language == language }
            .maxByOrNull { it.updatedAt }
        val now = System.currentTimeMillis()
        val record = if (existing == null) {
            MemoryRecord(0, latin, fidel, delta.coerceAtLeast(1), now, language)
        } else {
            existing.copy(count = (existing.count + delta).coerceAtLeast(0), updatedAt = now)
        }

        if (record.count <= 0 && existing != null) {
            deleteMemory(existing.id)
            return record
        }

        val values = memoryValues(record, now)
        val id = if (existing == null) {
            helper.writableDatabase.insertOrThrow(TABLE_MEMORY, null, values)
        } else {
            helper.writableDatabase.update(
                TABLE_MEMORY, values, "$COL_ID = ?", arrayOf(existing.id.toString()),
            )
            existing.id
        }
        return record.copy(id = id).also { rows[id] = it }
    }

    private fun memoryValues(record: MemoryRecord, updatedAt: Long): ContentValues {
        val payload = JSONObject()
            .put("latin", record.latin)
            .put("fidel", record.fidel)
            .put("count", record.count)
            .put("language", record.language)
            .toString()
        return ContentValues().apply {
            put(COL_CIPHERTEXT, SecretBox.encrypt(payload, key))
            put(COL_UPDATED_AT, updatedAt)
        }
    }

    @Synchronized
    fun deleteMemory(id: Long) {
        helper.writableDatabase.delete(TABLE_MEMORY, "$COL_ID = ?", arrayOf(id.toString()))
        memoryRows?.remove(id)
    }

    @Synchronized
    fun replaceMemory(record: MemoryRecord) {
        val now = System.currentTimeMillis()
        val saved = record.copy(count = record.count.coerceAtLeast(1), updatedAt = now)
        helper.writableDatabase.update(
            TABLE_MEMORY, memoryValues(saved, now), "$COL_ID = ?", arrayOf(record.id.toString()),
        )
        memoryRows?.put(saved.id, saved)
    }

    @Synchronized
    fun clearMemory() {
        helper.writableDatabase.delete(TABLE_MEMORY, null, null)
        memoryRows?.clear()
    }

    /** Encrypts text for a private file, with the same key as the database. */
    fun seal(plain: String): String = SecretBox.encrypt(plain, key)

    fun open(sealed: String): String = SecretBox.decrypt(sealed, key)

    @Synchronized
    fun exportMemoryJson(): String {
        val array = JSONArray()
        for (record in allMemory(limit = 100_000)) {
            array.put(
                JSONObject()
                    .put("latin", record.latin)
                    .put("fidel", record.fidel)
                    .put("count", record.count)
                    .put("language", record.language)
                    .put("updatedAt", record.updatedAt),
            )
        }
        return JSONObject().put("version", 1).put("memory", array).toString(2)
    }

    @Synchronized
    fun allEvents(): List<EventRecord> {
        val result = mutableListOf<EventRecord>()
        helper.readableDatabase.query(
            TABLE_EVENTS,
            arrayOf(COL_ID, COL_CIPHERTEXT),
            null, null, null, null,
            "$COL_UPDATED_AT DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { SecretBox.decrypt(cursor.getString(1), key) }.getOrNull()?.let { plain ->
                    runCatching {
                        val json = JSONObject(plain)
                        result += EventRecord(
                            id = cursor.getString(0),
                            title = json.getString("title"),
                            year = json.getInt("year"),
                            month = json.getInt("month"),
                            day = json.getInt("day"),
                            repeatYearly = json.optBoolean("repeatYearly", true),
                            reminderHour = if (json.isNull("reminderHour")) null else json.optInt("reminderHour"),
                            reminderMinute = if (json.isNull("reminderMinute")) null else json.optInt("reminderMinute"),
                        )
                    }
                }
            }
        }
        return result.sortedWith(compareBy<EventRecord>({ it.month }, { it.day }, { it.title }))
    }

    @Synchronized
    fun upsertEvent(event: EventRecord): EventRecord {
        val id = event.id.ifBlank { UUID.randomUUID().toString() }
        val saved = event.copy(id = id)
        val payload = JSONObject()
            .put("title", saved.title)
            .put("year", saved.year)
            .put("month", saved.month)
            .put("day", saved.day)
            .put("repeatYearly", saved.repeatYearly)
            .put("reminderHour", saved.reminderHour ?: JSONObject.NULL)
            .put("reminderMinute", saved.reminderMinute ?: JSONObject.NULL)
            .toString()
        val values = ContentValues().apply {
            put(COL_ID, id)
            put(COL_CIPHERTEXT, SecretBox.encrypt(payload, key))
            put(COL_UPDATED_AT, System.currentTimeMillis())
        }
        helper.writableDatabase.insertWithOnConflict(TABLE_EVENTS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        return saved
    }

    @Synchronized
    fun deleteEvent(id: String) {
        helper.writableDatabase.delete(TABLE_EVENTS, "$COL_ID = ?", arrayOf(id))
    }

    @Synchronized
    fun clearEvents() {
        helper.writableDatabase.delete(TABLE_EVENTS, null, null)
    }

    /** Remove legacy provider credentials left by older client-side-key builds. */
    @Synchronized
    fun purgeSecrets() {
        helper.writableDatabase.delete(TABLE_SECRETS, null, null)
    }

    private fun loadOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private class DbHelper(context: Context) :
        SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE $TABLE_MEMORY (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_CIPHERTEXT TEXT NOT NULL, " +
                    "$COL_UPDATED_AT INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE $TABLE_EVENTS (" +
                    "$COL_ID TEXT PRIMARY KEY, " +
                    "$COL_CIPHERTEXT TEXT NOT NULL, " +
                    "$COL_UPDATED_AT INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE $TABLE_SECRETS (" +
                    "name TEXT PRIMARY KEY, " +
                    "$COL_CIPHERTEXT TEXT NOT NULL, " +
                    "$COL_UPDATED_AT INTEGER NOT NULL)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Additive migrations only; never drop encrypted user data.
            if (oldVersion < 2) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS $TABLE_SECRETS (" +
                        "name TEXT PRIMARY KEY, " +
                        "$COL_CIPHERTEXT TEXT NOT NULL, " +
                        "$COL_UPDATED_AT INTEGER NOT NULL)",
                )
            }
        }
    }

    companion object {
        private const val DATABASE_NAME = "fidel_private.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_MEMORY = "memory"
        private const val TABLE_EVENTS = "events"
        private const val TABLE_SECRETS = "secrets"
        private const val COL_ID = "id"
        private const val COL_CIPHERTEXT = "ciphertext"
        private const val COL_UPDATED_AT = "updated_at"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "fidel_private_store_v1"

        @Volatile
        private var instance: EncryptedStore? = null

        fun getInstance(context: Context): EncryptedStore =
            instance ?: synchronized(this) {
                instance ?: EncryptedStore(context).also { instance = it }
            }
    }
}
