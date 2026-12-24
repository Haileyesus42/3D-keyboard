package et.fidel.keyboard

import android.content.Context
import java.io.File
import java.io.FileOutputStream

/**
 * Stickers downloaded from the Fidel backend, for builds that have one.
 *
 * Each file is stored once, named by its SHA-256, under `stickers/blobs`.
 * `stickers/catalog.tsv` lists the server's set in the bundled catalog's
 * columns plus a sixth column naming the blob, empty for a sticker the app
 * already carries. The catalog is replaced with an atomic rename after every
 * file is in place, so the keyboard always reads a complete set, either the
 * old one or the new one.
 */
object StickerStore {
    data class Entry(
        val file: String,
        val nameAm: String,
        val nameEn: String,
        val group: String,
        val keywords: List<String>,
        /** The downloaded file, or empty for the one bundled with the app. */
        val blob: String,
    )

    private fun root(context: Context) = File(context.noBackupFilesDir, "stickers")

    fun blobDir(context: Context) = File(root(context), "blobs")

    private fun catalogFile(context: Context) = File(root(context), "catalog.tsv")

    /** The server's set, or null until one is downloaded. */
    fun load(context: Context): List<StickerItem>? {
        val catalog = catalogFile(context)
        if (!catalog.isFile) return null
        val items = runCatching {
            catalog.bufferedReader().useLines { lines ->
                lines.filter { it.isNotBlank() }.mapNotNull { line ->
                    val columns = line.split('\t')
                    if (columns.size < 6) return@mapNotNull null
                    val blob = columns[5].takeIf { it.isNotEmpty() }?.let { File(blobDir(context), it) }
                    if (blob != null && !blob.isFile) return@mapNotNull null
                    StickerItem(
                        file = columns[0],
                        nameAm = columns[1],
                        nameEn = columns[2],
                        group = columns[3],
                        keywords = columns[4].split(',').map { it.trim() }.filter { it.isNotEmpty() },
                        path = blob?.absolutePath,
                    )
                }.toList()
            }
        }.getOrNull()
        return items?.takeIf { it.isNotEmpty() }
    }

    /** Blobs the current catalog uses. */
    fun blobsInUse(context: Context): Set<String> = runCatching {
        catalogFile(context).bufferedReader().useLines { lines ->
            lines.mapNotNull { it.split('\t').getOrNull(5) }.filter { it.isNotEmpty() }.toSet()
        }
    }.getOrDefault(emptySet())

    /** Replaces the catalog in one rename. Every blob must already be in place. */
    fun replaceCatalog(context: Context, entries: List<Entry>) {
        val catalog = catalogFile(context)
        catalog.parentFile?.mkdirs()
        val temp = File(catalog.parentFile, "catalog.tsv.tmp")
        FileOutputStream(temp).use { output ->
            val text = entries.joinToString(separator = "\n", postfix = "\n") { entry ->
                listOf(
                    entry.file,
                    entry.nameAm,
                    entry.nameEn,
                    entry.group,
                    entry.keywords.joinToString(","),
                    entry.blob,
                ).joinToString("\t") { clean(it) }
            }
            output.write(text.toByteArray(Charsets.UTF_8))
            output.fd.sync()
        }
        if (!temp.renameTo(catalog)) {
            temp.delete()
            throw java.io.IOException("Could not replace the sticker catalog")
        }
    }

    /**
     * Deletes blobs and partial downloads the current catalog does not use.
     * Runs before a sync, never right after a swap, so a sticker panel that is
     * still showing the previous set keeps its files.
     */
    fun removeUnused(context: Context) {
        val keep = blobsInUse(context)
        blobDir(context).listFiles()?.forEach { file ->
            if (file.name !in keep) file.delete()
        }
    }

    private fun clean(value: String) = value.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
}
