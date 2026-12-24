package et.fidel.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

/**
 * Sends a sticker to the app being written in. WhatsApp and Telegram receive a
 * real sticker; other apps the picture in a format they take. An app that takes
 * no pictures gets the Android share sheet with the same file.
 */
object StickerCommitter {
    /** WhatsApp's own type. With it a sticker arrives as a sticker, not as a photo. */
    internal const val WHATSAPP_STICKER = "image/webp.wasticker"
    private const val WEBP = "image/webp"
    private const val PNG = "image/png"

    fun send(context: Context, connection: InputConnection?, editor: EditorInfo?, item: StickerItem) {
        val label = "${item.nameAm} (${item.nameEn})"
        val type = editor?.let { typeFor(EditorInfoCompat.getContentMimeTypes(it), item) }
        val uri = copy(context, item, asPng = type == PNG && !item.file.endsWith(".png")) ?: return
        val sent = type != null && connection != null && InputConnectionCompat.commitContent(
            connection,
            editor,
            InputContentInfoCompat(uri, ClipDescription(label, arrayOf(type)), null),
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
            null,
        )
        if (!sent) share(context, uri, label, if (item.file.endsWith(".png")) PNG else WEBP)
    }

    /** The best type the app takes for this sticker, or null when it takes no pictures. */
    internal fun typeFor(accepted: Array<String>, item: StickerItem): String? {
        fun takes(type: String) = accepted.any { ClipDescription.compareMimeTypes(type, it) }
        val webp = item.file.endsWith(".webp")
        return when {
            webp && WHATSAPP_STICKER in accepted -> WHATSAPP_STICKER
            webp && takes(WEBP) -> WEBP
            takes(PNG) -> PNG
            else -> null
        }
    }

    /** Puts the picture where the other app may read it. Written every time, so an updated sticker is never sent in its old form. */
    private fun copy(context: Context, item: StickerItem, asPng: Boolean): Uri? = runCatching {
        val folder = File(context.cacheDir, "fidel_stickers").apply { mkdirs() }
        val target = File(folder, if (asPng) item.file.substringBeforeLast('.') + ".png" else item.file)
        val fresh = File(folder, "${target.name}.new")
        StickerImages.open(context, item).use { input ->
            fresh.outputStream().use { output ->
                if (asPng) BitmapFactory.decodeStream(input).compress(Bitmap.CompressFormat.PNG, 100, output) else input.copyTo(output)
            }
        }
        check(fresh.renameTo(target)) { "could not write ${target.name}" }
        FileProvider.getUriForFile(context, "${context.packageName}.fidel.fileprovider", target)
    }.getOrNull()

    private fun share(context: Context, uri: Uri, label: String, type: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            this.type = type
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, label, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, label).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
