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

    @Synchronized
    fun allMemory(limit: Int = 5000): List<MemoryRecord> {
        val result = mutableListOf<MemoryRecord>()
        helper.readableDatabase.query(
            TABLE_MEMORY,
            arrayOf(COL_ID, COL_CIPHERTEXT, COL_UPDATED_AT),
            null, null, null, null,
            "$COL_UPDATED_AT DESC",
            limit.toString(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val payload = cursor.getString(1)
                val updatedAt = cursor.getLong(2)
                runCatching { SecretBox.decrypt(payload, key) }.getOrNull()?.let { plain ->
                    runCatching {
                        val json = JSONObject(plain)
                        result += MemoryRecord(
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
        return result
    }

    @Synchronized
    fun upsertMemory(
        latin: String,
        fidel: String,
        delta: Int = 1,
        language: String = "am",
    ): MemoryRecord {
        val existing = allMemory(limit = 100_000).firstOrNull {
            it.latin == latin && it.fidel == fidel && it.language == language
        }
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

        val payload = JSONObject()
            .put("latin", record.latin)
            .put("fidel", record.fidel)
            .put("count", record.count)
            .put("language", record.language)
            .toString()
        val ciphertext = SecretBox.encrypt(payload, key)
        val values = ContentValues().apply {
            put(COL_CIPHERTEXT, ciphertext)
            put(COL_UPDATED_AT, now)
        }
        val id = if (existing == null) {
            helper.writableDatabase.insert(TABLE_MEMORY, null, values)
        } else {
            helper.writableDatabase.update(
                TABLE_MEMORY, values, "$COL_ID = ?", arrayOf(existing.id.toString()),
            )
            existing.id
        }
        return record.copy(id = id)
    }

    @Synchronized
    fun deleteMemory(id: Long) {
        helper.writableDatabase.delete(TABLE_MEMORY, "$COL_ID = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun replaceMemory(record: MemoryRecord) {
        val payload = JSONObject()
            .put("latin", record.latin)
            .put("fidel", record.fidel)
            .put("count", record.count.coerceAtLeast(1))
            .put("language", record.language)
            .toString()
        val values = ContentValues().apply {
            put(COL_CIPHERTEXT, SecretBox.encrypt(payload, key))
            put(COL_UPDATED_AT, System.currentTimeMillis())
        }
        helper.writableDatabase.update(
            TABLE_MEMORY, values, "$COL_ID = ?", arrayOf(record.id.toString()),
        )
    }

    @Synchronized
    fun clearMemory() {
        helper.writableDatabase.delete(TABLE_MEMORY, null, null)
    }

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

    /** Encrypted key/value storage for provider credentials. */
    @Synchronized
    fun putSecret(name: String, value: String) {
        val values = ContentValues().apply {
            put("name", name)
            put(COL_CIPHERTEXT, SecretBox.encrypt(value, key))
            put(COL_UPDATED_AT, System.currentTimeMillis())
        }
        helper.writableDatabase.insertWithOnConflict(
            TABLE_SECRETS, null, values, SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    @Synchronized
    fun getSecret(name: String): String? {
        helper.readableDatabase.query(
            TABLE_SECRETS,
            arrayOf(COL_CIPHERTEXT),
            "name = ?",
            arrayOf(name),
            null, null, null, "1",
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return runCatching { SecretBox.decrypt(cursor.getString(0), key) }.getOrNull()
        }
    }

    @Synchronized
    fun deleteSecret(name: String) {
        helper.writableDatabase.delete(TABLE_SECRETS, "name = ?", arrayOf(name))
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
