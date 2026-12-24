package et.fidel.keyboard

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.locks.ReentrantLock

/**
 * Keeps the sticker panel in step with the Fidel backend.
 *
 * Checks run as JobScheduler jobs that require a network connection, so a
 * check starts as soon as the phone is online and never runs on the keyboard's
 * UI thread. When nothing changed a check costs one small request (HTTP 304);
 * otherwise only files the app neither carries nor has are downloaded. The sticker panel reads
 * the new set the next time it opens, so an open panel never changes under the
 * user. No personal data is sent: the requests carry no identifiers.
 */
object StickerSync {
    private const val TAG = "FidelStickers"
    const val JOB_SOON = 0x465301
    const val JOB_PERIODIC = 0x465302
    private const val PREFS = "fidel_sticker_sync"
    private const val KEY_ETAG = "etag"
    private const val KEY_VERSION = "version"
    private const val KEY_LAST_CHECK = "last_check"
    private const val CHECK_AFTER_MS = 60 * 60 * 1000L
    private const val PERIOD_MS = 12 * 60 * 60 * 1000L
    private const val FLEX_MS = 2 * 60 * 60 * 1000L
    private const val MAX_MANIFEST_BYTES = 512 * 1024
    private const val MAX_STICKERS = 500
    private const val MAX_FILE_BYTES = 1024 * 1024
    private const val MAX_TOTAL_BYTES = 32L * 1024 * 1024
    private val FILE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,95}\\.(webp|png)$")
    private val SHA256 = Regex("^[0-9a-f]{64}$")
    private val lock = ReentrantLock()

    enum class Result { UP_TO_DATE, UPDATED, RETRY, SKIPPED }

    private class Remote(val entry: StickerStore.Entry, val url: String, val size: Int, val sha256: String)

    private class Manifest(val version: String, val stickers: List<Remote>)

    val isEnabled: Boolean
        get() = CloudBackend.isConfigured

    /** Called when the keyboard or the app starts. It only schedules jobs. */
    fun schedule(context: Context) {
        if (!isEnabled) return
        runCatching {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val service = ComponentName(context, StickerSyncJobService::class.java)
            if (scheduler.getPendingJob(JOB_PERIODIC) == null) {
                scheduler.schedule(
                    JobInfo.Builder(JOB_PERIODIC, service)
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setPeriodic(PERIOD_MS, FLEX_MS)
                        .build(),
                )
            }
            val sinceLastCheck = System.currentTimeMillis() - prefs(context).getLong(KEY_LAST_CHECK, 0L)
            val due = sinceLastCheck !in 0 until CHECK_AFTER_MS
            if (due && scheduler.getPendingJob(JOB_SOON) == null) {
                // Runs at once when online, otherwise as soon as a network connects.
                scheduler.schedule(
                    JobInfo.Builder(JOB_SOON, service)
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setBackoffCriteria(30_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                        .build(),
                )
            }
        }.onFailure { Log.w(TAG, "Could not schedule sticker updates", it) }
    }

    /** Runs one check. Blocking: call it from a background thread. */
    fun run(context: Context, isStopped: () -> Boolean): Result {
        if (!isEnabled) return Result.SKIPPED
        if (!lock.tryLock()) return Result.SKIPPED
        return try {
            syncOnce(context, isStopped)
        } catch (error: IOException) {
            Log.w(TAG, "Sticker update failed, will retry: ${error.message}")
            Result.RETRY
        } catch (error: Exception) {
            // A bad manifest or file is not retried before the next scheduled check.
            Log.w(TAG, "Sticker update rejected: ${error.message}")
            markChecked(context)
            Result.SKIPPED
        } finally {
            lock.unlock()
        }
    }

    private fun syncOnce(context: Context, isStopped: () -> Boolean): Result {
        val prefs = prefs(context)
        StickerStore.removeUnused(context)
        val haveSet = StickerStore.load(context) != null
        val connection = open(URL(CloudBackend.stickerManifestUrl())).apply {
            setRequestProperty("Accept", "application/json")
            if (haveSet) prefs.getString(KEY_ETAG, null)?.let { setRequestProperty("If-None-Match", it) }
        }
        try {
            when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> Unit
                HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    markChecked(context)
                    Log.i(TAG, "Stickers are up to date")
                    return Result.UP_TO_DATE
                }
                429, in 500..599 -> throw IOException("Sticker service answered HTTP $code")
                else -> {
                    // 404 and other client errors: the server offers no stickers. Keep ours.
                    markChecked(context)
                    return Result.SKIPPED
                }
            }
            val etag = connection.getHeaderField("ETag")
            val manifest = parse(context, readLimited(connection, MAX_MANIFEST_BYTES))
            if (haveSet && manifest.version == prefs.getString(KEY_VERSION, null)) {
                prefs.edit().putString(KEY_ETAG, etag).putLong(KEY_LAST_CHECK, now()).apply()
                return Result.UP_TO_DATE
            }
            val downloaded = download(context, manifest, isStopped)
            if (isStopped()) return Result.RETRY
            StickerStore.replaceCatalog(context, manifest.stickers.map { it.entry })
            prefs.edit()
                .putString(KEY_ETAG, etag)
                .putString(KEY_VERSION, manifest.version)
                .putLong(KEY_LAST_CHECK, now())
                .apply()
            Log.i(
                TAG,
                "Sticker set ${manifest.version} installed: ${manifest.stickers.size} stickers, " +
                    "$downloaded downloaded",
            )
            return Result.UPDATED
        } finally {
            connection.disconnect()
        }
    }

    /** Fetches the files this phone does not have yet. Returns how many were downloaded. */
    private fun download(context: Context, manifest: Manifest, isStopped: () -> Boolean): Int {
        val directory = StickerStore.blobDir(context).apply { mkdirs() }
        var downloaded = 0
        for (remote in manifest.stickers) {
            if (isStopped()) return downloaded
            if (remote.entry.blob.isEmpty()) continue
            val target = File(directory, remote.entry.blob)
            if (target.isFile && target.length() == remote.size.toLong()) continue
            val partial = File(directory, "${remote.entry.blob}.part")
            val connection = open(URL(remote.url))
            try {
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IOException("Sticker ${remote.entry.file} answered HTTP $code")
                }
                val digest = MessageDigest.getInstance("SHA-256")
                var total = 0
                connection.inputStream.use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            check(total <= remote.size) { "Sticker ${remote.entry.file} is larger than listed" }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                }
                val hash = hex(digest.digest())
                check(total == remote.size && hash == remote.sha256) {
                    "Sticker ${remote.entry.file} does not match its checksum"
                }
                if (!partial.renameTo(target)) throw IOException("Could not store sticker ${remote.entry.file}")
                downloaded++
            } finally {
                connection.disconnect()
                partial.delete()
            }
        }
        return downloaded
    }

    /** True when the app already carries this very file, so nobody pays to download it again. */
    private fun isBundled(context: Context, file: String, size: Int, sha256: String): Boolean = runCatching {
        val bytes = context.assets.open("stickers/$file").use { it.readBytes() }
        bytes.size == size && hex(MessageDigest.getInstance("SHA-256").digest(bytes)) == sha256
    }.getOrDefault(false)

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun parse(context: Context, body: String): Manifest {
        val json = JSONObject(body)
        val version = json.getString("version")
        require(version.isNotBlank() && version.length <= 128) { "Bad sticker set version" }
        val list = json.getJSONArray("stickers")
        require(list.length() in 1..MAX_STICKERS) { "Bad sticker count ${list.length()}" }
        val seen = HashSet<String>()
        var total = 0L
        val stickers = (0 until list.length()).map { index ->
            val item = list.getJSONObject(index)
            val file = item.getString("file")
            val sha256 = item.getString("sha256").lowercase()
            val size = item.getInt("size")
            require(FILE_NAME.matches(file) && seen.add(file)) { "Bad sticker file name" }
            require(SHA256.matches(sha256)) { "Bad checksum for $file" }
            require(size in 1..MAX_FILE_BYTES) { "Bad size for $file" }
            total += size
            val url = CloudBackend.resolve(item.optString("url", "/v1/stickers/files/$file"))
            requireNotNull(url) { "Bad URL for $file" }
            requireAllowed(URL(url))
            val keywords = item.optJSONArray("keywords")
            Remote(
                entry = StickerStore.Entry(
                    file = file,
                    nameAm = item.optString("nameAm"),
                    nameEn = item.optString("nameEn"),
                    group = item.optString("group"),
                    keywords = (0 until (keywords?.length() ?: 0))
                        .map { keywords!!.optString(it).trim() }
                        .filter { it.isNotEmpty() },
                    blob = if (isBundled(context, file, size, sha256)) "" else "$sha256.${file.substringAfterLast('.')}",
                ),
                url = url,
                size = size,
                sha256 = sha256,
            )
        }
        require(total <= MAX_TOTAL_BYTES) { "Sticker set is too large" }
        return Manifest(version, stickers)
    }

    private fun open(url: URL): HttpURLConnection {
        requireAllowed(url)
        return (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            useCaches = false
            setRequestProperty("User-Agent", "Fidel-Keyboard")
        }
    }

    private fun requireAllowed(url: URL) {
        check(url.protocol == "https" || (url.protocol == "http" && CloudBackend.allowsCleartext)) {
            "Sticker downloads must use https"
        }
    }

    private fun readLimited(connection: HttpURLConnection, limit: Int): String {
        val output = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                check(output.size() + read <= limit) { "Sticker manifest is too large" }
                output.write(buffer, 0, read)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun markChecked(context: Context) {
        prefs(context).edit().putLong(KEY_LAST_CHECK, now()).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun now() = System.currentTimeMillis()
}
